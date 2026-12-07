/*
 * Copyright (c) 2026, T
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package com.thrallfashionscape.fit;

/**
 * Keeps a thrall's ground circle under its gear.
 * <p>
 * The game draws a thrall without a depth buffer: faces by priority, farthest first within a priority. Held items
 * (priorities 10 and 11) are slotted in between by distance: before priority 0 if farther than the average of the
 * priority 1 and 2 faces, before 3 if farther than the average of 3 and 4, before 5 if farther than the average of 6
 * and 8, otherwise last. On a player those groups are the legs, torso and head. A thrall's ground circle is its
 * priority 2, so any part of a weapon behind the circle's centre was drawn first and then painted over by the
 * circle's base and rings, flickering as it moved past the centre. A cape's inside (priority 0) went under it too.
 * <p>
 * So the circle gets the lowest priority and the gear that came before it goes just after it. Every frame the held
 * items get fixed priorities that keep them where the game would have slotted them, against the same groups, but
 * after the circle. No allocation per frame.
 * <p>
 * The circle is also lifted just off the floor. The GPU plugin tests a thrall's faces against the depth of the floor,
 * and a circle lying exactly in the floor loses that test in patches that shift as the camera moves.
 */
public final class FaceOrder
{
	/** The circle's new priority: first. */
	static final byte CIRCLE = 0;
	/** Held items behind the circle's centre, and gear that was priority 0. */
	static final byte BEHIND_ALL = 1;
	/** Held items behind the torso, and gear that was priority 1 or 2. */
	static final byte BEHIND_TORSO = 2;
	/** Held items behind the head. */
	static final byte BEHIND_HEAD = 5;
	/** Held items in front. */
	static final byte IN_FRONT = 9;

	private static final byte[] SLOT_PRIORITY = {BEHIND_ALL, BEHIND_TORSO, BEHIND_HEAD, IN_FRONT};
	/** How close to the ground (y 0) a circle face lies, in model units. */
	private static final float GROUND = 4f;
	/** How far above the floor the circle is put, in model units (a tile is 128). */
	static final float LIFT = 2f;
	private static final double UNIT = Math.PI / 1024;

	private final int[] i1;
	private final int[] i2;
	private final int[] i3;
	private final int vertexCount;
	// Faces by their first priority, for the game's averages: 1 or 2 (the circle), 3 or 4, 6 or 8
	private final int[] low;
	private final int[] torso;
	private final int[] head;
	// Held faces (first priority 10 or 11); late ones were 11, drawn only after every 10
	private final int[] held;
	private final boolean[] late;
	private final float[] screenX;
	private final float[] screenY;
	private final float[] depth;
	private final float[] limits = new float[3];

	private FaceOrder(int[] i1, int[] i2, int[] i3, int vertexCount, int[] low, int[] torso, int[] head, int[] held,
		boolean[] late)
	{
		this.i1 = i1;
		this.i2 = i2;
		this.i3 = i3;
		this.vertexCount = vertexCount;
		this.low = low;
		this.torso = torso;
		this.head = head;
		this.held = held;
		this.late = late;
		this.screenX = new float[vertexCount];
		this.screenY = new float[vertexCount];
		this.depth = new float[vertexCount];
	}

	/**
	 * Finds the circle, lifts it off the floor and reorders the fixed priorities, all in place.
	 *
	 * @param priorities  the merged model's face priorities, changed here
	 * @param thrallFaces how many faces at the start are the thrall's own
	 * @param y           the model's resting vertex heights (y down, ground at 0), the circle's changed here
	 * @return the order to apply each frame, or null (nothing changed) if the thrall has no circle
	 */
	public static FaceOrder build(byte[] priorities, int faceCount, int thrallFaces, int[] i1, int[] i2, int[] i3,
		float[] y, int vertexCount)
	{
		if (priorities == null || priorities.length < faceCount || thrallFaces > faceCount)
		{
			return null;
		}
		boolean[] circle = new boolean[faceCount];
		boolean any = false;
		for (int f = 0; f < thrallFaces; f++)
		{
			if (priorities[f] == 2 && onGround(y, i1[f]) && onGround(y, i2[f]) && onGround(y, i3[f]))
			{
				circle[f] = true;
				any = true;
			}
		}
		if (!any)
		{
			return null;
		}

		boolean[] lifted = new boolean[y.length];
		for (int f = 0; f < thrallFaces; f++)
		{
			if (circle[f])
			{
				lift(y, i1[f], lifted);
				lift(y, i2[f], lifted);
				lift(y, i3[f], lifted);
			}
		}

		int[] count = new int[12];
		for (int f = 0; f < faceCount; f++)
		{
			int p = priorities[f];
			if (p >= 0 && p < count.length)
			{
				count[p]++;
			}
		}
		int[] low = new int[count[1] + count[2]];
		int[] torso = new int[count[3] + count[4]];
		int[] head = new int[count[6] + count[8]];
		int[] held = new int[count[10] + count[11]];
		boolean[] late = new boolean[held.length];
		int nl = 0, nt = 0, nh = 0, nd = 0;
		for (int f = 0; f < faceCount; f++)
		{
			byte p = priorities[f];
			switch (p)
			{
				case 0:
					priorities[f] = BEHIND_ALL;
					break;
				case 1:
				case 2:
					low[nl++] = f;
					priorities[f] = circle[f] ? CIRCLE : BEHIND_TORSO;
					break;
				case 3:
				case 4:
					torso[nt++] = f;
					break;
				case 6:
				case 8:
					head[nh++] = f;
					break;
				case 10:
				case 11:
					late[nd] = p == 11;
					held[nd++] = f;
					priorities[f] = IN_FRONT;
					break;
				default:
					break;
			}
		}
		return new FaceOrder(i1, i2, i3, vertexCount, low, torso, head, held, late);
	}

	private static boolean onGround(float[] y, int v)
	{
		return v >= 0 && v < y.length && Math.abs(y[v]) <= GROUND;
	}

	/** Puts a circle vertex {@link #LIFT} above the floor, once; any just under the floor come up level with it. */
	private static void lift(float[] y, int v, boolean[] lifted)
	{
		if (!lifted[v])
		{
			lifted[v] = true;
			y[v] = Math.min(y[v], 0f) - LIFT;
		}
	}

	/**
	 * Gives the held items this frame's priorities.
	 *
	 * @param x,y,z       the posed vertices
	 * @param priorities  the model's face priorities, written
	 * @param orientation which way the model faces, in the game's units (2048 per turn)
	 * @param cameraYaw   the camera's yaw, same units
	 * @param cameraPitch the camera's pitch, same units
	 */
	public void sort(float[] x, float[] y, float[] z, byte[] priorities, int orientation, int cameraYaw,
		int cameraPitch)
	{
		if (held.length == 0 || x.length < vertexCount || y.length < vertexCount || z.length < vertexCount)
		{
			return;
		}
		project(x, y, z, orientation, cameraYaw, cameraPitch);
		limits[0] = average(low);
		limits[1] = average(torso);
		limits[2] = average(head);

		// Priority 10 faces first, each in the first slot it's farther than; the 11s can't start before the last 10
		int lateFrom = 0;
		for (int k = 0; k < held.length; k++)
		{
			if (!late[k])
			{
				int f = held[k];
				int slot = visible(f) ? slot(f, 0) : -1;
				if (slot >= 0)
				{
					priorities[f] = SLOT_PRIORITY[slot];
					lateFrom = Math.max(lateFrom, slot);
				}
			}
		}
		for (int k = 0; k < held.length; k++)
		{
			if (late[k])
			{
				int f = held[k];
				if (visible(f))
				{
					priorities[f] = SLOT_PRIORITY[slot(f, lateFrom)];
				}
			}
		}
	}

	/** Where the game would draw a held face: the first slot from {@code from} whose group it is farther than. */
	private int slot(int f, int from)
	{
		float d = depth[i1[f]] + depth[i2[f]] + depth[i3[f]];
		for (int s = from; s < limits.length; s++)
		{
			if (d > limits[s])
			{
				return s;
			}
		}
		return limits.length;
	}

	/**
	 * The average distance of a group's faces the camera can see (three times it, like the face sums), or below
	 * everything if it can see none: the game then lets every held face through.
	 */
	private float average(int[] faces)
	{
		float sum = 0f;
		int n = 0;
		for (int f : faces)
		{
			if (visible(f))
			{
				sum += depth[i1[f]] + depth[i2[f]] + depth[i3[f]];
				n++;
			}
		}
		return n == 0 ? Float.NEGATIVE_INFINITY : sum / n;
	}

	/** Faces turned away from the camera aren't drawn, nor counted in the game's averages. */
	private boolean visible(int f)
	{
		int a = i1[f], b = i2[f], c = i3[f];
		float ax = screenX[a], ay = screenY[a];
		float bx = screenX[b], by = screenY[b];
		float cx = screenX[c], cy = screenY[c];
		return (ax - bx) * (cy - by) - (cx - bx) * (ay - by) > 0f;
	}

	/** Each vertex on screen (without perspective) and its distance from the camera, as the game turns models. */
	private void project(float[] x, float[] y, float[] z, int orientation, int cameraYaw, int cameraPitch)
	{
		float so = (float) Math.sin(orientation * UNIT), co = (float) Math.cos(orientation * UNIT);
		float sy = (float) Math.sin(cameraYaw * UNIT), cy = (float) Math.cos(cameraYaw * UNIT);
		float sp = (float) Math.sin(cameraPitch * UNIT), cp = (float) Math.cos(cameraPitch * UNIT);
		for (int v = 0; v < vertexCount; v++)
		{
			float wx = z[v] * so + x[v] * co;
			float wz = z[v] * co - x[v] * so;
			float across = wx * cy + wz * sy;
			float ahead = wz * cy - wx * sy;
			screenX[v] = across;
			screenY[v] = y[v] * cp - ahead * sp;
			depth[v] = ahead * cp + y[v] * sp;
		}
	}
}

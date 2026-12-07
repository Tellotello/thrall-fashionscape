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
 * Keeps gear on a moving thrall. Built once per outfit from the resting model, then each frame it reads where the
 * thrall's bones are and moves every gear vertex with its bone: a few multiply-adds per vertex, no allocation.
 * <p>
 * A bone can be steadied by another: its gear can keep the other bone's turn instead of its own, and stay where the
 * bone would be if it hadn't moved against the other. How much, while walking and while attacking, is the rig's
 * {@link Hold}. A weapon steadied by the torso doesn't whirl around or get flung about as the arm swings.
 * <p>
 * A gear vertex can also partly follow a second bone, its place blended between where each bone carries it: a cape's
 * lower half following a thrall's lower body (see {@link Drape}).
 */
public final class GearPoser
{
	private final Anchor[] anchors;
	private final int[] vertices;
	private final byte[] anchorOf;
	private final float[] lx;
	private final float[] ly;
	private final float[] lz;
	// Per gear vertex, the second bone it partly follows, how much, and its coordinates along that bone; null for none
	private final byte[] blendOf;
	private final float[] blendWeight;
	private final float[] bx;
	private final float[] by;
	private final float[] bz;
	private final int[] steadiedBy;
	// Per anchor, its resting axes measured along its steadying bone's resting axes (3 x 3)
	private final float[] steadyAxes;
	// Per anchor, its resting origin measured from its steadying bone's resting origin, along that bone's axes
	private final float[] steadyOffset;
	private final Hold hold;
	private final float[] frames;
	private final float[] used;
	private final boolean[] valid;
	private final int maxVertex;

	private GearPoser(Anchor[] anchors, int[] vertices, byte[] anchorOf, float[] lx, float[] ly, float[] lz,
		byte[] blendOf, float[] blendWeight, float[] bx, float[] by, float[] bz, int[] steadiedBy, float[] steadyAxes,
		float[] steadyOffset, Hold hold)
	{
		this.anchors = anchors;
		this.vertices = vertices;
		this.anchorOf = anchorOf;
		this.lx = lx;
		this.ly = ly;
		this.lz = lz;
		this.blendOf = blendOf;
		this.blendWeight = blendWeight;
		this.bx = bx;
		this.by = by;
		this.bz = bz;
		this.steadiedBy = steadiedBy;
		this.steadyAxes = steadyAxes;
		this.steadyOffset = steadyOffset;
		this.hold = hold;
		this.frames = new float[anchors.length * 12];
		this.used = new float[anchors.length * 12];
		this.valid = new boolean[anchors.length];
		int max = 0;
		for (Anchor anchor : anchors)
		{
			max = Math.max(max, anchor.maxVertex());
		}
		for (int v : vertices)
		{
			max = Math.max(max, v);
		}
		this.maxVertex = max;
	}

	/**
	 * @param anchors  the thrall's bones, as vertex indices into the arrays given
	 * @param x,y,z    the resting model: thrall vertices and gear already placed by {@link Rig#place}
	 * @param vertices the gear vertices to move
	 * @param anchorOf bone index for each gear vertex, parallel to {@code vertices}
	 * @return the poser, or null if a bone can't be measured in the resting model
	 */
	public static GearPoser bind(Anchor[] anchors, float[] x, float[] y, float[] z, int[] vertices, byte[] anchorOf)
	{
		return bind(anchors, x, y, z, vertices, anchorOf, null, Hold.IN_HAND);
	}

	/**
	 * @param steadiedBy per bone, the bone that steadies its gear, or -1; null for none
	 * @param hold       how much steadied gear follows its own bone, while walking and while attacking
	 * @see #bind(Anchor[], float[], float[], float[], int[], byte[])
	 */
	public static GearPoser bind(Anchor[] anchors, float[] x, float[] y, float[] z, int[] vertices, byte[] anchorOf,
		int[] steadiedBy, Hold hold)
	{
		return bind(anchors, x, y, z, vertices, anchorOf, steadiedBy, hold, null, null);
	}

	/**
	 * @param blendOf     per gear vertex, a second bone it partly follows; null for none
	 * @param blendWeight per gear vertex, how much it follows that bone instead of its own: 0 not at all, 1 fully
	 * @see #bind(Anchor[], float[], float[], float[], int[], byte[], int[], Hold)
	 */
	public static GearPoser bind(Anchor[] anchors, float[] x, float[] y, float[] z, int[] vertices, byte[] anchorOf,
		int[] steadiedBy, Hold hold, byte[] blendOf, float[] blendWeight)
	{
		float[] rest = new float[anchors.length * 12];
		for (int k = 0; k < anchors.length; k++)
		{
			if (anchors[k].maxVertex() >= x.length || !anchors[k].frame(x, y, z, rest, k * 12))
			{
				return null;
			}
		}

		int[] steady = new int[anchors.length];
		float[] steadyAxes = new float[anchors.length * 9];
		float[] steadyOffset = new float[anchors.length * 3];
		for (int k = 0; k < anchors.length; k++)
		{
			int s = steadiedBy == null || k >= steadiedBy.length ? -1 : steadiedBy[k];
			steady[k] = s >= 0 && s < anchors.length && s != k ? s : -1;
			if (steady[k] < 0)
			{
				continue;
			}
			int ko = k * 12;
			int so = steady[k] * 12;
			for (int j = 0; j < 3; j++)
			{
				int sj = so + 3 + j * 3;
				steadyOffset[k * 3 + j] = (rest[ko] - rest[so]) * rest[sj] + (rest[ko + 1] - rest[so + 1]) * rest[sj + 1]
					+ (rest[ko + 2] - rest[so + 2]) * rest[sj + 2];
			}
			for (int a = 0; a < 3; a++)
			{
				for (int j = 0; j < 3; j++)
				{
					int ka = k * 12 + 3 + a * 3;
					int sj = steady[k] * 12 + 3 + j * 3;
					steadyAxes[k * 9 + a * 3 + j] = rest[ka] * rest[sj] + rest[ka + 1] * rest[sj + 1]
						+ rest[ka + 2] * rest[sj + 2];
				}
			}
		}

		int count = vertices.length;
		float[] lx = new float[count];
		float[] ly = new float[count];
		float[] lz = new float[count];
		for (int i = 0; i < count; i++)
		{
			int v = vertices[i];
			int f = anchorOf[i] * 12;
			float dx = x[v] - rest[f];
			float dy = y[v] - rest[f + 1];
			float dz = z[v] - rest[f + 2];
			// Coordinates along the bone's own axes
			lx[i] = dx * rest[f + 3] + dy * rest[f + 4] + dz * rest[f + 5];
			ly[i] = dx * rest[f + 6] + dy * rest[f + 7] + dz * rest[f + 8];
			lz[i] = dx * rest[f + 9] + dy * rest[f + 10] + dz * rest[f + 11];
		}

		byte[] blendAt = null;
		float[] weights = null;
		float[] bx = null, by = null, bz = null;
		if (blendOf != null && blendWeight != null)
		{
			for (int i = 0; i < count; i++)
			{
				float w = Math.max(0f, Math.min(1f, blendWeight[i]));
				if (w == 0f || blendOf[i] < 0 || blendOf[i] >= anchors.length)
				{
					continue;
				}
				if (weights == null)
				{
					blendAt = new byte[count];
					weights = new float[count];
					bx = new float[count];
					by = new float[count];
					bz = new float[count];
				}
				int v = vertices[i];
				int f = blendOf[i] * 12;
				float dx = x[v] - rest[f];
				float dy = y[v] - rest[f + 1];
				float dz = z[v] - rest[f + 2];
				blendAt[i] = blendOf[i];
				weights[i] = w;
				bx[i] = dx * rest[f + 3] + dy * rest[f + 4] + dz * rest[f + 5];
				by[i] = dx * rest[f + 6] + dy * rest[f + 7] + dz * rest[f + 8];
				bz[i] = dx * rest[f + 9] + dy * rest[f + 10] + dz * rest[f + 11];
			}
		}
		return new GearPoser(anchors, vertices.clone(), anchorOf.clone(), lx, ly, lz, blendAt, weights, bx, by, bz,
			steady, steadyAxes, steadyOffset, hold == null ? Hold.IN_HAND : hold);
	}

	public int getGearVertexCount()
	{
		return vertices.length;
	}

	/**
	 * Moves the gear vertices to follow the thrall's posed vertices in the same arrays, every bone fully.
	 *
	 * @return false if the arrays are too short for this outfit
	 */
	public boolean pose(float[] x, float[] y, float[] z)
	{
		return pose(x, y, z, 1f, 1f);
	}

	/**
	 * Moves the gear vertices to follow the thrall's posed vertices in the same arrays, steadied gear held as the
	 * rig's {@link Hold} says.
	 *
	 * @param attacking 0 while the thrall walks or stands, 1 while it attacks, between while changing over
	 * @return false if the arrays are too short for this outfit
	 */
	public boolean pose(float[] x, float[] y, float[] z, float attacking)
	{
		float a = Math.max(0f, Math.min(1f, attacking));
		return pose(x, y, z, hold.turn(a), hold.move(a));
	}

	/**
	 * @param turn for steadied bones, how much their gear turns with the bone itself: 1 fully, 0 not at all (it
	 *             keeps its steadying bone's turn)
	 * @param move likewise, how much it moves with the bone: 0 keeps it where the bone was against its steadying bone
	 */
	private boolean pose(float[] x, float[] y, float[] z, float turn, float move)
	{
		if (x.length <= maxVertex || y.length <= maxVertex || z.length <= maxVertex)
		{
			return false;
		}

		for (int k = 0; k < anchors.length; k++)
		{
			valid[k] = anchors[k].frame(x, y, z, frames, k * 12);
		}
		System.arraycopy(frames, 0, used, 0, frames.length);
		if (turn < 1f || move < 1f)
		{
			steady(turn, move);
		}

		final float[] f = used;
		final int[] vs = vertices;
		final float[] weights = blendWeight;
		for (int i = 0; i < vs.length; i++)
		{
			int k = anchorOf[i];
			if (!valid[k])
			{
				continue;
			}
			int o = k * 12;
			float a = lx[i], b = ly[i], c = lz[i];
			float px = f[o] + a * f[o + 3] + b * f[o + 6] + c * f[o + 9];
			float py = f[o + 1] + a * f[o + 4] + b * f[o + 7] + c * f[o + 10];
			float pz = f[o + 2] + a * f[o + 5] + b * f[o + 8] + c * f[o + 11];
			float w = weights == null ? 0f : weights[i];
			if (w > 0f && valid[blendOf[i]])
			{
				// Towards where the second bone carries it
				int q = blendOf[i] * 12;
				float d = bx[i], e = by[i], g = bz[i];
				px += w * (f[q] + d * f[q + 3] + e * f[q + 6] + g * f[q + 9] - px);
				py += w * (f[q + 1] + d * f[q + 4] + e * f[q + 7] + g * f[q + 10] - py);
				pz += w * (f[q + 2] + d * f[q + 5] + e * f[q + 8] + g * f[q + 11] - pz);
			}
			int v = vs[i];
			x[v] = px;
			y[v] = py;
			z[v] = pz;
		}
		return true;
	}

	/**
	 * Turns each steadied bone's axes in {@link #used} towards the turn of its steadying bone, and moves its origin
	 * towards where its steadying bone carries it.
	 */
	private void steady(float turn, float move)
	{
		float keepTurn = 1f - turn;
		float keepPlace = 1f - move;
		for (int k = 0; k < anchors.length; k++)
		{
			int s = steadiedBy[k];
			if (s < 0 || !valid[k] || !valid[s])
			{
				continue;
			}
			int so = s * 12;
			int sa = so + 3;
			int ko = k * 12;
			float o0 = steadyOffset[k * 3], o1 = steadyOffset[k * 3 + 1], o2 = steadyOffset[k * 3 + 2];
			for (int d = 0; d < 3; d++)
			{
				float carried = frames[so + d] + o0 * frames[sa + d] + o1 * frames[sa + 3 + d] + o2 * frames[sa + 6 + d];
				used[ko + d] = move * frames[ko + d] + keepPlace * carried;
			}
			for (int a = 0; a < 3; a++)
			{
				// The bone's resting axis, carried along by the steadying bone's turn since rest
				int m = k * 9 + a * 3;
				float c0 = steadyAxes[m], c1 = steadyAxes[m + 1], c2 = steadyAxes[m + 2];
				int o = k * 12 + 3 + a * 3;
				for (int d = 0; d < 3; d++)
				{
					float carried = c0 * frames[sa + d] + c1 * frames[sa + 3 + d] + c2 * frames[sa + 6 + d];
					used[o + d] = turn * frames[o + d] + keepTurn * carried;
				}
			}
			if (turn > 0f && turn < 1f && !square(ko + 3))
			{
				// The two turns were nearly opposite: keep the steadying bone's
				for (int a = 0; a < 3; a++)
				{
					int m = k * 9 + a * 3;
					int o = ko + 3 + a * 3;
					for (int d = 0; d < 3; d++)
					{
						used[o + d] = steadyAxes[m] * frames[sa + d] + steadyAxes[m + 1] * frames[sa + 3 + d]
							+ steadyAxes[m + 2] * frames[sa + 6 + d];
					}
				}
			}
		}
	}

	/**
	 * Makes the three axes at {@code o} in {@link #used} square and unit length again after blending two turns, so
	 * the gear keeps its shape halfway through. The third axis is rebuilt from the first two, as {@link Anchor} does.
	 *
	 * @return false if the blend left no usable first or second axis
	 */
	private boolean square(int o)
	{
		final float[] f = used;
		float ul = (float) Math.sqrt(f[o] * f[o] + f[o + 1] * f[o + 1] + f[o + 2] * f[o + 2]);
		if (ul < 1e-3f)
		{
			return false;
		}
		float ux = f[o] / ul, uy = f[o + 1] / ul, uz = f[o + 2] / ul;
		float dot = f[o + 3] * ux + f[o + 4] * uy + f[o + 5] * uz;
		float sx = f[o + 3] - dot * ux, sy = f[o + 4] - dot * uy, sz = f[o + 5] - dot * uz;
		float sl = (float) Math.sqrt(sx * sx + sy * sy + sz * sz);
		if (sl < 1e-3f)
		{
			return false;
		}
		sx /= sl;
		sy /= sl;
		sz /= sl;
		f[o] = ux;
		f[o + 1] = uy;
		f[o + 2] = uz;
		f[o + 3] = sx;
		f[o + 4] = sy;
		f[o + 5] = sz;
		// w = u x s
		f[o + 6] = uy * sz - uz * sy;
		f[o + 7] = uz * sx - ux * sz;
		f[o + 8] = ux * sy - uy * sx;
		return true;
	}
}

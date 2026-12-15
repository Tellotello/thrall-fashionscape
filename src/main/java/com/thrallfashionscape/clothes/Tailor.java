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

package com.thrallfashionscape.clothes;

/**
 * Shapes shared by every piece of clothing: rings of corners around a limb, joined into tubes. Anything printed on
 * clothes is coloured faces in the cloth itself, with nothing lying on top of anything else, since the game draws a
 * thrall without a depth buffer.
 */
abstract class Tailor
{
	/** Corners in a ring. */
	static final int SIDES = 8;
	/** The inside of clothes, where it shows. */
	static final int LINING = 0x24242A;

	final Body body;
	final Cloth cloth;

	Tailor(Body body, Cloth cloth)
	{
		this.body = body;
		this.cloth = cloth;
	}

	/** A level ring of corners, its first side facing front, going round towards +x. */
	final int[] ring(float x, float y, float z, float rx, float rz, int bone)
	{
		int[] ring = new int[SIDES];
		for (int k = 0; k < SIDES; k++)
		{
			double angle = angle(k);
			ring[k] = cloth.corner(x + rx * Math.sin(angle), y, z - rz * Math.cos(angle), bone);
		}
		return ring;
	}

	/** A level ring around a leg at a height; side 0 is +x, 1 is -x. */
	final int[] legRing(int side, float y, float radius, int bone)
	{
		float[][] leg = body.leg;
		int part = y < leg[1][1] ? 0 : 1;
		float t = (y - leg[part][1]) / (leg[part + 1][1] - leg[part][1]);
		float x = lerp(leg[part][0], leg[part + 1][0], t);
		float z = lerp(leg[part][2], leg[part + 1][2], t);
		return ring(side == 0 ? x : -x, y, z, radius, radius, bone);
	}

	/** A ring across an arm, a share of the way down its upper part (0) or its lower one (1). */
	final int[] armRing(int side, int part, float t, float radius, int bone)
	{
		float[] a = body.arm[part], b = body.arm[part + 1];
		float dx = b[0] - a[0], dy = b[1] - a[1], length = (float) Math.sqrt(dx * dx + dy * dy);
		int[] ring = new int[SIDES];
		for (int k = 0; k < SIDES; k++)
		{
			double angle = angle(k);
			double across = radius * Math.sin(angle);
			double x = lerp(a[0], b[0], t) - across * dy / length;
			double y = lerp(a[1], b[1], t) + across * dx / length;
			ring[k] = cloth.corner(side == 0 ? x : -x, y, lerp(a[2], b[2], t) - radius * Math.cos(angle), bone);
		}
		return ring;
	}

	/** Half a step round, so a side faces the front rather than a corner. */
	private static double angle(int corner)
	{
		return 2 * Math.PI * (corner - 0.5) / SIDES;
	}

	/** Cloth between two rings. */
	final void join(int[] a, int[] b, int rgb)
	{
		for (int k = 0; k < a.length; k++)
		{
			int next = (k + 1) % a.length;
			cloth.quad(a[k], a[next], b[next], b[k], rgb);
		}
	}

	/** Closes a ring with a point. */
	final void close(int[] ring, int point, int rgb)
	{
		for (int k = 0; k < ring.length; k++)
		{
			cloth.triangle(ring[k], ring[(k + 1) % ring.length], point, rgb);
		}
	}

	/** Turns a limb's faces since {@code from} outwards. */
	final void turnOutLimb(int from, float[][] limb, int side)
	{
		float[] joint = limb[1];
		cloth.turnOut(from, side == 0 ? joint[0] : -joint[0], joint[1], joint[2], false);
	}

	/**
	 * Hides an arm or a leg down to {@code to}, where 1 is its elbow or knee and 2 its end.
	 *
	 * @param r0,r1 how far around it at its top and at its end
	 */
	final void coverLimb(float[][] limb, int side, float to, float r0, float r1)
	{
		cloth.cover((x, y, z) ->
		{
			float ax = side == 0 ? x : -x;
			for (int part = 0; part < 2; part++)
			{
				float[] a = limb[part], b = limb[part + 1];
				float dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
				float t = ((ax - a[0]) * dx + (y - a[1]) * dy + (z - a[2]) * dz) / (dx * dx + dy * dy + dz * dz);
				// A little past the joint still counts, so no gap is left at its bend
				if (t < (part == 0 ? -0.5f : -0.15f) || t > 1.15f || part + t > to)
				{
					continue;
				}
				float px = a[0] + dx * t - ax, py = a[1] + dy * t - y, pz = a[2] + dz * t - z;
				float r = lerp(r0, r1, (part + t) / 2f);
				if (px * px + py * py + pz * pz < r * r)
				{
					return true;
				}
			}
			return false;
		});
	}

	static float lerp(float a, float b, float t)
	{
		return a + (b - a) * t;
	}
}

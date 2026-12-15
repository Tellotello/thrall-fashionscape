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

/** Sews trousers, shorts and shoes. */
final class Bottoms extends Tailor
{
	private static final int SHOE_SIDES = 12;
	private static final int WHITE = 0xF2F2F2;

	Bottoms(Body body, Cloth cloth)
	{
		super(body, cloth);
	}

	/** Full-length trousers, a little faded down the front, with a turned-up hem. */
	void trousers(int rgb, int faded, int hem)
	{
		hips(rgb);
		float hip = body.leg[0][1], knee = body.leg[1][1], ankle = body.leg[2][1], r = body.trouser;
		for (int side = 0; side < 2; side++)
		{
			int from = cloth.getFaceCount();
			int thigh = Body.THIGH + side, shin = Body.SHIN + side;
			int[] above = legRing(side, knee - 7, r * 0.85f, thigh);
			int[] below = legRing(side, knee + 7, r * 0.83f, shin);
			int[] cuff = legRing(side, ankle - 8, r * 0.94f, shin);
			striped(legRing(side, hip, r, thigh), above, 0, rgb, faded);
			striped(above, below, 0, rgb, faded);
			int[] end = legRing(side, ankle - 9, r * 0.84f, shin);
			join(below, end, rgb);
			join(end, cuff, hem);
			join(cuff, legRing(side, ankle - 1, r * 0.94f, shin), hem);
			turnOutLimb(from, body.leg, side);
			coverLimb(body.leg, side, 1.95f, r + 5, r + 3);
		}
	}

	/** Basketball shorts: wide, to the knee, with a stripe down each side. */
	void shorts(Kit kit)
	{
		hips(kit.cloth);
		float hip = body.leg[0][1], knee = body.leg[1][1], r = body.trouser;
		for (int side = 0; side < 2; side++)
		{
			int from = cloth.getFaceCount();
			int thigh = Body.THIGH + side;
			int[] low = legRing(side, knee - 6, r * 1.14f, thigh);
			// A ring starts at the front and goes round towards +x
			striped(legRing(side, hip, r, thigh), low, side == 0 ? 2 : 6, kit.cloth, kit.trim);
			join(low, legRing(side, knee - 1, r * 1.17f, thigh), kit.trim);
			turnOutLimb(from, body.leg, side);
			coverLimb(body.leg, side, 0.8f, r + 5, r + 5);
		}
	}

	/** Cloth between two rings with one side in another colour. */
	private void striped(int[] a, int[] b, int stripe, int rgb, int stripeRgb)
	{
		for (int k = 0; k < SIDES; k++)
		{
			int next = (k + 1) % SIDES;
			cloth.quad(a[k], a[next], b[next], b[k], k == stripe ? stripeRgb : rgb);
		}
	}

	private void hips(int rgb)
	{
		float width = body.hips[0], depth = body.hips[1], z = body.hips[2], hip = body.leg[0][1];
		float waist = body.shirt.hem - 12, crotch = hip + 10;
		int from = cloth.getFaceCount();
		int[] widest = ring(0, hip - 4, z, width, depth, Body.PELVIS);
		join(ring(0, waist, z, width * 0.86f, depth * 0.92f, Body.PELVIS), widest, rgb);
		join(widest, ring(0, crotch, z, width * 0.9f, depth * 0.9f, Body.PELVIS), rgb);
		cloth.turnOut(from, 0, hip, z, false);
		cloth.cover((x, y, z1) -> y > waist && y < crotch && Math.abs(x) < width + 4);
	}

	/** Lace-up ankle boots. */
	void boots(int leather, int sole, int collar)
	{
		shoes(new float[][]{{0, 0, 1.05f}, {-4, 0, 1.05f}, {-4, 0, 0.97f}, {-12, 0.1f, 0.95f}, {-15, 0.4f, 0.98f},
				{-19, 0.8f, 1f}, {-25, 1f, 1f}, {-29, 1f, 1.1f}, {-33, 1f, 1.1f}},
			new int[]{sole, sole, leather, leather, leather, leather, leather, collar}, collar, 5);
	}

	/** Basketball shoes in a team's colours. */
	void highTops(Kit kit)
	{
		shoes(new float[][]{{0, 0, 1.02f}, {-4, 0, 1.02f}, {-10, 0.1f, 0.96f}, {-13, 0.4f, 0.97f}, {-17, 0.8f, 0.98f},
			{-22, 1f, 0.98f}, {-27, 1f, 1.05f}}, new int[]{WHITE, kit.cloth, WHITE, WHITE, WHITE, kit.cloth}, kit.trim, 4);
	}

	/**
	 * @param rings from the ground up: height, how far from the footprint to the ankle, and how wide
	 * @param bands the colour between each two rings
	 * @param lace  the colour down the front, from band {@code laced} up
	 */
	private void shoes(float[][] rings, int[] bands, int lace, int laced)
	{
		float[] foot = body.foot, ankle = body.leg[2];
		float top = rings[rings.length - 1][0];
		for (int side = 0; side < 2; side++)
		{
			int sign = side == 0 ? 1 : -1, bone = Body.FOOT + side;
			int from = cloth.getFaceCount();
			int[] last = null;
			for (int r = 0; r < rings.length; r++)
			{
				float t = rings[r][1], wide = rings[r][2];
				float x = sign * lerp(foot[0], ankle[0], t), z = lerp(foot[1], ankle[2], t);
				float rx = lerp(foot[2], 10.5f, t) * wide, rz = lerp(foot[3], 11f, t) * wide;
				int[] ring = new int[SHOE_SIDES];
				for (int k = 0; k < SHOE_SIDES; k++)
				{
					double angle = 2 * Math.PI * (k - 0.5) / SHOE_SIDES;
					ring[k] = cloth.corner(x + rx * squarer(Math.sin(angle)), rings[r][0],
						z - rz * squarer(Math.cos(angle)), bone);
				}
				if (last == null)
				{
					close(ring, cloth.corner(x, 0, z, bone), bands[0]);
				}
				for (int k = 0; last != null && k < SHOE_SIDES; k++)
				{
					int next = (k + 1) % SHOE_SIDES;
					cloth.quad(last[k], last[next], ring[next], ring[k], k == 0 && r >= laced ? lace : bands[r - 1]);
				}
				last = ring;
			}
			// The inside, around the leg
			close(last, cloth.corner(sign * ankle[0], top + 4, ankle[2], bone), LINING);
			cloth.turnOut(from, sign * foot[0], -12, foot[1], false);
		}
		// Not the thrall's ground circle, just under the soles
		cloth.cover((x, y, z) -> y > top + 6 && y < 0.5f && Math.abs(Math.abs(x) - foot[0]) < foot[2] + 3
			&& Math.abs(z - foot[1]) < foot[3] + 3);
	}

	/** Pushes a circle out towards a square. */
	private static double squarer(double v)
	{
		return Math.signum(v) * Math.pow(Math.abs(v), 0.65);
	}
}

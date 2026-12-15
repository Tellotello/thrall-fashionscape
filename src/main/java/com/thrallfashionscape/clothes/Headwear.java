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

/** Sews caps and headbands. */
final class Headwear extends Tailor
{
	/** Half the width of a cap's flat front, odd so a printed cell lies in the middle. */
	private static final int FRONT = 11;
	/** How high a cap goes straight up before it rounds off. */
	private static final int WALL = 14;
	private static final int PEAK_STEPS = 6;
	static final String NEW_YORK = "#...##...# ##..#.#.#. #.#.#..#.. #..##..#.. #...#..#..";

	private final float brim;
	private final float middleZ;
	private final float width;
	private final float length;
	private final float height;

	Headwear(Body body, Cloth cloth)
	{
		super(body, cloth);
		brim = body.cap[0];
		middleZ = body.cap[1];
		width = body.cap[2];
		length = body.cap[3];
		height = body.cap[4];
	}

	/**
	 * A cap with a flat front to print on and a curved peak.
	 *
	 * @param letters a picture for {@link Canvas#stamp}
	 */
	void cap(String letters, int rgb, int ink, int peak)
	{
		int from = cloth.getFaceCount();
		front(letters, rgb, ink);
		cloth.turnOut(from, 0, brim, middleZ, false);
		from = cloth.getFaceCount();
		crown(rgb, peak);
		cloth.turnOut(from, 0, brim, middleZ, false);

		// The peak, seen from above and from below
		from = cloth.getFaceCount();
		peak(peak);
		cloth.turnOut(from, 0, brim + 40, middleZ - length, false);
		from = cloth.getFaceCount();
		peak(LINING);
		cloth.turnOut(from, 0, brim - 40, middleZ - length, false);
		cloth.cover((x, y, z) -> y < brim - 3 && Math.abs(x) < width + 8 && Math.abs(z - middleZ) < length + 8);
	}

	private void front(String letters, int rgb, int ink)
	{
		Canvas front = new Canvas(FRONT, WALL / Canvas.CELL, rgb);
		front.stamp(letters, 1, ink);
		float z = middleZ - length;
		for (int r = 0; r < front.rows(); r++)
		{
			float top = brim - WALL + r * Canvas.CELL, bottom = top + Canvas.CELL;
			for (int c = 0; c < front.columns(); )
			{
				int right = c + 1;
				while (right < front.columns() && front.get(r, right) == front.get(r, c))
				{
					right++;
				}
				int x1 = c * Canvas.CELL - FRONT, x2 = right * Canvas.CELL - FRONT;
				cloth.quad(head(x1, top, z), head(x2, top, z), head(x2, bottom, z), head(x1, bottom, z), front.get(r, c));
				c = right;
			}
		}
	}

	/** The sides and the back, then the top with its button. */
	private void crown(int rgb, int button)
	{
		float w = width, l = length;
		// From the front's right edge around the back to its left
		float[][] outline = {{FRONT, -l}, {w * 0.97f, -l * 0.5f}, {w, l * 0.1f}, {w * 0.8f, l * 0.7f}, {w * 0.35f, l},
			{-w * 0.35f, l}, {-w * 0.8f, l * 0.7f}, {-w, l * 0.1f}, {-w * 0.97f, -l * 0.5f}, {-FRONT, -l}};
		// Height above the brim, and how wide there
		float[][] levels = {{0, 1f}, {WALL, 1f}, {lerp(WALL, height, 0.65f), 0.74f}, {height - 0.5f, 0.2f}};
		int n = outline.length;
		int[][] rings = new int[levels.length][n];
		for (int r = 0; r < levels.length; r++)
		{
			for (int k = 0; k < n; k++)
			{
				rings[r][k] = head(outline[k][0] * levels[r][1], brim - levels[r][0],
					middleZ + outline[k][1] * levels[r][1]);
			}
		}
		for (int k = 0; k < n - 1; k++)
		{
			cloth.quad(rings[0][k], rings[0][k + 1], rings[1][k + 1], rings[1][k], rgb);
		}
		join(rings[1], rings[2], rgb);
		join(rings[2], rings[3], rgb);
		close(rings[3], head(0, brim - height, middleZ), button);
	}

	private void peak(int rgb)
	{
		float z = middleZ - length;
		int lastIn = 0, lastOut = 0;
		for (int i = 0; i <= PEAK_STEPS; i++)
		{
			float across = 2f * i / PEAK_STEPS - 1;
			float curve = (float) Math.sqrt(1 - across * across * 0.96f);
			int in = head(across * (FRONT + 2), brim - 1, Math.abs(across) == 1 ? z + 3 : z);
			int out = head(across * (FRONT + 2.5f), brim + 4 - 3 * curve, z + 2 - 12 * curve);
			if (i > 0)
			{
				cloth.quad(lastIn, in, out, lastOut, rgb);
			}
			lastIn = in;
			lastOut = out;
		}
	}

	/** A band around the forehead, its inside showing where it stands off the head. */
	void headband(int rgb)
	{
		float[] b = body.headband;
		int[] low = ring(0, b[0], b[1], b[2], b[3], Body.HEAD), high = ring(0, b[0] - 6, b[1], b[2], b[3], Body.HEAD);
		for (int side = 0; side < 2; side++)
		{
			int from = cloth.getFaceCount();
			join(low, high, rgb);
			cloth.turnOut(from, 0, b[0] - 3, b[1], side == 1);
		}
	}

	private int head(float x, float y, float z)
	{
		return cloth.corner(x, y, z, Body.HEAD);
	}
}

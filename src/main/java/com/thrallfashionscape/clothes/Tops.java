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

import com.thrallfashionscape.clothes.Body.Shirt;

/** Sews jerseys, T-shirts, hoodies and jackets. */
final class Tops extends Tailor
{
	/** How far from the front each column edge of a shirt lies, from the side seam in: flat with rounded sides. */
	private static final int[] ROUNDING = {14, 9, 7, 5, 4, 3, 2, 1};
	/** The longest stretch of one colour sewn as one face, in cells: bigger faces are sorted worse against arms. */
	private static final int MAX_RUN = 8;
	/** Which side of {@link #outline} is the strip down the middle of the front. */
	private static final int FRONT_MIDDLE = 4;
	private static final int PUFFER_ROLLS = 5;
	/** How many cells an armhole cuts in. */
	private static final int ARMHOLE = 3;
	/** How far above the shoulders a jersey's straps go. */
	private static final int STRAP = 6;
	static final String NEW_YORK = "##...##..##..## ###..##..##..## ###..##..##..## ####.##..##..## ##.####...####. "
		+ "##.####....##.. ##..###....##.. ##..###....##.. ##...##....##.. ##...##....##..";

	private final Shirt shirt;

	Tops(Body body, Cloth cloth)
	{
		super(body, cloth);
		shirt = body.shirt;
	}

	/** A sleeveless basketball jersey. */
	void jersey(String number, String name, String city, Kit kit)
	{
		// On a narrow shirt the armholes make way for a long name
		String line = fitted(name, shirt.halfWidth);
		int arms = Math.min(ARMHOLE, (shirt.halfWidth - Canvas.width(line)) / 2);
		Canvas front = jerseySide(kit, 5, arms);
		front.print(city, 7, kit.letters);
		front.printNumber(number, 13, kit.number, kit.outline);
		Canvas back = jerseySide(kit, 2, arms);
		back.print(line, 4, kit.letters);
		back.printNumber(number, 11, kit.number, kit.outline);
		tube(front, back);
		straps(front, true);
		straps(back, false);
		// The inside shows through the neck and the armholes
		panel(liningFor(front), true, true);
		panel(liningFor(back), false, true);
		hemLining();

		// The neck and the shoulders stay
		int neckline = shirt.shoulder + 14;
		cloth.cover((x, y, z) -> y > shirt.neck - 2 && y < shirt.hem - 2
			&& Math.abs(x) <= (y < shirt.armpit ? shirt.halfWidth - 8 : shirt.halfWidth)
			&& (y > neckline || Math.abs(x) > shirt.neckWidth));
	}

	/** A name that leaves at least a cell free on each side of a shirt, if it can. */
	static String fitted(String name, int columns)
	{
		return Canvas.width(name) > columns - 2 ? name.replace('N', Canvas.NARROW_N) : name;
	}

	private Canvas jerseySide(Kit kit, int neckDepth, int arms)
	{
		Canvas side = canvas(kit.cloth);
		side.cutNeck(7, neckDepth);
		side.trimHoles(kit.trim);
		side.cutArms(arms, shirt.armRows());
		side.trimHoles(kit.trim);
		side.fill(side.rows() - 2, 0, 2, side.columns(), kit.trim);
		return side;
	}

	/** A T-shirt with a picture for {@link Canvas#stamp} on the front and text on the back. */
	void tee(String picture, String back, Kit kit)
	{
		Canvas chest = canvas(kit.cloth);
		chest.stamp(picture, 5, kit.letters);
		closed(chest, printedBack(back, 6, kit), kit.trim);
		sleeves(kit.cloth, kit.trim, false);
	}

	/** A hoodie: long sleeves, strings, a front pocket and a hood. */
	void hoodie(String picture, String back, Kit kit)
	{
		Canvas chest = canvas(kit.cloth);
		int middle = chest.columns() / 2, rows = chest.rows();
		chest.stamp(picture, 8, kit.letters);
		chest.fill(0, middle - 4, 6, 1, kit.trim);
		chest.fill(0, middle + 4, 6, 1, kit.trim);
		for (int r = 0; r < 9; r++)
		{
			int half = r < 4 ? 6 + r : 10;
			chest.fill(rows - 12 + r, middle - half, 1, 2 * half + 1, kit.shade);
		}
		chest.fill(rows - 2, 0, 2, chest.columns(), kit.shade);
		Canvas behind = printedBack(back, 11, kit);
		behind.fill(rows - 2, 0, 2, behind.columns(), kit.shade);
		closed(chest, behind, kit.shade);
		sleeves(kit.cloth, kit.shade, true);
		hood(kit.cloth, kit.shade);
	}

	/** A padded jacket: rolls around the body and the arms, with a zip. */
	void puffer(Kit kit)
	{
		int from = cloth.getFaceCount();
		int[] below = outlineRing(shirt.hem, 0.94f, 0.9f);
		for (int i = 0; i < PUFFER_ROLLS; i++)
		{
			float bottom = lerp(shirt.hem, shirt.shoulder, i / (float) PUFFER_ROLLS);
			float top = lerp(shirt.hem, shirt.shoulder, (i + 1f) / PUFFER_ROLLS);
			int[] low = outlineRing(lerp(bottom, top, 0.3f), 1.08f, 1.12f);
			int[] high = outlineRing(lerp(bottom, top, 0.7f), 1.08f, 1.12f);
			int[] seam = outlineRing(top, 0.97f, 0.95f);
			zipped(below, low, kit);
			zipped(low, high, kit);
			zipped(high, seam, kit);
			below = seam;
		}
		float neck = shirt.neckWidth / (float) shirt.halfWidth;
		int[] base = outlineRing(shirt.neck + 1, neck * 1.15f, neck * 1.5f);
		int[] collar = outlineRing(shirt.neck - 5, neck * 1.2f, neck * 1.55f);
		zipped(below, base, kit);
		zipped(base, collar, kit);
		turnOutTorso(from);
		neckLining(collar);
		hemLining();
		coverTorso();

		for (int side = 0; side < 2; side++)
		{
			from = cloth.getFaceCount();
			int[] last = null;
			for (int i = 0; i < 4; i++)
			{
				int part = i / 2, bone = (part == 0 ? Body.UPPER_ARM : Body.FOREARM) + side;
				float start = i % 2 / 2f;
				float radius = lerp(body.sleeve + 1.5f, body.cuff + 2.5f, i / 3f);
				int[] seam = armRing(side, part, start + 0.06f, radius * 0.82f, bone);
				int[] roll = armRing(side, part, start + 0.28f, radius * 1.08f, bone);
				if (last != null)
				{
					join(last, seam, kit.cloth);
				}
				join(seam, roll, kit.cloth);
				last = roll;
			}
			join(last, armRing(side, 1, 1.05f, body.cuff * 0.9f, Body.FOREARM + side), kit.cloth);
			turnOutLimb(from, body.arm, side);
			coverArm(side, 1.95f);
		}
	}

	private Canvas canvas(int rgb)
	{
		return new Canvas(shirt.halfWidth, shirt.rows(), rgb);
	}

	private Canvas printedBack(String text, int row, Kit kit)
	{
		Canvas back = canvas(kit.cloth);
		for (String line : text.split(" "))
		{
			back.print(line, row, kit.letters);
			row += 7;
		}
		return back;
	}

	/** A corner on the torso, its depth measured from the shirt's middle. */
	private int torso(double x, double y, double z)
	{
		return cloth.corner(x, y, shirt.middleZ + z, Body.TORSO);
	}

	private void turnOutTorso(int from)
	{
		cloth.turnOut(from, 0, (shirt.hem + shirt.shoulder) / 2f, shirt.middleZ, false);
	}

	private void coverTorso()
	{
		cloth.cover((x, y, z) -> y > shirt.neck + 2 && y < shirt.hem - 2 && Math.abs(x) <= shirt.halfWidth);
	}

	private void coverArm(int side, float to)
	{
		coverLimb(body.arm, side, to, body.sleeve + body.armMargin, body.cuff + 5);
	}

	// ------------------------------------------------------------------
	// Printed cloth
	// ------------------------------------------------------------------

	/** A shirt's tube from hem to shoulders: its front and back, and the sides under the arms. */
	private void tube(Canvas front, Canvas back)
	{
		panel(front, true, false);
		panel(back, false, false);
		int z = shirt.depth - ROUNDING[0];
		for (int side = -1; side <= 1; side += 2)
		{
			int column = side < 0 ? 0 : front.columns() - 1, x = side * shirt.halfWidth;
			int from = cloth.getFaceCount();
			for (int r = 0; r < front.rows(); )
			{
				int rgb = front.get(r, column), end = r + 1;
				while (end < front.rows() && end - r < MAX_RUN && front.get(end, column) == rgb)
				{
					end++;
				}
				if (rgb != Canvas.HOLE)
				{
					int top = rowTop(r), bottom = rowTop(end);
					cloth.quad(torso(x, top, -z), torso(x, top, z), torso(x, bottom, z), torso(x, bottom, -z), rgb);
				}
				r = end;
			}
			turnOutTorso(from);
		}
	}

	/**
	 * Sews one side of a shirt from its canvas. Cells of one colour become one face as long as they lie flat, so
	 * corners lie exactly on the edges they touch and no gaps show.
	 */
	private void panel(Canvas canvas, boolean front, boolean inside)
	{
		int from = cloth.getFaceCount();
		int rows = canvas.rows(), columns = canvas.columns();
		boolean[][] done = new boolean[rows][columns];
		for (int r = 0; r < rows; r++)
		{
			for (int c = 0; c < columns; c++)
			{
				int rgb = canvas.get(r, c);
				if (rgb == Canvas.HOLE || done[r][c])
				{
					continue;
				}
				int right = c + 1;
				while (right < columns && right - c < MAX_RUN && canvas.get(r, right) == rgb && !done[r][right]
					&& isFlat(right, columns))
				{
					right++;
				}
				int down = r + 1;
				while (down < rows && down - r < MAX_RUN && isFree(canvas, done, down, c, right, rgb))
				{
					down++;
				}
				for (int i = r; i < down; i++)
				{
					for (int j = c; j < right; j++)
					{
						done[i][j] = true;
					}
				}
				cloth.quad(onPanel(r, c, columns, front), onPanel(r, right, columns, front),
					onPanel(down, right, columns, front), onPanel(down, c, columns, front), rgb);
			}
		}
		cloth.turnOut(from, 0, (shirt.hem + shirt.shoulder) / 2f, shirt.middleZ, inside);
	}

	/** Whether these cells of a row all have the colour and none is sewn yet. */
	private static boolean isFree(Canvas canvas, boolean[][] done, int row, int from, int to, int rgb)
	{
		for (int c = from; c < to; c++)
		{
			if (canvas.get(row, c) != rgb || done[row][c])
			{
				return false;
			}
		}
		return true;
	}

	/** Whether the cloth goes straight on over this column edge. */
	private static boolean isFlat(int edge, int columns)
	{
		return 2 * rounding(edge, columns) == rounding(edge - 1, columns) + rounding(edge + 1, columns);
	}

	private static int rounding(int edge, int columns)
	{
		int in = Math.min(edge, columns - edge);
		return in < ROUNDING.length ? ROUNDING[in] : 0;
	}

	private int rowTop(int row)
	{
		return shirt.shoulder + row * Canvas.CELL;
	}

	/** The corner at the top left of a canvas cell. */
	private int onPanel(int row, int edge, int columns, boolean front)
	{
		int x = edge * Canvas.CELL - columns;
		int z = shirt.depth - rounding(edge, columns);
		return front ? torso(x, rowTop(row), -z) : torso(-x, rowTop(row), z);
	}

	/** Carries a jersey's top row on over the shoulders, where front and back meet. */
	private void straps(Canvas canvas, boolean front)
	{
		int from = cloth.getFaceCount();
		int columns = canvas.columns();
		for (int c = 0; c < columns; )
		{
			int rgb = canvas.get(0, c), right = c + 1;
			while (right < columns && canvas.get(0, right) == rgb && isFlat(right, columns))
			{
				right++;
			}
			if (rgb != Canvas.HOLE)
			{
				int sign = front ? 1 : -1;
				cloth.quad(torso(sign * (c * Canvas.CELL - columns), shirt.shoulder - STRAP, 0),
					torso(sign * (right * Canvas.CELL - columns), shirt.shoulder - STRAP, 0),
					onPanel(0, right, columns, front), onPanel(0, c, columns, front), rgb);
			}
			c = right;
		}
		cloth.turnOut(from, 0, shirt.armpit, shirt.middleZ, false);
	}

	private Canvas liningFor(Canvas canvas)
	{
		Canvas lining = new Canvas(canvas.columns(), shirt.armRows() + 3, LINING);
		for (int r = 0; r < lining.rows(); r++)
		{
			for (int c = 0; c < lining.columns(); c++)
			{
				if (canvas.get(r, c) == Canvas.HOLE)
				{
					lining.set(r, c, Canvas.HOLE);
				}
			}
		}
		return lining;
	}

	// ------------------------------------------------------------------
	// Shoulders, sleeves and collars
	// ------------------------------------------------------------------

	/** A shirt with shoulders: the printed tube, closed in to a band around the neck. */
	private void closed(Canvas front, Canvas back, int band)
	{
		tube(front, back);
		int from = cloth.getFaceCount();
		float neck = shirt.neckWidth / (float) shirt.halfWidth;
		int[] base = outlineRing(shirt.neck + 1, neck * 1.1f, neck * 1.35f);
		int[] top = outlineRing(shirt.neck - 2, neck, neck * 1.25f);
		join(outlineRing(shirt.shoulder, 1f, 1f), base, front.get(0, 0));
		join(base, top, band);
		turnOutTorso(from);
		neckLining(top);
		hemLining();
		coverTorso();
	}

	/** Closes the inside of a collar, so nothing shows past the neck. */
	private void neckLining(int[] collar)
	{
		int from = cloth.getFaceCount();
		close(collar, torso(0, shirt.neck + 6, 0), LINING);
		cloth.turnOut(from, 0, shirt.neck - 30, shirt.middleZ, true);
	}

	/** Closes a shirt from below, for when the thrall bends over or flips. */
	private void hemLining()
	{
		int from = cloth.getFaceCount();
		close(outlineRing(shirt.hem, 1f, 1f), torso(0, shirt.hem - 10, 0), LINING);
		cloth.turnOut(from, 0, shirt.armpit, shirt.middleZ, false);
		cloth.layBehindLegs(from);
	}

	private void sleeves(int rgb, int trim, boolean toWrist)
	{
		for (int side = 0; side < 2; side++)
		{
			int from = cloth.getFaceCount();
			int upper = Body.UPPER_ARM + side, lower = Body.FOREARM + side;
			int[] shoulder = armRing(side, 0, 0f, body.sleeve, upper);
			if (toWrist)
			{
				float elbow = lerp(body.sleeve, body.cuff, 0.3f);
				int[] above = armRing(side, 0, 0.88f, elbow, upper);
				int[] below = armRing(side, 1, 0.12f, elbow, lower);
				int[] wrist = armRing(side, 1, 0.85f, body.cuff + 1, lower);
				join(shoulder, above, rgb);
				join(above, below, rgb);
				join(below, wrist, rgb);
				join(wrist, armRing(side, 1, 1.05f, body.cuff - 1, lower), trim);
				coverArm(side, 1.95f);
			}
			else
			{
				int[] hem = armRing(side, 0, 0.82f, body.sleeve + 0.5f, upper);
				join(shoulder, hem, rgb);
				join(hem, armRing(side, 0, 0.94f, body.sleeve + 0.5f, upper), trim);
				coverArm(side, 0.88f);
			}
			turnOutLimb(from, body.arm, side);
		}
	}

	/** A hood lying on the back: a roll around the back of the neck, thickest in the middle. */
	private void hood(int rgb, int shade)
	{
		int from = cloth.getFaceCount();
		int steps = 8, sides = 6;
		int[] last = null;
		for (int i = 0; i <= steps; i++)
		{
			double angle = Math.toRadians(-125 + 250.0 * i / steps);
			double back = (1 + Math.cos(angle)) / 2;
			double thick = 2 + 7 * back, tall = 4 + 11 * back;
			int[] ring = new int[sides];
			for (int k = 0; k < sides; k++)
			{
				double around = 2 * Math.PI * k / sides;
				double out = shirt.neckWidth + 1 + 9 * back + thick * Math.cos(around);
				ring[k] = torso(out * Math.sin(angle), shirt.neck + 2 + 8 * back - tall * Math.sin(around),
					out * Math.cos(angle));
			}
			for (int k = 0; last != null && k < sides; k++)
			{
				int next = (k + 1) % sides;
				// Its underside and its inside, towards the neck, are darker
				cloth.quad(last[k], last[next], ring[next], ring[k], k < 2 ? rgb : shade);
			}
			last = ring;
		}
		cloth.turnOut(from, 0, shirt.neck + 4, shirt.middleZ, false);
	}

	/** Joins two rings around the torso, with a zip down the front. */
	private void zipped(int[] low, int[] high, Kit kit)
	{
		for (int i = 0; i < low.length; i++)
		{
			int next = (i + 1) % low.length;
			cloth.quad(low[i], low[next], high[next], high[i], i == FRONT_MIDDLE ? kit.trim : kit.cloth);
		}
	}

	/** A ring around the torso at a height: the shirt's outline, scaled sideways and front to back. */
	private int[] outlineRing(float y, float wide, float deep)
	{
		int[][] outline = outline();
		int[] ring = new int[outline.length];
		for (int i = 0; i < ring.length; i++)
		{
			ring[i] = torso(outline[i][0] * wide, y, outline[i][1] * deep);
		}
		return ring;
	}

	/** The shirt's outline seen from above, measured from its middle: the front from -x to +x, then the back. */
	private int[][] outline()
	{
		int w = shirt.halfWidth, d = shirt.depth;
		// The corners where the printed cloth bends, and a strip down the middle
		int[][] front = {{-w, d - ROUNDING[0]}, {-w + 2, d - ROUNDING[1]}, {-w + 6, d - ROUNDING[3]}, {-w + 16, d},
			{-1, d}, {1, d}, {w - 16, d}, {w - 6, d - ROUNDING[3]}, {w - 2, d - ROUNDING[1]}, {w, d - ROUNDING[0]}};
		int n = front.length;
		int[][] outline = new int[2 * n][];
		for (int i = 0; i < n; i++)
		{
			outline[i] = new int[]{front[i][0], -front[i][1]};
			outline[n + i] = new int[]{-front[i][0], front[i][1]};
		}
		return outline;
	}
}

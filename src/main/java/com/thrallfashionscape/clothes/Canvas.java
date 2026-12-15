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

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * The front or back of a shirt as a grid of coloured cells, {@link #CELL} model units each, to print on. Seen from
 * outside: row 0 at the shoulders, column 0 on the viewer's left.
 */
final class Canvas
{
	/** A cell's size in model units. */
	static final int CELL = 2;
	/** No cloth here. */
	static final int HOLE = -1;
	/** An N as narrow as the other letters, for long names. */
	static final char NARROW_N = 'n';

	private static final int LETTER_HEIGHT = 5;
	private static final Map<Character, String[]> LETTERS = new HashMap<>();

	static
	{
		letter('A', ".#. #.# ### #.# #.#");
		letter('B', "##. #.# ##. #.# ##.");
		letter('C', "### #.. #.. #.. ###");
		letter('D', "##. #.# #.# #.# ##.");
		letter('E', "### #.. ##. #.. ###");
		letter('G', "### #.. #.# #.# ###");
		letter('H', "#.# #.# ### #.# #.#");
		letter('I', "# # # # #");
		letter('J', "..# ..# ..# #.# ###");
		letter('K', "#.# #.# ##. #.# #.#");
		letter('L', "#.. #.. #.. #.. ###");
		letter('M', "#...# ##.## #.#.# #...# #...#");
		letter('N', "#...# ##..# #.#.# #..## #...#");
		letter(NARROW_N, "### #.# #.# #.# #.#");
		letter('O', "### #.# #.# #.# ###");
		letter('P', "### #.# ### #.. #..");
		letter('R', "##. #.# ##. #.# #.#");
		letter('S', "### #.. ### ..# ###");
		letter('T', "### .#. .#. .#. .#.");
		letter('U', "#.# #.# #.# #.# ###");
		letter('V', "#.# #.# #.# #.# .#.");
		letter('W', "#...# #...# #.#.# ##.## #...#");
		letter('Y', "#.# #.# .#. .#. .#.");
		letter(' ', "... ... ... ... ...");
		letter('0', "### #.# #.# #.# ###");
		letter('1', "##. .#. .#. .#. ###");
		letter('2', "### ..# ### #.. ###");
		letter('3', "### ..# ### ..# ###");
		letter('4', "#.# #.# ### ..# ..#");
		letter('5', "### #.. ### ..# ###");
		letter('6', "### #.. ### #.# ###");
		letter('7', "### ..# ..# ..# ..#");
		letter('8', "### #.# ### #.# ###");
		letter('9', "### #.# ### ..# ###");
	}

	private final int[][] cells;

	Canvas(int columns, int rows, int rgb)
	{
		cells = new int[rows][columns];
		for (int[] row : cells)
		{
			Arrays.fill(row, rgb);
		}
	}

	private static void letter(char c, String rows)
	{
		LETTERS.put(c, rows.split(" "));
	}

	int rows()
	{
		return cells.length;
	}

	int columns()
	{
		return cells[0].length;
	}

	int get(int row, int column)
	{
		return cells[row][column];
	}

	/** Colours a cell, if it is on the cloth. */
	void set(int row, int column, int rgb)
	{
		if (row >= 0 && column >= 0 && row < rows() && column < columns() && cells[row][column] != HOLE)
		{
			cells[row][column] = rgb;
		}
	}

	void fill(int row, int column, int height, int width, int rgb)
	{
		for (int r = row; r < row + height; r++)
		{
			for (int c = column; c < column + width; c++)
			{
				set(r, c, rgb);
			}
		}
	}

	/** Cuts a round neckline from the top, this many cells to each side of the middle and this many down. */
	void cutNeck(int half, int depth)
	{
		for (int r = 0; r < depth; r++)
		{
			int w = arc(half, r, depth);
			fill(r, columns() / 2 - w, 1, 2 * w + 1, HOLE);
		}
	}

	/** Cuts an armhole out of each side, this many cells in at the shoulder and none this many rows down. */
	void cutArms(int in, int depth)
	{
		for (int r = 0; r < depth; r++)
		{
			int w = arc(in, r, depth);
			fill(r, 0, 1, w, HOLE);
			fill(r, columns() - w, 1, w, HOLE);
		}
	}

	private static int arc(int width, int row, int depth)
	{
		double down = row / (double) depth;
		return (int) Math.round(width * Math.sqrt(1 - down * down));
	}

	/** Colours the cells along every hole. */
	void trimHoles(int rgb)
	{
		boolean[][] edge = new boolean[rows()][columns()];
		for (int r = 0; r < rows(); r++)
		{
			for (int c = 0; c < columns(); c++)
			{
				edge[r][c] = isHole(r - 1, c) || isHole(r + 1, c) || isHole(r, c - 1) || isHole(r, c + 1);
			}
		}
		paint(edge, 0, 0, rgb);
	}

	private boolean isHole(int row, int column)
	{
		return row >= 0 && column >= 0 && row < rows() && column < columns() && cells[row][column] == HOLE;
	}

	/** Prints text across the middle, its letters five cells tall. */
	void print(String text, int row, int rgb)
	{
		boolean[][] ink = ink(text, 1);
		paint(ink, row, middle(ink), rgb);
	}

	/** Prints a picture across the middle, given as its rows of # and dots with spaces between. */
	void stamp(String picture, int row, int rgb)
	{
		String[] rows = picture.split(" ");
		boolean[][] ink = new boolean[rows.length][rows[0].length()];
		for (int r = 0; r < rows.length; r++)
		{
			for (int c = 0; c < ink[r].length; c++)
			{
				ink[r][c] = rows[r].charAt(c) == '#';
			}
		}
		paint(ink, row, middle(ink), rgb);
	}

	/** Prints a block number across the middle, 15 cells tall, with an outline around it. */
	void printNumber(String number, int row, int rgb, int outline)
	{
		boolean[][] ink = ink(number, 3);
		int column = middle(ink);
		for (int down = -1; down <= 1; down++)
		{
			for (int right = -1; right <= 1; right++)
			{
				paint(ink, row + down, column + right, outline);
			}
		}
		paint(ink, row, column, rgb);
	}

	private int middle(boolean[][] ink)
	{
		return Math.round((columns() - ink[0].length) / 2f);
	}

	/** How many cells wide a line of text is. */
	static int width(String text)
	{
		int width = -1;
		for (char c : text.toCharArray())
		{
			width += LETTERS.get(c)[0].length() + 1;
		}
		return width;
	}

	private static boolean[][] ink(String text, int scale)
	{
		boolean[][] ink = new boolean[LETTER_HEIGHT * scale][width(text) * scale];
		int at = 0;
		for (char c : text.toCharArray())
		{
			String[] letter = LETTERS.get(c);
			for (int r = 0; r < ink.length; r++)
			{
				for (int k = 0; k < letter[0].length() * scale; k++)
				{
					ink[r][at * scale + k] = letter[r / scale].charAt(k / scale) == '#';
				}
			}
			at += letter[0].length() + 1;
		}
		return ink;
	}

	private void paint(boolean[][] ink, int row, int column, int rgb)
	{
		for (int r = 0; r < ink.length; r++)
		{
			for (int c = 0; c < ink[r].length; c++)
			{
				if (ink[r][c])
				{
					set(row + r, column + c, rgb);
				}
			}
		}
	}
}

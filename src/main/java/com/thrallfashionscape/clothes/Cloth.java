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

import java.util.ArrayList;
import java.util.List;
import net.runelite.api.JagexColor;

/**
 * Clothes being sewn onto a resting thrall: coloured triangles whose corners each hang from one bone, and which parts
 * of the body they hide.
 * <p>
 * Corners are whole numbers, as the client's model merge cuts them to whole numbers anyway.
 */
public final class Cloth
{
	/** Drawn before the legs: the inside of a shirt seen from below. */
	private static final byte BEHIND_LEGS = 2;
	/** The thrall's legs and what they wear: a shirt falls over them. */
	public static final byte LEGS = 3;
	/** Everything else, nearest last. */
	public static final byte BODY = 4;

	// Where the light comes from, like the game's: above, in front and a little to the left
	private static final float LIGHT_X = -0.457f;
	private static final float LIGHT_Y = -0.762f;
	private static final float LIGHT_Z = -0.457f;

	/** A part of the resting body that clothes hide. */
	interface Cover
	{
		boolean hides(float x, float y, float z);
	}

	private final List<int[]> corners = new ArrayList<>();
	private final List<int[]> faces = new ArrayList<>();
	private final List<Cover> covers = new ArrayList<>();

	/** Adds a corner hanging from a bone and returns its index. */
	int corner(double x, double y, double z, int bone)
	{
		corners.add(new int[]{(int) Math.round(x), (int) Math.round(y), (int) Math.round(z), bone});
		return corners.size() - 1;
	}

	/** Adds a face, unless rounding left it without any area. */
	void triangle(int a, int b, int c, int rgb)
	{
		double[] n = normal(corners.get(a), corners.get(b), corners.get(c));
		if (n[0] != 0 || n[1] != 0 || n[2] != 0)
		{
			faces.add(new int[]{a, b, c, rgb, corners.get(a)[3] >= Body.PELVIS ? LEGS : BODY});
		}
	}

	void quad(int a, int b, int c, int d, int rgb)
	{
		triangle(a, b, c, rgb);
		triangle(a, c, d, rgb);
	}

	/** Puts the faces added since {@code from} behind the legs. */
	void layBehindLegs(int from)
	{
		for (int[] face : faces.subList(from, faces.size()))
		{
			face[4] = BEHIND_LEGS;
		}
	}

	void cover(Cover cover)
	{
		covers.add(cover);
	}

	/**
	 * Turns the faces added since {@code from} so that the side away from a point shows: the game doesn't draw the
	 * other side. They must all be wound the same way.
	 *
	 * @param inside true to show the side towards the point instead, for linings
	 */
	void turnOut(int from, double x, double y, double z, boolean inside)
	{
		double out = 0;
		for (int f = from; f < faces.size(); f++)
		{
			double[] n = normal(f);
			int[] a = getCorner(f, 0);
			out += (a[0] - x) * n[0] + (a[1] - y) * n[1] + (a[2] - z) * n[2];
		}
		if (out < 0 != inside)
		{
			for (int[] face : faces.subList(from, faces.size()))
			{
				int b = face[1];
				face[1] = face[2];
				face[2] = b;
			}
		}
	}

	private double[] normal(int face)
	{
		return normal(getCorner(face, 0), getCorner(face, 1), getCorner(face, 2));
	}

	/** The direction a face shows, as long as twice its area. */
	private static double[] normal(int[] a, int[] b, int[] c)
	{
		double ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2];
		double vx = c[0] - a[0], vy = c[1] - a[1], vz = c[2] - a[2];
		return new double[]{uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx};
	}

	public int getFaceCount()
	{
		return faces.size();
	}

	/** One of a face's three corners: x, y, z and the bone it hangs from. */
	public int[] getCorner(int face, int corner)
	{
		return corners.get(faces.get(face)[corner]);
	}

	/** When the game draws a face, which has no depth buffer for thralls: lower first. */
	public byte getPriority(int face)
	{
		return (byte) faces.get(face)[4];
	}

	/** A face's colour in the game's format, before light. */
	public short getColour(int face)
	{
		return JagexColor.rgbToHSL(faces.get(face)[3], 1.0d);
	}

	/**
	 * A face's colour with light on it. The game's own light leaves a thrall's back almost black, too dark to read a
	 * name on, so clothes get a softer one.
	 */
	public int getLitColour(int face)
	{
		double[] n = normal(face);
		double length = Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]);
		double facing = (n[0] * LIGHT_X + n[1] * LIGHT_Y + n[2] * LIGHT_Z) / length;
		short hsl = getColour(face);
		int light = (int) Math.round(JagexColor.unpackLuminance(hsl) * (0.82 + 0.24 * facing));
		return (hsl & 0xFF80) | Math.max(2, Math.min(126, light));
	}

	/** Whether clothes hide this point of the resting body. */
	public boolean hides(float x, float y, float z)
	{
		for (Cover cover : covers)
		{
			if (cover.hides(x, y, z))
			{
				return true;
			}
		}
		return false;
	}
}

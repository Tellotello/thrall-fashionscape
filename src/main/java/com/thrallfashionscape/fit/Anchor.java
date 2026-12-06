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
 * A body part of a thrall that gear is pinned to: three vertices of one bone, which move rigidly together.
 * Their positions in a pose give the bone's position and rotation in that pose.
 */
public final class Anchor
{
	final int a;
	final int b;
	final int c;

	public Anchor(int a, int b, int c)
	{
		this.a = a;
		this.b = b;
		this.c = c;
	}

	/**
	 * @param map new index for each old vertex index
	 * @return this anchor in the remapped model, or null if a vertex has no new index
	 */
	public Anchor remap(int[] map)
	{
		if (maxVertex() >= map.length || map[a] < 0 || map[b] < 0 || map[c] < 0)
		{
			return null;
		}
		return new Anchor(map[a], map[b], map[c]);
	}

	int maxVertex()
	{
		return Math.max(a, Math.max(b, c));
	}

	/**
	 * Writes the bone's frame in the given pose to {@code out[offset..offset+11]}: origin (3), then the x, y and z
	 * axes (3 each), orthonormal.
	 *
	 * @return false if the three points are degenerate in this pose
	 */
	boolean frame(float[] x, float[] y, float[] z, float[] out, int offset)
	{
		float ax = x[a], ay = y[a], az = z[a];
		float ux = x[b] - ax, uy = y[b] - ay, uz = z[b] - az;
		float vx = x[c] - ax, vy = y[c] - ay, vz = z[c] - az;

		float ul = (float) Math.sqrt(ux * ux + uy * uy + uz * uz);
		if (ul < 1e-3f)
		{
			return false;
		}
		ux /= ul;
		uy /= ul;
		uz /= ul;

		// w = u x v
		float wx = uy * vz - uz * vy;
		float wy = uz * vx - ux * vz;
		float wz = ux * vy - uy * vx;
		float wl = (float) Math.sqrt(wx * wx + wy * wy + wz * wz);
		if (wl < 1e-3f)
		{
			return false;
		}
		wx /= wl;
		wy /= wl;
		wz /= wl;

		// second axis = w x u, already unit length
		float sx = wy * uz - wz * uy;
		float sy = wz * ux - wx * uz;
		float sz = wx * uy - wy * ux;

		out[offset] = (ax + x[b] + x[c]) / 3f;
		out[offset + 1] = (ay + y[b] + y[c]) / 3f;
		out[offset + 2] = (az + z[b] + z[c]) / 3f;
		out[offset + 3] = ux;
		out[offset + 4] = uy;
		out[offset + 5] = uz;
		out[offset + 6] = sx;
		out[offset + 7] = sy;
		out[offset + 8] = sz;
		out[offset + 9] = wx;
		out[offset + 10] = wy;
		out[offset + 11] = wz;
		return true;
	}
}

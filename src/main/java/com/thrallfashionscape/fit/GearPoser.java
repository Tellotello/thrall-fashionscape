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
 */
public final class GearPoser
{
	private final Anchor[] anchors;
	private final int[] vertices;
	private final byte[] anchorOf;
	private final float[] lx;
	private final float[] ly;
	private final float[] lz;
	private final float[] frames;
	private final boolean[] valid;
	private final int maxVertex;

	private GearPoser(Anchor[] anchors, int[] vertices, byte[] anchorOf, float[] lx, float[] ly, float[] lz)
	{
		this.anchors = anchors;
		this.vertices = vertices;
		this.anchorOf = anchorOf;
		this.lx = lx;
		this.ly = ly;
		this.lz = lz;
		this.frames = new float[anchors.length * 12];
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
		float[] rest = new float[anchors.length * 12];
		for (int k = 0; k < anchors.length; k++)
		{
			if (anchors[k].maxVertex() >= x.length || !anchors[k].frame(x, y, z, rest, k * 12))
			{
				return null;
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
		return new GearPoser(anchors, vertices.clone(), anchorOf.clone(), lx, ly, lz);
	}

	public int getGearVertexCount()
	{
		return vertices.length;
	}

	/**
	 * Moves the gear vertices to follow the thrall's posed vertices in the same arrays.
	 *
	 * @return false if the arrays are too short for this outfit
	 */
	public boolean pose(float[] x, float[] y, float[] z)
	{
		if (x.length <= maxVertex || y.length <= maxVertex || z.length <= maxVertex)
		{
			return false;
		}

		for (int k = 0; k < anchors.length; k++)
		{
			valid[k] = anchors[k].frame(x, y, z, frames, k * 12);
		}

		final float[] f = frames;
		final int[] vs = vertices;
		for (int i = 0; i < vs.length; i++)
		{
			int k = anchorOf[i];
			if (!valid[k])
			{
				continue;
			}
			int o = k * 12;
			float a = lx[i], b = ly[i], c = lz[i];
			int v = vs[i];
			x[v] = f[o] + a * f[o + 3] + b * f[o + 6] + c * f[o + 9];
			y[v] = f[o + 1] + a * f[o + 4] + b * f[o + 7] + c * f[o + 10];
			z[v] = f[o + 2] + a * f[o + 5] + b * f[o + 8] + c * f[o + 11];
		}
		return true;
	}
}

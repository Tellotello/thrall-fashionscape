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

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Binds gear in a model made by the client's model merge. The merge cuts each position to whole numbers, welds
 * vertices that then share a position, and adds them in the order faces use them, so indices change; vertices are
 * found again by their position, cut the same way.
 */
public final class MergedBinder
{
	/** One gear piece as it was before the merge, already placed on the resting thrall. */
	public static final class Part
	{
		final float[] x, y, z;
		final int count;
		final byte[] anchorOf;

		public Part(float[] x, float[] y, float[] z, int count, byte[] anchorOf)
		{
			this.x = x;
			this.y = y;
			this.z = z;
			this.count = count;
			this.anchorOf = anchorOf;
		}
	}

	private MergedBinder()
	{
	}

	/**
	 * @param thrallX,Y,Z the thrall's resting vertices before the merge (the rig's own indices)
	 * @param parts       the gear pieces that went into the merge
	 * @param mergedX,Y,Z the merged model's resting vertices
	 * @return a poser for the merged model, or null if the thrall's bones can't be found in it or some of its
	 * vertices can't be tied to a bone
	 */
	public static GearPoser bind(Rig rig, float[] thrallX, float[] thrallY, float[] thrallZ, int thrallCount,
		List<Part> parts, float[] mergedX, float[] mergedY, float[] mergedZ, int mergedCount)
	{
		Map<Key, Integer> index = new HashMap<>(mergedCount * 2);
		for (int v = 0; v < mergedCount; v++)
		{
			index.putIfAbsent(new Key(mergedX[v], mergedY[v], mergedZ[v]), v);
		}

		int[] thrallMap = new int[thrallCount];
		boolean[] isThrall = new boolean[mergedCount];
		for (int v = 0; v < thrallCount; v++)
		{
			Integer m = index.get(new Key(thrallX[v], thrallY[v], thrallZ[v]));
			thrallMap[v] = m == null ? -1 : m;
			if (m != null)
			{
				isThrall[m] = true;
			}
		}

		Anchor[] anchors = rig.getAnchors();
		for (int k = 0; k < anchors.length; k++)
		{
			anchors[k] = anchors[k].remap(thrallMap);
			if (anchors[k] == null)
			{
				return null;
			}
		}

		int total = 0;
		for (Part part : parts)
		{
			total += part.count;
		}
		int[] vertices = new int[total];
		byte[] anchorOf = new byte[total];
		boolean[] taken = new boolean[mergedCount];
		int n = 0;
		for (Part part : parts)
		{
			for (int i = 0; i < part.count; i++)
			{
				Integer m = index.get(new Key(part.x[i], part.y[i], part.z[i]));
				// Not in the model (no face used it), welded onto the body, or already listed
				if (m == null || isThrall[m] || taken[m])
				{
					continue;
				}
				taken[m] = true;
				vertices[n] = m;
				anchorOf[n] = part.anchorOf[i];
				n++;
			}
		}

		// A vertex that is neither the thrall's nor tied to a bone would be thrown about by the thrall's animation
		for (int v = 0; v < mergedCount; v++)
		{
			if (!isThrall[v] && !taken[v])
			{
				return null;
			}
		}

		int[] usedVertices = new int[n];
		byte[] usedAnchors = new byte[n];
		System.arraycopy(vertices, 0, usedVertices, 0, n);
		System.arraycopy(anchorOf, 0, usedAnchors, 0, n);
		return GearPoser.bind(anchors, mergedX, mergedY, mergedZ, usedVertices, usedAnchors, rig.getSteadiedBy(),
			rig.getHold());
	}

	/** A vertex position cut to whole numbers, as the client's merge does. */
	private static final class Key
	{
		private final int x, y, z;

		Key(float x, float y, float z)
		{
			this.x = (int) x;
			this.y = (int) y;
			this.z = (int) z;
		}

		@Override
		public boolean equals(Object o)
		{
			if (!(o instanceof Key))
			{
				return false;
			}
			Key k = (Key) o;
			return x == k.x && y == k.y && z == k.z;
		}

		@Override
		public int hashCode()
		{
			return (x * 31 + y) * 31 + z;
		}
	}
}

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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class GearPoserTest
{
	private static final float EPS = 1e-3f;

	/** A toy thrall: four bones of three vertices each, in the rig's anchor order. */
	private static Rig toyRig()
	{
		float[] same = {0f, 0f, 0f};
		SlotFit identity = new SlotFit(0, same, same, 0f, 0f, 0f, 1f);
		return new Rig("Toy", 1, 12,
			new Anchor[]{new Anchor(0, 1, 2), new Anchor(3, 4, 5), new Anchor(6, 7, 8), new Anchor(9, 10, 11)},
			new int[0], new int[0],
			new SlotFit[]{identity, identity, identity, identity, identity});
	}

	private static float[][] toyThrall()
	{
		float[] x = {0, 10, 0, 0, 10, 0, -30, -20, -30, 30, 40, 30};
		float[] y = {-100, -100, -110, -60, -60, -70, -50, -50, -60, -50, -50, -60};
		float[] z = {0, 0, 5, 0, 0, 5, 0, 0, 5, 0, 0, 5};
		return new float[][]{x, y, z};
	}

	@Test
	public void gearFollowsARotatedBone()
	{
		Rig rig = toyRig();
		float[][] t = toyThrall();
		// Gear: three points near the head
		float[] gx = {2, -5, 4}, gy = {-120, -105, -98}, gz = {1, 3, -6};
		byte[] anchorOf = new byte[3];
		rig.place(Slot.HEAD, gx, gy, gz, 0, 3, anchorOf);

		float[] x = concat(t[0], gx), y = concat(t[1], gy), z = concat(t[2], gz);
		int[] gear = {12, 13, 14};
		GearPoser poser = GearPoser.bind(rig.getAnchors(), x, y, z, gear, anchorOf);
		assertNotNull(poser);

		// Turn the head bone (vertices 0..2) 90 degrees around y and lift it
		float[] px = x.clone(), py = y.clone(), pz = z.clone();
		for (int v : new int[]{0, 1, 2})
		{
			float ox = x[v], oz = z[v];
			px[v] = oz;
			pz[v] = -ox;
			py[v] = y[v] - 7;
		}
		assertTrue(poser.pose(px, py, pz));
		for (int i = 0; i < 3; i++)
		{
			assertEquals(gz[i], px[12 + i], EPS);
			assertEquals(-gx[i], pz[12 + i], EPS);
			assertEquals(gy[i] - 7, py[12 + i], EPS);
		}
	}

	@Test
	public void bindsThroughAWeldingShuffledMerge()
	{
		Rig rig = toyRig();
		float[][] t = toyThrall();
		float[] gx = {2, -5, 4, 2}, gy = {-120, -105, -98, -120}, gz = {1, 3, -6, 1}; // last one duplicates the first
		byte[] anchorOf = new byte[4];
		rig.place(Slot.HEAD, gx, gy, gz, 0, 4, anchorOf);

		// Merge: welded and in a new order
		List<float[]> unique = new ArrayList<>();
		for (int v = 0; v < 12; v++)
		{
			unique.add(new float[]{t[0][v], t[1][v], t[2][v]});
		}
		for (int v = 0; v < 3; v++)
		{
			unique.add(new float[]{gx[v], gy[v], gz[v]});
		}
		Collections.shuffle(unique, new Random(7));
		int n = unique.size();
		float[] mx = new float[n], my = new float[n], mz = new float[n];
		for (int v = 0; v < n; v++)
		{
			mx[v] = unique.get(v)[0];
			my[v] = unique.get(v)[1];
			mz[v] = unique.get(v)[2];
		}

		List<MergedBinder.Part> parts = Collections.singletonList(new MergedBinder.Part(gx, gy, gz, 4, anchorOf));
		GearPoser poser = MergedBinder.bind(rig, t[0], t[1], t[2], 12, parts, mx, my, mz, n);
		assertNotNull(poser);
		assertEquals(3, poser.getGearVertexCount());

		// Moving the whole model rigidly moves the gear the same way
		float[] px = mx.clone(), py = my.clone(), pz = mz.clone();
		for (int v = 0; v < n; v++)
		{
			px[v] += 11;
			py[v] -= 4;
		}
		float[] before = px.clone();
		assertTrue(poser.pose(px, py, pz));
		for (int v = 0; v < n; v++)
		{
			assertEquals(before[v], px[v], EPS);
		}
	}

	@Test
	public void missingBoneFailsToBind()
	{
		Rig rig = toyRig();
		float[][] t = toyThrall();
		// The merged model lacks thrall vertex 4
		float[] mx = new float[11], my = new float[11], mz = new float[11];
		for (int v = 0, m = 0; v < 12; v++)
		{
			if (v != 4)
			{
				mx[m] = t[0][v];
				my[m] = t[1][v];
				mz[m] = t[2][v];
				m++;
			}
		}
		assertNull(MergedBinder.bind(rig, t[0], t[1], t[2], 12, Collections.emptyList(), mx, my, mz, 11));
	}

	@Test
	public void tooShortArraysAreRefused()
	{
		Rig rig = toyRig();
		float[][] t = toyThrall();
		GearPoser poser = GearPoser.bind(rig.getAnchors(), t[0], t[1], t[2], new int[]{11}, new byte[]{0});
		assertNotNull(poser);
		assertEquals(false, poser.pose(new float[5], new float[5], new float[5]));
	}

	private static float[] concat(float[] a, float[] b)
	{
		float[] out = new float[a.length + b.length];
		System.arraycopy(a, 0, out, 0, a.length);
		System.arraycopy(b, 0, out, a.length, b.length);
		return out;
	}
}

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
	private static final Anchor[] NO_LIMBS = {};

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
		GearPoser poser = MergedBinder.bind(rig, NO_LIMBS, t[0], t[1], t[2], 12, parts, mx, my, mz, n);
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
		assertNull(MergedBinder.bind(rig, NO_LIMBS, t[0], t[1], t[2], 12, Collections.emptyList(), mx, my, mz, 11));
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

	/** The toy thrall with weapons fitted to its main hand (bone 2), turned and scaled like a real fit. */
	private static Rig toyRigWithWeapon(float roll, float scale)
	{
		float[] same = {0f, 0f, 0f};
		SlotFit identity = new SlotFit(0, same, same, 0f, 0f, 0f, 1f);
		SlotFit weapon = new SlotFit(2, same, same, 0f, 0f, roll, scale);
		return new Rig("Toy", 1, 12,
			new Anchor[]{new Anchor(0, 1, 2), new Anchor(3, 4, 5), new Anchor(6, 7, 8), new Anchor(9, 10, 11)},
			new int[0], new int[0],
			new SlotFit[]{identity, identity, identity, weapon, identity});
	}

	/**
	 * Merges like the client: each position cut to whole numbers, vertices at the same cut position welded, the
	 * order shuffled.
	 */
	private static float[][] clientMerge(float[][] thrall, float[] gx, float[] gy, float[] gz, float[]... extra)
	{
		List<float[]> unique = new ArrayList<>();
		java.util.Set<String> seen = new java.util.HashSet<>();
		List<float[]> all = new ArrayList<>();
		for (int v = 0; v < thrall[0].length; v++)
		{
			all.add(new float[]{thrall[0][v], thrall[1][v], thrall[2][v]});
		}
		for (int v = 0; v < gx.length; v++)
		{
			all.add(new float[]{gx[v], gy[v], gz[v]});
		}
		Collections.addAll(all, extra);
		for (float[] p : all)
		{
			float[] cut = {(int) p[0], (int) p[1], (int) p[2]};
			if (seen.add(cut[0] + "," + cut[1] + "," + cut[2]))
			{
				unique.add(cut);
			}
		}
		Collections.shuffle(unique, new Random(3));
		float[][] out = new float[3][unique.size()];
		for (int v = 0; v < unique.size(); v++)
		{
			for (int c = 0; c < 3; c++)
			{
				out[c][v] = unique.get(v)[c];
			}
		}
		return out;
	}

	@Test
	public void bindsEveryGearVertexThroughTheClientsWholeNumberMerge()
	{
		// A turned and scaled fit puts gear between whole numbers; the client's merge would cut them
		Rig rig = toyRigWithWeapon(23f, 1.07f);
		float[][] t = toyThrall();
		float[] gx = {-31, -27, -35, -29}, gy = {-55, -80, -30, -66}, gz = {1, 3, -2, 7};
		byte[] anchorOf = new byte[4];
		rig.place(Slot.WEAPON, gx, gy, gz, 0, 4, anchorOf);
		for (int i = 0; i < 4; i++)
		{
			assertEquals(Math.round(gx[i]), gx[i], 0f);
			assertEquals(Math.round(gy[i]), gy[i], 0f);
			assertEquals(Math.round(gz[i]), gz[i], 0f);
		}

		float[][] m = clientMerge(t, gx, gy, gz);
		List<MergedBinder.Part> parts = Collections.singletonList(new MergedBinder.Part(gx, gy, gz, 4, anchorOf));
		GearPoser poser = MergedBinder.bind(rig, NO_LIMBS, t[0], t[1], t[2], 12, parts, m[0], m[1], m[2], m[0].length);
		assertNotNull(poser);
		assertEquals(4, poser.getGearVertexCount());
	}

	@Test
	public void aVertexNothingMovesRefusesToBind()
	{
		Rig rig = toyRigWithWeapon(0f, 1f);
		float[][] t = toyThrall();
		float[] gx = {-31, -27}, gy = {-55, -80}, gz = {1, 3};
		byte[] anchorOf = new byte[2];
		rig.place(Slot.WEAPON, gx, gy, gz, 0, 2, anchorOf);
		// The model holds a vertex that is neither the thrall's nor any gear's
		float[][] m = clientMerge(t, gx, gy, gz, new float[]{500, 500, 500});
		List<MergedBinder.Part> parts = Collections.singletonList(new MergedBinder.Part(gx, gy, gz, 2, anchorOf));
		assertNull(MergedBinder.bind(rig, NO_LIMBS, t[0], t[1], t[2], 12, parts, m[0], m[1], m[2], m[0].length));
	}

	@Test
	public void steadyWeaponKeepsTheTorsosTurnButStaysInTheHand()
	{
		Rig rig = toyRigWithWeapon(0f, 1f);
		float[][] t = toyThrall();
		float[] gx = {-31, -27, -35}, gy = {-55, -80, -30}, gz = {1, 3, -2};
		byte[] anchorOf = new byte[3];
		rig.place(Slot.WEAPON, gx, gy, gz, 0, 3, anchorOf);
		float[] x = concat(t[0], gx), y = concat(t[1], gy), z = concat(t[2], gz);
		List<MergedBinder.Part> parts = Collections.singletonList(new MergedBinder.Part(gx, gy, gz, 3, anchorOf));
		GearPoser poser = MergedBinder.bind(rig, NO_LIMBS, t[0], t[1], t[2], 12, parts, x, y, z, x.length);
		assertNotNull(poser);

		// Swing the hand bone (vertices 6..8) a quarter turn around y about its centre, then move it 5 along x
		float cx = (x[6] + x[7] + x[8]) / 3f, cz = (z[6] + z[7] + z[8]) / 3f;
		float[] px = x.clone(), py = y.clone(), pz = z.clone();
		for (int v : new int[]{6, 7, 8})
		{
			px[v] = cx + (z[v] - cz) + 5;
			pz[v] = cz - (x[v] - cx);
		}

		// Steady: the weapon only moves with the hand, without turning
		float[] sx = px.clone(), sy = py.clone(), sz = pz.clone();
		assertTrue(poser.pose(sx, sy, sz, 0f));
		for (int i = 0; i < 3; i++)
		{
			assertEquals(gx[i] + 5, sx[12 + i], EPS);
			assertEquals(gy[i], sy[12 + i], EPS);
			assertEquals(gz[i], sz[12 + i], EPS);
		}

		// Following: it turns with the hand
		assertTrue(poser.pose(px, py, pz, 1f));
		for (int i = 0; i < 3; i++)
		{
			assertEquals(cx + (gz[i] - cz) + 5, px[12 + i], EPS);
			assertEquals(gy[i], py[12 + i], EPS);
			assertEquals(cz - (gx[i] - cx), pz[12 + i], EPS);
		}
	}

	@Test
	public void heldGearCanStayWithTheTorsoWhileTheHandFlails()
	{
		Rig rig = toyRigWithWeapon(0f, 1f);
		// While walking: the torso's turn, and only 40% of the hand's move away from where the torso carries it
		rig.setHold(new Hold(0f, 0.4f, 1f, 1f));
		float[][] t = toyThrall();
		float[] gx = {-31, -27, -35}, gy = {-55, -80, -30}, gz = {1, 3, -2};
		byte[] anchorOf = new byte[3];
		rig.place(Slot.WEAPON, gx, gy, gz, 0, 3, anchorOf);
		float[] x = concat(t[0], gx), y = concat(t[1], gy), z = concat(t[2], gz);
		List<MergedBinder.Part> parts = Collections.singletonList(new MergedBinder.Part(gx, gy, gz, 3, anchorOf));
		GearPoser poser = MergedBinder.bind(rig, NO_LIMBS, t[0], t[1], t[2], 12, parts, x, y, z, x.length);
		assertNotNull(poser);

		// The hand (6..8) swings a quarter turn about its centre and moves 5 along x; the torso (3..5) moves 3 down
		float cx = (x[6] + x[7] + x[8]) / 3f, cz = (z[6] + z[7] + z[8]) / 3f;
		float[] px = x.clone(), py = y.clone(), pz = z.clone();
		for (int v : new int[]{6, 7, 8})
		{
			px[v] = cx + (z[v] - cz) + 5;
			pz[v] = cz - (x[v] - cx);
		}
		for (int v : new int[]{3, 4, 5})
		{
			py[v] += 3;
		}

		// Walking: 40% of the hand's 5 along x, 60% of the torso's 3 down, no turn
		float[] wx = px.clone(), wy = py.clone(), wz = pz.clone();
		assertTrue(poser.pose(wx, wy, wz, 0f));
		for (int i = 0; i < 3; i++)
		{
			assertEquals(gx[i] + 2f, wx[12 + i], EPS);
			assertEquals(gy[i] + 1.8f, wy[12 + i], EPS);
			assertEquals(gz[i], wz[12 + i], EPS);
		}

		// Attacking: fully in the hand
		assertTrue(poser.pose(px, py, pz, 1f));
		for (int i = 0; i < 3; i++)
		{
			assertEquals(cx + (gz[i] - cz) + 5, px[12 + i], EPS);
			assertEquals(gy[i], py[12 + i], EPS);
			assertEquals(cz - (gx[i] - cx), pz[12 + i], EPS);
		}
	}

	/** The toy thrall with its cape on the torso, the lower part draped onto the right hand's bone. */
	private static Rig toyRigWithDrape()
	{
		float[] same = {0f, 0f, 0f};
		SlotFit identity = new SlotFit(0, same, same, 0f, 0f, 0f, 1f);
		SlotFit cape = new SlotFit(1, same, same, 0f, 0f, 0f, 1f);
		return new Rig("Toy", 1, 12,
			new Anchor[]{new Anchor(0, 1, 2), new Anchor(3, 4, 5), new Anchor(6, 7, 8), new Anchor(9, 10, 11)},
			new int[0], new int[0],
			new SlotFit[]{identity, cape, identity, identity, identity},
			Hold.STEADY_UNTIL_ATTACKING,
			new Drape(new Anchor(9, 10, 11), -60f, -40f));
	}

	@Test
	public void aDrapedCapeBlendsFromTheTorsoOntoTheLowerBoneByHeight()
	{
		Rig rig = toyRigWithDrape();
		float[][] t = toyThrall();
		// Above the drape, halfway down it, below it
		float[] gx = {2, -4, 6}, gy = {-80, -50, -30}, gz = {12, 14, 16};
		byte[] anchorOf = new byte[3];
		rig.place(Slot.CAPE, gx, gy, gz, 0, 3, anchorOf);
		float[] x = concat(t[0], gx), y = concat(t[1], gy), z = concat(t[2], gz);

		// The lower bone (vertices 9..11) moves 10 along x and 4 up
		float[] px = x.clone(), py = y.clone(), pz = z.clone();
		for (int v : new int[]{9, 10, 11})
		{
			px[v] += 10;
			py[v] -= 4;
		}

		List<MergedBinder.Part> draped = Collections.singletonList(new MergedBinder.Part(gx, gy, gz, 3, anchorOf, true));
		GearPoser poser = MergedBinder.bind(rig, NO_LIMBS, t[0], t[1], t[2], 12, draped, x, y, z, x.length);
		assertNotNull(poser);
		float[] dx = px.clone(), dy = py.clone(), dz = pz.clone();
		assertTrue(poser.pose(dx, dy, dz));
		float[] weight = {0f, 0.5f, 1f};
		for (int i = 0; i < 3; i++)
		{
			assertEquals(gx[i] + 10 * weight[i], dx[12 + i], EPS);
			assertEquals(gy[i] - 4 * weight[i], dy[12 + i], EPS);
			assertEquals(gz[i], dz[12 + i], EPS);
		}

		// Gear that isn't the cape stays wholly on its own bone
		List<MergedBinder.Part> plain = Collections.singletonList(new MergedBinder.Part(gx, gy, gz, 3, anchorOf));
		GearPoser held = MergedBinder.bind(rig, NO_LIMBS, t[0], t[1], t[2], 12, plain, x, y, z, x.length);
		assertNotNull(held);
		assertTrue(held.pose(px, py, pz));
		for (int i = 0; i < 3; i++)
		{
			assertEquals(gx[i], px[12 + i], EPS);
			assertEquals(gy[i], py[12 + i], EPS);
		}
	}

	@Test
	public void theDrapeWeighsByRestingHeight()
	{
		Drape drape = new Drape(new Anchor(0, 1, 2), -120f, -64f);
		assertEquals(0f, drape.weight(-150f), 0f);
		assertEquals(0f, drape.weight(-120f), 0f);
		assertEquals(0.5f, drape.weight(-92f), EPS);
		assertEquals(1f, drape.weight(-64f), 0f);
		assertEquals(1f, drape.weight(-20f), 0f);
	}

	@Test(expected = IllegalArgumentException.class)
	public void aDrapeMustEndBelowWhereItStarts()
	{
		new Drape(new Anchor(0, 1, 2), -64f, -120f);
	}

	private static float[] concat(float[] a, float[] b)
	{
		float[] out = new float[a.length + b.length];
		System.arraycopy(a, 0, out, 0, a.length);
		System.arraycopy(b, 0, out, a.length, b.length);
		return out;
	}
}

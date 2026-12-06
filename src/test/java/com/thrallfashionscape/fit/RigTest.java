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

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class RigTest
{
	@Test
	public void rigsAreConsistent()
	{
		for (Rig rig : new Rig[]{Rigs.GHOST, Rigs.SKELETON, Rigs.ZOMBIE})
		{
			for (int[] part : new int[][]{rig.getOwnWeapon(), rig.getOwnHat()})
			{
				for (int i = 0; i < part.length; i++)
				{
					assertTrue(rig.getName(), part[i] >= 0 && part[i] < rig.getVertexCount());
					assertTrue(rig.getName() + " sorted and unique", i == 0 || part[i] > part[i - 1]);
				}
			}
			for (Slot slot : Slot.values())
			{
				assertNotNull(rig.getFit(slot));
			}
		}
		assertEquals(151, Rigs.SKELETON.getOwnWeapon().length);
		assertEquals(74, Rigs.SKELETON.getOwnHat().length);
	}

	@Test
	public void rangesExpand()
	{
		assertArrayEquals(new int[]{3, 4, 5, 9}, Rigs.ranges(3, 5, 9, 9));
	}

	@Test
	public void hidesOnlyFacesWhollyInThePart()
	{
		float[] zero = {0f, 0f, 0f};
		SlotFit fit = new SlotFit(0, zero, zero, 0f, 0f, 0f, 1f);
		Rig rig = new Rig("Toy", 1, 6, new Anchor[]{new Anchor(0, 1, 2)}, new int[]{3, 4, 5}, new int[]{0, 1},
			new SlotFit[]{fit, fit, fit, fit, fit});
		int[] f1 = {3, 3, 0}, f2 = {4, 4, 1}, f3 = {5, 0, 2};

		assertNull(rig.hiddenFaces(f1, f2, f3, 3, false, false));
		boolean[] weapon = rig.hiddenFaces(f1, f2, f3, 3, true, false);
		assertTrue(weapon[0]);
		assertFalse(weapon[1]);
		assertFalse(weapon[2]);
		// The hat has vertices 0 and 1 only, so no face is wholly in it
		boolean[] hat = rig.hiddenFaces(f1, f2, f3, 3, false, true);
		assertFalse(hat[0] || hat[1] || hat[2]);
	}

	@Test
	public void clawsSplitAcrossHands()
	{
		Rig rig = Rigs.ZOMBIE;
		float[] x = {-30f, 30f}, y = {-101f, -101f}, z = {1f, 1f};
		byte[] anchorOf = new byte[2];
		rig.place(Slot.WEAPON, x, y, z, 0, 2, anchorOf);
		assertEquals(Rigs.MAIN_HAND, anchorOf[0]);
		assertEquals(Rigs.OFF_HAND, anchorOf[1]);
	}

	@Test
	public void nudgeChangesOneSetting()
	{
		SlotFit fit = new SlotFit(0, new float[]{0, -181, -10}, new float[]{0, -205, 2}, 0f, 0f, 0f, 1.1f);
		assertEquals("target {0f, -208f, 2f}, yaw 0, pitch 0, roll 0, scale 1.1", fit.nudged("y", -3).describe());
		assertEquals("target {0f, -205f, 2f}, yaw 15, pitch 0, roll 0, scale 1.1", fit.nudged("yaw", 15).describe());
		assertNull(fit.nudged("colour", 1));
	}
}

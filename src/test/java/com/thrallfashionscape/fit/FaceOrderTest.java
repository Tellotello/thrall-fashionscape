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

import java.util.Arrays;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import org.junit.Test;

public class FaceOrderTest
{
	// Seen from yaw 0 (looking along +z) at a 45 degree pitch, the model facing that way too
	private static final int YAW = 0;
	private static final int PITCH = 256;

	private static final int CIRCLE_A = 0;
	private static final int CIRCLE_B = 1;
	private static final int BODY = 2;
	private static final int CAPE = 3;
	private static final int HELD_BEHIND = 4;
	private static final int HELD_FRONT = 5;
	private static final int LATE_BEHIND = 6;
	private static final int HAT = 7;
	private static final int HELD_LOW_FRONT = 8;
	private static final int THRALL_FACES = 3;

	/** A toy dressed thrall; y is down, ground at 0, +z away from the camera. */
	private static final class Toy
	{
		final float[] x = new float[27];
		final float[] y = new float[27];
		final float[] z = new float[27];
		final int[] i1 = new int[9];
		final int[] i2 = new int[9];
		final int[] i3 = new int[9];
		final byte[] priorities = {2, 2, 3, 0, 10, 10, 11, 6, 10};

		Toy(boolean lowFrontVisible)
		{
			// The ground circle, as two triangles facing up
			vertex(0, -50, 0, -50);
			vertex(1, 50, 0, -50);
			vertex(2, -50, 0, 50);
			vertex(3, 50, 0, 50);
			face(CIRCLE_A, 0, 1, 2);
			face(CIRCLE_B, 1, 3, 2);
			// Upright triangles facing the camera: the body, a cape, held items behind and in front, a hat
			upright(BODY, 4, 0, -100, -150, 0);
			upright(CAPE, 7, 0, -60, -100, 10);
			upright(HELD_BEHIND, 10, 0, -40, -60, 60);
			upright(HELD_FRONT, 13, 0, -100, -120, -60);
			upright(LATE_BEHIND, 16, 0, -40, -60, 70);
			upright(HAT, 19, 0, -180, -200, 0);
			// A held face low and in front: drawn last if the camera sees it, which holds back the 11s
			upright(HELD_LOW_FRONT, 22, 0, -10, -20, -200);
			if (!lowFrontVisible)
			{
				int t = i1[HELD_LOW_FRONT];
				i1[HELD_LOW_FRONT] = i2[HELD_LOW_FRONT];
				i2[HELD_LOW_FRONT] = t;
			}
		}

		void vertex(int v, float vx, float vy, float vz)
		{
			x[v] = vx;
			y[v] = vy;
			z[v] = vz;
		}

		void face(int f, int a, int b, int c)
		{
			i1[f] = a;
			i2[f] = b;
			i3[f] = c;
		}

		void upright(int f, int v, float cx, float bottom, float top, float depth)
		{
			vertex(v, cx - 10, bottom, depth);
			vertex(v + 1, cx + 10, bottom, depth);
			vertex(v + 2, cx, top, depth);
			face(f, v, v + 1, v + 2);
		}

		FaceOrder build()
		{
			return FaceOrder.build(priorities, priorities.length, THRALL_FACES, i1, i2, i3, y, x.length);
		}
	}

	@Test
	public void theCircleGoesFirstAndWhatWasUnderItJustAfter()
	{
		Toy toy = new Toy(true);
		assertNotNull(toy.build());

		assertEquals(FaceOrder.CIRCLE, toy.priorities[CIRCLE_A]);
		assertEquals(FaceOrder.CIRCLE, toy.priorities[CIRCLE_B]);
		assertEquals(FaceOrder.BEHIND_ALL, toy.priorities[CAPE]);
		assertEquals(3, toy.priorities[BODY]);
		assertEquals(6, toy.priorities[HAT]);
	}

	@Test
	public void theCircleIsLiftedJustOffTheFloor()
	{
		Toy toy = new Toy(true);
		toy.y[3] = 1;
		float[] before = Arrays.copyOf(toy.y, toy.y.length);
		toy.build();

		for (int v = 0; v < 4; v++)
		{
			assertEquals(-FaceOrder.LIFT, toy.y[v], 0f);
		}
		for (int v = 4; v < toy.y.length; v++)
		{
			assertEquals(before[v], toy.y[v], 0f);
		}
	}

	@Test
	public void heldItemsGoWhereTheGameWouldPutThemButNeverUnderTheCircle()
	{
		Toy toy = new Toy(false);
		FaceOrder order = toy.build();
		order.sort(toy.x, toy.y, toy.z, toy.priorities, 0, YAW, PITCH);

		// Behind the circle's centre: the game drew it before everything, so the circle covered it
		assertEquals(FaceOrder.BEHIND_ALL, toy.priorities[HELD_BEHIND]);
		// In front of the torso but behind the hat
		assertEquals(FaceOrder.BEHIND_HEAD, toy.priorities[HELD_FRONT]);
		// The game only starts on the 11s once the 10s are done, and the last 10 went behind the hat
		assertEquals(FaceOrder.BEHIND_HEAD, toy.priorities[LATE_BEHIND]);
	}

	@Test
	public void aTenTheCameraCanSeeHoldsBackTheElevens()
	{
		Toy toy = new Toy(true);
		FaceOrder order = toy.build();
		order.sort(toy.x, toy.y, toy.z, toy.priorities, 0, YAW, PITCH);

		assertEquals(FaceOrder.IN_FRONT, toy.priorities[HELD_LOW_FRONT]);
		assertEquals(FaceOrder.IN_FRONT, toy.priorities[LATE_BEHIND]);
		assertEquals(FaceOrder.BEHIND_ALL, toy.priorities[HELD_BEHIND]);
	}

	@Test
	public void turningTheThrallTurnsTheOrder()
	{
		Toy toy = new Toy(false);
		// Upright faces turned to face +z, so they face the camera once the thrall turns around
		for (int f = BODY; f <= HELD_LOW_FRONT; f++)
		{
			int t = toy.i1[f];
			toy.i1[f] = toy.i2[f];
			toy.i2[f] = t;
		}
		FaceOrder order = toy.build();
		order.sort(toy.x, toy.y, toy.z, toy.priorities, 1024, YAW, PITCH);

		// What was behind the circle's centre is now in front of it, behind only the raised torso
		assertEquals(FaceOrder.BEHIND_TORSO, toy.priorities[HELD_BEHIND]);
	}

	@Test
	public void noCircleLeavesThePrioritiesAlone()
	{
		Toy toy = new Toy(true);
		for (int v = 0; v < 4; v++)
		{
			toy.y[v] = -50;
		}
		byte[] before = Arrays.copyOf(toy.priorities, toy.priorities.length);
		float[] heights = Arrays.copyOf(toy.y, toy.y.length);

		assertNull(toy.build());
		assertArrayEquals(before, toy.priorities);
		assertArrayEquals(heights, toy.y, 0f);
	}
}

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
 * The three thrall models and how gear sits on each. Anchor vertices and own-weapon vertices were read from the
 * game cache with the local dev tools (bones by vertex label); the slot fits were tuned on offline previews.
 */
public final class Rigs
{
	// Anchor order in every rig
	static final int HEAD = 0;
	static final int TORSO = 1;
	static final int MAIN_HAND = 2;
	static final int OFF_HAND = 3;

	// Where each slot's gear is centred on a player (default male body, model units, y down)
	private static final float[] PLAYER_HEAD = {0f, -181f, -10f};
	private static final float[] PLAYER_TORSO = {0f, -140f, 0f};
	private static final float[] PLAYER_MAIN_HAND = {-30f, -101f, 1f};
	private static final float[] PLAYER_OFF_HAND = {30f, -101f, 1f};

	public static final Rig GHOST = new Rig("Ghostly thrall", 41988, 611,
		new Anchor[]{
			new Anchor(26, 42, 237),
			new Anchor(44, 83, 101),
			new Anchor(145, 158, 160),
			new Anchor(122, 130, 137),
		},
		new int[0],
		new int[0],
		fits(
			new SlotFit(HEAD, PLAYER_HEAD, new float[]{0f, -184f, -10f}, 0f, 0f, 0f, 1.0f),
			new SlotFit(TORSO, PLAYER_TORSO, new float[]{0f, -142f, -2f}, 0f, 0f, 0f, 1.0f),
			new SlotFit(TORSO, PLAYER_TORSO, new float[]{0f, -142f, -3f}, 0f, 0f, 0f, 1.0f),
			new SlotFit(MAIN_HAND, PLAYER_MAIN_HAND, new float[]{-47f, -102f, -1f}, 0f, 0f, 23f, 1.0f),
			new SlotFit(OFF_HAND, PLAYER_OFF_HAND, new float[]{47f, -102f, -1f}, 0f, 0f, -23f, 1.0f)),
		Hold.STEADY_UNTIL_ATTACKING,
		// The ghost's tail sways back under the torso: the cape's lower half follows it
		new Drape(new Anchor(5, 189, 386), -120f, -64f));

	public static final Rig SKELETON = new Rig("Skeletal thrall", 41989, 1092,
		new Anchor[]{
			new Anchor(423, 603, 1068),
			new Anchor(525, 641, 670),
			new Anchor(211, 702, 953),
			new Anchor(848, 852, 856),
		},
		// Its bow
		ranges(195, 223, 277, 292, 387, 409, 484, 493, 645, 651, 655, 656, 660, 662, 664, 664, 667, 669, 686, 686,
			702, 711, 727, 738, 951, 970, 973, 975, 993, 999, 1001, 1004),
		// Its cap: the head bone above y -208 (the face stays)
		ranges(337, 348, 353, 365, 367, 368, 379, 386, 481, 483, 495, 498, 553, 553, 597, 616, 698, 701, 804, 805,
			807, 807, 1024, 1027),
		fits(
			new SlotFit(HEAD, PLAYER_HEAD, new float[]{0f, -205f, 2f}, 0f, 0f, 0f, 1.1f),
			new SlotFit(TORSO, PLAYER_TORSO, new float[]{0f, -162f, 5f}, 0f, 0f, 0f, 1.0f),
			new SlotFit(TORSO, PLAYER_TORSO, new float[]{0f, -162f, 4f}, 0f, 0f, 0f, 1.0f),
			new SlotFit(MAIN_HAND, PLAYER_MAIN_HAND, new float[]{61f, -115f, 10f}, 180f, 0f, 24f, 1.0f),
			new SlotFit(OFF_HAND, PLAYER_OFF_HAND, new float[]{-58f, -120f, 8f}, 180f, 0f, -24f, 1.0f)));

	public static final Rig ZOMBIE = new Rig("Zombified thrall", 41985, 918,
		new Anchor[]{
			new Anchor(98, 317, 447),
			new Anchor(228, 369, 751),
			new Anchor(404, 413, 495),
			new Anchor(264, 275, 442),
		},
		new int[0],
		new int[0],
		fits(
			new SlotFit(HEAD, PLAYER_HEAD, new float[]{0f, -207f, -14f}, 0f, 0f, 0f, 1.05f),
			new SlotFit(TORSO, PLAYER_TORSO, new float[]{0f, -155f, -3f}, 0f, 0f, 0f, 1.1f),
			new SlotFit(TORSO, PLAYER_TORSO, new float[]{0f, -155f, -4f}, 0f, 0f, 0f, 1.1f),
			new SlotFit(MAIN_HAND, PLAYER_MAIN_HAND, new float[]{-62f, -124f, -2f}, 0f, 0f, 29f, 1.0f),
			new SlotFit(OFF_HAND, PLAYER_OFF_HAND, new float[]{62f, -124f, -3f}, 0f, 0f, -29f, 1.0f)),
		// Its arms flail in every direction: held gear mostly stays with the torso while walking, and only half
		// follows the hands' turn while attacking
		new Hold(0f, 0.3f, 0.5f, 0.6f));

	private Rigs()
	{
	}

	/** Expands inclusive vertex ranges given as start, end pairs. */
	static int[] ranges(int... startEnd)
	{
		int n = 0;
		for (int i = 0; i < startEnd.length; i += 2)
		{
			n += startEnd[i + 1] - startEnd[i] + 1;
		}
		int[] out = new int[n];
		int k = 0;
		for (int i = 0; i < startEnd.length; i += 2)
		{
			for (int v = startEnd[i]; v <= startEnd[i + 1]; v++)
			{
				out[k++] = v;
			}
		}
		return out;
	}

	/** Fits in {@link Slot} order: head, cape, neck, weapon, shield. */
	private static SlotFit[] fits(SlotFit head, SlotFit cape, SlotFit neck, SlotFit weapon, SlotFit shield)
	{
		return new SlotFit[]{head, cape, neck, weapon, shield};
	}
}

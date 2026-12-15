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

import com.thrallfashionscape.fit.Anchor;

/**
 * A resting thrall's measurements for clothes, and the bones clothes hang from besides a rig's own. Model units: y
 * down with the ground at 0, the front towards -z. Arms and legs are given for the +x side; the other mirrors it.
 */
public final class Body
{
	// Bones: a rig's head and torso, then the limbs here, after a rig's four. Paired ones have the -x side next
	static final int HEAD = 0;
	static final int TORSO = 1;
	static final int UPPER_ARM = 4;
	static final int FOREARM = 6;
	static final int PELVIS = 8;
	static final int THIGH = 9;
	static final int SHIN = 11;
	static final int FOOT = 13;

	/** Resting hands, and what they hold, are further out than this... */
	private static final float HAND_X = 42;
	/** ...and higher than this. */
	private static final float HANDS_END = -80;

	public static final Body GHOST = new Body(
		new Anchor[]{
			new Anchor(195, 197, 232), new Anchor(72, 95, 141),
			new Anchor(133, 134, 135), new Anchor(144, 153, 154),
		},
		new Shirt(29, 22, -3, -106, -146, -168, -178, 13),
		new float[][]{{20, -164, 2}, {39, -136, 1}, {46, -113, 0}}, 11, 9, 20,
		new float[]{-190, -4, 15, 18, 17}, new float[]{-186, -4, 13, 17},
		null, 0, null, null);

	public static final Body SKELETON = new Body(
		new Anchor[]{
			new Anchor(229, 230, 233), new Anchor(759, 764, 765),
			new Anchor(977, 979, 990), new Anchor(848, 852, 856),
			new Anchor(436, 636, 690),
			new Anchor(718, 1061, 1073), new Anchor(833, 839, 935),
			new Anchor(235, 537, 546), new Anchor(739, 743, 799),
			new Anchor(570, 571, 574), new Anchor(299, 1017, 1018),
		},
		new Shirt(35, 24, 6, -110, -158, -184, -194, 13),
		new float[][]{{27, -180, 6}, {46, -148, 7}, {57, -123, 8}}, 12, 9, 6,
		new float[]{-217, 3, 17, 20, 19}, new float[]{-210, 6, 15.5f, 25},
		new float[][]{{15, -114, 9}, {22, -69, 9}, {31, -22, 8}}, 14,
		new float[]{26, 16, 8},
		new float[]{32.5f, -3, 14, 29});

	public static final Body ZOMBIE = new Body(
		new Anchor[]{
			new Anchor(364, 459, 475), new Anchor(214, 231, 339),
			new Anchor(280, 478, 481), new Anchor(345, 346, 411),
			new Anchor(150, 175, 286),
			new Anchor(159, 176, 178), new Anchor(163, 165, 293),
			new Anchor(189, 191, 347), new Anchor(299, 302, 467),
			new Anchor(236, 255, 259), new Anchor(376, 382, 460),
		},
		new Shirt(33, 24, -3, -111, -159, -187, -197, 13),
		new float[][]{{24, -180, 0}, {49, -151, 0}, {59, -130, -1}}, 14, 12, 6,
		new float[]{-216, -8, 15, 18, 17}, new float[]{-213, -8, 12, 16},
		new float[][]{{16, -114, -4}, {23, -68, -3}, {28, -22, 0}}, 17,
		new float[]{27, 16, -5},
		new float[]{30.5f, -9.5f, 11, 21});

	/** How a shirt sits: a straight tube from the hem to the shoulders, then in to the neck. */
	static final class Shirt
	{
		/** Half the width, always odd, so a printed cell lies in the middle. */
		final int halfWidth;
		/** From the middle to the front, and to the back. */
		final int depth;
		final int middleZ;
		final int hem;
		final int armpit;
		final int shoulder;
		final int neck;
		/** Half the neck opening's width. */
		final int neckWidth;

		private Shirt(int halfWidth, int depth, int middleZ, int hem, int armpit, int shoulder, int neck, int neckWidth)
		{
			this.halfWidth = halfWidth;
			this.depth = depth;
			this.middleZ = middleZ;
			this.hem = hem;
			this.armpit = armpit;
			this.shoulder = shoulder;
			this.neck = neck;
			this.neckWidth = neckWidth;
		}

		/** The printed part's height in cells. */
		int rows()
		{
			return (hem - shoulder) / Canvas.CELL;
		}

		/** How many of those rows are above the armpits. */
		int armRows()
		{
			return (armpit - shoulder) / Canvas.CELL;
		}
	}

	private final Anchor[] limbs;
	final Shirt shirt;
	/** Shoulder, elbow and wrist, {x, y, z} each. */
	final float[][] arm;
	/** A sleeve's radius at the shoulder and at the wrist. */
	final float sleeve;
	final float cuff;
	/** How far the thrall's own arm sticks out around a sleeve, to be hidden. */
	final float armMargin;
	/** A cap's brim height, middle z, half width, half length and height. */
	final float[] cap;
	/** A headband's lower edge, middle z, half width and half length. */
	final float[] headband;
	/** Hip, knee and ankle, {x, y, z} each; null without legs. */
	final float[][] leg;
	/** A trouser leg's radius at the hip. */
	final float trouser;
	/** Half the hips' width and depth, and their middle z. */
	final float[] hips;
	/** A shoe's middle x and z, half its width and half its length. */
	final float[] foot;

	private Body(Anchor[] limbs, Shirt shirt, float[][] arm, float sleeve, float cuff, float armMargin, float[] cap,
		float[] headband, float[][] leg, float trouser, float[] hips, float[] foot)
	{
		this.limbs = limbs;
		this.shirt = shirt;
		this.arm = arm;
		this.sleeve = sleeve;
		this.cuff = cuff;
		this.armMargin = armMargin;
		this.cap = cap;
		this.headband = headband;
		this.leg = leg;
		this.trouser = trouser;
		this.hips = hips;
		this.foot = foot;
	}

	/** The bones clothes hang from besides the rig's own, to follow those in the list of anchors. */
	public Anchor[] getLimbs()
	{
		return limbs.clone();
	}

	/** Whether a point of the resting thrall is on its legs: below a shirt's hem, and not a hand hanging there. */
	public boolean isLeg(float x, float y)
	{
		return y > shirt.hem && (Math.abs(x) < HAND_X || y > HANDS_END);
	}

	/** A ghost has nothing to put trousers or shoes on. */
	public boolean hasLegs()
	{
		return leg != null;
	}
}

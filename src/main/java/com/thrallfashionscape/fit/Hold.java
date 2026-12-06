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
 * How held gear (weapons and shields) follows the thrall's hands, while it only walks or stands and while it
 * attacks. For each: how much the gear turns with the hand (the rest of its turn is the torso's), and how much it
 * moves with the hand (the rest is where the hand would be if it stayed still against the torso). 1 is fully
 * with the hand, 0 not at all.
 */
public final class Hold
{
	/** Always fully in the hand. */
	public static final Hold IN_HAND = new Hold(1f, 1f, 1f, 1f);

	/** Keeps the torso's turn while walking or standing, fully in the hand while attacking. */
	public static final Hold STEADY_UNTIL_ATTACKING = new Hold(0f, 1f, 1f, 1f);

	final float walkTurn;
	final float walkMove;
	final float attackTurn;
	final float attackMove;

	public Hold(float walkTurn, float walkMove, float attackTurn, float attackMove)
	{
		this.walkTurn = clamp(walkTurn);
		this.walkMove = clamp(walkMove);
		this.attackTurn = clamp(attackTurn);
		this.attackMove = clamp(attackMove);
	}

	/** @param attacking 0 while walking or standing, 1 while attacking, between while changing over */
	float turn(float attacking)
	{
		return walkTurn + (attackTurn - walkTurn) * attacking;
	}

	/** @param attacking 0 while walking or standing, 1 while attacking, between while changing over */
	float move(float attacking)
	{
		return walkMove + (attackMove - walkMove) * attacking;
	}

	/** @return this hold as Java, for copying values tuned in the dev client into {@link Rigs} */
	public String describe()
	{
		return String.format("new Hold(%sf, %sf, %sf, %sf)", walkTurn, walkMove, attackTurn, attackMove);
	}

	private static float clamp(float v)
	{
		return Math.max(0f, Math.min(1f, v));
	}
}

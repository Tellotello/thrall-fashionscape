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
 * How a cape hangs on a thrall whose lower body sways apart from its torso. The cape is pinned to the torso, so
 * without this the lower body swings back through it. Below a resting height the cape follows a lower bone instead,
 * blending from one to the other in between.
 */
public final class Drape
{
	final Anchor anchor;
	private final float from;
	private final float to;

	/**
	 * @param anchor the lower bone, as vertex indices into the rig's resting model
	 * @param from   the resting height (y down) at and above which the cape follows only the torso
	 * @param to     the resting height at and below which it follows only the lower bone
	 */
	public Drape(Anchor anchor, float from, float to)
	{
		if (!(to > from))
		{
			throw new IllegalArgumentException("the lower bone's height must be below the torso's");
		}
		this.anchor = anchor;
		this.from = from;
		this.to = to;
	}

	/**
	 * @param y a cape vertex's resting height on the thrall
	 * @return how much it follows the lower bone: 0 not at all, 1 fully
	 */
	public float weight(float y)
	{
		return Math.max(0f, Math.min(1f, (y - from) / (to - from)));
	}
}

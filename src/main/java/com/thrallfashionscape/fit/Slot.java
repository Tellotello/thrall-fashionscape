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
 * The gear slots a thrall can wear, with the game's wear position for each.
 */
public enum Slot
{
	HEAD("Head", 0),
	CAPE("Cape", 1),
	NECK("Neck", 2),
	WEAPON("Weapon", 3),
	SHIELD("Shield", 5);

	/** Wear position the game uses for the shield slot; a weapon that also takes it is two-handed. */
	public static final int WEAR_POS_SHIELD = 5;

	private final String displayName;
	private final int wearPos;

	Slot(String displayName, int wearPos)
	{
		this.displayName = displayName;
		this.wearPos = wearPos;
	}

	public int getWearPos()
	{
		return wearPos;
	}

	public String getDisplayName()
	{
		return displayName;
	}

	/**
	 * @return the slot for a wear position, or null if thralls can't wear that slot
	 */
	public static Slot forWearPos(int wearPos)
	{
		for (Slot slot : values())
		{
			if (slot.wearPos == wearPos)
			{
				return slot;
			}
		}
		return null;
	}

	@Override
	public String toString()
	{
		return displayName;
	}
}

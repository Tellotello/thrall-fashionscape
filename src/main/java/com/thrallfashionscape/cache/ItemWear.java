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

package com.thrallfashionscape.cache;

import lombok.Getter;

/**
 * What an item looks like when worn by a (male) player, read from the game's item definition.
 */
@Getter
public final class ItemWear
{
	private final int itemId;
	String name;
	/** The worn slot, or -1 if the item can't be worn. */
	int wearPos1 = -1;
	/** Another slot the item covers or hides: the shield slot for two-handed weapons, the hair for most helmets. */
	int wearPos2 = -1;
	int wearPos3 = -1;
	int maleModel0 = -1;
	int maleModel1 = -1;
	int maleModel2 = -1;
	int maleOffset;
	short[] colorFind;
	short[] colorReplace;
	short[] textureFind;
	short[] textureReplace;
	int notedTemplate = -1;
	int placeholderTemplate = -1;
	int boughtTemplate = -1;
	/** False if decoding stopped at an opcode this decoder doesn't know, so later fields may be missing. */
	boolean complete = true;

	ItemWear(int itemId)
	{
		this.itemId = itemId;
	}

	/** Wear position of the hair, which most helmets hide. */
	public static final int WEAR_POS_HAIR = 8;

	/**
	 * @return the item's worn model ids, without the unused ones
	 */
	public int[] getMaleModels()
	{
		int n = (maleModel0 != -1 ? 1 : 0) + (maleModel1 != -1 ? 1 : 0) + (maleModel2 != -1 ? 1 : 0);
		int[] models = new int[n];
		int i = 0;
		for (int model : new int[]{maleModel0, maleModel1, maleModel2})
		{
			if (model != -1)
			{
				models[i++] = model;
			}
		}
		return models;
	}

	/** True for head gear that covers the hair, and so the top of the head. */
	public boolean coversHair()
	{
		return wearPos2 == WEAR_POS_HAIR || wearPos3 == WEAR_POS_HAIR;
	}

	/** True for a weapon that also takes the shield slot. */
	public boolean isTwoHanded()
	{
		return wearPos2 == 5 || wearPos3 == 5;
	}
}

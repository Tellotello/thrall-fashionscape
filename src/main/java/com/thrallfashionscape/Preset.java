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

package com.thrallfashionscape;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.runelite.api.gameval.ItemID;

/**
 * Ready-made outfits for each thrall type. Choosing one copies it; changing any slot afterwards makes it Custom.
 */
@Getter
@RequiredArgsConstructor
public enum Preset
{
	MAX("Max", "Best-in-slot gear"),
	MID("Mid", "Mid-level gear"),
	NONE("None", "No gear: the normal thrall"),
	CUSTOM("Custom", "Your own changes");

	private final String displayName;
	private final String description;

	/**
	 * @return a fresh copy of this preset's outfit for a thrall type, or null for {@link #CUSTOM}
	 */
	public Outfit outfitFor(ThrallType type)
	{
		switch (this)
		{
			case MAX:
				return max(type);
			case MID:
				return mid(type);
			case NONE:
				return new Outfit();
			default:
				return null;
		}
	}

	private static Outfit max(ThrallType type)
	{
		switch (type)
		{
			case ZOMBIFIED:
				return new Outfit(ItemID.TORVA_HELM, ItemID.INFERNAL_CAPE, ItemID.AMULET_OF_RANCOUR,
					ItemID.SCYTHE_OF_VITUR, Outfit.NONE, ItemID.DRAGON_CLAWS, SignatureSpell.VENGEANCE);
			case SKELETAL:
				return new Outfit(ItemID.MASORI_MASK_FORTIFIED, ItemID.DIZANAS_QUIVER_CHARGED,
					ItemID.ZENYTE_NECKLACE_ENCHANTED, ItemID.TWISTED_BOW, Outfit.NONE, ItemID.TOXIC_BLOWPIPE_LOADED,
					SignatureSpell.DEATH_CHARGE);
			case GHOSTLY:
			default:
				return new Outfit(ItemID.ANCESTRAL_HAT, ItemID.MA2_ZAMORAK_CAPE, ItemID.OCCULT_NECKLACE,
					ItemID.TUMEKENS_SHADOW, Outfit.NONE, ItemID.NIGHTMARE_STAFF_VOLATILE, SignatureSpell.DEATH_CHARGE);
		}
	}

	private static Outfit mid(ThrallType type)
	{
		switch (type)
		{
			case ZOMBIFIED:
				return new Outfit(ItemID.FRIS_KINGLY_HELM, ItemID.TZHAAR_CAPE_FIRE, ItemID.ENCHANTED_ONYX_AMULET,
					ItemID.ABYSSAL_WHIP, ItemID.DRAGON_PARRYINGDAGGER, ItemID.DRAGON_DAGGER, SignatureSpell.VENGEANCE);
			case SKELETAL:
				return new Outfit(ItemID.ARMADYL_HELMET, ItemID.AVAS_ASSEMBLER, ItemID.ZENYTE_NECKLACE_ENCHANTED,
					ItemID.TOXIC_BLOWPIPE_LOADED, Outfit.NONE, ItemID.ACB, SignatureSpell.DEATH_CHARGE);
			case GHOSTLY:
			default:
				return new Outfit(ItemID.BARROWS_AHRIM_HEAD, ItemID.MA2_SARADOMIN_CAPE, ItemID.OCCULT_NECKLACE,
					ItemID.TOXIC_TOTS_CHARGED, ItemID.BOOK_OF_THE_DEAD, ItemID.NIGHTMARE_STAFF_VOLATILE,
					SignatureSpell.WARD_OF_ARCEUUS);
		}
	}

	@Override
	public String toString()
	{
		return displayName;
	}
}

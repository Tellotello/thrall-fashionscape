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

import com.google.common.collect.ImmutableMap;
import java.util.Map;
import lombok.Value;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.SpotanimID;

/**
 * The attacker's own graphic for a weapon's special attack, played on the thrall during a cosmetic spec. Only
 * graphics that appear on the attacker are listed; nothing ever lands on the target.
 */
@Value
public class SpecEffect
{
	int spotAnimId;
	/** Height above the ground, as the game passes for this graphic. */
	int height;

	private static final int CHEST = 92;

	private static final Map<Integer, SpecEffect> BY_WEAPON;

	static
	{
		SpecEffect claws = new SpecEffect(SpotanimID.DRAGON_CLAWS_SPOT, 0);
		SpecEffect dagger = new SpecEffect(SpotanimID.SP_ATTACK_PUNCTURE_SPOTANIM, CHEST);
		SpecEffect armadyl = new SpecEffect(SpotanimID.DH_SWORD_UPDATE_ARMADYL_SPECIAL_SPOTANIM, 0);
		SpecEffect bandos = new SpecEffect(SpotanimID.DH_SWORD_UPDATE_BANDOS_SPECIAL_SPOTANIM, 0);
		SpecEffect saradomin = new SpecEffect(SpotanimID.DH_SWORD_UPDATE_SARADOMIN_SPECIAL_SPOTANIM, 0);
		SpecEffect zamorak = new SpecEffect(SpotanimID.DH_SWORD_UPDATE_ZAMORAK_SPECIAL_SPOTANIM, 0);
		SpecEffect volatileStaff = new SpecEffect(SpotanimID.NIGHTMARE_STAFF_VOLATILE_CAST_SPOTANIM, CHEST);
		BY_WEAPON = ImmutableMap.<Integer, SpecEffect>builder()
			.put(ItemID.DRAGON_CLAWS, claws)
			.put(ItemID.BR_DRAGON_CLAWS, claws)
			.put(ItemID.DRAGON_DAGGER, dagger)
			.put(ItemID.DRAGON_DAGGER_P, dagger)
			.put(ItemID.DRAGON_DAGGER_P_, dagger)
			.put(ItemID.DRAGON_DAGGER_P__, dagger)
			.put(ItemID.AGS, armadyl)
			.put(ItemID.AGSG, armadyl)
			.put(ItemID.BGS, bandos)
			.put(ItemID.BGSG, bandos)
			.put(ItemID.SGS, saradomin)
			.put(ItemID.SGSG, saradomin)
			.put(ItemID.ZGS, zamorak)
			.put(ItemID.ZGSG, zamorak)
			.put(ItemID.NIGHTMARE_STAFF_VOLATILE, volatileStaff)
			.build();
	}

	/**
	 * @return the graphic for a spec weapon, or null if it has none (the spec then only swaps the weapon in)
	 */
	public static SpecEffect forWeapon(int itemId)
	{
		return BY_WEAPON.get(itemId);
	}
}

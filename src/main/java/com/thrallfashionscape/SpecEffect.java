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
 * How a weapon's special attack looks, shown by the thrall during a cosmetic spec: the attacker's own graphic, played
 * on the thrall, and the special projectile, flown in place of the thrall's own. Nothing ever lands on the target.
 */
@Value
public class SpecEffect
{
	public static final int NONE = -1;

	/** The graphic played on the thrall, or {@link #NONE}. */
	int spotAnimId;
	/** Height above the ground, as the game passes for this graphic. */
	int height;
	/** The projectile flown in place of the thrall's own, or {@link #NONE} to keep the thrall's. */
	int projectile;

	private static final int CHEST = 92;

	private static final Map<Integer, SpecEffect> BY_WEAPON;

	static
	{
		SpecEffect claws = graphic(SpotanimID.DRAGON_CLAWS_SPOT, 0);
		SpecEffect dagger = graphic(SpotanimID.SP_ATTACK_PUNCTURE_SPOTANIM, CHEST);
		SpecEffect armadyl = graphic(SpotanimID.DH_SWORD_UPDATE_ARMADYL_SPECIAL_SPOTANIM, 0);
		SpecEffect bandos = graphic(SpotanimID.DH_SWORD_UPDATE_BANDOS_SPECIAL_SPOTANIM, 0);
		SpecEffect saradomin = graphic(SpotanimID.DH_SWORD_UPDATE_SARADOMIN_SPECIAL_SPOTANIM, 0);
		SpecEffect zamorak = graphic(SpotanimID.DH_SWORD_UPDATE_ZAMORAK_SPECIAL_SPOTANIM, 0);
		SpecEffect volatileStaff = graphic(SpotanimID.NIGHTMARE_STAFF_VOLATILE_CAST_SPOTANIM, CHEST);
		// Evoke: the purple winged bolt
		SpecEffect zaryteCrossbow = new SpecEffect(NONE, 0, SpotanimID.ZCB_SPECIALATTACK);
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
			.put(ItemID.ZARYTE_XBOW, zaryteCrossbow)
			.build();
	}

	private static SpecEffect graphic(int spotAnimId, int height)
	{
		return new SpecEffect(spotAnimId, height, NONE);
	}

	/**
	 * @return the look of a spec weapon's special attack, or null if it has none (the spec then only swaps the
	 * weapon in)
	 */
	public static SpecEffect forWeapon(int itemId)
	{
		return BY_WEAPON.get(itemId);
	}
}

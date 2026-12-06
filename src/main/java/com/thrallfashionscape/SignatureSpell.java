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
import net.runelite.api.gameval.SpotanimID;

/**
 * A spell look the thrall shows now and then: only the caster's own graphic, played on the thrall.
 */
@Getter
@RequiredArgsConstructor
public enum SignatureSpell
{
	NONE("None", -1),
	VENGEANCE("Vengeance", SpotanimID.QUEST_LUNAR_SPELLBOOK_VENGEANCE_SPOT_ANIM),
	DEATH_CHARGE("Death Charge", SpotanimID.DEATH_CHARGE_CAST_SPOTANIM),
	WARD_OF_ARCEUUS("Ward of Arceuus", SpotanimID.WARD_OF_ARCEUUS_CAST_SPOTANIM),
	MARK_OF_DARKNESS("Mark of Darkness", SpotanimID.MARK_OF_DARKNESS_CAST_SPOTANIM),
	SHADOW_VEIL("Shadow Veil", SpotanimID.SHADOW_VEIL_CAST_SPOTANIM),
	DEMONIC_OFFERING("Demonic Offering", SpotanimID.DEMONIC_OFFERING_CAST_SPOTANIM);

	private final String displayName;
	private final int spotAnimId;

	@Override
	public String toString()
	{
		return displayName;
	}
}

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

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(ThrallFashionscapeConfig.GROUP)
public interface ThrallFashionscapeConfig extends Config
{
	String GROUP = "thrall-fashionscape";
	String OUTFITS_KEY = "outfits";
	String PANEL_SHOWN_KEY = "panelShown";
	String SPELLS_CLEARED_KEY = "spellsCleared";

	@ConfigSection(
		name = "Outfits: in the side panel",
		description = "Pick each thrall's outfit, spec weapon and spell in the Thrall Fashionscape side panel: the coat"
			+ " hanger button in RuneLite's sidebar. Here: which of your thralls are dressed.",
		position = 0
	)
	String THRALLS_SECTION = "thralls";

	@ConfigSection(
		name = "Cosmetic effects",
		description = "Looks only: your thrall's damage, accuracy and speed never change",
		position = 1
	)
	String EFFECTS_SECTION = "effects";

	@ConfigItem(
		keyName = "dressZombified",
		name = "Zombified (melee)",
		description = "Dress your zombified thrall. Cosmetic only, and only you see it.",
		section = THRALLS_SECTION,
		position = 0
	)
	default boolean dressZombified()
	{
		return true;
	}

	@ConfigItem(
		keyName = "dressSkeletal",
		name = "Skeletal (ranged)",
		description = "Dress your skeletal thrall. Cosmetic only, and only you see it.",
		section = THRALLS_SECTION,
		position = 1
	)
	default boolean dressSkeletal()
	{
		return true;
	}

	@ConfigItem(
		keyName = "dressGhostly",
		name = "Ghostly (magic)",
		description = "Dress your ghostly thrall. Cosmetic only, and only you see it.",
		section = THRALLS_SECTION,
		position = 2
	)
	default boolean dressGhostly()
	{
		return true;
	}

	@Range(max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "specChance",
		name = "Cosmetic spec chance",
		description = "How often one of your thrall's normal attacks shows its spec weapon and special attack look."
			+ " Cosmetic only: the hit is the thrall's normal hit. 0 turns it off.",
		section = EFFECTS_SECTION,
		position = 0
	)
	default int specChance()
	{
		return 25;
	}

	@Range(max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "spellChance",
		name = "Signature spell chance",
		description = "How often your thrall shows its signature spell's casting look with an attack, once you pick"
			+ " a spell for it in the side panel. Cosmetic only: no spell is cast. 0 turns it off.",
		section = EFFECTS_SECTION,
		position = 1
	)
	default int spellChance()
	{
		return 10;
	}

	@Range(max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(
		keyName = "swapChance",
		name = "Spellbook Swap chance",
		description = "How often your thrall casts Spellbook Swap right after an attack. It fits between two attacks,"
			+ " so it never takes an attack's place. Cosmetic only. 0 turns it off.",
		section = EFFECTS_SECTION,
		position = 2
	)
	default int swapChance()
	{
		return 10;
	}

	@ConfigItem(
		keyName = OUTFITS_KEY,
		name = "",
		description = "",
		hidden = true
	)
	default String outfits()
	{
		return "";
	}

	@ConfigItem(
		keyName = PANEL_SHOWN_KEY,
		name = "",
		description = "",
		hidden = true
	)
	default boolean panelShown()
	{
		return false;
	}

	@ConfigItem(
		keyName = SPELLS_CLEARED_KEY,
		name = "",
		description = "",
		hidden = true
	)
	default boolean spellsCleared()
	{
		return false;
	}
}

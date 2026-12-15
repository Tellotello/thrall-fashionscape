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

import com.google.gson.Gson;
import com.thrallfashionscape.clothes.Garment;
import com.thrallfashionscape.fit.Slot;
import java.util.Arrays;
import net.runelite.api.gameval.ItemID;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class OutfitStoreTest
{
	private final Gson gson = new Gson();

	@Test
	public void startsWithMaxPresets()
	{
		OutfitStore store = new OutfitStore();
		for (ThrallType type : ThrallType.values())
		{
			assertEquals(Preset.MAX, store.getPreset(type));
			assertEquals(Preset.MAX.outfitFor(type), store.getOutfit(type));
		}
		assertEquals(ItemID.TWISTED_BOW, store.getOutfit(ThrallType.SKELETAL).get(Slot.WEAPON));
	}

	@Test
	public void changesBecomeCustomAndMatchingPresetsAreNamed()
	{
		OutfitStore store = new OutfitStore();
		store.setItem(ThrallType.ZOMBIFIED, Slot.HEAD, ItemID.RED_PARTYHAT);
		assertEquals(Preset.CUSTOM, store.getPreset(ThrallType.ZOMBIFIED));
		store.setItem(ThrallType.ZOMBIFIED, Slot.HEAD, ItemID.TORVA_HELM);
		assertEquals(Preset.MAX, store.getPreset(ThrallType.ZOMBIFIED));

		store.choosePreset(ThrallType.GHOSTLY, Preset.NONE);
		assertTrue(store.getOutfit(ThrallType.GHOSTLY).isBare());
		assertEquals(Preset.NONE, store.getPreset(ThrallType.GHOSTLY));
	}

	@Test
	public void clothesAreSavedAndComeOffAgain()
	{
		OutfitStore store = new OutfitStore();
		String without = store.toJson(gson);
		assertFalse("nothing about clothes until some are worn", without.contains("headwear") || without.contains("top"));

		store.wear(ThrallType.SKELETAL, Garment.Kind.TOP, Garment.JERSEY_BRYANT_24);
		store.wear(ThrallType.SKELETAL, Garment.Kind.FEET, Garment.HIGH_TOPS);
		assertEquals(Preset.CUSTOM, store.getPreset(ThrallType.SKELETAL));

		OutfitStore loaded = new OutfitStore();
		loaded.load(gson, store.toJson(gson));
		assertEquals(store.getOutfit(ThrallType.SKELETAL), loaded.getOutfit(ThrallType.SKELETAL));
		assertEquals(Arrays.asList(Garment.JERSEY_BRYANT_24, Garment.HIGH_TOPS),
			loaded.getOutfit(ThrallType.SKELETAL).getClothes());

		loaded.wear(ThrallType.SKELETAL, Garment.Kind.TOP, null);
		loaded.wear(ThrallType.SKELETAL, Garment.Kind.FEET, null);
		assertEquals(Preset.MAX, loaded.getPreset(ThrallType.SKELETAL));
	}

	@Test
	public void clothesAloneAreAnOutfitAndUnknownOnesAreLeftOut()
	{
		OutfitStore store = new OutfitStore();
		store.choosePreset(ThrallType.ZOMBIFIED, Preset.NONE);
		store.wear(ThrallType.ZOMBIFIED, Garment.Kind.HEAD, Garment.CAP_NAVY);
		assertFalse(store.getOutfit(ThrallType.ZOMBIFIED).isBare());

		OutfitStore loaded = new OutfitStore();
		loaded.load(gson, store.toJson(gson).replace("CAP_NAVY", "CAP_FROM_THE_FUTURE"));
		assertTrue(loaded.getOutfit(ThrallType.ZOMBIFIED).isBare());
	}

	@Test
	public void presetsComeWithoutASpell()
	{
		for (Preset preset : new Preset[]{Preset.MAX, Preset.MID})
		{
			for (ThrallType type : ThrallType.values())
			{
				assertEquals(SignatureSpell.NONE, preset.outfitFor(type).getSpell());
			}
		}
	}

	@Test
	public void clearingSpellsKeepsTheGearAndNamesThePresetAgain()
	{
		OutfitStore store = new OutfitStore();
		store.setSpell(ThrallType.SKELETAL, SignatureSpell.DEATH_CHARGE);
		store.setItem(ThrallType.GHOSTLY, Slot.HEAD, ItemID.RED_PARTYHAT);
		store.setSpell(ThrallType.GHOSTLY, SignatureSpell.VENGEANCE);
		assertEquals(Preset.CUSTOM, store.getPreset(ThrallType.SKELETAL));

		assertTrue(store.clearSpells());
		for (ThrallType type : ThrallType.values())
		{
			assertEquals(SignatureSpell.NONE, store.getOutfit(type).getSpell());
		}
		assertEquals(Preset.MAX, store.getPreset(ThrallType.SKELETAL));
		assertEquals(Preset.CUSTOM, store.getPreset(ThrallType.GHOSTLY));
		assertEquals(ItemID.RED_PARTYHAT, store.getOutfit(ThrallType.GHOSTLY).get(Slot.HEAD));
		assertFalse(store.clearSpells());
	}

	@Test
	public void savesAndLoads()
	{
		OutfitStore store = new OutfitStore();
		store.setItem(ThrallType.SKELETAL, Slot.CAPE, ItemID.INFERNAL_CAPE);
		store.setSpell(ThrallType.SKELETAL, SignatureSpell.SHADOW_VEIL);
		store.setSpecWeapon(ThrallType.SKELETAL, Outfit.NONE);
		String json = store.toJson(gson);

		OutfitStore loaded = new OutfitStore();
		loaded.load(gson, json);
		assertEquals(store.getOutfit(ThrallType.SKELETAL), loaded.getOutfit(ThrallType.SKELETAL));
		assertEquals(Preset.CUSTOM, loaded.getPreset(ThrallType.SKELETAL));
		assertEquals(SignatureSpell.SHADOW_VEIL, loaded.getOutfit(ThrallType.SKELETAL).getSpell());
	}

	@Test
	public void aSavedPresetGetsThePresetsGearAsItIsNow()
	{
		// Saved when Max came with a blowpipe; Max now comes with a zaryte crossbow
		Outfit oldMax = Preset.MAX.outfitFor(ThrallType.SKELETAL);
		oldMax.setSpecWeapon(ItemID.TOXIC_BLOWPIPE_LOADED);
		Outfit custom = Preset.MAX.outfitFor(ThrallType.GHOSTLY);
		custom.setSpecWeapon(ItemID.TOXIC_BLOWPIPE_LOADED);
		OutfitStore.Saved saved = new OutfitStore.Saved();
		saved.types = new java.util.HashMap<>();
		saved.types.put("SKELETAL", new OutfitStore.Entry(Preset.MAX, oldMax));
		saved.types.put("GHOSTLY", new OutfitStore.Entry(Preset.CUSTOM, custom));

		OutfitStore store = new OutfitStore();
		store.load(gson, gson.toJson(saved));
		assertEquals(Preset.MAX, store.getPreset(ThrallType.SKELETAL));
		assertEquals(ItemID.ZARYTE_XBOW, store.getOutfit(ThrallType.SKELETAL).getSpecWeapon());
		assertEquals(Preset.CUSTOM, store.getPreset(ThrallType.GHOSTLY));
		assertEquals(ItemID.TOXIC_BLOWPIPE_LOADED, store.getOutfit(ThrallType.GHOSTLY).getSpecWeapon());
	}

	@Test
	public void badSettingsFallBackToDefaults()
	{
		OutfitStore store = new OutfitStore();
		store.load(gson, "{not json");
		assertEquals(Preset.MAX, store.getPreset(ThrallType.GHOSTLY));
		store.load(gson, "{\"types\":{\"GHOSTLY\":{\"preset\":\"MID\"}}}");
		assertEquals(Preset.MAX, store.getPreset(ThrallType.GHOSTLY));
	}

	@Test
	public void outfitsAreCopies()
	{
		OutfitStore store = new OutfitStore();
		store.getOutfit(ThrallType.ZOMBIFIED).set(Slot.HEAD, Outfit.NONE);
		assertEquals(ItemID.TORVA_HELM, store.getOutfit(ThrallType.ZOMBIFIED).get(Slot.HEAD));
	}
}

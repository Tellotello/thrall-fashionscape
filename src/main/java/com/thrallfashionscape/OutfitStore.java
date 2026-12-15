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
import com.google.gson.JsonParseException;
import com.thrallfashionscape.clothes.Garment;
import com.thrallfashionscape.fit.Slot;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/**
 * Each thrall type's outfit and the preset it came from. Used from the client thread and the panel, so every
 * method is synchronized and hands out copies.
 */
@Slf4j
public final class OutfitStore
{
	/** The preset a type starts with before the user changes anything. */
	static final Preset DEFAULT_PRESET = Preset.MAX;

	/** The saved form: outfits by thrall type name. */
	static final class Saved
	{
		Map<String, Entry> types;
	}

	static final class Entry
	{
		Preset preset;
		Outfit outfit;

		Entry(Preset preset, Outfit outfit)
		{
			this.preset = preset;
			this.outfit = outfit;
		}
	}

	private final Map<ThrallType, Entry> entries = new EnumMap<>(ThrallType.class);

	public OutfitStore()
	{
		resetMissing();
	}

	/**
	 * Replaces everything with the saved JSON; types missing from it get the default preset. An outfit saved as a
	 * preset gets that preset's gear as it is now, so changes to a preset reach everyone using it.
	 */
	public synchronized void load(Gson gson, String json)
	{
		entries.clear();
		if (json != null && !json.isEmpty())
		{
			try
			{
				Saved saved = gson.fromJson(json, Saved.class);
				if (saved != null && saved.types != null)
				{
					for (ThrallType type : ThrallType.values())
					{
						Entry entry = saved.types.get(type.name());
						if (entry != null && entry.outfit != null)
						{
							Preset preset = entry.preset == null ? Preset.CUSTOM : entry.preset;
							Outfit current = preset.outfitFor(type);
							entries.put(type, new Entry(preset, current != null ? current : entry.outfit));
						}
					}
				}
			}
			catch (JsonParseException e)
			{
				log.debug("Couldn't read saved outfits, using the defaults", e);
			}
		}
		resetMissing();
	}

	public synchronized String toJson(Gson gson)
	{
		Saved saved = new Saved();
		saved.types = new LinkedHashMap<>();
		for (Map.Entry<ThrallType, Entry> e : entries.entrySet())
		{
			saved.types.put(e.getKey().name(), e.getValue());
		}
		return gson.toJson(saved);
	}

	public synchronized Outfit getOutfit(ThrallType type)
	{
		return entries.get(type).outfit.copy();
	}

	public synchronized Preset getPreset(ThrallType type)
	{
		return entries.get(type).preset;
	}

	public synchronized void choosePreset(ThrallType type, Preset preset)
	{
		Outfit outfit = preset.outfitFor(type);
		if (outfit != null)
		{
			entries.put(type, new Entry(preset, outfit));
		}
	}

	public synchronized void setItem(ThrallType type, Slot slot, int itemId)
	{
		Outfit outfit = entries.get(type).outfit.copy();
		outfit.set(slot, itemId);
		update(type, outfit);
	}

	public synchronized void setSpecWeapon(ThrallType type, int itemId)
	{
		Outfit outfit = entries.get(type).outfit.copy();
		outfit.setSpecWeapon(itemId);
		update(type, outfit);
	}

	public synchronized void setSpell(ThrallType type, SignatureSpell spell)
	{
		Outfit outfit = entries.get(type).outfit.copy();
		outfit.setSpell(spell);
		update(type, outfit);
	}

	/**
	 * @param garment a piece of this kind, or null to take it off
	 */
	public synchronized void wear(ThrallType type, Garment.Kind kind, Garment garment)
	{
		Outfit outfit = entries.get(type).outfit.copy();
		outfit.wear(kind, garment);
		update(type, outfit);
	}

	/**
	 * Takes every outfit's signature spell off, naming the preset each then matches.
	 *
	 * @return true if any outfit had one
	 */
	public synchronized boolean clearSpells()
	{
		boolean changed = false;
		for (ThrallType type : ThrallType.values())
		{
			Outfit outfit = entries.get(type).outfit;
			if (outfit.getSpell() != SignatureSpell.NONE)
			{
				Outfit cleared = outfit.copy();
				cleared.setSpell(SignatureSpell.NONE);
				update(type, cleared);
				changed = true;
			}
		}
		return changed;
	}

	/** Stores a changed outfit, naming the preset it matches, if any. */
	private void update(ThrallType type, Outfit outfit)
	{
		Preset matched = Preset.CUSTOM;
		for (Preset preset : Preset.values())
		{
			if (outfit.equals(preset.outfitFor(type)))
			{
				matched = preset;
				break;
			}
		}
		entries.put(type, new Entry(matched, outfit));
	}

	private void resetMissing()
	{
		for (ThrallType type : ThrallType.values())
		{
			entries.computeIfAbsent(type, t -> new Entry(DEFAULT_PRESET, DEFAULT_PRESET.outfitFor(t)));
		}
	}
}

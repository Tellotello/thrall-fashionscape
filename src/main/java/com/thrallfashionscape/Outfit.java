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

import com.thrallfashionscape.clothes.Garment;
import com.thrallfashionscape.fit.Slot;
import java.util.ArrayList;
import java.util.List;
import lombok.EqualsAndHashCode;

/**
 * What one thrall type wears: an item per slot (-1 for none), a weapon for cosmetic specs, a signature spell, and
 * real-life clothes if any.
 * Stored as JSON in the plugin's settings.
 */
@EqualsAndHashCode
public final class Outfit
{
	public static final int NONE = -1;

	private int head = NONE;
	private int cape = NONE;
	private int neck = NONE;
	private int weapon = NONE;
	private int shield = NONE;
	private int specWeapon = NONE;
	private SignatureSpell spell = SignatureSpell.NONE;
	// Clothes, null for none
	private Garment headwear;
	private Garment top;
	private Garment bottoms;
	private Garment shoes;

	public Outfit()
	{
	}

	Outfit(int head, int cape, int neck, int weapon, int shield, int specWeapon, SignatureSpell spell)
	{
		this.head = head;
		this.cape = cape;
		this.neck = neck;
		this.weapon = weapon;
		this.shield = shield;
		this.specWeapon = specWeapon;
		this.spell = spell;
	}

	public Outfit copy()
	{
		Outfit copy = new Outfit(head, cape, neck, weapon, shield, specWeapon, getSpell());
		for (Garment garment : getClothes())
		{
			copy.wear(garment.getKind(), garment);
		}
		return copy;
	}

	public int get(Slot slot)
	{
		switch (slot)
		{
			case HEAD:
				return head;
			case CAPE:
				return cape;
			case NECK:
				return neck;
			case WEAPON:
				return weapon;
			case SHIELD:
				return shield;
			default:
				return NONE;
		}
	}

	public void set(Slot slot, int itemId)
	{
		switch (slot)
		{
			case HEAD:
				head = itemId;
				break;
			case CAPE:
				cape = itemId;
				break;
			case NECK:
				neck = itemId;
				break;
			case WEAPON:
				weapon = itemId;
				break;
			case SHIELD:
				shield = itemId;
				break;
		}
	}

	public int getSpecWeapon()
	{
		return specWeapon;
	}

	public void setSpecWeapon(int itemId)
	{
		specWeapon = itemId;
	}

	public SignatureSpell getSpell()
	{
		// Older or hand-edited settings may lack it
		return spell == null ? SignatureSpell.NONE : spell;
	}

	public void setSpell(SignatureSpell spell)
	{
		this.spell = spell == null ? SignatureSpell.NONE : spell;
	}

	public Garment getGarment(Garment.Kind kind)
	{
		switch (kind)
		{
			case HEAD:
				return headwear;
			case TOP:
				return top;
			case LEGS:
				return bottoms;
			case FEET:
				return shoes;
			default:
				return null;
		}
	}

	/**
	 * @param garment a piece of this kind, or null to take it off
	 */
	public void wear(Garment.Kind kind, Garment garment)
	{
		switch (kind)
		{
			case HEAD:
				headwear = garment;
				break;
			case TOP:
				top = garment;
				break;
			case LEGS:
				bottoms = garment;
				break;
			case FEET:
				shoes = garment;
				break;
		}
	}

	/** The clothes worn, if any. */
	public List<Garment> getClothes()
	{
		List<Garment> clothes = new ArrayList<>();
		for (Garment.Kind kind : Garment.Kind.values())
		{
			if (getGarment(kind) != null)
			{
				clothes.add(getGarment(kind));
			}
		}
		return clothes;
	}

	/** True if nothing is worn, so the thrall is drawn as normal. */
	public boolean isBare()
	{
		for (Slot slot : Slot.values())
		{
			if (get(slot) != NONE)
			{
				return false;
			}
		}
		return getClothes().isEmpty();
	}
}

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

package com.thrallfashionscape.clothes;

import com.thrallfashionscape.fit.Slot;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/**
 * Real-life clothes a thrall can wear. An extra that isn't advertised: the panel's item search finds them by words
 * that no game item has in its name, typed in full. Saved by constant name, so never rename one.
 */
public enum Garment
{
	CAP_NEW_YORK(Kind.HEAD, "New York cap", "new york,nyc,mets",
		(b, c, kit) -> new Headwear(b, c).cap(Headwear.NEW_YORK, 0x12388A, 0xF26A1B, 0x12388A)),
	CAP_NAVY(Kind.HEAD, "Navy New York cap", "new york,nyc",
		(b, c, kit) -> new Headwear(b, c).cap(Headwear.NEW_YORK, 0x141E3C, 0xF4F4F4, 0x141E3C)),
	CAP_BLACK(Kind.HEAD, "Black New York cap", "new york,nyc,mets",
		(b, c, kit) -> new Headwear(b, c).cap(Headwear.NEW_YORK, 0x1E1E1E, 0xF26A1B, 0x12388A)),
	HEADBAND_WHITE(Kind.HEAD, "White headband", "lebron,james,basketball,nba",
		(b, c, kit) -> new Headwear(b, c).headband(0xF4F4F4)),
	HEADBAND_BLACK(Kind.HEAD, "Black headband", "lebron,james,basketball,nba",
		(b, c, kit) -> new Headwear(b, c).headband(0x1E1E1E)),

	JERSEY_BRYANT_24(Kit.LOS_ANGELES, "24", "BRYANT", "LA", "Bryant 24 jersey", "kobe,bryant,mamba,lakers"),
	JERSEY_BRYANT_8(Kit.LOS_ANGELES_GOLD, "8", "BRYANT", "LA", "Bryant 8 jersey", "kobe,bryant,mamba,lakers"),
	JERSEY_ADEBAYO_83(Kit.MIAMI, "83", "ADEBAYO", "MIAMI", "Adebayo 83 jersey", "bam,adebayo,miami"),
	JERSEY_JAMES_23(Kit.CLEVELAND, "23", "JAMES", "CLE", "James 23 jersey, Cleveland", "lebron,james,cavs"),
	JERSEY_JAMES_6(Kit.MIAMI_WHITE, "6", "JAMES", "MIAMI", "James 6 jersey, Miami", "lebron,james,miami"),
	JERSEY_JAMES_LA(Kit.LOS_ANGELES_GOLD, "23", "JAMES", "LA", "James 23 jersey, LA", "lebron,james,lakers"),
	JERSEY_JORDAN_23(Kit.CHICAGO, "23", "JORDAN", "CHI", "Jordan 23 jersey", "jordan,chicago"),
	JERSEY_EWING_33(Kit.NEW_YORK, "33", "EWING", "NY", "Ewing 33 jersey", "ewing,knicks,new york,nyc"),
	JERSEY_BRUNSON_11(Kit.NEW_YORK_WHITE, "11", "BRUNSON", "NY", "Brunson 11 jersey", "brunson,knicks,new york,nyc"),

	HOODIE_NEW_YORK(Kind.TOP, "New York hoodie", "hoodie,new york,nyc,mets",
		(b, c, kit) -> new Tops(b, c).hoodie(Tops.NEW_YORK, "NEW YORK", Kit.NEW_YORK)),
	HOODIE_BLACK(Kind.TOP, "Black New York hoodie", "hoodie,new york,nyc",
		(b, c, kit) -> new Tops(b, c).hoodie(Tops.NEW_YORK, "NEW YORK", Kit.BLACK)),
	TEE_NEW_YORK(Kind.TOP, "New York T-shirt", "t-shirt,tshirt,new york,nyc,mets",
		(b, c, kit) -> new Tops(b, c).tee(Tops.NEW_YORK, "NEW YORK", Kit.NEW_YORK)),
	TEE_WHITE(Kind.TOP, "White New York T-shirt", "t-shirt,tshirt,new york,nyc,mets",
		(b, c, kit) -> new Tops(b, c).tee(Tops.NEW_YORK, "NEW YORK", Kit.NEW_YORK_WHITE)),
	PUFFER_BLACK(Kind.TOP, "Black puffer jacket", "puffer,new york,nyc",
		(b, c, kit) -> new Tops(b, c).puffer(Kit.BLACK)),
	PUFFER_NEW_YORK(Kind.TOP, "Blue puffer jacket", "puffer,new york,nyc,mets",
		(b, c, kit) -> new Tops(b, c).puffer(Kit.NEW_YORK)),

	JEANS_BLUE(Kind.LEGS, "Blue jeans", "jeans,denim,new york,nyc,mets",
		(b, c, kit) -> new Bottoms(b, c).trousers(0x2F4A78, 0x5474A4, 0x8CA4C8)),
	JEANS_BLACK(Kind.LEGS, "Black jeans", "jeans,denim,new york,nyc",
		(b, c, kit) -> new Bottoms(b, c).trousers(0x26262C, 0x3C3C44, 0x4A4A54)),
	JOGGERS_GREY(Kind.LEGS, "Grey joggers", "joggers,sweatpants,new york,nyc",
		(b, c, kit) -> new Bottoms(b, c).trousers(0x8C8C8C, 0x8C8C8C, 0x727272)),
	// These two take on the colours of the jersey worn with them
	SHORTS(Kind.LEGS, "Basketball shorts",
		"basketball,nba,jersey,kobe,bryant,mamba,bam,adebayo,lebron,james,jordan",
		(b, c, kit) -> new Bottoms(b, c).shorts(kit)),

	BOOTS_WHEAT(Kind.FEET, "Wheat boots", "timbs,timberland,timberlands,timberlakes,new york,nyc,mets",
		(b, c, kit) -> new Bottoms(b, c).boots(0xC58A45, 0x5A3A1E, 0x4A3020)),
	BOOTS_BLACK(Kind.FEET, "Black boots", "timbs,timberland,timberlands,timberlakes,new york,nyc",
		(b, c, kit) -> new Bottoms(b, c).boots(0x2A2A2A, 0x181818, 0x484848)),
	HIGH_TOPS(Kind.FEET, "High-tops",
		"basketball,nba,sneakers,jersey,kobe,bryant,mamba,bam,adebayo,lebron,james,jordan",
		(b, c, kit) -> new Bottoms(b, c).highTops(kit));

	/** Where a piece is worn: one of each at a time. */
	public enum Kind
	{
		HEAD("Headwear"),
		TOP("Top"),
		LEGS("Bottoms"),
		FEET("Shoes");

		private final String displayName;

		Kind(String displayName)
		{
			this.displayName = displayName;
		}

		public String getDisplayName()
		{
			return displayName;
		}
	}

	private interface Pattern
	{
		/** @param kit the colours of the jersey or shirt worn with it */
		void sew(Body body, Cloth cloth, Kit kit);
	}

	/** Every piece, to see the whole wardrobe. */
	private static final String EVERYTHING = "drip";

	private final Kind kind;
	private final String displayName;
	private final String[] words;
	private final Pattern pattern;
	/** The colours matching pieces take on; null for pieces that don't set any. */
	private final Kit kit;

	Garment(Kind kind, String displayName, String words, Pattern pattern)
	{
		this(kind, displayName, words, pattern, null);
	}

	/** A basketball jersey. */
	Garment(Kit kit, String number, String name, String city, String displayName, String words)
	{
		this(Kind.TOP, displayName, words + ",jersey,basketball,nba",
			(b, c, k) -> new Tops(b, c).jersey(number, name, city, kit), kit);
	}

	Garment(Kind kind, String displayName, String words, Pattern pattern, Kit kit)
	{
		this.kind = kind;
		this.displayName = displayName;
		this.words = words.split(",");
		this.pattern = pattern;
		this.kit = kit;
	}

	public Kind getKind()
	{
		return kind;
	}

	public String getDisplayName()
	{
		return displayName;
	}

	/** Whether it hides what is worn in a slot: a shirt would cut through a cape and an amulet. */
	public boolean covers(Slot slot)
	{
		return kind == Kind.HEAD ? slot == Slot.HEAD
			: kind == Kind.TOP && (slot == Slot.CAPE || slot == Slot.NECK);
	}

	/** Whether the thrall's own hat comes off for it. */
	public boolean coversHair()
	{
		return this == CAP_NEW_YORK || this == CAP_NAVY || this == CAP_BLACK;
	}

	/** Whether a thrall with this body can wear it. */
	public boolean fits(Body body)
	{
		return body.hasLegs() || kind == Kind.HEAD || kind == Kind.TOP;
	}

	/** The pieces for this body that a search finds, if it is one of their words. */
	public static List<Garment> search(String query, Body body)
	{
		String q = query.trim().toLowerCase(Locale.ROOT);
		List<Garment> found = new ArrayList<>();
		for (Garment garment : values())
		{
			if (garment.fits(body) && (q.equals(EVERYTHING) || Arrays.asList(garment.words).contains(q)))
			{
				found.add(garment);
			}
		}
		return found;
	}

	/** Sews clothes onto a body, skipping any that don't fit it. */
	public static Cloth sew(Collection<Garment> garments, Body body)
	{
		Kit kit = Kit.NEW_YORK;
		for (Garment garment : garments)
		{
			kit = garment.kit == null ? kit : garment.kit;
		}
		Cloth cloth = new Cloth();
		for (Garment garment : garments)
		{
			if (garment.fits(body))
			{
				garment.pattern.sew(body, cloth, kit);
			}
		}
		return cloth;
	}
}

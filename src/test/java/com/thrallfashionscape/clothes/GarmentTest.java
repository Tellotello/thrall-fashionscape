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
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.runelite.api.JagexColor;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class GarmentTest
{
	private static final Body[] BODIES = {Body.SKELETON, Body.ZOMBIE, Body.GHOST};
	/** The anchors every rig has, which limbs come after. */
	private static final int RIG_ANCHORS = 4;

	@Test
	public void everyPieceSewsOntoEveryBodyItFits()
	{
		for (Body body : BODIES)
		{
			for (Garment garment : Garment.values())
			{
				Cloth cloth = Garment.sew(Collections.singletonList(garment), body);
				String piece = garment + (body.hasLegs() ? "" : " on the ghost");
				if (!garment.fits(body))
				{
					assertEquals(piece, 0, cloth.getFaceCount());
					continue;
				}
				assertTrue(piece + " is empty", cloth.getFaceCount() > 0);
				for (int f = 0; f < cloth.getFaceCount(); f++)
				{
					for (int c = 0; c < 3; c++)
					{
						int bone = cloth.getCorner(f, c)[3];
						assertTrue(piece + " hangs from bone " + bone,
							bone >= 0 && bone < RIG_ANCHORS + body.getLimbs().length);
					}
					assertFalse(piece + " has a face without area", isFlat(cloth, f));
					assertTrue(piece + " priority", cloth.getPriority(f) <= Cloth.BODY);
				}
			}
		}
	}

	@Test
	public void aWholeOutfitStaysSmall()
	{
		// Faces all pass through the game's sorter every frame
		for (Body body : BODIES)
		{
			Cloth cloth = Garment.sew(Arrays.asList(Garment.CAP_NEW_YORK, Garment.PUFFER_BLACK, Garment.JEANS_BLUE,
				Garment.BOOTS_WHEAT), body);
			assertTrue(cloth.getFaceCount() + " faces", cloth.getFaceCount() < 2000);
		}
	}

	@Test
	public void clothesHideTheBodyInsideThem()
	{
		for (Body body : BODIES)
		{
			Cloth cloth = Garment.sew(Collections.singletonList(Garment.HOODIE_BLACK), body);
			float middle = (body.shirt.hem + body.shirt.armpit) / 2;
			assertTrue(cloth.hides(0, middle, body.shirt.middleZ));
			assertFalse("the ground circle", cloth.hides(0, 1, 0));
			assertFalse("what it holds", cloth.hides(150, middle, body.shirt.middleZ));
		}
	}

	@Test
	public void searchedByTheirOwnWordsOnly()
	{
		assertEquals(Arrays.asList(Garment.JERSEY_BRYANT_24, Garment.JERSEY_BRYANT_8, Garment.SHORTS, Garment.HIGH_TOPS),
			Garment.search(" Kobe ", Body.SKELETON));
		// No legs, so no shorts or shoes
		assertEquals(Arrays.asList(Garment.JERSEY_BRYANT_24, Garment.JERSEY_BRYANT_8),
			Garment.search("kobe", Body.GHOST));
		assertTrue(Garment.search("mets", Body.ZOMBIE).contains(Garment.CAP_NEW_YORK));
		assertTrue(Garment.search("timbs", Body.ZOMBIE).contains(Garment.BOOTS_WHEAT));
		assertEquals(Garment.values().length, Garment.search("drip", Body.ZOMBIE).size());

		for (String usual : new String[]{"", "h", "hood", "boots", "cap", "cape", "black", "new", "basket", "chic", "jer",
			"mj", "tee", "helm", "james'", "short"})
		{
			assertTrue(usual, Garment.search(usual, Body.ZOMBIE).isEmpty());
		}
	}

	@Test
	public void shortsTakeTheJerseysColours()
	{
		List<Garment> matching = Arrays.asList(Garment.JERSEY_JORDAN_23, Garment.SHORTS);
		assertTrue(colours(matching).contains(colour(Kit.CHICAGO.cloth)));
		assertFalse(colours(matching).contains(colour(Kit.NEW_YORK.cloth)));
		assertTrue(colours(Collections.singletonList(Garment.SHORTS)).contains(colour(Kit.NEW_YORK.cloth)));
	}

	@Test
	public void longNamesFitOnNarrowShirts()
	{
		for (Body body : BODIES)
		{
			int columns = body.shirt.halfWidth;
			for (String name : new String[]{"BRYANT", "ADEBAYO", "JAMES", "JORDAN", "EWING", "BRUNSON"})
			{
				String line = Tops.fitted(name, columns);
				assertTrue(name + " is " + Canvas.width(line) + " wide on " + columns, Canvas.width(line) <= columns - 2);
			}
		}
		assertEquals("BRUNSON", Tops.fitted("BRUNSON", Body.SKELETON.shirt.halfWidth));
	}

	@Test
	public void aTopCoversTheCapeAndAmulet()
	{
		assertTrue(Garment.HOODIE_BLACK.covers(Slot.CAPE));
		assertTrue(Garment.JERSEY_EWING_33.covers(Slot.NECK));
		assertFalse(Garment.HOODIE_BLACK.covers(Slot.HEAD));
		assertFalse(Garment.HOODIE_BLACK.covers(Slot.WEAPON));
		assertTrue(Garment.CAP_NAVY.covers(Slot.HEAD));
		assertFalse(Garment.JEANS_BLUE.covers(Slot.CAPE));
		assertTrue(Garment.CAP_NAVY.coversHair());
		assertFalse(Garment.HEADBAND_WHITE.coversHair());
	}

	private static Set<Short> colours(List<Garment> garments)
	{
		Cloth cloth = Garment.sew(garments, Body.SKELETON);
		Set<Short> colours = new HashSet<>();
		for (int f = 0; f < cloth.getFaceCount(); f++)
		{
			colours.add(cloth.getColour(f));
		}
		return colours;
	}

	private static short colour(int rgb)
	{
		return JagexColor.rgbToHSL(rgb, 1.0d);
	}

	private static boolean isFlat(Cloth cloth, int face)
	{
		int[] a = cloth.getCorner(face, 0), b = cloth.getCorner(face, 1), c = cloth.getCorner(face, 2);
		int ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2], vx = c[0] - a[0], vy = c[1] - a[1], vz = c[2] - a[2];
		return uy * vz - uz * vy == 0 && uz * vx - ux * vz == 0 && ux * vy - uy * vx == 0;
	}
}

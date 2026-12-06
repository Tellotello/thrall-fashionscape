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

package com.thrallfashionscape.cache;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/**
 * Small hand-made definitions. The decoders were also checked against RuneLite's own on every item and graphic in
 * the game cache with the local dev tools.
 */
public class DecoderTest
{
	private final ByteArrayOutputStream out = new ByteArrayOutputStream();

	private DecoderTest b(int... bytes)
	{
		for (int v : bytes)
		{
			out.write(v);
		}
		return this;
	}

	private DecoderTest s(int v)
	{
		return b(v >> 8 & 0xFF, v & 0xFF);
	}

	private DecoderTest i(int v)
	{
		return b(v >>> 24, v >> 16 & 0xFF, v >> 8 & 0xFF, v & 0xFF);
	}

	private DecoderTest str(String text)
	{
		byte[] bytes = text.getBytes(StandardCharsets.ISO_8859_1);
		out.write(bytes, 0, bytes.length);
		return b(0);
	}

	@Test
	public void decodesAWornItem()
	{
		b(2).str("Torva full helm")
			.b(13, 0).b(14, 8).b(27, 11)
			.b(23).s(49446).b(6)
			.b(40, 1).s(100).s(200)
			.b(30).str("Take")
			.b(249, 2, 0).b(0, 0, 1).i(5).b(1).b(0, 0, 2).str("x")
			.b(45).i(70000).b(0)
			.b(0);
		ItemWear item = ItemWearDecoder.decode(26382, out.toByteArray());
		assertTrue(item.isComplete());
		assertEquals("Torva full helm", item.getName());
		assertEquals(0, item.getWearPos1());
		assertTrue(item.coversHair());
		assertFalse(item.isTwoHanded());
		assertEquals(70000, item.getMaleModel0());
		assertEquals(0, item.getMaleOffset());
		assertArrayEquals(new int[]{70000}, item.getMaleModels());
		assertArrayEquals(new short[]{100}, item.getColorFind());
		assertArrayEquals(new short[]{200}, item.getColorReplace());
	}

	@Test
	public void twoHandedWeapon()
	{
		b(13, 3).b(14, 5).b(23).s(1000).b(0).b(24).s(1001).b(0);
		ItemWear item = ItemWearDecoder.decode(1, out.toByteArray());
		assertTrue(item.isTwoHanded());
		assertArrayEquals(new int[]{1000, 1001}, item.getMaleModels());
	}

	@Test
	public void unknownOpcodeStopsButKeepsWhatWasRead()
	{
		b(13, 1).b(23).s(5).b(0).b(254, 1, 2, 3).b(0);
		ItemWear item = ItemWearDecoder.decode(1, out.toByteArray());
		assertFalse(item.isComplete());
		assertEquals(1, item.getWearPos1());
		assertEquals(5, item.getMaleModel0());
	}

	@Test
	public void truncatedDataIsIncomplete()
	{
		b(23, 1);
		assertFalse(ItemWearDecoder.decode(1, out.toByteArray()).isComplete());
	}

	@Test
	public void decodesAGraphic()
	{
		b(1).s(29207).b(2).s(7513).b(4).s(64).b(6).s(90).b(7, 30).b(9).str("claws").b(40, 1).s(1).s(2).b(0);
		SpotAnim def = SpotAnimDecoder.decode(1171, out.toByteArray());
		assertTrue(def.isComplete());
		assertEquals(29207, def.getModelId());
		assertEquals(7513, def.getAnimationId());
		assertEquals(64, def.getResizeX());
		assertEquals(128, def.getResizeY());
		assertEquals(90, def.getRotation());
		assertEquals(30, def.getAmbient());
		assertArrayEquals(new short[]{1}, def.getColorFind());
	}
}

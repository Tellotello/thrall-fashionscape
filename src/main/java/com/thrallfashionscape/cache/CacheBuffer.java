/*
 * Copyright (c) 2026, T
 * Copyright (c) 2016-2017, Adam <Adam@sigterm.info>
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

/**
 * Reads the game's definition encoding. Adapted from RuneLite's cache module
 * ({@code net.runelite.cache.io.InputStream}), BSD-2, Copyright (c) 2016-2017, Adam.
 */
final class CacheBuffer
{
	private static final char[] CHARACTERS = {
		'\u20ac', '\u0000', '\u201a', '\u0192', '\u201e', '\u2026',
		'\u2020', '\u2021', '\u02c6', '\u2030', '\u0160', '\u2039',
		'\u0152', '\u0000', '\u017d', '\u0000', '\u0000', '\u2018',
		'\u2019', '\u201c', '\u201d', '\u2022', '\u2013', '\u2014',
		'\u02dc', '\u2122', '\u0161', '\u203a', '\u0153', '\u0000',
		'\u017e', '\u0178'
	};

	private final byte[] data;
	private int position;

	CacheBuffer(byte[] data)
	{
		this.data = data;
	}

	boolean hasRemaining()
	{
		return position < data.length;
	}

	int readUnsignedByte()
	{
		return data[position++] & 0xFF;
	}

	byte readByte()
	{
		return data[position++];
	}

	int readUnsignedShort()
	{
		return readUnsignedByte() << 8 | readUnsignedByte();
	}

	short readShort()
	{
		return (short) readUnsignedShort();
	}

	int readUnsigned24BitInt()
	{
		return readUnsignedByte() << 16 | readUnsignedByte() << 8 | readUnsignedByte();
	}

	int readInt()
	{
		return readUnsignedByte() << 24 | readUnsignedByte() << 16 | readUnsignedByte() << 8 | readUnsignedByte();
	}

	void skip(int bytes)
	{
		position += bytes;
	}

	String readString()
	{
		StringBuilder sb = new StringBuilder();
		for (;;)
		{
			int ch = readUnsignedByte();
			if (ch == 0)
			{
				break;
			}
			if (ch >= 128 && ch < 160)
			{
				char mapped = CHARACTERS[ch - 128];
				ch = mapped == 0 ? '?' : mapped;
			}
			sb.append((char) ch);
		}
		return sb.toString();
	}

	/** Skips an item's or NPC's parameter table. */
	void skipParams()
	{
		int size = readUnsignedByte();
		for (int i = 0; i < size; i++)
		{
			boolean isString = readUnsignedByte() == 1;
			readUnsigned24BitInt();
			if (isString)
			{
				readString();
			}
			else
			{
				readInt();
			}
		}
	}
}

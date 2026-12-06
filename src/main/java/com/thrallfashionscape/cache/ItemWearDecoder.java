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
 * Decodes the worn-appearance part of an item definition from the game cache. The opcode table is adapted from
 * RuneLite's cache module ({@code net.runelite.cache.definitions.loaders.ItemLoader}), BSD-2, Copyright (c)
 * 2016-2017, Adam. Fields this plugin doesn't use are read and dropped.
 */
public final class ItemWearDecoder
{
	private ItemWearDecoder()
	{
	}

	/**
	 * @return the decoded item; never null. Check {@link ItemWear#isComplete()} after a game update.
	 */
	public static ItemWear decode(int itemId, byte[] data)
	{
		ItemWear item = new ItemWear(itemId);
		CacheBuffer in = new CacheBuffer(data);
		try
		{
			while (in.hasRemaining())
			{
				int opcode = in.readUnsignedByte();
				if (opcode == 0)
				{
					return item;
				}
				if (!decode(opcode, item, in))
				{
					item.complete = false;
					return item;
				}
			}
		}
		catch (ArrayIndexOutOfBoundsException e)
		{
			item.complete = false;
		}
		return item;
	}

	/**
	 * @return false for an opcode this decoder doesn't know
	 */
	private static boolean decode(int opcode, ItemWear item, CacheBuffer in)
	{
		switch (opcode)
		{
			case 1:
			case 4:
			case 5:
			case 6:
			case 7:
			case 8:
			case 94:
			case 95:
			case 97:
			case 110:
			case 111:
			case 112:
			case 139:
			case 148:
				in.readUnsignedShort();
				return true;
			case 2:
				item.name = in.readString();
				return true;
			case 3:
			case 9:
				in.readString();
				return true;
			case 11:
			case 15:
			case 16:
			case 65:
			case 160:
			case 251:
				return true;
			case 12:
			case 44:
			case 49:
			case 50:
			case 51:
			case 52:
			case 53:
			case 54:
				in.readInt();
				return true;
			case 13:
				item.wearPos1 = in.readByte();
				return true;
			case 14:
				item.wearPos2 = in.readByte();
				return true;
			case 27:
				item.wearPos3 = in.readByte();
				return true;
			case 23:
				item.maleModel0 = in.readUnsignedShort();
				item.maleOffset = in.readUnsignedByte();
				return true;
			case 24:
				item.maleModel1 = in.readUnsignedShort();
				return true;
			case 25:
				in.readUnsignedShort();
				in.readUnsignedByte();
				return true;
			case 26:
			case 79:
			case 90:
			case 91:
			case 92:
			case 93:
			case 99:
				in.readUnsignedShort();
				return true;
			case 40:
			{
				int n = in.readUnsignedByte();
				item.colorFind = new short[n];
				item.colorReplace = new short[n];
				for (int i = 0; i < n; i++)
				{
					item.colorFind[i] = in.readShort();
					item.colorReplace[i] = in.readShort();
				}
				return true;
			}
			case 41:
			{
				int n = in.readUnsignedByte();
				item.textureFind = new short[n];
				item.textureReplace = new short[n];
				for (int i = 0; i < n; i++)
				{
					item.textureFind[i] = in.readShort();
					item.textureReplace[i] = in.readShort();
				}
				return true;
			}
			case 42:
			case 113:
			case 114:
			case 115:
				in.readByte();
				return true;
			case 43:
			{
				// Sub-options of one inventory option
				in.readUnsignedByte();
				while (in.readUnsignedByte() != 0)
				{
					in.readString();
				}
				return true;
			}
			case 45:
				item.maleModel0 = in.readInt();
				item.maleOffset = in.readUnsignedByte();
				return true;
			case 46:
				item.maleModel1 = in.readInt();
				return true;
			case 47:
				item.maleModel2 = in.readInt();
				return true;
			case 48:
				in.readInt();
				in.readUnsignedByte();
				return true;
			case 75:
				in.readShort();
				return true;
			case 78:
				item.maleModel2 = in.readUnsignedShort();
				return true;
			case 98:
				item.notedTemplate = in.readUnsignedShort();
				return true;
			case 140:
				item.boughtTemplate = in.readUnsignedShort();
				return true;
			case 149:
				item.placeholderTemplate = in.readUnsignedShort();
				return true;
			case 161:
			{
				int n = in.readUnsignedShort();
				in.skip(n * 2);
				return true;
			}
			case 200:
				// Ground sub-option
				in.readUnsignedByte();
				in.readUnsignedByte();
				in.readString();
				return true;
			case 201:
				// Conditional ground option
				in.readUnsignedByte();
				in.readUnsignedShort();
				in.readUnsignedShort();
				in.readInt();
				in.readInt();
				in.readString();
				return true;
			case 202:
				// Conditional ground sub-option
				in.readUnsignedByte();
				in.readUnsignedShort();
				in.readUnsignedShort();
				in.readUnsignedShort();
				in.readInt();
				in.readInt();
				in.readString();
				return true;
			case 249:
				in.skipParams();
				return true;
			default:
				if (opcode >= 30 && opcode < 40)
				{
					// Ground and inventory options
					in.readString();
					return true;
				}
				if (opcode >= 100 && opcode < 110)
				{
					// Stack variants
					in.readUnsignedShort();
					in.readUnsignedShort();
					return true;
				}
				return false;
		}
	}
}

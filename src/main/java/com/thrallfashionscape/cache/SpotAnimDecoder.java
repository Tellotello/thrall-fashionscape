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
 * Decodes a graphic definition from the game cache. Adapted from RuneLite's cache module
 * ({@code net.runelite.cache.definitions.loaders.SpotAnimLoader}), BSD-2, Copyright (c) 2016-2017, Adam.
 */
public final class SpotAnimDecoder
{
	private SpotAnimDecoder()
	{
	}

	public static SpotAnim decode(int id, byte[] data)
	{
		SpotAnim def = new SpotAnim(id);
		CacheBuffer in = new CacheBuffer(data);
		try
		{
			while (in.hasRemaining())
			{
				int opcode = in.readUnsignedByte();
				if (opcode == 0)
				{
					return def;
				}
				switch (opcode)
				{
					case 1:
						def.modelId = in.readUnsignedShort();
						break;
					case 2:
						def.animationId = in.readUnsignedShort();
						break;
					case 3:
						def.modelId = in.readInt();
						break;
					case 4:
						def.resizeX = in.readUnsignedShort();
						break;
					case 5:
						def.resizeY = in.readUnsignedShort();
						break;
					case 6:
						def.rotation = in.readUnsignedShort();
						break;
					case 7:
						def.ambient = in.readUnsignedByte();
						break;
					case 8:
						def.contrast = in.readUnsignedByte();
						break;
					case 9:
						in.readString();
						break;
					case 10:
						break;
					case 40:
					{
						int n = in.readUnsignedByte();
						def.colorFind = new short[n];
						def.colorReplace = new short[n];
						for (int i = 0; i < n; i++)
						{
							def.colorFind[i] = in.readShort();
							def.colorReplace[i] = in.readShort();
						}
						break;
					}
					case 41:
					{
						int n = in.readUnsignedByte();
						def.textureFind = new short[n];
						def.textureReplace = new short[n];
						for (int i = 0; i < n; i++)
						{
							def.textureFind[i] = in.readShort();
							def.textureReplace[i] = in.readShort();
						}
						break;
					}
					case 42:
						in.readUnsignedShort();
						break;
					default:
						def.complete = false;
						return def;
				}
			}
		}
		catch (ArrayIndexOutOfBoundsException e)
		{
			def.complete = false;
		}
		return def;
	}
}

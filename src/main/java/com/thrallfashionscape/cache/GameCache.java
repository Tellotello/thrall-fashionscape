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

import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Client;
import net.runelite.api.IndexDataBase;

/**
 * Item and graphic definitions read from the game's own cache, decoded once and kept. Client thread only.
 */
public final class GameCache
{
	/** Archives of the config index. */
	private static final int ARCHIVE_ITEMS = 10;
	private static final int ARCHIVE_SPOTANIMS = 13;

	private final Client client;
	private final Map<Integer, ItemWear> items = new HashMap<>();
	private final Map<Integer, SpotAnim> spotAnims = new HashMap<>();

	public GameCache(Client client)
	{
		this.client = client;
	}

	/**
	 * @return the item's worn look, or null if the cache has no such item
	 */
	public ItemWear item(int itemId)
	{
		if (itemId < 0)
		{
			return null;
		}
		ItemWear cached = items.get(itemId);
		if (cached != null || items.containsKey(itemId))
		{
			return cached;
		}
		byte[] data = load(ARCHIVE_ITEMS, itemId);
		ItemWear item = data == null ? null : ItemWearDecoder.decode(itemId, data);
		items.put(itemId, item);
		return item;
	}

	/**
	 * @return the graphic's definition, or null if the cache has no such graphic
	 */
	public SpotAnim spotAnim(int spotAnimId)
	{
		if (spotAnimId < 0)
		{
			return null;
		}
		SpotAnim cached = spotAnims.get(spotAnimId);
		if (cached != null || spotAnims.containsKey(spotAnimId))
		{
			return cached;
		}
		byte[] data = load(ARCHIVE_SPOTANIMS, spotAnimId);
		SpotAnim def = data == null ? null : SpotAnimDecoder.decode(spotAnimId, data);
		spotAnims.put(spotAnimId, def);
		return def;
	}

	public void clear()
	{
		items.clear();
		spotAnims.clear();
	}

	private byte[] load(int archive, int file)
	{
		IndexDataBase config = client.getIndexConfig();
		return config == null ? null : config.loadData(archive, file);
	}
}

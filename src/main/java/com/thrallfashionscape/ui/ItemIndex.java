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

package com.thrallfashionscape.ui;

import com.thrallfashionscape.fit.Slot;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.ItemComposition;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.game.ItemEquipmentStats;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStats;

/**
 * Every item that can be worn in a thrall slot, by name, for the panel's search. Built once, a chunk per client
 * tick so the game doesn't stall, the first time the panel needs it.
 */
@Slf4j
public final class ItemIndex
{
	private static final int CHUNK = 1500;

	@Value
	public static class Entry
	{
		int id;
		String name;
		Slot slot;
		boolean twoHanded;
	}

	private volatile List<Entry> entries;
	private volatile Map<Integer, Entry> byId = Collections.emptyMap();
	private boolean building;

	public boolean isReady()
	{
		return entries != null;
	}

	/**
	 * Starts building the index if it isn't built; {@code onReady} runs on the client thread when it is.
	 */
	public synchronized void build(Client client, ClientThread clientThread, ItemManager itemManager, Runnable onReady)
	{
		if (entries != null || building)
		{
			return;
		}
		building = true;
		List<Entry> found = new ArrayList<>();
		Set<String> seen = new HashSet<>();
		long started = System.nanoTime();
		clientThread.invoke(new BooleanSupplier()
		{
			private int next;

			@Override
			public boolean getAsBoolean()
			{
				int count = client.getItemCount();
				int end = Math.min(count, next + CHUNK);
				for (int id = next; id < end; id++)
				{
					Entry entry = entry(client, itemManager, id);
					// Many items share a name and look (charged, broken, cosmetic copies); list each name once a slot
					if (entry != null && seen.add(entry.slot + "|" + entry.name.toLowerCase(Locale.ROOT)))
					{
						found.add(entry);
					}
				}
				next = end;
				if (next < count)
				{
					return false;
				}

				use(found);
				log.debug("Indexed {} wearable items in {} ms", found.size(), (System.nanoTime() - started) / 1_000_000);
				onReady.run();
				return true;
			}
		});
	}

	/** Makes these items the index, sorted by name. */
	void use(List<Entry> found)
	{
		List<Entry> sorted = new ArrayList<>(found);
		sorted.sort(Comparator.comparing(e -> e.name.toLowerCase(Locale.ROOT)));
		Map<Integer, Entry> ids = new HashMap<>();
		for (Entry e : sorted)
		{
			ids.put(e.id, e);
		}
		byId = ids;
		entries = Collections.unmodifiableList(sorted);
	}

	private static Entry entry(Client client, ItemManager itemManager, int id)
	{
		ItemComposition item = client.getItemDefinition(id);
		if (item == null || item.getNote() != -1 || item.getPlaceholderTemplateId() != -1)
		{
			return null;
		}
		String name = item.getName();
		if (name == null || name.isEmpty() || "null".equalsIgnoreCase(name))
		{
			return null;
		}
		ItemStats stats = itemManager.getItemStats(id);
		if (stats == null || !stats.isEquipable() || stats.getEquipment() == null)
		{
			return null;
		}
		ItemEquipmentStats equipment = stats.getEquipment();
		Slot slot = Slot.forWearPos(equipment.getSlot());
		return slot == null ? null : new Entry(id, name, slot, equipment.isTwoHanded());
	}

	/**
	 * @return items for a slot whose name contains the query, names starting with it first
	 */
	public List<Entry> search(String query, Slot slot, int limit)
	{
		List<Entry> all = entries;
		if (all == null)
		{
			return Collections.emptyList();
		}
		String q = query.trim().toLowerCase(Locale.ROOT);
		List<Entry> starts = new ArrayList<>();
		List<Entry> contains = new ArrayList<>();
		for (Entry e : all)
		{
			if (slot != null && e.slot != slot)
			{
				continue;
			}
			String name = e.name.toLowerCase(Locale.ROOT);
			if (name.startsWith(q))
			{
				starts.add(e);
			}
			else if (name.contains(q))
			{
				contains.add(e);
			}
			if (starts.size() >= limit)
			{
				break;
			}
		}
		starts.addAll(contains);
		return starts.size() > limit ? new ArrayList<>(starts.subList(0, limit)) : starts;
	}

	/**
	 * @return the indexed item with this id, or null
	 */
	public Entry get(int id)
	{
		return byId.get(id);
	}
}

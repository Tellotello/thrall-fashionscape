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

import java.util.EnumSet;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginManager;

/**
 * Plugins that also change how thralls are drawn. When one of them is already handling our thrall, this plugin
 * steps aside: Pet Thralls showing it as a pet, or Entity Hider hiding thralls.
 */
@Singleton
public class OtherPlugins
{
	private static final String PET_THRALLS = "Pet Thralls";
	private static final String PET_THRALLS_GROUP = "petthralls";
	private static final String ENTITY_HIDER = "Entity Hider";
	private static final String ENTITY_HIDER_GROUP = "entityhider";

	private final PluginManager pluginManager;
	private final ConfigManager configManager;

	private volatile Set<ThrallType> stepAside = EnumSet.noneOf(ThrallType.class);

	@Inject
	OtherPlugins(PluginManager pluginManager, ConfigManager configManager)
	{
		this.pluginManager = pluginManager;
		this.configManager = configManager;
	}

	/** True if a config group change could change what {@link #refresh} finds. */
	public static boolean watches(String group)
	{
		return PET_THRALLS_GROUP.equals(group) || ENTITY_HIDER_GROUP.equals(group) || "runelite".equals(group);
	}

	public void refresh()
	{
		Set<ThrallType> aside = EnumSet.noneOf(ThrallType.class);
		if (isEnabled(ENTITY_HIDER) && Boolean.parseBoolean(configManager.getConfiguration(ENTITY_HIDER_GROUP, "hideThralls")))
		{
			aside.addAll(EnumSet.allOf(ThrallType.class));
		}
		if (isEnabled(PET_THRALLS))
		{
			boolean perType = Boolean.parseBoolean(configManager.getConfiguration(PET_THRALLS_GROUP, "petPerType"));
			for (ThrallType type : ThrallType.values())
			{
				String pet = configManager.getConfiguration(PET_THRALLS_GROUP, perType ? petKey(type) : "pet");
				// Unset or NONE means Pet Thralls leaves this thrall as it is
				if (pet != null && !pet.isEmpty() && !"NONE".equals(pet))
				{
					aside.add(type);
				}
			}
		}
		stepAside = aside;
	}

	/**
	 * @return true if another plugin draws or hides this kind of thrall, so it isn't dressed
	 */
	public boolean stepsAside(ThrallType type)
	{
		return stepAside.contains(type);
	}

	private static String petKey(ThrallType type)
	{
		switch (type)
		{
			case GHOSTLY:
				return "ghostlyPet";
			case SKELETAL:
				return "skeletalPet";
			case ZOMBIFIED:
			default:
				return "zombifiedPet";
		}
	}

	private boolean isEnabled(String name)
	{
		for (Plugin plugin : pluginManager.getPlugins())
		{
			if (name.equals(plugin.getName()))
			{
				return pluginManager.isPluginEnabled(plugin);
			}
		}
		return false;
	}
}

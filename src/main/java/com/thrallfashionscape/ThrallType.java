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

import com.thrallfashionscape.clothes.Body;
import com.thrallfashionscape.fit.Rig;
import com.thrallfashionscape.fit.Rigs;
import lombok.Getter;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.NpcID;
import net.runelite.api.gameval.SpotanimID;

/**
 * The three kinds of standard thrall. Each is one combat style and one model for all three tiers.
 * The imp look (impish whistle) and the Deadman looks use other NPCs and are left alone.
 */
@Getter
public enum ThrallType
{
	// Its scythe-like swing lands by frame 12 of 20
	ZOMBIFIED("Zombified", "Melee", "zombified", Rigs.ZOMBIE, Body.ZOMBIE, AnimationID.ZOMBIE_UPDATE_ATTACK_NORMAL_THRALL,
		-1, 60, 15,
		NpcID.ARCEUUS_THRALL_ZOMBIE_LESSER, NpcID.ARCEUUS_THRALL_ZOMBIE_SUPERIOR, NpcID.ARCEUUS_THRALL_ZOMBIE_GREATER),
	// It lets the arrow go by frame 13 of 20
	SKELETAL("Skeletal", "Ranged", "skeletal", Rigs.SKELETON, Body.SKELETON,
		AnimationID.SKELETON_UPDATE_CHAMPION_ATTACK_THRALL, SpotanimID.THRALL_RANGED_TRAVEL, 65, 22,
		NpcID.ARCEUUS_THRALL_SKELETON_LESSER, NpcID.ARCEUUS_THRALL_SKELETON_SUPERIOR, NpcID.ARCEUUS_THRALL_SKELETON_GREATER),
	// Its whole cast is short
	GHOSTLY("Ghostly", "Magic", "ghostly", Rigs.GHOST, Body.GHOST, AnimationID.GHOST_UPDATE_TENDRILL_ATTACK_THRALL,
		SpotanimID.THRALL_MAGIC_TRAVEL, 39, 2,
		NpcID.ARCEUUS_THRALL_GHOST_LESSER, NpcID.ARCEUUS_THRALL_GHOST_SUPERIOR, NpcID.ARCEUUS_THRALL_GHOST_GREATER);

	private final String displayName;
	private final String style;
	/** The word the game uses in "You resurrect a greater zombified thrall." */
	private final String messageWord;
	private final Rig rig;
	/** Its measurements for real-life clothes. */
	private final Body body;
	private final int attackAnimation;
	/** The projectile its attack fires, or -1 for none. */
	private final int projectile;
	/** Client cycles into its attack animation by which the attack has landed and it is only recovering. */
	private final int strikeCycles;
	/** How much higher than on a player a graphic held at chest height goes, as its torso is higher. */
	private final int chestLift;
	private final int[] npcIds;

	ThrallType(String displayName, String style, String messageWord, Rig rig, Body body, int attackAnimation,
		int projectile, int strikeCycles, int chestLift, int... npcIds)
	{
		this.displayName = displayName;
		this.style = style;
		this.messageWord = messageWord;
		this.rig = rig;
		this.body = body;
		this.attackAnimation = attackAnimation;
		this.projectile = projectile;
		this.strikeCycles = strikeCycles;
		this.chestLift = chestLift;
		this.npcIds = npcIds;
	}

	/**
	 * @return the type of a standard thrall NPC, or null for any other NPC
	 */
	public static ThrallType forNpcId(int npcId)
	{
		for (ThrallType type : values())
		{
			for (int id : type.npcIds)
			{
				if (id == npcId)
				{
					return type;
				}
			}
		}
		return null;
	}

	/**
	 * @return the type for the word in the game's resurrect message, or null
	 */
	public static ThrallType forMessageWord(String word)
	{
		for (ThrallType type : values())
		{
			if (type.messageWord.equalsIgnoreCase(word))
			{
				return type;
			}
		}
		return null;
	}

	/** "Zombified (melee)" */
	public String getLabel()
	{
		return displayName + " (" + style.toLowerCase() + ")";
	}
}

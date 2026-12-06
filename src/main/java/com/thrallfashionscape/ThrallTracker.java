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

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.WorldView;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.VarbitID;

/**
 * Works out which thrall is the local player's. The game gives thralls no owner, so this goes by our own signals:
 * our resurrect cast, the "You resurrect a ... thrall." message and the thrall-active varbit, with the thrall of
 * that kind that appears beside us (and nearer to us than to anyone else). It lets go when the thrall returns to
 * the grave, the varbit turns off or the NPC despawns, and finds it again after teleports and logging in.
 * Client thread only.
 */
@Slf4j
public class ThrallTracker
{
	private static final Pattern RESURRECT = Pattern.compile(
		"^You resurrect an? (?:lesser|superior|greater) (ghostly|skeletal|zombified) thrall");
	private static final Pattern RETURNS = Pattern.compile("^Your (?:[a-z]+ )*thrall returns to the grave");

	/** How long after our cast a new thrall nearby is taken as ours, in game ticks. */
	static final int CAST_WINDOW_TICKS = 10;
	/** How far from us, in tiles, our thrall can be when we look for it. */
	static final int MAX_DISTANCE = 3;

	private final Client client;

	@Getter
	private NPC owned;
	private ThrallType expected;
	private boolean active;
	private int castTick = Integer.MIN_VALUE / 2;

	public ThrallTracker(Client client)
	{
		this.client = client;
	}

	/** Reads the current state after logging in or starting the plugin. */
	public void start()
	{
		active = client.getVarbitValue(VarbitID.ARCEUUS_RESURRECTION_ACTIVE) == 1;
	}

	public void reset()
	{
		release("reset");
		expected = null;
		active = false;
		castTick = Integer.MIN_VALUE / 2;
	}

	public void onCastAnimation()
	{
		castTick = client.getTickCount();
	}

	public void onGameMessage(String message)
	{
		Matcher resurrect = RESURRECT.matcher(message);
		if (resurrect.find())
		{
			ThrallType type = ThrallType.forMessageWord(resurrect.group(1));
			expected = type;
			castTick = client.getTickCount();
			// A thrall of another kind is not the one just raised
			if (owned != null && ThrallType.forNpcId(owned.getId()) != type)
			{
				release("message names another kind");
			}
			return;
		}

		if (RETURNS.matcher(message).find())
		{
			release("returned to the grave");
			expected = null;
		}
	}

	public void onResurrectionVarbit(int value)
	{
		active = value == 1;
		if (!active)
		{
			release("varbit off");
			expected = null;
		}
	}

	public void onNpcSpawned(NPC npc)
	{
		if (owned == null && recentlyCast() && isCandidate(npc))
		{
			claim(npc, "spawned after our cast");
		}
	}

	public void onNpcDespawned(NPC npc)
	{
		if (npc == owned)
		{
			// After a teleport it reappears beside us and is found again while the varbit is on
			release("despawned");
		}
	}

	public void onGameTick()
	{
		if (owned != null || !(active || recentlyCast()))
		{
			return;
		}

		WorldView view = client.getTopLevelWorldView();
		Player me = client.getLocalPlayer();
		if (view == null || me == null)
		{
			return;
		}

		NPC best = null;
		int bestScore = Integer.MAX_VALUE;
		for (NPC npc : view.npcs())
		{
			if (!isCandidate(npc))
			{
				continue;
			}
			// Prefer the one following us, then the nearest
			int score = npc.getInteracting() == me ? -1 : distance(npc.getWorldLocation(), me.getWorldLocation());
			if (score < bestScore)
			{
				best = npc;
				bestScore = score;
			}
		}
		if (best != null)
		{
			claim(best, "found beside us");
		}
	}

	private boolean recentlyCast()
	{
		return client.getTickCount() - castTick <= CAST_WINDOW_TICKS;
	}

	private boolean isCandidate(NPC npc)
	{
		ThrallType type = ThrallType.forNpcId(npc.getId());
		if (type == null || (expected != null && type != expected))
		{
			return false;
		}

		Player me = client.getLocalPlayer();
		if (me == null)
		{
			return false;
		}
		if (npc.getInteracting() == me)
		{
			return true;
		}

		WorldPoint at = npc.getWorldLocation();
		int ours = distance(at, me.getWorldLocation());
		if (ours > MAX_DISTANCE)
		{
			return false;
		}
		// Someone standing nearer to it is more likely its owner
		WorldView view = npc.getWorldView();
		if (view != null)
		{
			for (Player other : view.players())
			{
				if (other != me && other != null && distance(at, other.getWorldLocation()) < ours)
				{
					return false;
				}
			}
		}
		return true;
	}

	private static int distance(WorldPoint a, WorldPoint b)
	{
		if (a == null || b == null || a.getPlane() != b.getPlane())
		{
			return Integer.MAX_VALUE;
		}
		return a.distanceTo2D(b);
	}

	private void claim(NPC npc, String why)
	{
		owned = npc;
		log.debug("Our thrall: {} ({}), {}", npc.getId(), npc.getIndex(), why);
	}

	private void release(String why)
	{
		if (owned != null)
		{
			log.debug("Let go of our thrall: {}", why);
			owned = null;
		}
	}
}

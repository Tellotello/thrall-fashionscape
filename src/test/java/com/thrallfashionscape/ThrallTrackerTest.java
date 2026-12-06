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

import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.NpcID;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Before;
import org.junit.Test;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class ThrallTrackerTest
{
	private Client client;
	private Player me;
	private ThrallTracker tracker;
	private int tick = 100;

	@Before
	public void setUp()
	{
		client = mock(Client.class);
		me = mock(Player.class);
		when(client.getLocalPlayer()).thenReturn(me);
		when(me.getWorldLocation()).thenReturn(new WorldPoint(3200, 3200, 0));
		when(client.getTickCount()).thenAnswer(i -> tick);
		tracker = new ThrallTracker(client);
	}

	private NPC thrall(int id, int x, int y)
	{
		NPC npc = mock(NPC.class);
		when(npc.getId()).thenReturn(id);
		when(npc.getWorldLocation()).thenReturn(new WorldPoint(x, y, 0));
		return npc;
	}

	@Test
	public void claimsTheThrallThatSpawnsBesideUsAfterOurCast()
	{
		tracker.onCastAnimation();
		NPC far = thrall(NpcID.ARCEUUS_THRALL_ZOMBIE_GREATER, 3210, 3200);
		tracker.onNpcSpawned(far);
		assertNull(tracker.getOwned());

		NPC near = thrall(NpcID.ARCEUUS_THRALL_ZOMBIE_GREATER, 3201, 3200);
		tracker.onNpcSpawned(near);
		assertEquals(near, tracker.getOwned());

		tracker.onGameMessage("Your thrall returns to the grave.");
		assertNull(tracker.getOwned());
	}

	@Test
	public void ignoresThrallsLongAfterACast()
	{
		tracker.onCastAnimation();
		tick += ThrallTracker.CAST_WINDOW_TICKS + 1;
		tracker.onNpcSpawned(thrall(NpcID.ARCEUUS_THRALL_GHOST_LESSER, 3201, 3200));
		assertNull(tracker.getOwned());
	}

	@Test
	public void theMessageNamesTheKind()
	{
		tracker.onGameMessage("You resurrect a greater skeletal thrall.");
		tracker.onNpcSpawned(thrall(NpcID.ARCEUUS_THRALL_ZOMBIE_GREATER, 3201, 3200));
		assertNull(tracker.getOwned());
		NPC skeleton = thrall(NpcID.ARCEUUS_THRALL_SKELETON_GREATER, 3201, 3201);
		tracker.onNpcSpawned(skeleton);
		assertEquals(skeleton, tracker.getOwned());

		tracker.onResurrectionVarbit(0);
		assertNull(tracker.getOwned());
	}

	@Test
	public void letsGoOnDespawn()
	{
		tracker.onCastAnimation();
		NPC npc = thrall(NpcID.ARCEUUS_THRALL_GHOST_SUPERIOR, 3200, 3201);
		tracker.onNpcSpawned(npc);
		assertEquals(npc, tracker.getOwned());
		tracker.onNpcDespawned(npc);
		assertNull(tracker.getOwned());
	}

	@Test
	public void otherNpcsAreNotThralls()
	{
		tracker.onCastAnimation();
		tracker.onNpcSpawned(thrall(NpcID.THRALL_IMP_MELEE_GREATER, 3201, 3200));
		assertNull(tracker.getOwned());
		assertNull(ThrallType.forNpcId(NpcID.THRALL_IMP_MELEE_GREATER));
		assertEquals(ThrallType.GHOSTLY, ThrallType.forMessageWord("ghostly"));
	}
}

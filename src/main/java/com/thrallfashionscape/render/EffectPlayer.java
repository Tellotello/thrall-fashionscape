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

package com.thrallfashionscape.render;

import com.thrallfashionscape.cache.GameCache;
import com.thrallfashionscape.cache.SpotAnim;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Animation;
import net.runelite.api.AnimationController;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.NPC;
import net.runelite.api.Perspective;
import net.runelite.api.RuneLiteObjectController;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;

/**
 * Plays graphics (spec flashes, spell casts) on our dressed thrall. The real thrall is hidden, and hiding it hides
 * its graphics too, so each one is drawn as its own object that follows the thrall. Client thread only.
 */
@Slf4j
public final class EffectPlayer
{
	private static final int MAX_EFFECTS = 4;

	private final Client client;
	private final GameCache cache;
	private final Map<Integer, Model> models = new HashMap<>();
	private final List<Effect> active = new ArrayList<>();

	public EffectPlayer(Client client, GameCache cache)
	{
		this.client = client;
		this.cache = cache;
	}

	/**
	 * Starts a graphic on the thrall.
	 *
	 * @param height how high above the ground, as the game would pass for this graphic
	 */
	public void play(int spotAnimId, int height, NPC npc)
	{
		if (active.size() >= MAX_EFFECTS)
		{
			return;
		}
		SpotAnim def = cache.spotAnim(spotAnimId);
		if (def == null || def.getAnimationId() == -1)
		{
			return;
		}
		Model model = model(def);
		Animation animation = client.loadAnimation(def.getAnimationId());
		if (model == null || animation == null)
		{
			return;
		}
		Effect effect = new Effect(model, animation, height);
		active.add(effect);
		effect.follow(npc);
		client.registerRuneLiteObject(effect);
	}

	/** Moves the graphics with the thrall and removes finished ones; called before each frame. */
	public void beforeRender(NPC npc)
	{
		for (Iterator<Effect> it = active.iterator(); it.hasNext(); )
		{
			Effect effect = it.next();
			if (effect.done || npc == null)
			{
				client.removeRuneLiteObject(effect);
				it.remove();
			}
			else
			{
				effect.follow(npc);
			}
		}
	}

	public void clear()
	{
		for (Effect effect : active)
		{
			client.removeRuneLiteObject(effect);
		}
		active.clear();
	}

	/** Forgets built models, for when the game's models may have changed. */
	public void reset()
	{
		clear();
		models.clear();
	}

	private Model model(SpotAnim def)
	{
		if (models.containsKey(def.getId()))
		{
			return models.get(def.getId());
		}
		Model model = build(def);
		models.put(def.getId(), model);
		return model;
	}

	private Model build(SpotAnim def)
	{
		ModelData data = client.loadModelData(def.getModelId());
		if (data == null)
		{
			log.debug("Graphic {} model {} not loaded", def.getId(), def.getModelId());
			return null;
		}
		ModelData copy = data.shallowCopy().cloneVertices().cloneColors();
		if (def.getColorFind() != null && def.getColorReplace() != null)
		{
			for (int i = 0; i < Math.min(def.getColorFind().length, def.getColorReplace().length); i++)
			{
				copy.recolor(def.getColorFind()[i], def.getColorReplace()[i]);
			}
		}
		if (def.getTextureFind() != null && def.getTextureReplace() != null)
		{
			copy = copy.cloneTextures();
			for (int i = 0; i < Math.min(def.getTextureFind().length, def.getTextureReplace().length); i++)
			{
				copy.retexture(def.getTextureFind()[i], def.getTextureReplace()[i]);
			}
		}
		if (def.getResizeX() != 128 || def.getResizeY() != 128)
		{
			copy = copy.scale(def.getResizeX(), def.getResizeY(), def.getResizeX());
		}
		switch (def.getRotation())
		{
			case 90:
				copy = copy.rotateY90Ccw();
				break;
			case 180:
				copy = copy.rotateY180Ccw();
				break;
			case 270:
				copy = copy.rotateY270Ccw();
				break;
			default:
				break;
		}
		return copy.light(64 + def.getAmbient(), 850 + def.getContrast(), -30, -50, -30);
	}

	/** One graphic, played once. */
	private final class Effect extends RuneLiteObjectController
	{
		private final Model model;
		private final AnimationController animation;
		private final int height;
		private boolean done;

		Effect(Model model, Animation animation, int height)
		{
			this.model = model;
			this.height = height;
			this.animation = new AnimationController(client, animation);
			// Hold the last frame until it is removed before the next frame is drawn (a frame with no length
			// can't be held: the controller would keep stepping past it)
			int last;
			boolean hold;
			if (animation.isMayaAnim())
			{
				last = Math.max(0, animation.getDuration() - 1);
				hold = true;
			}
			else
			{
				int[] lengths = animation.getFrameLengths();
				last = Math.max(0, lengths.length - 1);
				hold = lengths.length > 0 && lengths[last] > 0;
			}
			this.animation.setOnFinished(c ->
			{
				done = true;
				c.setFrame(hold ? last : -1);
			});
		}

		void follow(NPC npc)
		{
			LocalPoint location = npc.getLocalLocation();
			WorldView view = npc.getWorldView();
			if (location == null || view == null)
			{
				done = true;
				return;
			}
			int level = view.getPlane();
			boolean moveWorldView = client.isRuneLiteObjectRegistered(this) && location.getWorldView() != getWorldView();
			if (moveWorldView)
			{
				client.removeRuneLiteObject(this);
			}
			setLocation(location, level);
			setZ(Perspective.getTileHeight(client, location, level) - height);
			setOrientation(npc.getCurrentOrientation());
			if (moveWorldView)
			{
				client.registerRuneLiteObject(this);
			}
		}

		@Override
		public void tick(int ticksSinceLastFrame)
		{
			if (!done)
			{
				animation.tick(ticksSinceLastFrame);
			}
		}

		@Override
		public Model getModel()
		{
			Model animated = animation.animate(model);
			return animated == null ? model : animated;
		}
	}
}

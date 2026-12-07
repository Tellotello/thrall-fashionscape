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

import com.thrallfashionscape.fit.FaceOrder;
import java.util.HashMap;
import java.util.Map;
import java.util.function.IntPredicate;
import lombok.Getter;
import net.runelite.api.Animation;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.NPC;
import net.runelite.api.Perspective;
import net.runelite.api.RuneLiteObjectController;
import net.runelite.api.WorldEntity;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;

/**
 * Draws our dressed thrall in place of the real one (which a render callback hides): same tile position, facing,
 * animation frame and way of drawing every frame, with the gear moved to follow its bones. Client thread only.
 */
public final class ThrallDrawer extends RuneLiteObjectController
{
	/** How often, in frames, the plain thrall is also animated to compare costs. */
	private static final int BARE_SAMPLE_EVERY = 30;
	/** How long held gear takes to go from steady (walking, standing) to swinging with the hand (attacking). */
	private static final float ATTACK_BLEND_NANOS = 150_000_000f;

	private final Client client;
	@Getter
	private final CostMeter meter = new CostMeter();
	private final Map<Integer, Animation> animations = new HashMap<>();

	@Getter
	private NPC npc;
	private DressedModel dressed;
	private DressedModel specDressed;
	private Model bare;
	private boolean specActive;
	private int specAnimation = -1;

	private Animation action;
	private int actionId = -1;
	private int actionFrame = -1;
	private int actionElapsed;
	private Animation pose;
	private int poseId = -1;
	private int poseFrame = -1;
	private int poseElapsed;
	private int frameCount;
	// 0 while walking or standing, 1 while attacking, between while changing over; below 0 until the first frame
	private float attacking = -1f;
	private long lastFrameNanos;

	public ThrallDrawer(Client client)
	{
		this.client = client;
	}

	public boolean isShowing()
	{
		return npc != null && client.isRuneLiteObjectRegistered(this);
	}

	/**
	 * Draws this NPC dressed, or switches to a new outfit.
	 *
	 * @param specModel the outfit holding the spec weapon, or null
	 * @param bareModel the plain thrall, only used to measure the cost difference
	 */
	public void show(NPC npc, DressedModel model, DressedModel specModel, Model bareModel)
	{
		if (npc != this.npc)
		{
			this.npc = npc;
			resetAnimation();
			endSpec();
		}
		if (model != dressed)
		{
			meter.model(model);
		}
		dressed = model;
		specDressed = specModel;
		bare = bareModel;
		sync();
		if (!client.isRuneLiteObjectRegistered(this))
		{
			client.registerRuneLiteObject(this);
		}
	}

	public void hide()
	{
		if (client.isRuneLiteObjectRegistered(this))
		{
			client.removeRuneLiteObject(this);
		}
		npc = null;
		dressed = null;
		specDressed = null;
		bare = null;
		endSpec();
	}

	/** Shows the spec weapon until the thrall's current attack animation ends. */
	public void startSpec()
	{
		if (npc != null && specDressed != null)
		{
			specActive = true;
			specAnimation = npc.getAnimation();
		}
	}

	public void endSpec()
	{
		specActive = false;
		specAnimation = -1;
	}

	/** Copies the real thrall's position, facing and animation state; called before each frame is drawn. */
	private void sync()
	{
		LocalPoint location = npc.getLocalLocation();
		WorldView view = npc.getWorldView();
		if (location == null || view == null)
		{
			return;
		}
		int level = view.getPlane();
		boolean moveWorldView = client.isRuneLiteObjectRegistered(this) && location.getWorldView() != getWorldView();
		if (moveWorldView)
		{
			client.removeRuneLiteObject(this);
		}
		setLocation(location, level);
		setZ(Perspective.getTileHeight(client, location, level));
		setOrientation(npc.getCurrentOrientation());
		// Drawn the way the real thrall is
		setRenderMode(npc.getRenderMode());
		if (moveWorldView)
		{
			client.registerRuneLiteObject(this);
		}

		int id = npc.getAnimation();
		if (id != actionId)
		{
			actionId = id;
			action = load(id);
			actionFrame = -1;
		}
		int frame = npc.getAnimationFrame();
		if (frame != actionFrame)
		{
			actionFrame = frame;
			actionElapsed = 0;
		}

		id = npc.getPoseAnimation();
		if (id != poseId)
		{
			poseId = id;
			pose = load(id);
			poseFrame = -1;
		}
		frame = npc.getPoseAnimationFrame();
		if (frame != poseFrame)
		{
			poseFrame = frame;
			poseElapsed = 0;
		}

		if (specActive && npc.getAnimation() != specAnimation)
		{
			endSpec();
		}
	}

	/** Called before each frame while showing. */
	public void beforeRender()
	{
		if (npc != null)
		{
			sync();
		}
	}

	@Override
	public void tick(int ticksSinceLastFrame)
	{
		actionElapsed += ticksSinceLastFrame;
		poseElapsed += ticksSinceLastFrame;
	}

	@Override
	public Model getModel()
	{
		DressedModel model = specActive && specDressed != null ? specDressed : dressed;
		if (model == null)
		{
			return bare;
		}

		long now = System.nanoTime();
		meter.tick(now);
		if (bare != null && ++frameCount % BARE_SAMPLE_EVERY == 0)
		{
			// What the game spends on the plain thrall; done first because the animated model is shared
			long t = System.nanoTime();
			animate(bare);
			meter.bare(System.nanoTime() - t);
		}

		long t0 = System.nanoTime();
		Model animated = animate(model.getModel());
		long t1 = System.nanoTime();
		if (animated == null || animated == model.getModel())
		{
			// Not animating: the gear is already in place on the resting model
			order(model, model.getModel());
			return model.getModel();
		}
		model.getPoser().pose(animated.getVerticesX(), animated.getVerticesY(), animated.getVerticesZ(),
			attacking(now));
		order(model, animated);
		animated.calculateBoundsCylinder();
		meter.frame(t1 - t0, System.nanoTime() - t1);
		return animated;
	}

	/** Keeps the ground circle under the gear, with held items slotted in for this frame's camera. */
	private void order(DressedModel dressed, Model shown)
	{
		FaceOrder order = dressed.getOrder();
		byte[] priorities = shown.getFaceRenderPriorities();
		if (order == null || priorities == null)
		{
			return;
		}
		order.sort(shown.getVerticesX(), shown.getVerticesY(), shown.getVerticesZ(), priorities,
			(getOrientation() + worldTurn()) & 2047, client.getCameraYaw(), client.getCameraPitch());
	}

	/** How far the boat (or other world entity) the thrall is on is turned, if it's on one. */
	private int worldTurn()
	{
		WorldView view = npc == null ? null : npc.getWorldView();
		if (view == null || view.isTopLevel())
		{
			return 0;
		}
		WorldEntity entity = client.getTopLevelWorldView().worldEntities().byIndex(view.getId());
		return entity == null ? 0 : entity.getOrientation();
	}

	/**
	 * Whether the thrall is doing something (attacking) rather than only walking or standing: the rig holds its gear
	 * differently for each, so a weapon isn't flung around by the walk's arm swing. Changes blend over a few frames.
	 */
	private float attacking(long now)
	{
		float target = action != null ? 1f : 0f;
		if (attacking < 0f)
		{
			attacking = target;
		}
		else
		{
			float step = (now - lastFrameNanos) / ATTACK_BLEND_NANOS;
			attacking = target > attacking ? Math.min(target, attacking + step) : Math.max(target, attacking - step);
		}
		lastFrameNanos = now;
		return attacking;
	}

	private Model animate(Model model)
	{
		if (action != null)
		{
			return client.applyTransformations(model, action, packed(action, actionFrame, actionElapsed), pose,
				pose == null ? 0 : packed(pose, poseFrame, poseElapsed));
		}
		if (pose != null)
		{
			return client.applyTransformations(model, pose, packed(pose, poseFrame, poseElapsed), null, 0);
		}
		return null;
	}

	/** A frame number with the time spent in it, when the game smooths this animation between frames. */
	private int packed(Animation animation, int frame, int elapsed)
	{
		if (frame < 0)
		{
			return 0;
		}
		IntPredicate smoothed = client.getAnimationInterpolationFilter();
		if (animation.isMayaAnim() || smoothed == null || !smoothed.test(animation.getId()))
		{
			return frame;
		}
		return Integer.MIN_VALUE | Math.min(elapsed, 0x7FFF) << 16 | frame;
	}

	private Animation load(int id)
	{
		if (id == -1)
		{
			return null;
		}
		return animations.computeIfAbsent(id, client::loadAnimation);
	}

	private void resetAnimation()
	{
		action = null;
		actionId = -1;
		actionFrame = -1;
		pose = null;
		poseId = -1;
		poseFrame = -1;
		attacking = -1f;
	}
}

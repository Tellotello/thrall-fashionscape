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

import com.google.gson.Gson;
import com.google.inject.Provides;
import com.thrallfashionscape.cache.GameCache;
import com.thrallfashionscape.clothes.Garment;
import com.thrallfashionscape.fit.Hold;
import com.thrallfashionscape.fit.Rig;
import com.thrallfashionscape.fit.Slot;
import com.thrallfashionscape.fit.SlotFit;
import com.thrallfashionscape.render.DressedModel;
import com.thrallfashionscape.render.EffectPlayer;
import com.thrallfashionscape.render.Excerpt;
import com.thrallfashionscape.render.OutfitModelBuilder;
import com.thrallfashionscape.render.ThrallDrawer;
import com.thrallfashionscape.ui.ItemIndex;
import com.thrallfashionscape.ui.ThrallFashionscapePanel;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;
import javax.inject.Inject;
import javax.inject.Named;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Actor;
import net.runelite.api.ActorSpotAnim;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Model;
import net.runelite.api.ModelData;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.Projectile;
import net.runelite.api.Renderable;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.AnimationChanged;
import net.runelite.api.events.BeforeRender;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.CommandExecuted;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.NpcSpawned;
import net.runelite.api.events.ProjectileMoved;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.SpotanimID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.callback.RenderCallback;
import net.runelite.client.callback.RenderCallbackManager;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.PluginChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.Text;

@Slf4j
@PluginDescriptor(
	name = "Thrall Fashionscape",
	description = "Cosmetic only: dress your own thrall in any gear, with cosmetic special attacks. Pick outfits in its"
		+ " side panel (the coat hanger button). Only you see it, and its damage is unchanged.",
	tags = {"thrall", "arceuus", "cosmetic", "fashionscape", "glamour", "glamourscape", "glamorscape", "transmog", "outfit",
		"gear", "skeleton", "zombie", "ghost"}
)
public class ThrallFashionscapePlugin extends Plugin implements ThrallFashionscapePanel.Actions
{
	private static final String COMMAND = "tf";
	/** How recently, in client cycles, a game graphic on the thrall must have started to be replayed. */
	private static final int RECENT_GRAPHIC_CYCLES = 50;
	/** A thrall attacks every 4 game ticks, 30 client cycles each. */
	private static final int ATTACK_CYCLES = 4 * 30;
	/** A Spellbook Swap ends this many cycles before the next attack starts. */
	private static final int SWAP_MARGIN_CYCLES = 6;
	/** The shortest a Spellbook Swap plays, so it still reads if the attack before it ran late. */
	private static final int SWAP_MIN_CYCLES = 40;
	/**
	 * Spellbook Swap's book: it appears and opens (cycles 0-50), stays open (skipped), then turns red and closes
	 * (175-300). The whole graphic is 6 seconds, too long for the gap between two attacks.
	 */
	private static final Excerpt SWAP_BOOK = new Excerpt(0, 50, 175, 300);

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ThrallFashionscapeConfig config;

	@Inject
	private ConfigManager configManager;

	@Inject
	private RenderCallbackManager renderCallbackManager;

	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private ItemManager itemManager;

	@Inject
	private Gson gson;

	@Inject
	private OtherPlugins otherPlugins;

	@Inject
	@Named("developerMode")
	private boolean developerMode;

	private final OutfitStore outfits = new OutfitStore();
	private final ItemIndex itemIndex = new ItemIndex();
	private final Random random = new Random();

	/** False once shut down, so a late event can't draw anything again. */
	private volatile boolean running;
	private ThrallTracker tracker;
	private GameCache cache;
	private OutfitModelBuilder builder;
	private ThrallDrawer drawer;
	private EffectPlayer effects;
	private ThrallFashionscapePanel panel;
	private NavigationButton navButton;

	/** Built models for each thrall type; cleared whenever an outfit or fit changes. Client thread only. */
	private final Map<ThrallType, Built> built = new EnumMap<>(ThrallType.class);
	/** The game's own graphics on our thrall already replayed as effects: id and start cycle. */
	private final Set<Long> replayedGraphics = new HashSet<>();
	private NPC replayedFor;
	private boolean forceSpec;
	private boolean forceSpell;
	private boolean forceSwap;
	// A Spellbook Swap waiting for the attack before it to land: the client cycle to start at, or -1, and to end by
	private int swapAt = -1;
	private int swapEnd;
	// A cosmetic spec's projectile, waiting to fly in place of the thrall's own: its id, or none, and the client
	// cycle to stop waiting at
	private int specProjectile = SpecEffect.NONE;
	private int specProjectileBy;
	/** The thrall's own projectile, hidden while a spec's projectile flies in its place. Client thread only. */
	private Projectile hiddenProjectile;

	/** One thrall type's models: dressed, dressed with the spec weapon, and plain (for measuring). */
	private static final class Built
	{
		DressedModel normal;
		DressedModel spec;
		Model bare;
	}

	private final RenderCallback hideThrall = new RenderCallback()
	{
		@Override
		public boolean addEntity(Renderable renderable, boolean ui)
		{
			if (ui)
			{
				return true;
			}
			if (renderable == hiddenProjectile)
			{
				return false;
			}
			// Hide only the 3D thrall, and only while our dressed copy is drawn in its place
			ThrallDrawer d = drawer;
			return d == null || renderable != d.getNpc() || !d.isShowing();
		}
	};

	@Provides
	ThrallFashionscapeConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(ThrallFashionscapeConfig.class);
	}

	@Override
	protected void startUp()
	{
		cache = new GameCache(client);
		builder = new OutfitModelBuilder(client, cache);
		drawer = new ThrallDrawer(client);
		effects = new EffectPlayer(client, cache);
		tracker = new ThrallTracker(client);
		outfits.load(gson, config.outfits());
		clearSpellsOnce();
		otherPlugins.refresh();
		renderCallbackManager.register(hideThrall);

		panel = new ThrallFashionscapePanel(this, itemManager, itemIndex);
		BufferedImage icon = ImageUtil.loadImageResource(getClass(), "icon.png");
		navButton = NavigationButton.builder()
			.tooltip("Thrall Fashionscape")
			.icon(icon)
			.priority(8)
			.panel(panel)
			.build();
		clientToolbar.addNavigation(navButton);

		running = true;
		clientThread.invoke(() ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				tracker.start();
				showPanelOnce();
			}
		});
	}

	@Override
	protected void shutDown()
	{
		running = false;
		clientToolbar.removeNavigation(navButton);
		renderCallbackManager.unregister(hideThrall);
		panel = null;

		// Taken now so a quick restart's new objects aren't the ones cleared
		ThrallDrawer oldDrawer = drawer;
		EffectPlayer oldEffects = effects;
		clientThread.invoke(() ->
		{
			oldDrawer.hide();
			oldEffects.reset();
			if (!running)
			{
				built.clear();
				replayedGraphics.clear();
				replayedFor = null;
				specProjectile = SpecEffect.NONE;
				hiddenProjectile = null;
			}
		});
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (!running)
		{
			return;
		}
		switch (event.getGameState())
		{
			case LOGIN_SCREEN:
			case HOPPING:
				tracker.reset();
				drawer.hide();
				effects.clear();
				break;
			case LOGGED_IN:
				tracker.start();
				showPanelOnce();
				break;
			default:
				break;
		}
	}

	/**
	 * Signature spells came with the presets at first, and some look like game signals (Death Charge's skull). They
	 * are opt-in now, so spells saved before are taken off once; a spell picked in the side panel after that stays.
	 */
	private void clearSpellsOnce()
	{
		if (config.spellsCleared())
		{
			return;
		}
		configManager.setConfiguration(ThrallFashionscapeConfig.GROUP, ThrallFashionscapeConfig.SPELLS_CLEARED_KEY, true);
		if (!config.outfits().isEmpty() && outfits.clearSpells())
		{
			saveOutfits();
		}
	}

	/**
	 * Opens the side panel the first time the player is logged in with the plugin on, so they find where outfits are
	 * picked: its button can be far down a busy sidebar. Only ever once.
	 */
	private void showPanelOnce()
	{
		if (config.panelShown())
		{
			return;
		}
		configManager.setConfiguration(ThrallFashionscapeConfig.GROUP, ThrallFashionscapeConfig.PANEL_SHOWN_KEY, true);
		NavigationButton button = navButton;
		SwingUtilities.invokeLater(() ->
		{
			if (running && navButton == button)
			{
				clientToolbar.openPanel(button);
			}
		});
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (!running)
		{
			return;
		}
		tracker.onGameTick();
		replayGameGraphics();
		if (hiddenProjectile != null && client.getGameCycle() > hiddenProjectile.getEndCycle())
		{
			hiddenProjectile = null;
		}
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		if (event.getVarbitId() == VarbitID.ARCEUUS_RESURRECTION_ACTIVE)
		{
			tracker.onResurrectionVarbit(event.getValue());
		}
	}

	@Subscribe
	public void onNpcSpawned(NpcSpawned event)
	{
		tracker.onNpcSpawned(event.getNpc());
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		tracker.onNpcDespawned(event.getNpc());
	}

	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		if (event.getType() == ChatMessageType.GAMEMESSAGE || event.getType() == ChatMessageType.SPAM)
		{
			tracker.onGameMessage(Text.removeTags(event.getMessage()));
		}
	}

	@Subscribe
	public void onAnimationChanged(AnimationChanged event)
	{
		if (!running)
		{
			return;
		}
		Player me = client.getLocalPlayer();
		if (event.getActor() == me && me != null && me.getAnimation() == AnimationID.HUMAN_SPELLCAST_RESURRECT)
		{
			tracker.onCastAnimation();
			return;
		}

		NPC npc = tracker.getOwned();
		if (event.getActor() != npc || npc == null || !drawer.isShowing())
		{
			return;
		}
		ThrallType type = ThrallType.forNpcId(npc.getId());
		if (type == null || npc.getAnimation() != type.getAttackAnimation())
		{
			return;
		}
		onThrallAttack(npc, type);
	}

	/**
	 * Dresses up one of the thrall's real attacks: sometimes a cosmetic spec, sometimes its signature spell. Either
	 * way it may cast Spellbook Swap once the attack has landed, in time for the next attack.
	 */
	private void onThrallAttack(NPC npc, ThrallType type)
	{
		int now = client.getGameCycle();
		swapAt = -1;
		specProjectile = SpecEffect.NONE;
		if (forceSwap || roll(config.swapChance()))
		{
			swapAt = now + type.getStrikeCycles();
			swapEnd = now + ATTACK_CYCLES - SWAP_MARGIN_CYCLES;
		}
		forceSwap = false;

		Outfit outfit = outfits.getOutfit(type);
		boolean spec = forceSpec || roll(config.specChance());
		forceSpec = false;
		if (spec)
		{
			drawer.startSpec();
			SpecEffect effect = SpecEffect.forWeapon(outfit.getSpecWeapon());
			if (effect != null && effect.getSpotAnimId() != SpecEffect.NONE)
			{
				effects.play(effect.getSpotAnimId(), effect.getHeight(), npc, true);
			}
			if (effect != null && effect.getProjectile() != SpecEffect.NONE && type.getProjectile() != -1)
			{
				specProjectile = effect.getProjectile();
				specProjectileBy = now + ATTACK_CYCLES;
			}
			return;
		}

		SignatureSpell spell = outfit.getSpell();
		boolean cast = forceSpell || roll(config.spellChance());
		forceSpell = false;
		if (cast && spell != SignatureSpell.NONE)
		{
			effects.play(spell.getSpotAnimId(), 0, npc, false);
		}
	}

	/**
	 * During a cosmetic spec, flies the spec weapon's projectile in place of the thrall's own: same path and timing,
	 * and the thrall's own is hidden, not removed.
	 */
	@Subscribe
	public void onProjectileMoved(ProjectileMoved event)
	{
		if (specProjectile == SpecEffect.NONE)
		{
			return;
		}
		NPC npc = tracker.getOwned();
		ThrallType type = npc == null ? null : ThrallType.forNpcId(npc.getId());
		if (!running || type == null || client.getGameCycle() > specProjectileBy)
		{
			specProjectile = SpecEffect.NONE;
			return;
		}
		Projectile own = event.getProjectile();
		if (own.getId() != type.getProjectile() || own.getTargetPoint() == null || !firedBy(own, npc))
		{
			return;
		}
		Projectile replacement = client.createProjectile(specProjectile,
			own.getSourcePoint(), own.getStartHeight(), own.getSourceActor(),
			own.getTargetPoint(), own.getEndHeight(), own.getTargetActor(),
			own.getStartCycle(), own.getEndCycle(), own.getSlope(), own.getStartPos());
		client.getProjectiles().addLast(replacement);
		hiddenProjectile = own;
		specProjectile = SpecEffect.NONE;
	}

	private static boolean firedBy(Projectile projectile, NPC npc)
	{
		Actor source = projectile.getSourceActor();
		WorldPoint from = projectile.getSourcePoint();
		return from != null && (source == null ? from.equals(npc.getWorldLocation()) : source == npc);
	}

	private boolean roll(int percent)
	{
		return percent > 0 && random.nextInt(100) < percent;
	}

	@Subscribe
	public void onBeforeRender(BeforeRender event)
	{
		if (!running)
		{
			return;
		}
		NPC npc = tracker.getOwned();
		ThrallType type = npc == null ? null : ThrallType.forNpcId(npc.getId());
		Built models = type == null || !isWanted(type) ? null : built(type);
		if (models != null && models.normal != null)
		{
			drawer.show(npc, models.normal, models.spec, models.bare);
		}
		else
		{
			drawer.hide();
		}
		startSwap(type);
		effects.beforeRender(drawer.isShowing() ? npc : null);
	}

	/** Starts a Spellbook Swap that is waiting, once its attack has landed. */
	private void startSwap(ThrallType type)
	{
		if (swapAt < 0)
		{
			return;
		}
		if (!drawer.isShowing() || type == null)
		{
			swapAt = -1;
			return;
		}
		int now = client.getGameCycle();
		if (now < swapAt)
		{
			return;
		}
		swapAt = -1;
		effects.play(SpotanimID.DREAM_SPELLBOOK_SPOTANIM, type.getChestLift(), drawer.getNpc(), SWAP_BOOK,
			Math.max(SWAP_MIN_CYCLES, swapEnd - now));
	}

	/**
	 * The game's own graphics on the thrall are hidden with it, so they are played again on the dressed copy.
	 */
	private void replayGameGraphics()
	{
		NPC npc = drawer.isShowing() ? drawer.getNpc() : null;
		if (npc != replayedFor)
		{
			replayedGraphics.clear();
			replayedFor = npc;
		}
		if (npc == null)
		{
			return;
		}
		int now = client.getGameCycle();
		for (ActorSpotAnim graphic : npc.getSpotAnims())
		{
			long key = (long) graphic.getId() << 32 | (graphic.getStartCycle() & 0xFFFFFFFFL);
			// Only ones that just started (or are about to): an old one may be long over
			if (graphic.getStartCycle() >= now - RECENT_GRAPHIC_CYCLES && replayedGraphics.add(key))
			{
				effects.play(graphic.getId(), graphic.getHeight(), npc, false);
			}
		}
	}

	private boolean isWanted(ThrallType type)
	{
		return isDressed(type) && !otherPlugins.stepsAside(type);
	}

	/** This type's models, built the first time they are needed after a change. */
	private Built built(ThrallType type)
	{
		Built models = built.get(type);
		if (models != null)
		{
			return models;
		}

		models = new Built();
		Outfit outfit = outfits.getOutfit(type);
		if (!outfit.isBare())
		{
			Rig rig = type.getRig();
			int[] items = new int[Slot.values().length];
			for (Slot slot : Slot.values())
			{
				items[slot.ordinal()] = outfit.get(slot);
			}
			models.normal = builder.build(rig, items, type.getBody(), outfit.getClothes());
			if (models.normal != null && outfit.getSpecWeapon() != Outfit.NONE)
			{
				items[Slot.WEAPON.ordinal()] = outfit.getSpecWeapon();
				models.spec = builder.build(rig, items, type.getBody(), outfit.getClothes());
			}
			ModelData plain = client.loadModelData(rig.getModelId());
			models.bare = plain == null ? null : plain.light(64, 850, -30, -50, -30);
		}
		built.put(type, models);
		return models;
	}

	/** Forgets built models so they are rebuilt with the latest outfits. Any thread. */
	private void rebuild()
	{
		clientThread.invoke(() ->
		{
			built.clear();
			drawer.endSpec();
		});
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (ThrallFashionscapeConfig.GROUP.equals(event.getGroup()))
		{
			if (ThrallFashionscapeConfig.OUTFITS_KEY.equals(event.getKey()))
			{
				outfits.load(gson, config.outfits());
				rebuild();
			}
			refreshPanel();
		}
		else if (OtherPlugins.watches(event.getGroup()))
		{
			otherPlugins.refresh();
		}
	}

	@Subscribe
	public void onPluginChanged(PluginChanged event)
	{
		otherPlugins.refresh();
	}

	@Subscribe
	public void onCommandExecuted(CommandExecuted event)
	{
		if (!developerMode || !COMMAND.equalsIgnoreCase(event.getCommand()))
		{
			return;
		}
		String[] args = event.getArguments();
		String what = args.length == 0 ? "help" : args[0].toLowerCase(Locale.ROOT);
		NPC npc = tracker.getOwned();
		ThrallType type = npc == null ? null : ThrallType.forNpcId(npc.getId());
		switch (what)
		{
			case "cost":
				chat(drawer.getMeter().getSummary());
				return;
			case "spec":
				forceSpec = true;
				chat("Next attack shows a cosmetic spec.");
				return;
			case "spell":
				forceSpell = true;
				chat("Next attack shows the signature spell.");
				return;
			case "swap":
				forceSwap = true;
				chat("Next attack is followed by a Spellbook Swap.");
				return;
			case "fits":
				for (ThrallType t : type == null ? ThrallType.values() : new ThrallType[]{type})
				{
					String fits = t.getRig().describeFits();
					log.debug(fits);
					for (String line : fits.split("\n"))
					{
						chat(line);
					}
				}
				return;
			case "hold":
				if (type != null && args.length == 5)
				{
					try
					{
						Hold hold = new Hold(Float.parseFloat(args[1]), Float.parseFloat(args[2]),
							Float.parseFloat(args[3]), Float.parseFloat(args[4]));
						type.getRig().setHold(hold);
						built.remove(type);
						chat(type.getDisplayName() + " hold: " + hold.describe());
						return;
					}
					catch (NumberFormatException e)
					{
						// Falls through to the help text
					}
				}
				else if (type != null && args.length == 1)
				{
					chat(type.getDisplayName() + " hold: " + type.getRig().getHold().describe());
					return;
				}
				break;
			default:
				break;
		}

		// ::tf <slot> <x|y|z|yaw|pitch|roll|scale> <amount>, on the thrall that is out
		Slot slot = slotNamed(what);
		if (slot != null && args.length == 3 && type != null)
		{
			try
			{
				float delta = Float.parseFloat(args[2]);
				SlotFit fit = type.getRig().getFit(slot).nudged(args[1].toLowerCase(Locale.ROOT), delta);
				if (fit != null)
				{
					type.getRig().setFit(slot, fit);
					built.remove(type);
					chat(type.getDisplayName() + " " + slot.getDisplayName() + ": " + fit.describe());
					return;
				}
			}
			catch (NumberFormatException e)
			{
				// Falls through to the help text
			}
		}
		chat("::tf cost | spec | spell | swap | fits | hold [walkTurn walkMove attackTurn attackMove]"
			+ " | <head|cape|neck|weapon|shield> <x|y|z|yaw|pitch|roll|scale> <amount> (needs your thrall out)");
	}

	private static Slot slotNamed(String name)
	{
		for (Slot slot : Slot.values())
		{
			if (slot.name().equalsIgnoreCase(name))
			{
				return slot;
			}
		}
		return null;
	}

	private void chat(String message)
	{
		client.addChatMessage(ChatMessageType.GAMEMESSAGE, "", "[Thrall Fashionscape] " + message, null);
	}

	// ------------------------------------------------------------------
	// Panel actions (Swing thread)
	// ------------------------------------------------------------------

	@Override
	public Outfit getOutfit(ThrallType type)
	{
		return outfits.getOutfit(type);
	}

	@Override
	public Preset getPreset(ThrallType type)
	{
		return outfits.getPreset(type);
	}

	@Override
	public boolean isDressed(ThrallType type)
	{
		switch (type)
		{
			case ZOMBIFIED:
				return config.dressZombified();
			case SKELETAL:
				return config.dressSkeletal();
			case GHOSTLY:
			default:
				return config.dressGhostly();
		}
	}

	@Override
	public void setDressed(ThrallType type, boolean dressed)
	{
		String key;
		switch (type)
		{
			case ZOMBIFIED:
				key = "dressZombified";
				break;
			case SKELETAL:
				key = "dressSkeletal";
				break;
			case GHOSTLY:
			default:
				key = "dressGhostly";
				break;
		}
		configManager.setConfiguration(ThrallFashionscapeConfig.GROUP, key, dressed);
	}

	@Override
	public void choosePreset(ThrallType type, Preset preset)
	{
		outfits.choosePreset(type, preset);
		saveOutfits();
	}

	@Override
	public void setItem(ThrallType type, Slot slot, int itemId)
	{
		outfits.setItem(type, slot, itemId);
		saveOutfits();
	}

	@Override
	public void setSpecWeapon(ThrallType type, int itemId)
	{
		outfits.setSpecWeapon(type, itemId);
		saveOutfits();
	}

	@Override
	public void setSpell(ThrallType type, SignatureSpell spell)
	{
		outfits.setSpell(type, spell);
		saveOutfits();
	}

	@Override
	public void wear(ThrallType type, Garment.Kind kind, Garment garment)
	{
		outfits.wear(type, kind, garment);
		saveOutfits();
	}

	@Override
	public void lookupNames(int[] itemIds, Consumer<Map<Integer, String>> callback)
	{
		clientThread.invoke(() ->
		{
			Map<Integer, String> names = new HashMap<>();
			for (int id : itemIds)
			{
				if (id >= 0)
				{
					names.put(id, itemManager.getItemComposition(id).getName());
				}
			}
			SwingUtilities.invokeLater(() -> callback.accept(names));
		});
	}

	@Override
	public void buildIndex(Runnable onReady)
	{
		itemIndex.build(client, clientThread, itemManager, () -> SwingUtilities.invokeLater(onReady));
	}

	/** Saves the outfits; the settings change reloads them, rebuilds the models and refreshes the panel. */
	private void saveOutfits()
	{
		configManager.setConfiguration(ThrallFashionscapeConfig.GROUP, ThrallFashionscapeConfig.OUTFITS_KEY,
			outfits.toJson(gson));
	}

	private void refreshPanel()
	{
		ThrallFashionscapePanel p = panel;
		if (p != null)
		{
			SwingUtilities.invokeLater(p::refresh);
		}
	}
}

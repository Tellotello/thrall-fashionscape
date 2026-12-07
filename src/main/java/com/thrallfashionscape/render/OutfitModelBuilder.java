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
import com.thrallfashionscape.cache.ItemWear;
import com.thrallfashionscape.fit.FaceOrder;
import com.thrallfashionscape.fit.GearPoser;
import com.thrallfashionscape.fit.MergedBinder;
import com.thrallfashionscape.fit.Rig;
import com.thrallfashionscape.fit.Slot;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.Model;
import net.runelite.api.ModelData;

/**
 * Builds a thrall wearing gear: the thrall's own model and each item's worn models, each piece moved onto the
 * thrall, merged into one model and lit like an NPC. Done once per outfit, on the client thread.
 */
@Slf4j
public final class OutfitModelBuilder
{
	// How the game lights NPCs and players with no lighting changes of their own
	private static final int AMBIENT = 64;
	private static final int CONTRAST = 850;

	private final Client client;
	private final GameCache cache;

	public OutfitModelBuilder(Client client, GameCache cache)
	{
		this.client = client;
		this.cache = cache;
	}

	/**
	 * @param items item id per {@link Slot} (by ordinal), -1 for none
	 * @return the dressed model, or null if it can't be built (then the thrall is drawn as normal)
	 */
	public DressedModel build(Rig rig, int[] items)
	{
		ModelData thrall = client.loadModelData(rig.getModelId());
		if (thrall == null)
		{
			log.debug("{}: model {} not loaded", rig.getName(), rig.getModelId());
			return null;
		}
		if (!rig.matches(thrall.getVerticesCount()))
		{
			// The game changed the model; the fits no longer apply
			log.debug("{}: model {} has {} vertices, fits are for {}", rig.getName(), rig.getModelId(),
				thrall.getVerticesCount(), rig.getVertexCount());
			return null;
		}

		ItemWear weaponWear = cache.item(items[Slot.WEAPON.ordinal()]);
		boolean twoHanded = weaponWear != null && weaponWear.isTwoHanded();

		List<ModelData> pieces = new ArrayList<>();
		List<MergedBinder.Part> parts = new ArrayList<>();
		pieces.add(thrall);
		boolean weapon = false;
		boolean hat = false;
		for (Slot slot : Slot.values())
		{
			int itemId = items[slot.ordinal()];
			if (itemId < 0 || (slot == Slot.SHIELD && twoHanded))
			{
				continue;
			}
			ItemWear wear = cache.item(itemId);
			if (wear == null)
			{
				log.debug("No such item {}", itemId);
				continue;
			}
			boolean added = false;
			for (int modelId : wear.getMaleModels())
			{
				ModelData piece = prepare(wear, modelId);
				if (piece == null)
				{
					continue;
				}
				int count = piece.getVerticesCount();
				byte[] anchorOf = new byte[count];
				rig.place(slot, piece.getVerticesX(), piece.getVerticesY(), piece.getVerticesZ(), 0, count, anchorOf);
				pieces.add(piece);
				parts.add(new MergedBinder.Part(piece.getVerticesX(), piece.getVerticesY(), piece.getVerticesZ(), count,
					anchorOf, slot == Slot.CAPE));
				added = true;
			}
			weapon |= added && slot == Slot.WEAPON;
			hat |= added && slot == Slot.HEAD && wear.coversHair();
		}
		if (parts.isEmpty())
		{
			return null;
		}

		int faceTotal = 0;
		for (ModelData piece : pieces)
		{
			faceTotal += piece.getFaceCount();
		}
		ModelData merged = client.mergeModels(pieces.toArray(new ModelData[0]), pieces.size());
		if (merged == null || merged == thrall || merged.getFaceCount() != faceTotal)
		{
			log.debug("{}: merge gave an unexpected model", rig.getName());
			return null;
		}

		boolean ownFacesFirst = ownFacesFirst(thrall, merged);
		if (!ownFacesFirst)
		{
			log.debug("{}: merged faces are not in the thrall's order", rig.getName());
		}
		else
		{
			hideOwnParts(rig, thrall, merged, weapon, hat);
		}

		Model model = merged.light(AMBIENT, CONTRAST, -30, -50, -30);
		if (model == null || model.getVerticesCount() != merged.getVerticesCount())
		{
			log.debug("{}: lighting changed the model's vertices", rig.getName());
			return null;
		}

		GearPoser poser = MergedBinder.bind(rig, thrall.getVerticesX(), thrall.getVerticesY(), thrall.getVerticesZ(),
			thrall.getVerticesCount(), parts, model.getVerticesX(), model.getVerticesY(), model.getVerticesZ(),
			model.getVerticesCount());
		if (poser == null)
		{
			log.debug("{}: gear can't be tied to the thrall's bones", rig.getName());
			return null;
		}

		// Keeps the thrall's ground circle under its gear
		FaceOrder order = !ownFacesFirst ? null : FaceOrder.build(model.getFaceRenderPriorities(), model.getFaceCount(),
			thrall.getFaceCount(), model.getFaceIndices1(), model.getFaceIndices2(), model.getFaceIndices3(),
			model.getVerticesY(), model.getVerticesCount());

		log.debug("{} dressed: {} vertices ({} thrall, {} gear), {} faces, circle {}", rig.getName(),
			model.getVerticesCount(), thrall.getVerticesCount(), poser.getGearVertexCount(), model.getFaceCount(),
			order != null ? "kept under the gear" : "not found");
		return new DressedModel(model, poser, order, thrall.getVerticesCount(), model.getVerticesCount(),
			model.getFaceCount());
	}

	/**
	 * @return a copy of one worn model with the item's colours and textures, ready to be moved, or null
	 */
	private ModelData prepare(ItemWear wear, int modelId)
	{
		ModelData data = client.loadModelData(modelId);
		if (data == null)
		{
			log.debug("Item {} model {} not loaded", wear.getItemId(), modelId);
			return null;
		}

		// Copies, so the cached model is left untouched
		ModelData piece = data.shallowCopy().cloneVertices().cloneColors();
		short[] find = wear.getColorFind();
		short[] replace = wear.getColorReplace();
		if (find != null && replace != null)
		{
			for (int i = 0; i < Math.min(find.length, replace.length); i++)
			{
				piece.recolor(find[i], replace[i]);
			}
		}
		short[] textureFind = wear.getTextureFind();
		short[] textureReplace = wear.getTextureReplace();
		if (textureFind != null && textureReplace != null)
		{
			piece = piece.cloneTextures();
			for (int i = 0; i < Math.min(textureFind.length, textureReplace.length); i++)
			{
				piece.retexture(textureFind[i], textureReplace[i]);
			}
		}
		if (wear.getMaleOffset() != 0)
		{
			float[] y = piece.getVerticesY();
			for (int v = 0; v < piece.getVerticesCount(); v++)
			{
				y[v] += wear.getMaleOffset();
			}
		}
		return piece;
	}

	/** Whether the merge kept the thrall's faces first and in order, as {@link #hideOwnParts} and the order need. */
	private static boolean ownFacesFirst(ModelData thrall, ModelData merged)
	{
		int faces = thrall.getFaceCount();
		if (merged.getFaceCount() < faces)
		{
			return false;
		}
		int[] i1 = merged.getFaceIndices1();
		int[] t1 = thrall.getFaceIndices1();
		float[] tx = thrall.getVerticesX();
		float[] mx = merged.getVerticesX();
		for (int f = 0; f < faces; f++)
		{
			if (tx[t1[f]] != mx[i1[f]])
			{
				return false;
			}
		}
		return true;
	}

	/**
	 * Hides the thrall's own weapon and hat under the gear that replaces them, by collapsing their faces. The merge
	 * keeps faces in order, so the thrall's faces come first.
	 */
	private static void hideOwnParts(Rig rig, ModelData thrall, ModelData merged, boolean weapon, boolean hat)
	{
		int faces = thrall.getFaceCount();
		boolean[] hidden = rig.hiddenFaces(thrall.getFaceIndices1(), thrall.getFaceIndices2(), thrall.getFaceIndices3(),
			faces, weapon, hat);
		if (hidden == null)
		{
			return;
		}

		int[] i1 = merged.getFaceIndices1();
		int[] i2 = merged.getFaceIndices2();
		int[] i3 = merged.getFaceIndices3();
		for (int f = 0; f < faces; f++)
		{
			if (hidden[f])
			{
				i2[f] = i1[f];
				i3[f] = i1[f];
			}
		}
	}
}

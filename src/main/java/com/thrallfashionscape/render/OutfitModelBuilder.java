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
import com.thrallfashionscape.clothes.Body;
import com.thrallfashionscape.clothes.Cloth;
import com.thrallfashionscape.clothes.Garment;
import com.thrallfashionscape.fit.Anchor;
import com.thrallfashionscape.fit.FaceOrder;
import com.thrallfashionscape.fit.GearPoser;
import com.thrallfashionscape.fit.MergedBinder;
import com.thrallfashionscape.fit.Rig;
import com.thrallfashionscape.fit.Slot;
import java.util.ArrayList;
import java.util.Arrays;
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
	/** A model of one plain triangle, copied for every face of real-life clothes. */
	private static final int TRIANGLE_MODEL = 823;
	/** A draw priority that {@link FaceOrder} leaves alone, for clothes until it is done. */
	private static final byte UNORDERED = 7;

	private final Client client;
	private final GameCache cache;

	public OutfitModelBuilder(Client client, GameCache cache)
	{
		this.client = client;
		this.cache = cache;
	}

	/**
	 * @param items   item id per {@link Slot} (by ordinal), -1 for none
	 * @param body    the thrall's measurements
	 * @param clothes real-life clothes worn with the items; a top covers the cape and the amulet
	 * @return the dressed model, or null if it can't be built (then the thrall is drawn as normal)
	 */
	public DressedModel build(Rig rig, int[] items, Body body, List<Garment> clothes)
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
		boolean hat = clothes.stream().anyMatch(Garment::coversHair);
		for (Slot slot : Slot.values())
		{
			int itemId = items[slot.ordinal()];
			if (itemId < 0 || (slot == Slot.SHIELD && twoHanded) || clothes.stream().anyMatch(g -> g.covers(slot)))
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
		Cloth cloth = Garment.sew(clothes, body);
		if (cloth.getFaceCount() > 0 && !addCloth(cloth, pieces, parts))
		{
			log.debug("{}: no triangle to make clothes from", rig.getName());
			return null;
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
			hideOwnParts(rig, thrall, merged, weapon, hat, cloth);
		}

		Model model = merged.light(AMBIENT, CONTRAST, -30, -50, -30);
		if (model == null || model.getVerticesCount() != merged.getVerticesCount())
		{
			log.debug("{}: lighting changed the model's vertices", rig.getName());
			return null;
		}

		Anchor[] limbs = cloth.getFaceCount() > 0 ? body.getLimbs() : new Anchor[0];
		GearPoser poser = MergedBinder.bind(rig, limbs, thrall.getVerticesX(), thrall.getVerticesY(),
			thrall.getVerticesZ(), thrall.getVerticesCount(), parts, model.getVerticesX(), model.getVerticesY(),
			model.getVerticesZ(), model.getVerticesCount());
		if (poser == null)
		{
			log.debug("{}: gear can't be tied to the thrall's bones", rig.getName());
			return null;
		}

		int firstCloth = model.getFaceCount() - cloth.getFaceCount();
		byte[] priorities = model.getFaceRenderPriorities();
		if (priorities != null)
		{
			Arrays.fill(priorities, firstCloth, model.getFaceCount(), UNORDERED);
		}
		// Keeps the thrall's ground circle under its gear
		FaceOrder order = !ownFacesFirst ? null : FaceOrder.build(priorities, model.getFaceCount(),
			thrall.getFaceCount(), model.getFaceIndices1(), model.getFaceIndices2(), model.getFaceIndices3(),
			model.getVerticesY(), model.getVerticesCount());
		if (cloth.getFaceCount() > 0)
		{
			lightCloth(cloth, model, firstCloth);
			if (priorities != null && ownFacesFirst)
			{
				layer(cloth, body, thrall, priorities, firstCloth);
			}
		}

		log.debug("{} dressed: {} vertices ({} thrall, {} gear), {} faces ({} clothes), circle {}", rig.getName(),
			model.getVerticesCount(), thrall.getVerticesCount(), poser.getGearVertexCount(), model.getFaceCount(),
			cloth.getFaceCount(), order != null ? "kept under the gear" : "not found");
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

	/**
	 * Adds clothes to the models to merge. The client can't make a model from scratch, so every face is a copy of a
	 * one-triangle model of the game's, its corners moved into place.
	 *
	 * @return false if that model isn't there or has changed
	 */
	private boolean addCloth(Cloth cloth, List<ModelData> pieces, List<MergedBinder.Part> parts)
	{
		ModelData triangle = client.loadModelData(TRIANGLE_MODEL);
		if (triangle == null || triangle.getFaceCount() != 1 || triangle.getVerticesCount() != 3)
		{
			return false;
		}
		int[] vertex = {triangle.getFaceIndices1()[0], triangle.getFaceIndices2()[0], triangle.getFaceIndices3()[0]};
		int count = 3 * cloth.getFaceCount();
		float[] x = new float[count], y = new float[count], z = new float[count];
		byte[] anchorOf = new byte[count];
		for (int f = 0; f < cloth.getFaceCount(); f++)
		{
			ModelData piece = triangle.shallowCopy().cloneVertices().cloneColors();
			piece.getFaceColors()[0] = cloth.getColour(f);
			for (int c = 0; c < 3; c++)
			{
				int[] corner = cloth.getCorner(f, c);
				int i = 3 * f + c;
				piece.getVerticesX()[vertex[c]] = x[i] = corner[0];
				piece.getVerticesY()[vertex[c]] = y[i] = corner[1];
				piece.getVerticesZ()[vertex[c]] = z[i] = corner[2];
				anchorOf[i] = (byte) corner[3];
			}
			pieces.add(piece);
		}
		parts.add(new MergedBinder.Part(x, y, z, count, anchorOf));
		return true;
	}

	/** Gives clothes their own light, each face in one shade. */
	private static void lightCloth(Cloth cloth, Model model, int firstCloth)
	{
		int[] colours1 = model.getFaceColors1(), colours2 = model.getFaceColors2(), colours3 = model.getFaceColors3();
		for (int f = 0; f < cloth.getFaceCount(); f++)
		{
			colours1[firstCloth + f] = colours2[firstCloth + f] = cloth.getLitColour(f);
			// The game's mark for a face of one shade
			colours3[firstCloth + f] = -1;
		}
	}

	/**
	 * Sets when clothes and the thrall's own faces are drawn: legs first, then the rest, nearest last. The thrall's own
	 * two priorities would put half of it behind its clothes.
	 */
	private static void layer(Cloth cloth, Body body, ModelData thrall, byte[] priorities, int firstCloth)
	{
		for (int f = 0; f < thrall.getFaceCount(); f++)
		{
			if (priorities[f] == Cloth.LEGS || priorities[f] == Cloth.BODY)
			{
				boolean leg = isLeg(body, thrall, thrall.getFaceIndices1()[f])
					|| isLeg(body, thrall, thrall.getFaceIndices2()[f]) || isLeg(body, thrall, thrall.getFaceIndices3()[f]);
				priorities[f] = leg ? Cloth.LEGS : Cloth.BODY;
			}
		}
		for (int f = 0; f < cloth.getFaceCount(); f++)
		{
			priorities[firstCloth + f] = cloth.getPriority(f);
		}
	}

	private static boolean isLeg(Body body, ModelData thrall, int vertex)
	{
		return body.isLeg(thrall.getVerticesX()[vertex], thrall.getVerticesY()[vertex]);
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
	 * Hides the thrall's own weapon and hat under the gear that replaces them, and its body inside clothes, by
	 * collapsing their faces. The merge keeps faces in order, so the thrall's faces come first.
	 */
	private static void hideOwnParts(Rig rig, ModelData thrall, ModelData merged, boolean weapon, boolean hat,
		Cloth cloth)
	{
		int faces = thrall.getFaceCount();
		int[] t1 = thrall.getFaceIndices1(), t2 = thrall.getFaceIndices2(), t3 = thrall.getFaceIndices3();
		boolean[] hidden = rig.hiddenFaces(t1, t2, t3, faces, weapon, hat);
		boolean[] covered = new boolean[thrall.getVerticesCount()];
		for (int v = 0; v < covered.length; v++)
		{
			covered[v] = cloth.hides(thrall.getVerticesX()[v], thrall.getVerticesY()[v], thrall.getVerticesZ()[v]);
		}

		int[] i1 = merged.getFaceIndices1();
		int[] i2 = merged.getFaceIndices2();
		int[] i3 = merged.getFaceIndices3();
		for (int f = 0; f < faces; f++)
		{
			if (hidden != null && hidden[f] || covered[t1[f]] && covered[t2[f]] && covered[t3[f]])
			{
				i2[f] = i1[f];
				i3[f] = i1[f];
			}
		}
	}
}

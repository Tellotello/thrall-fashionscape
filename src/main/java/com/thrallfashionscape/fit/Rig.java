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

package com.thrallfashionscape.fit;

/**
 * Everything needed to dress one thrall model: its bones that gear is pinned to, its own weapon and hat (hidden
 * when it is given one), and how each slot's gear is placed on it.
 */
public final class Rig
{
	/** Player-space x beyond which a weapon's vertices belong to the off hand (dual-wield weapons like claws). */
	static final float OFF_HAND_X = 12f;

	/** Per anchor, the bone that steadies it: the hands' gear can keep the torso's turn and place. */
	private static final int[] STEADIED_BY = {-1, -1, Rigs.TORSO, Rigs.TORSO};

	private final String name;
	private final int modelId;
	private final int vertexCount;
	final Anchor[] anchors;
	private final int[] ownWeapon;
	private final int[] ownHat;
	final SlotFit[] fits;
	private volatile Hold hold;
	private final Drape drape;

	/**
	 * A rig whose held gear keeps the torso's turn while walking and is fully in the hand while attacking.
	 *
	 * @see #Rig(String, int, int, Anchor[], int[], int[], SlotFit[], Hold)
	 */
	public Rig(String name, int modelId, int vertexCount, Anchor[] anchors, int[] ownWeapon, int[] ownHat,
		SlotFit[] fits)
	{
		this(name, modelId, vertexCount, anchors, ownWeapon, ownHat, fits, Hold.STEADY_UNTIL_ATTACKING);
	}

	/**
	 * A rig whose cape follows only the torso.
	 *
	 * @see #Rig(String, int, int, Anchor[], int[], int[], SlotFit[], Hold, Drape)
	 */
	public Rig(String name, int modelId, int vertexCount, Anchor[] anchors, int[] ownWeapon, int[] ownHat,
		SlotFit[] fits, Hold hold)
	{
		this(name, modelId, vertexCount, anchors, ownWeapon, ownHat, fits, hold, null);
	}

	/**
	 * @param ownWeapon vertices of the thrall's own weapon, if its model has one
	 * @param ownHat    vertices of the thrall's own hat, hidden under head gear that covers the hair
	 * @param fits      indexed by {@link Slot#ordinal()}
	 * @param hold      how held gear follows the hands
	 * @param drape     how the cape follows a lower bone, or null if it follows only the torso
	 */
	public Rig(String name, int modelId, int vertexCount, Anchor[] anchors, int[] ownWeapon, int[] ownHat,
		SlotFit[] fits, Hold hold, Drape drape)
	{
		if (fits.length != Slot.values().length)
		{
			throw new IllegalArgumentException("one fit per slot");
		}
		this.name = name;
		this.modelId = modelId;
		this.vertexCount = vertexCount;
		this.anchors = anchors;
		this.ownWeapon = ownWeapon;
		this.ownHat = ownHat;
		this.fits = fits;
		this.hold = hold;
		this.drape = drape;
		for (Anchor anchor : anchors)
		{
			if (anchor.maxVertex() >= vertexCount)
			{
				throw new IllegalArgumentException("anchor outside the model");
			}
		}
		if (drape != null && drape.anchor.maxVertex() >= vertexCount)
		{
			throw new IllegalArgumentException("drape anchor outside the model");
		}
	}

	public String getName()
	{
		return name;
	}

	public int getModelId()
	{
		return modelId;
	}

	public int getVertexCount()
	{
		return vertexCount;
	}

	public int[] getOwnWeapon()
	{
		return ownWeapon;
	}

	public SlotFit getFit(Slot slot)
	{
		return fits[slot.ordinal()];
	}

	/** Replaces a slot's fit, for tuning live in the dev client. */
	public void setFit(Slot slot, SlotFit fit)
	{
		fits[slot.ordinal()] = fit;
	}

	/**
	 * @return the bones gear is pinned to, as indices into this rig's resting model
	 */
	public Anchor[] getAnchors()
	{
		return anchors.clone();
	}

	public int[] getOwnHat()
	{
		return ownHat;
	}

	/**
	 * @return per anchor, the anchor that steadies its gear (see {@link GearPoser}), or -1
	 */
	public int[] getSteadiedBy()
	{
		return STEADIED_BY.clone();
	}

	public Hold getHold()
	{
		return hold;
	}

	/** Replaces how held gear follows the hands, for tuning live in the dev client. */
	public void setHold(Hold hold)
	{
		this.hold = hold;
	}

	/**
	 * @return how the cape follows a lower bone, or null if it follows only the torso
	 */
	public Drape getDrape()
	{
		return drape;
	}

	/**
	 * Marks the thrall's own faces that gear replaces: its weapon when given one, its hat under covering head gear.
	 * A face is hidden when all three of its vertices belong to the part.
	 *
	 * @param f1,f2,f3 the thrall model's faces
	 * @return per face, true to hide it; null if nothing is hidden
	 */
	public boolean[] hiddenFaces(int[] f1, int[] f2, int[] f3, int faceCount, boolean weapon, boolean hat)
	{
		boolean[] part = new boolean[vertexCount];
		boolean any = false;
		if (weapon)
		{
			any |= mark(part, ownWeapon);
		}
		if (hat)
		{
			any |= mark(part, ownHat);
		}
		if (!any)
		{
			return null;
		}
		boolean[] hidden = new boolean[faceCount];
		for (int f = 0; f < faceCount; f++)
		{
			int a = f1[f], b = f2[f], c = f3[f];
			hidden[f] = a < vertexCount && b < vertexCount && c < vertexCount && part[a] && part[b] && part[c];
		}
		return hidden;
	}

	private boolean mark(boolean[] part, int[] vertices)
	{
		for (int v : vertices)
		{
			if (v < part.length)
			{
				part[v] = true;
			}
		}
		return vertices.length > 0;
	}

	/**
	 * Moves one gear piece from its place on a player to its place on this resting thrall, and records which bone
	 * each of its vertices follows. Positions come out as whole numbers: the client's model merge cuts them to whole
	 * numbers anyway, and rounding first keeps each vertex nearest where the fit put it.
	 *
	 * @param x,y,z        vertex positions, changed in place for {@code from..to-1}
	 * @param anchorOf     receives the bone index for each moved vertex
	 */
	public void place(Slot slot, float[] x, float[] y, float[] z, int from, int to, byte[] anchorOf)
	{
		SlotFit main = fits[slot.ordinal()];
		SlotFit off = fits[Slot.SHIELD.ordinal()];
		for (int i = from; i < to; i++)
		{
			// A weapon reaching across to the off hand (claws) puts that half in the off hand
			SlotFit fit = slot == Slot.WEAPON && x[i] > OFF_HAND_X ? off : main;
			fit.apply(x, y, z, i);
			x[i] = Math.round(x[i]);
			y[i] = Math.round(y[i]);
			z[i] = Math.round(z[i]);
			anchorOf[i] = (byte) fit.anchor;
		}
	}

	/**
	 * @return the rig's fits as Java, for copying values tuned in the dev client back into {@link Rigs}
	 */
	public String describeFits()
	{
		StringBuilder sb = new StringBuilder(name).append(':');
		for (Slot slot : Slot.values())
		{
			sb.append("\n  ").append(slot.getDisplayName()).append(": ").append(fits[slot.ordinal()].describe());
		}
		return sb.toString();
	}

	/**
	 * @return true if the resting model given has the shape this rig was made for
	 */
	public boolean matches(int modelVertexCount)
	{
		return modelVertexCount == vertexCount;
	}
}

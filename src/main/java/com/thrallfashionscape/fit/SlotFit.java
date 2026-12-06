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
 * How one slot's gear sits on one thrall: which bone it is pinned to, and how to move it from where it sits on a
 * player to where it should sit on the thrall's resting body (turn and scale around a pivot, then move the pivot).
 */
public final class SlotFit
{
	final int anchor;
	private final float pivotX, pivotY, pivotZ;
	private final float targetX, targetY, targetZ;
	private final float yaw, pitch, roll;
	private final float scale;
	private final float m00, m01, m02, m10, m11, m12, m20, m21, m22;

	/**
	 * @param anchor index of the bone in {@link Rig}'s anchors
	 * @param pivot  point on a player (model units, y down) that is moved to {@code target}
	 * @param target where the pivot goes on the resting thrall
	 * @param yaw    degrees around the vertical axis
	 * @param pitch  degrees around the side-to-side axis
	 * @param roll   degrees around the front-to-back axis
	 * @param scale  size relative to the player's gear
	 */
	public SlotFit(int anchor, float[] pivot, float[] target, float yaw, float pitch, float roll, float scale)
	{
		this.anchor = anchor;
		this.pivotX = pivot[0];
		this.pivotY = pivot[1];
		this.pivotZ = pivot[2];
		this.targetX = target[0];
		this.targetY = target[1];
		this.targetZ = target[2];
		this.yaw = yaw;
		this.pitch = pitch;
		this.roll = roll;
		this.scale = scale;

		double cy = Math.cos(Math.toRadians(yaw)), sy = Math.sin(Math.toRadians(yaw));
		double cp = Math.cos(Math.toRadians(pitch)), sp = Math.sin(Math.toRadians(pitch));
		double cr = Math.cos(Math.toRadians(roll)), sr = Math.sin(Math.toRadians(roll));
		// R = Ry(yaw) * Rx(pitch) * Rz(roll)
		double[][] rz = {{cr, -sr, 0}, {sr, cr, 0}, {0, 0, 1}};
		double[][] rx = {{1, 0, 0}, {0, cp, -sp}, {0, sp, cp}};
		double[][] ry = {{cy, 0, sy}, {0, 1, 0}, {-sy, 0, cy}};
		double[][] m = mul(ry, mul(rx, rz));
		m00 = (float) m[0][0];
		m01 = (float) m[0][1];
		m02 = (float) m[0][2];
		m10 = (float) m[1][0];
		m11 = (float) m[1][1];
		m12 = (float) m[1][2];
		m20 = (float) m[2][0];
		m21 = (float) m[2][1];
		m22 = (float) m[2][2];
	}

	/**
	 * A copy with one setting changed by {@code delta}, for tuning fits live in the dev client.
	 *
	 * @param setting one of x, y, z, yaw, pitch, roll, scale
	 * @return the changed copy, or null for an unknown setting
	 */
	public SlotFit nudged(String setting, float delta)
	{
		float[] pivot = {pivotX, pivotY, pivotZ};
		float[] target = {targetX, targetY, targetZ};
		switch (setting)
		{
			case "x":
				target[0] += delta;
				break;
			case "y":
				target[1] += delta;
				break;
			case "z":
				target[2] += delta;
				break;
			case "yaw":
				return new SlotFit(anchor, pivot, target, yaw + delta, pitch, roll, scale);
			case "pitch":
				return new SlotFit(anchor, pivot, target, yaw, pitch + delta, roll, scale);
			case "roll":
				return new SlotFit(anchor, pivot, target, yaw, pitch, roll + delta, scale);
			case "scale":
				return new SlotFit(anchor, pivot, target, yaw, pitch, roll, scale + delta);
			default:
				return null;
		}
		return new SlotFit(anchor, pivot, target, yaw, pitch, roll, scale);
	}

	/**
	 * @return the target and angles as written in {@link Rigs}, for copying tuned values back into the source
	 */
	public String describe()
	{
		return String.format("target {%sf, %sf, %sf}, yaw %s, pitch %s, roll %s, scale %s", num(targetX), num(targetY),
			num(targetZ), num(yaw), num(pitch), num(roll), num(scale));
	}

	private static String num(float f)
	{
		return f == Math.rint(f) ? String.valueOf((int) f) : String.valueOf(f);
	}

	private static double[][] mul(double[][] a, double[][] b)
	{
		double[][] out = new double[3][3];
		for (int i = 0; i < 3; i++)
		{
			for (int j = 0; j < 3; j++)
			{
				out[i][j] = a[i][0] * b[0][j] + a[i][1] * b[1][j] + a[i][2] * b[2][j];
			}
		}
		return out;
	}

	/**
	 * Moves one vertex from its place on a player to its place on the resting thrall.
	 */
	void apply(float[] x, float[] y, float[] z, int index)
	{
		float px = (x[index] - pivotX) * scale;
		float py = (y[index] - pivotY) * scale;
		float pz = (z[index] - pivotZ) * scale;
		x[index] = targetX + m00 * px + m01 * py + m02 * pz;
		y[index] = targetY + m10 * px + m11 * py + m12 * pz;
		z[index] = targetZ + m20 * px + m21 * py + m22 * pz;
	}
}

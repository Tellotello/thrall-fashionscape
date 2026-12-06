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

/**
 * Chosen spans of a graphic's animation, played back to back and squeezed or stretched to a set length: fits a long
 * graphic into a short gap, skipping the part where nothing changes.
 */
public final class Excerpt
{
	// Start (inclusive), end (exclusive) pairs, in the graphic's own cycles
	private final int[] spans;
	private final int total;

	/**
	 * @param startEnd start (inclusive) and end (exclusive) of each span, in the graphic's cycles
	 */
	public Excerpt(int... startEnd)
	{
		if (startEnd.length == 0 || startEnd.length % 2 != 0)
		{
			throw new IllegalArgumentException("start, end pairs");
		}
		int sum = 0;
		for (int i = 0; i < startEnd.length; i += 2)
		{
			if (startEnd[i] < 0 || startEnd[i + 1] <= startEnd[i])
			{
				throw new IllegalArgumentException("empty span");
			}
			sum += startEnd[i + 1] - startEnd[i];
		}
		this.spans = startEnd.clone();
		this.total = sum;
	}

	/**
	 * @param elapsed cycles since the excerpt started
	 * @param length  cycles the whole excerpt takes
	 * @return the graphic's cycle to show, or -1 once the excerpt is over
	 */
	public int at(int elapsed, int length)
	{
		if (elapsed < 0 || length <= 0 || elapsed >= length)
		{
			return -1;
		}
		long into = (long) elapsed * total / length;
		for (int i = 0; i < spans.length; i += 2)
		{
			int span = spans[i + 1] - spans[i];
			if (into < span)
			{
				return spans[i] + (int) into;
			}
			into -= span;
		}
		return -1;
	}

	/**
	 * @param lengths an animation's frame lengths, in cycles
	 * @return the frame showing at this cycle of the animation, or -1 past its end
	 */
	static int frameAt(int[] lengths, int cycle)
	{
		if (cycle < 0)
		{
			return -1;
		}
		int start = 0;
		for (int f = 0; f < lengths.length; f++)
		{
			start += Math.max(1, lengths[f]);
			if (cycle < start)
			{
				return f;
			}
		}
		return -1;
	}
}

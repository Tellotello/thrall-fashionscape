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

import lombok.extern.slf4j.Slf4j;

/**
 * Measures what drawing the dressed thrall costs each frame, against what the game spends animating the plain
 * thrall. Averages are logged at debug level every few seconds and kept for the developer command.
 */
@Slf4j
public final class CostMeter
{
	private static final long WINDOW_NANOS = 10_000_000_000L;

	private long windowStart;
	private long frames;
	private long animateNanos;
	private long gearNanos;
	private long bareSamples;
	private long bareNanos;
	private int vertices;
	private int gearVertices;
	private int thrallVertices;

	private String last = "No dressed thrall drawn yet.";

	/** Records one frame's work: animating the dressed model, then moving its gear. */
	void frame(long animate, long gear)
	{
		frames++;
		animateNanos += animate;
		gearNanos += gear;
	}

	/** Records the game's own cost to animate the plain thrall with the same frame. */
	void bare(long nanos)
	{
		bareSamples++;
		bareNanos += nanos;
	}

	void model(DressedModel model)
	{
		vertices = model.getVertices();
		thrallVertices = model.getThrallVertices();
		gearVertices = model.getPoser().getGearVertexCount();
	}

	/** Called once per frame; closes the window and logs when it has run long enough. */
	void tick(long now)
	{
		if (windowStart == 0)
		{
			windowStart = now;
			return;
		}
		if (now - windowStart < WINDOW_NANOS)
		{
			return;
		}
		if (frames > 0)
		{
			double seconds = (now - windowStart) / 1e9;
			double animate = animateNanos / 1000.0 / frames;
			double gear = gearNanos / 1000.0 / frames;
			double bare = bareSamples == 0 ? 0 : bareNanos / 1000.0 / bareSamples;
			last = String.format("Dressed thrall: %.1f us per frame (animate %.1f + gear %.1f) vs %.1f us for the plain"
					+ " thrall, so %.1f us extra; %.0f frames/s; %d vertices (%d thrall + %d gear)",
				animate + gear, animate, gear, bare, animate + gear - bare, frames / seconds, vertices,
				thrallVertices, gearVertices);
			log.debug(last);
		}
		windowStart = now;
		frames = 0;
		animateNanos = 0;
		gearNanos = 0;
		bareSamples = 0;
		bareNanos = 0;
	}

	public String getSummary()
	{
		return last;
	}
}

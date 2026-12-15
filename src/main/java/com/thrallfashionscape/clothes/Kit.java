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

package com.thrallfashionscape.clothes;

/** A set of colours. Teams are named after their city only. */
enum Kit
{
	NEW_YORK(0x12388A, 0xF26A1B, 0xF26A1B, 0xF4F4F4, 0xF26A1B),
	NEW_YORK_WHITE(0xF0F0F0, 0x12388A, 0x12388A, 0xF26A1B, 0x12388A),
	LOS_ANGELES(0x4B2180, 0xF2B01E, 0xF2B01E, 0xF4F4F4, 0xF4F4F4),
	LOS_ANGELES_GOLD(0xF2B01E, 0x4B2180, 0x4B2180, 0xF4F4F4, 0x4B2180),
	MIAMI(0x1A1A1A, 0xB01030, 0xF4F4F4, 0xB01030, 0xF4F4F4),
	MIAMI_WHITE(0xF0F0F0, 0xB01030, 0xB01030, 0x1A1A1A, 0x1A1A1A),
	CLEVELAND(0x6E1430, 0xF2B01E, 0xF2B01E, 0x10204A, 0xF2B01E),
	CHICAGO(0xC01428, 0x1A1A1A, 0x1A1A1A, 0xF4F4F4, 0xF4F4F4),
	BLACK(0x1E1E1E, 0x8C8C8C, 0xF4F4F4, 0x8C8C8C, 0xF4F4F4);

	final int cloth;
	final int trim;
	final int number;
	final int outline;
	final int letters;
	/** The cloth's darker parts: pockets, cuffs. */
	final int shade;

	Kit(int cloth, int trim, int number, int outline, int letters)
	{
		this.cloth = cloth;
		this.trim = trim;
		this.number = number;
		this.outline = outline;
		this.letters = letters;
		this.shade = (cloth >> 16 & 255) * 3 / 4 << 16 | (cloth >> 8 & 255) * 3 / 4 << 8 | (cloth & 255) * 3 / 4;
	}
}

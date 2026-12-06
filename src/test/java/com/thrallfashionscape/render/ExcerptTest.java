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

import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class ExcerptTest
{
	@Test
	public void playsTheSpansBackToBackSqueezedToTheLength()
	{
		// 50 + 125 = 175 cycles of graphic in 70
		Excerpt book = new Excerpt(0, 50, 175, 300);
		assertEquals(0, book.at(0, 70));
		// 10 of 70 is 25 of 175: still opening
		assertEquals(25, book.at(10, 70));
		// 20 of 70 is 50 of 175: the open hold is skipped
		assertEquals(175, book.at(20, 70));
		// 69 of 70 is 172 of 175: closing
		assertEquals(297, book.at(69, 70));
		assertEquals(-1, book.at(70, 70));
		assertEquals(-1, book.at(-1, 70));
	}

	@Test
	public void findsTheFrameShowingAtACycle()
	{
		int[] lengths = {5, 5, 3};
		assertEquals(0, Excerpt.frameAt(lengths, 0));
		assertEquals(0, Excerpt.frameAt(lengths, 4));
		assertEquals(1, Excerpt.frameAt(lengths, 5));
		assertEquals(2, Excerpt.frameAt(lengths, 12));
		assertEquals(-1, Excerpt.frameAt(lengths, 13));
	}
}

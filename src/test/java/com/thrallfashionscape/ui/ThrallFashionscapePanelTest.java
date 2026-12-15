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

package com.thrallfashionscape.ui;

import com.thrallfashionscape.Outfit;
import com.thrallfashionscape.Preset;
import com.thrallfashionscape.ThrallType;
import com.thrallfashionscape.clothes.Garment;
import com.thrallfashionscape.fit.Slot;
import java.awt.Component;
import java.awt.Container;
import java.awt.Point;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.components.IconTextField;
import net.runelite.client.util.AsyncBufferedImage;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class ThrallFashionscapePanelTest
{
	@Test
	public void searchResultsShowUp() throws Exception
	{
		ThrallFashionscapePanel.Actions actions = mock(ThrallFashionscapePanel.Actions.class);
		when(actions.getOutfit(any())).thenReturn(new Outfit());
		when(actions.getPreset(any())).thenReturn(Preset.NONE);
		ItemManager itemManager = mock(ItemManager.class);
		when(itemManager.getImage(anyInt())).thenReturn(mock(AsyncBufferedImage.class));
		ItemIndex index = new ItemIndex();
		index.use(Arrays.asList(
			new ItemIndex.Entry(10828, "Helm of neitiznot", Slot.HEAD, false),
			new ItemIndex.Entry(11826, "Armadyl helmet", Slot.HEAD, false),
			new ItemIndex.Entry(4151, "Abyssal whip", Slot.WEAPON, false)));

		SwingUtilities.invokeAndWait(() ->
		{
			ThrallFashionscapePanel panel = new ThrallFashionscapePanel(actions, itemManager, index);
			IconTextField search = find(panel, IconTextField.class).get(0);

			// Too short a query: a hint, which must have room to show
			search.setText("h");
			layOut(panel);
			assertVisible(panel, label(panel, "Type at least 2 letters."));

			// The head slot is picked to start with: both helms match, the whip doesn't
			search.setText("helm");
			layOut(panel);
			assertVisible(panel, label(panel, "Helm of neitiznot"));
			assertVisible(panel, label(panel, "Armadyl helmet"));
			assertTrue(labels(panel, "Abyssal whip").isEmpty());

			// The labels filled in after the panel was built have room too
			assertVisible(panel, label(panel, "Search items for: Head"));
			assertVisible(panel, label(panel, "Preset: None"));
		});
	}

	@Test
	public void clothesTurnUpBySecretWordAndOnlyWhenWornHaveARow() throws Exception
	{
		ThrallFashionscapePanel.Actions actions = mock(ThrallFashionscapePanel.Actions.class);
		Outfit outfit = new Outfit();
		when(actions.getOutfit(any())).thenReturn(outfit);
		when(actions.getPreset(any())).thenReturn(Preset.NONE);
		ItemIndex index = new ItemIndex();
		index.use(Arrays.asList(new ItemIndex.Entry(10828, "Helm of neitiznot", Slot.HEAD, false)));

		SwingUtilities.invokeAndWait(() ->
		{
			ThrallFashionscapePanel panel = new ThrallFashionscapePanel(actions, mock(ItemManager.class), index);
			layOut(panel);
			assertTrue("no sign of clothes", labels(panel, "Top").isEmpty());
			int height = panel.getPreferredSize().height;

			find(panel, IconTextField.class).get(0).setText("kobe");
			layOut(panel);
			JLabel jersey = label(panel, "Bryant 24 jersey");
			assertVisible(panel, jersey);
			Component row = jersey.getParent();
			row.getMouseListeners()[row.getMouseListeners().length - 1].mouseClicked(
				new MouseEvent(row, MouseEvent.MOUSE_CLICKED, 0, 0, 1, 1, 1, false));
			verify(actions).wear(ThrallType.ZOMBIFIED, Garment.Kind.TOP, Garment.JERSEY_BRYANT_24);

			outfit.wear(Garment.Kind.TOP, Garment.JERSEY_BRYANT_24);
			find(panel, IconTextField.class).get(0).setText("");
			panel.refresh();
			layOut(panel);
			assertVisible(panel, label(panel, "Top"));
			assertVisible(panel, label(panel, "Bryant 24 jersey"));

			outfit.wear(Garment.Kind.TOP, null);
			panel.refresh();
			layOut(panel);
			assertTrue(labels(panel, "Top").isEmpty());
			assertEquals(height, panel.getPreferredSize().height);
		});
	}

	/** Lays the panel out from scratch, as the client does once it revalidates (off screen, nothing does it). */
	private static void layOut(Container panel)
	{
		invalidateTree(panel);
		panel.setSize(panel.getPreferredSize());
		layOutTree(panel);
	}

	private static void invalidateTree(Container c)
	{
		c.invalidate();
		for (Component child : c.getComponents())
		{
			if (child instanceof Container)
			{
				invalidateTree((Container) child);
			}
		}
	}

	private static void layOutTree(Container c)
	{
		c.doLayout();
		for (Component child : c.getComponents())
		{
			if (child instanceof Container)
			{
				layOutTree((Container) child);
			}
		}
	}

	private static void assertVisible(Container panel, Component c)
	{
		assertTrue(c + " has no height", c.getHeight() > 0);
		Point at = SwingUtilities.convertPoint(c.getParent(), c.getLocation(), panel);
		assertTrue(c + " is outside the panel", at.y >= 0 && at.y + c.getHeight() <= panel.getHeight());
		for (Component p = c.getParent(); p != null && p != panel; p = p.getParent())
		{
			assertTrue(p + " squeezes " + c, p.getHeight() >= c.getHeight());
		}
	}

	private static JLabel label(Container root, String text)
	{
		List<JLabel> found = labels(root, text);
		assertTrue("no label " + text, found.size() == 1);
		assertNotNull(found.get(0));
		return found.get(0);
	}

	private static List<JLabel> labels(Container root, String text)
	{
		List<JLabel> out = new ArrayList<>();
		for (JLabel l : find(root, JLabel.class))
		{
			if (text.equals(l.getText()))
			{
				out.add(l);
			}
		}
		return out;
	}

	private static <T> List<T> find(Container root, Class<T> type)
	{
		List<T> out = new ArrayList<>();
		for (Component c : root.getComponents())
		{
			if (type.isInstance(c))
			{
				out.add(type.cast(c));
			}
			if (c instanceof Container)
			{
				out.addAll(find((Container) c, type));
			}
		}
		return out;
	}
}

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
import com.thrallfashionscape.SignatureSpell;
import com.thrallfashionscape.ThrallType;
import com.thrallfashionscape.clothes.Garment;
import com.thrallfashionscape.fit.Slot;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.border.Border;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.IconTextField;

/**
 * The sidebar panel: pick a thrall type, a preset, and any item per slot, the spec weapon and the signature spell.
 * Swing thread only; changes go through {@link Actions}, which the plugin implements.
 */
public class ThrallFashionscapePanel extends PluginPanel
{
	private static final int RESULT_LIMIT = 30;
	/** Row index of the spec weapon, after the slots. */
	private static final int SPEC_ROW = Slot.values().length;
	private static final Border ROW_BORDER = BorderFactory.createEmptyBorder(4, 4, 4, 4);
	private static final Border SELECTED_BORDER = BorderFactory.createCompoundBorder(
		BorderFactory.createLineBorder(ColorScheme.BRAND_ORANGE), BorderFactory.createEmptyBorder(3, 3, 3, 3));

	/** What the panel asks the plugin to do. */
	public interface Actions
	{
		Outfit getOutfit(ThrallType type);

		Preset getPreset(ThrallType type);

		boolean isDressed(ThrallType type);

		void setDressed(ThrallType type, boolean dressed);

		void choosePreset(ThrallType type, Preset preset);

		void setItem(ThrallType type, Slot slot, int itemId);

		void setSpecWeapon(ThrallType type, int itemId);

		void setSpell(ThrallType type, SignatureSpell spell);

		/** Puts on a piece of real-life clothing, or takes off what is worn there when null. */
		void wear(ThrallType type, Garment.Kind kind, Garment garment);

		/** Looks up item names on the client thread and hands them back on the Swing thread. */
		void lookupNames(int[] itemIds, Consumer<Map<Integer, String>> callback);

		/** Builds the search index if needed; {@code onReady} runs on the Swing thread. */
		void buildIndex(Runnable onReady);
	}

	private final Actions actions;
	private final ItemManager itemManager;
	private final ItemIndex index;

	private ThrallType type = ThrallType.ZOMBIFIED;
	private int selectedRow = Slot.HEAD.ordinal();
	private boolean updating;

	private final Map<ThrallType, JToggleButton> typeButtons = new HashMap<>();
	private final JCheckBox dressed = new JCheckBox();
	private final JLabel presetLabel = new JLabel();
	private final SlotRow[] rows = new SlotRow[SPEC_ROW + 1];
	/** The real-life clothes worn; empty, and so invisible, for an outfit without any. */
	private final JPanel clothes = new JPanel();
	private final JComboBox<SignatureSpell> spell = new JComboBox<>(SignatureSpell.values());
	private final JLabel searchLabel = new JLabel();
	private final IconTextField search = new IconTextField();
	private final JPanel results = new JPanel();

	public ThrallFashionscapePanel(Actions actions, ItemManager itemManager, ItemIndex index)
	{
		this.actions = actions;
		this.itemManager = itemManager;
		this.index = index;

		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

		JLabel title = new JLabel("Thrall Fashionscape");
		title.setFont(FontManager.getRunescapeBoldFont());
		title.setForeground(Color.WHITE);
		add(left(title));

		JLabel note = new JLabel("<html>Cosmetic only. Only you see this.<br>Your thrall's damage is unchanged.</html>");
		note.setFont(FontManager.getRunescapeSmallFont());
		note.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		add(left(note));
		add(Box.createVerticalStrut(8));

		JPanel types = new JPanel(new GridLayout(1, 3, 4, 0));
		ButtonGroup group = new ButtonGroup();
		for (ThrallType t : ThrallType.values())
		{
			JToggleButton button = new JToggleButton(t.getStyle());
			button.setToolTipText(t.getDisplayName() + " thrall");
			button.setFocusable(false);
			button.addActionListener(e ->
			{
				type = t;
				refresh();
			});
			group.add(button);
			types.add(button);
			typeButtons.put(t, button);
		}
		add(left(types));
		add(Box.createVerticalStrut(6));

		dressed.setFocusable(false);
		dressed.addActionListener(e ->
		{
			if (!updating)
			{
				actions.setDressed(type, dressed.isSelected());
			}
		});
		add(fitted(dressed));
		add(Box.createVerticalStrut(6));

		JPanel presets = new JPanel(new GridLayout(1, 3, 4, 0));
		for (Preset preset : new Preset[]{Preset.MAX, Preset.MID, Preset.NONE})
		{
			JButton button = new JButton(preset.getDisplayName());
			button.setToolTipText(preset.getDescription());
			button.setFocusable(false);
			button.addActionListener(e -> actions.choosePreset(type, preset));
			presets.add(button);
		}
		presetLabel.setFont(FontManager.getRunescapeSmallFont());
		presetLabel.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		add(fitted(presetLabel));
		add(left(presets));
		add(Box.createVerticalStrut(8));

		for (Slot slot : Slot.values())
		{
			rows[slot.ordinal()] = new SlotRow(slot.ordinal(), slot.getDisplayName());
			add(left(rows[slot.ordinal()]));
			add(Box.createVerticalStrut(2));
		}
		rows[SPEC_ROW] = new SlotRow(SPEC_ROW, "Spec weapon");
		rows[SPEC_ROW].setToolTipText("Shown in your thrall's hand during a cosmetic spec");
		add(left(rows[SPEC_ROW]));
		clothes.setLayout(new BoxLayout(clothes, BoxLayout.Y_AXIS));
		add(fitted(clothes));
		add(Box.createVerticalStrut(6));

		JLabel spellTitle = new JLabel("Signature spell");
		spellTitle.setFont(FontManager.getRunescapeSmallFont());
		spellTitle.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		add(left(spellTitle));
		spell.setFocusable(false);
		spell.setToolTipText("A casting look your thrall shows now and then (None by default). No spell is cast.");
		spell.addActionListener(e ->
		{
			if (!updating && spell.getSelectedItem() != null)
			{
				actions.setSpell(type, (SignatureSpell) spell.getSelectedItem());
			}
		});
		add(left(spell));
		add(Box.createVerticalStrut(10));

		searchLabel.setFont(FontManager.getRunescapeSmallFont());
		searchLabel.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		add(fitted(searchLabel));
		search.setIcon(IconTextField.Icon.SEARCH);
		search.setPreferredSize(new Dimension(PANEL_WIDTH - 20, 30));
		search.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		search.setHoverBackgroundColor(ColorScheme.DARK_GRAY_HOVER_COLOR);
		search.getDocument().addDocumentListener(new DocumentListener()
		{
			@Override
			public void insertUpdate(DocumentEvent e)
			{
				showResults();
			}

			@Override
			public void removeUpdate(DocumentEvent e)
			{
				showResults();
			}

			@Override
			public void changedUpdate(DocumentEvent e)
			{
				showResults();
			}
		});
		add(left(search));
		add(Box.createVerticalStrut(4));
		results.setLayout(new BoxLayout(results, BoxLayout.Y_AXIS));
		add(fitted(results));

		typeButtons.get(type).setSelected(true);
		refresh();
	}

	/** Shows the current outfit of the selected type; call after any change. */
	public void refresh()
	{
		updating = true;
		try
		{
			Outfit outfit = actions.getOutfit(type);
			Preset preset = actions.getPreset(type);
			dressed.setText("Dress my " + type.getDisplayName().toLowerCase() + " thrall");
			dressed.setSelected(actions.isDressed(type));
			presetLabel.setText("Preset: " + preset.getDisplayName());
			spell.setSelectedItem(outfit.getSpell());

			int[] ids = new int[rows.length];
			for (Slot slot : Slot.values())
			{
				ids[slot.ordinal()] = outfit.get(slot);
			}
			ids[SPEC_ROW] = outfit.getSpecWeapon();
			for (int i = 0; i < rows.length; i++)
			{
				rows[i].show(ids[i]);
				rows[i].setBorder(i == selectedRow ? SELECTED_BORDER : ROW_BORDER);
			}
			actions.lookupNames(ids, names ->
			{
				for (int i = 0; i < rows.length; i++)
				{
					rows[i].name(ids[i], names.get(ids[i]));
				}
			});
			clothes.removeAll();
			for (Garment garment : outfit.getClothes())
			{
				clothes.add(Box.createVerticalStrut(2));
				clothes.add(wornRow(garment));
			}
			clothes.revalidate();
			clothes.repaint();
			searchLabel.setText("Search items for: " + rows[selectedRow].title);
		}
		finally
		{
			updating = false;
		}
		showResults();
	}

	private void select(int row)
	{
		selectedRow = row;
		refresh();
		search.requestFocusInWindow();
	}

	private void showResults()
	{
		results.removeAll();
		String query = search.getText();
		List<Garment> garments = query == null ? List.of() : Garment.search(query, type.getBody());
		for (Garment garment : garments)
		{
			results.add(resultRow(null, garment.getDisplayName(), "Wear " + garment.getDisplayName(),
				() -> actions.wear(type, garment.getKind(), garment)));
		}
		if (query == null || query.trim().length() < 2)
		{
			results.add(hint("Type at least 2 letters."));
		}
		else if (!index.isReady())
		{
			results.add(hint("Loading item list..."));
			actions.buildIndex(this::showResults);
		}
		else
		{
			Slot slot = selectedRow == SPEC_ROW ? Slot.WEAPON : Slot.values()[selectedRow];
			List<ItemIndex.Entry> found = index.search(query, slot, RESULT_LIMIT);
			if (found.isEmpty() && garments.isEmpty())
			{
				results.add(hint("No " + slot.getDisplayName().toLowerCase() + " items match."));
			}
			for (ItemIndex.Entry entry : found)
			{
				JLabel icon = new JLabel();
				icon.setPreferredSize(new Dimension(36, 32));
				itemManager.getImage(entry.getId()).addTo(icon);
				results.add(resultRow(icon, entry.getName() + (entry.isTwoHanded() ? " (2h)" : ""),
					"Wear " + entry.getName() + " (item " + entry.getId() + ")", () -> choose(entry.getId())));
			}
		}
		results.revalidate();
		results.repaint();
	}

	/** Puts an item in the selected row. */
	private void choose(int itemId)
	{
		if (selectedRow == SPEC_ROW)
		{
			actions.setSpecWeapon(type, itemId);
		}
		else
		{
			actions.setItem(type, Slot.values()[selectedRow], itemId);
		}
	}

	/** One worn piece of clothing and a button to take it off. */
	private JComponent wornRow(Garment garment)
	{
		JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		row.setBorder(ROW_BORDER);
		JPanel text = new JPanel(new GridLayout(2, 1));
		text.setOpaque(false);
		JLabel kind = new JLabel(garment.getKind().getDisplayName());
		kind.setFont(FontManager.getRunescapeSmallFont());
		kind.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		JLabel name = new JLabel(garment.getDisplayName());
		name.setForeground(Color.WHITE);
		text.add(kind);
		text.add(name);
		row.add(text, BorderLayout.CENTER);
		row.add(clearButton(() -> actions.wear(type, garment.getKind(), null)), BorderLayout.EAST);
		return left(row);
	}

	private static JButton clearButton(Runnable clear)
	{
		JButton button = new JButton("x");
		button.setFocusable(false);
		button.setToolTipText("Remove");
		button.setMargin(new Insets(0, 4, 0, 4));
		button.addActionListener(e -> clear.run());
		return button;
	}

	/**
	 * @param icon its picture, or null for none
	 */
	private static JComponent resultRow(JLabel icon, String text, String tooltip, Runnable click)
	{
		JPanel row = new JPanel(new BorderLayout(6, 0));
		row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		row.setBorder(icon == null ? ROW_BORDER : BorderFactory.createEmptyBorder(2, 4, 2, 4));
		row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		JLabel name = new JLabel(text);
		name.setForeground(Color.WHITE);
		if (icon != null)
		{
			row.add(icon, BorderLayout.WEST);
		}
		row.add(name, BorderLayout.CENTER);
		row.setToolTipText(tooltip);
		row.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mouseClicked(MouseEvent e)
			{
				click.run();
			}

			@Override
			public void mouseEntered(MouseEvent e)
			{
				row.setBackground(ColorScheme.DARK_GRAY_HOVER_COLOR);
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
			}
		});
		JPanel wrap = new JPanel(new BorderLayout());
		wrap.setBorder(BorderFactory.createEmptyBorder(0, 0, 2, 0));
		wrap.add(row);
		return left(wrap);
	}

	private static JComponent hint(String text)
	{
		JLabel label = new JLabel(text);
		label.setFont(FontManager.getRunescapeSmallFont());
		label.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
		return left(label);
	}

	/**
	 * Holds a component whose height changes after it is added (text set later, search results), at full width
	 * and always at its current height. {@link #left} fixes the height when called, which would keep such a
	 * component squeezed to its empty height.
	 */
	private static JComponent fitted(JComponent component)
	{
		JPanel holder = new JPanel(new BorderLayout())
		{
			@Override
			public Dimension getMaximumSize()
			{
				return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
			}
		};
		holder.setOpaque(false);
		holder.setAlignmentX(LEFT_ALIGNMENT);
		holder.add(component, BorderLayout.CENTER);
		return holder;
	}

	/** Lines a component up on the left at full width and its current height, for components that don't change. */
	private static <T extends JComponent> T left(T component)
	{
		component.setAlignmentX(LEFT_ALIGNMENT);
		component.setMaximumSize(new Dimension(Integer.MAX_VALUE, component.getPreferredSize().height));
		return component;
	}

	/** One slot: its item's icon and name, a button to clear it; click to search for that slot. */
	private final class SlotRow extends JPanel
	{
		private final int row;
		private final String title;
		private final JLabel icon = new JLabel();
		private final JLabel name = new JLabel();
		private final JButton clear;
		private int itemId = Outfit.NONE;

		SlotRow(int row, String title)
		{
			super(new BorderLayout(6, 0));
			this.row = row;
			this.title = title;
			setBackground(ColorScheme.DARKER_GRAY_COLOR);
			setBorder(ROW_BORDER);
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

			icon.setPreferredSize(new Dimension(36, 32));
			icon.setHorizontalAlignment(SwingConstants.CENTER);
			JPanel text = new JPanel(new GridLayout(2, 1));
			text.setOpaque(false);
			JLabel slotLabel = new JLabel(title);
			slotLabel.setFont(FontManager.getRunescapeSmallFont());
			slotLabel.setForeground(ColorScheme.LIGHT_GRAY_COLOR);
			name.setForeground(Color.WHITE);
			text.add(slotLabel);
			text.add(name);

			clear = clearButton(() ->
			{
				if (row == SPEC_ROW)
				{
					actions.setSpecWeapon(type, Outfit.NONE);
				}
				else
				{
					actions.setItem(type, Slot.values()[row], Outfit.NONE);
				}
			});

			add(icon, BorderLayout.WEST);
			add(text, BorderLayout.CENTER);
			add(clear, BorderLayout.EAST);
			addMouseListener(new MouseAdapter()
			{
				@Override
				public void mouseClicked(MouseEvent e)
				{
					select(SlotRow.this.row);
				}
			});
		}

		void show(int itemId)
		{
			if (itemId != this.itemId)
			{
				this.itemId = itemId;
				icon.setIcon(null);
				if (itemId != Outfit.NONE)
				{
					itemManager.getImage(itemId).addTo(icon);
				}
			}
			clear.setVisible(itemId != Outfit.NONE);
			if (itemId == Outfit.NONE)
			{
				name.setText("None");
			}
		}

		void name(int itemId, String itemName)
		{
			if (itemId == this.itemId && itemId != Outfit.NONE)
			{
				name.setText(itemName == null ? "Item " + itemId : itemName);
			}
		}
	}
}

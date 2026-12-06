/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import java.awt.Dimension;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntSupplier;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;

import static com.loadoutstudio.StudioPanel.button;
import static com.loadoutstudio.StudioPanel.info;
import static com.loadoutstudio.StudioPanel.row;
import static com.loadoutstudio.StudioPanel.scroll;
import static com.loadoutstudio.StudioPanel.watch;

final class SetupImportSelection
{
	static void install(JPanel controls, ExistingSetupReader.Result result, IntSupplier remainingSlots,
			BooleanSupplier canWrite, Consumer<ExistingSetupReader.Entry> open,
			BiConsumer<List<ExistingSetupReader.Entry>, Runnable> save)
	{
		JTextField query = new JTextField();
		query.setName("existingSearch");
		controls.add(query);
		DefaultListModel<ExistingSetupReader.Entry> model = new DefaultListModel<>();
		JList<ExistingSetupReader.Entry> choices = createChoices(model);
		choices.setName("existingSetups");
		choices.setCellRenderer((list, entry, index, selected, focused) ->
		{
			JCheckBox check = new JCheckBox(entry.toString(), selected);
			check.putClientProperty("html.disable", true);
			check.setBackground(selected ? StudioTheme.SELECTED : StudioTheme.CONTROL);
			check.setForeground(selected ? StudioTheme.ACCENT : StudioTheme.TEXT);
			return check;
		});
		choices.putClientProperty("html.disable", true);
		choices.setVisibleRowCount(4);
		choices.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
		Set<ExistingSetupReader.Entry> selectedEntries = new LinkedHashSet<>();
		boolean[] filtering = {false};
		Runnable filter = () ->
		{
			filtering[0] = true;
			model.clear();
			String needle = query.getText().trim().toLowerCase(Locale.ROOT);
			for (ExistingSetupReader.Entry entry : result.entries)
				if (entry.toString().toLowerCase(Locale.ROOT).contains(needle))
				{
					int index = model.size();
					model.addElement(entry);
					if (selectedEntries.contains(entry))
						choices.addSelectionInterval(index, index);
				}
			filtering[0] = false;
		};
		watch(query, filter);
		filter.run();
		JScrollPane list = scroll(choices);
		list.setPreferredSize(new Dimension(190, 96));
		list.setMaximumSize(new Dimension(500, 100));
		controls.add(list);
		JTextArea review = info("Select setups to review or copy.", 6);
		review.setName("existingReview");
		controls.add(review);
		JTextArea capacity = info("", 2);
		controls.add(capacity);
		JButton saveCopies = button("Save copies");
		JButton openCopy = button("Open copy", () ->
		{
			if (selectedEntries.size() == 1)
				open.accept(selectedEntries.iterator().next());
		});
		Runnable updateCapacity = () ->
		{
			int selected = selectedEntries.size();
			int remaining = remainingSlots.getAsInt();
			long bankTags = selectedEntries.stream().filter(entry -> entry.source.contains("Bank"))
					.count();
			capacity.setText(selected + " selected · " + remaining + " slots left in Library · max 100 per import"
					+ (bankTags == 0 ? "" : "\n" + bankTags
							+ " Bank Tag(s) lack gear slots, quantities, pouch and Spellbook."));
			saveCopies.setText(selected == 0 ? "Save copies" : "Save " + selected + (selected == 1 ? " copy" : " copies"));
			openCopy.setEnabled(selected == 1);
			saveCopies.setEnabled(canWrite.getAsBoolean() && selected > 0 && selected <= Math.min(100, remaining));
		};
		saveCopies.addActionListener(e -> save.accept(new ArrayList<>(selectedEntries), () ->
		{
			selectedEntries.clear();
			choices.clearSelection();
			updateCapacity.run();
		}));
		choices.addListSelectionListener(e ->
		{
			if (filtering[0])
				return;
			for (int i = 0; i < model.size(); i++)
				if (choices.isSelectedIndex(i))
					selectedEntries.add(model.get(i));
				else
					selectedEntries.remove(model.get(i));
			int lead = choices.getLeadSelectionIndex();
			ExistingSetupReader.Entry selected = lead >= 0 && lead < model.size() && choices.isSelectedIndex(lead)
					? model.get(lead)
					: choices.getSelectedValue();
			review.setText(selected == null
					? "Select setups to review or copy."
					: ConversionReview.imported(selected.portable, selected.source));
			review.setToolTipText(review.getText());
			updateCapacity.run();
		});
		updateCapacity.run();
		controls.add(row(saveCopies, openCopy));
		if (result.entries.isEmpty())
			review.setText("No compatible setups found in this RuneLite profile. Portable JSON/Bank Tag import remains available.");
	}

	private static JList<ExistingSetupReader.Entry> createChoices(DefaultListModel<ExistingSetupReader.Entry> model)
	{
		return new JList<>(model)
		{
			@Override
			protected void processMouseEvent(MouseEvent event)
			{
				if (SwingUtilities.isLeftMouseButton(event) && !event.isControlDown()
						&& !event.isShiftDown() && !event.isMetaDown())
				{
					if (event.getID() == MouseEvent.MOUSE_PRESSED)
					{
						int index = locationToIndex(event.getPoint());
						if (index >= 0 && getCellBounds(index, index).contains(event.getPoint()))
						{
							requestFocusInWindow();
							if (isSelectedIndex(index))
								removeSelectionInterval(index, index);
							else
								addSelectionInterval(index, index);
						}
					}
					return;
				}
				super.processMouseEvent(event);
			}

			@Override
			public boolean getScrollableTracksViewportWidth()
			{
				return true;
			}
		};
	}
}

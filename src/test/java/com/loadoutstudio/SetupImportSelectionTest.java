/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.junit.Test;

public class SetupImportSelectionTest
{
	@Test
	public void copyRetainsHiddenSelectionsUntilTheSaveSucceeds() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			ExistingSetupReader.Entry hydra = entry("Alchemical Hydra");
			ExistingSetupReader.Entry vorkath = entry("Vorkath");
			ExistingSetupReader.Result result = new ExistingSetupReader.Result();
			result.entries.addAll(List.of(hydra, vorkath));
			JPanel controls = new JPanel();
			List<List<ExistingSetupReader.Entry>> attempts = new ArrayList<>();
			SetupImportSelection.install(controls, result, () -> 2, () -> true, ignored ->
			{
				throw new AssertionError("Saving copies must not open another draft");
			}, (entries, success) ->
			{
				attempts.add(entries);
				if (attempts.size() == 2)
					success.run();
			});

			JList<?> choices = (JList<?>) OptimizationLayoutTest.find(controls, "existingSetups");
			JTextField search = (JTextField) OptimizationLayoutTest.find(controls, "existingSearch");
			search.setText("Hydra");
			choices.setSelectedIndex(0);
			search.setText("Vorkath");
			choices.setSelectedIndex(0);
			JButton copy = (JButton) OptimizationLayoutTest.find(controls, "Save 2 copies");
			assertTrue(copy.isEnabled());
			assertFalse(OptimizationLayoutTest.find(controls, "Open copy").isEnabled());
			copy.doClick();
			assertEquals(List.of(hydra, vorkath), attempts.get(0));
			assertTrue(copy.isEnabled());
			copy.doClick();
			assertEquals(List.of(hydra, vorkath), attempts.get(1));
			assertFalse(copy.isEnabled());
			search.setText("");
			assertTrue(choices.isSelectionEmpty());
		});
	}

	@Test
	public void copyRespectsRemainingCapacityAndReadOnlyStorage() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			ExistingSetupReader.Result result = new ExistingSetupReader.Result();
			result.entries.addAll(List.of(entry("Alchemical Hydra"), entry("Vorkath")));
			for (boolean writable : new boolean[]{true, false})
			{
				JPanel controls = new JPanel();
				SetupImportSelection.install(controls, result, () -> 1, () -> writable, ignored ->
				{
				}, (entries, success) ->
				{
					throw new AssertionError("Disabled copy must not save");
				});
				JList<?> choices = (JList<?>) OptimizationLayoutTest.find(controls, "existingSetups");
				choices.setSelectionInterval(0, 1);
				JButton copy = (JButton) OptimizationLayoutTest.find(controls, "Save 2 copies");
				assertFalse(copy.isEnabled());
				copy.doClick();
				choices.setSelectedIndex(0);
				assertEquals(writable, copy.isEnabled());
			}
		});
	}

	private static ExistingSetupReader.Entry entry(String name)
	{
		return new ExistingSetupReader.Entry("Inventory Setups", "PvM", SetupCodec.blank(name), true);
	}
}

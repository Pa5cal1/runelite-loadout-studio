/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;
import static org.junit.Assert.*;

import com.google.gson.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.*;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.*;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.gameval.ItemID;
import net.runelite.http.api.RuneLiteAPI;
import org.junit.Test;
public class OwnedGearPanelTest
{
	static class Host extends PanelTest.FakeHost
	{
		LoadoutStudioConfig.LibraryOrder order;
		@Override
		public void libraryOrder(LoadoutStudioConfig.LibraryOrder value)
		{
			order = value;
		}
		Consumer<JsonObject> live;
		Consumer<JsonArray> layout;
		OwnedGear owned = OwnedGearTest.gear(1, 4);
		int requests;
		@Override
		public String read(String scope)
		{
			return saved;
		}

		@Override
		public void observeGear(Consumer<JsonObject> observer)
		{
			live = observer;
		}

		@Override
		public void availableGear(JsonObject p, Consumer<OwnedGear> success, Consumer<String> error)
		{
			requests++;
			success.accept(owned);
		}

		@Override
		public void describe(int id, Consumer<StudioPanel.ItemInfo> callback)
		{
			StudioPanel.ItemInfo info = owned.items.get(id);
			callback.accept(info == null ? OwnedGearTest.item(id, "Fixture", -1) : info);
		}

		@Override
		public void updateBankFilter(JsonObject p, String scope, Consumer<String> status, Consumer<JsonArray> changed)
		{
			layout = changed;
			super.updateBankFilter(p, scope, status);
		}
	}
	static Component find(Container root, String name)
	{
		for (Component child : root.getComponents())
		{
			if (name.equals(child.getName())
					|| child instanceof AbstractButton && name.equals(((AbstractButton) child).getText())
					|| child instanceof JLabel && name.equals(((JLabel) child).getText()))
				return child;
			if (child instanceof Container)
			{
				Component result = find((Container) child, name);
				if (result != null)
					return result;
			}
		}
		return null;
	}

	static void click(Container root, String name)
	{
		if (name.equals("Check my Bank"))
		{
			((StudioPanel) root).refreshAlternatives();
			return;
		}
		AbstractButton b = (AbstractButton) find(root, name);
		assertNotNull(name, b);
		b.doClick();
	}

	static void layout(Container root)
	{
		root.doLayout();
		for (Component c : root.getComponents())
			if (c instanceof Container)
				layout((Container) c);
	}

	@Test
	public void differingSlotsShowObservedBankStockInTheirOwnTooltips() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			try
			{
				JsonObject expected = SetupCodec.blank("Checklist");
				JsonArray inventory = SetupCodec.setup(expected).getAsJsonArray("inv");
				inventory.set(0, SetupCodec.item(5952, 1));
				JsonObject required = SetupCodec.item(385, 1);
				required.addProperty("label", "Required food");
				required.addProperty(SlotPreferences.REQUIRED, true);
				inventory.set(1, required);
				inventory.set(2, SetupCodec.item(379, 1));
				int cape = EquipmentInventorySlot.CAPE.getSlotIdx();
				SetupCodec.setup(expected).getAsJsonArray("eq").set(cape, SetupCodec.item(ItemID.SKILLCAPE_MAX_WORN, 1));
				JsonObject fuzzyCape = SetupCodec.item(ItemID.SKILLCAPE_MAX_SARADOMIN2_TROUVER, 1);
				fuzzyCape.addProperty("f", true);
				inventory.set(3, fuzzyCape);
				SetupCodec.rebuildLayout(expected);
				panel.newDraft(expected);
				JsonObject current = SetupCodec.blank("Carried");
				SetupCodec.setup(current).getAsJsonArray("inv").set(2, SetupCodec.item(379, 1));
				SetupCodec.setup(current).getAsJsonArray("inv").set(9, SetupCodec.item(385, 1));
				panel.acceptLiveGear(current);
				assertTrue(findSlot(panel, "inv", 0).getToolTipText().contains("Open your Bank"));
				panel.acceptObservedBank(Map.of(385, 24, ItemID.SKILLCAPE_MAX, 2,
						ItemID.MA2_GUTHIX_CAPE, 1, ItemID.SKILLCAPE_MAX_SARADOMIN2_TROUVER, 2));
				assertTrue(findSlot(panel, "inv", 0).getToolTipText().contains("Not seen in Bank"));
				assertTrue(findSlot(panel, "inv", 1).getToolTipText().contains("Bank (last seen): 24"));
				assertTrue(findSlot(panel, "inv", 1).getToolTipText().contains("\nInventory: 1"));
				assertFalse(findSlot(panel, "inv", 2).getToolTipText().contains("Bank (last seen)"));
				assertTrue(findSlot(panel, "eq", cape).getToolTipText().contains("Bank (last seen): 2"));
				assertTrue(findSlot(panel, "inv", 3).getToolTipText().contains("Bank (last seen): 3"));
				assertNull(find(panel, "disclosure:Bank checklist"));
			}
			finally
			{
				panel.dispose();
			}
		});
	}

	static JButton findSlot(Container root, String container, int index)
	{
		for (Component child : root.getComponents())
		{
			if (child instanceof JButton && container.equals(((JButton) child).getClientProperty("slotContainer"))
					&& Integer.valueOf(index).equals(((JButton) child).getClientProperty("slotIndex")))
				return (JButton) child;
			if (child instanceof Container)
			{
				JButton found = findSlot((Container) child, container, index);
				if (found != null)
					return found;
			}
		}
		return null;
	}

	@Test
	public void ownedAlternativeRequiresSelectionKeepsOriginalUntilApplyAndSupportsUndo() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			panel.open(new SetupLibrary.Entry(OwnedGearTest.setup()));
			click(panel, "+ My gear alternatives");
			click(panel, "Check my Bank");
			JComboBox<?> choice = (JComboBox<?>) find(panel, "ownedChoice:eq:4");
			assertNotNull(choice);
			assertEquals(-1, ((StudioPanel.ItemInfo) choice.getSelectedItem()).id);
			click(panel, "Use selected alternatives");
			click(panel, "Save");
			assertEquals(1,
					SetupCodec
							.id(SetupCodec.setup(SetupLibrary.read(host.saved, RuneLiteAPI.GSON).setups.get(0).portable)
									.getAsJsonArray("eq").get(4)));
			click(panel, "Check my Bank");
			((JComboBox<?>) find(panel, "ownedChoice:eq:4")).setSelectedIndex(1);
			click(panel, "Use selected alternatives");
			click(panel, "Save");
			assertEquals(2,
					SetupCodec
							.id(SetupCodec.setup(SetupLibrary.read(host.saved, RuneLiteAPI.GSON).setups.get(0).portable)
									.getAsJsonArray("eq").get(4)));
			click(panel, "Undo alternatives");
			click(panel, "Save");
			assertEquals(1,
					SetupCodec
							.id(SetupCodec.setup(SetupLibrary.read(host.saved, RuneLiteAPI.GSON).setups.get(0).portable)
									.getAsJsonArray("eq").get(4)));
			panel.dispose();
		});
	}

	@Test
	public void unknownBankDoesNotInventOwnership() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			host.owned = new OwnedGear(Collections.emptyMap(), Collections.emptyMap(), 0, false);
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			panel.open(new SetupLibrary.Entry(OwnedGearTest.setup()));
			click(panel, "Check my Bank");
			assertNull(find(panel, "Use selected alternatives"));
			assertNull(find(panel, "Check my Bank"));
			panel.dispose();
		});
	}

	@Test
	public void liveComparisonUpdatesWithoutReplacingNotesEditorAndClearsAtLogout() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			SetupLibrary.Entry entry = new SetupLibrary.Entry(OwnedGearTest.setup());
			panel.open(entry);
			JTextArea notes = (JTextArea) find(panel, "loadoutNotes");
			host.live.accept(SetupCodec.blank("Actual"));
			assertEquals("Worn gear: 1 difference", ((JLabel) find(panel, "gearReadiness")).getText());
			host.live.accept(entry.portable);
			assertEquals("Worn gear: matches setup", ((JLabel) find(panel, "gearReadiness")).getText());
			assertSame(notes, find(panel, "loadoutNotes"));
			host.live.accept(null);
			assertEquals("Worn gear: log in to check", ((JLabel) find(panel, "gearReadiness")).getText());
			panel.dispose();
			assertNull(host.live);
		});
	}

	@Test
	public void changedNativeLayoutPersistsWithSaveAndLateLayoutCannotAffectAnotherDraft() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			panel.open(new SetupLibrary.Entry(OwnedGearTest.setup()));
			Consumer<JsonArray> old = host.layout;
			JsonArray cells = new JsonArray();
			cells.add(1);
			old.accept(cells);
			click(panel, "Save");
			SetupLibrary.Entry saved = SetupLibrary.read(host.saved, RuneLiteAPI.GSON).setups.get(0);
			assertEquals(BankLayouts.Mode.CUSTOM, saved.bankLayout);
			assertEquals(cells, saved.portable.getAsJsonArray("layout"));
			panel.open(new SetupLibrary.Entry(SetupCodec.blank("Other")));
			old.accept(cells);
			click(panel, "Save");
			assertEquals(2, SetupLibrary.read(host.saved, RuneLiteAPI.GSON).setups.size());
			assertEquals(0, SetupCodec.id(SetupCodec.setup(host.selectedBankSetup).getAsJsonArray("eq").get(4)) + 1);
			panel.dispose();
		});
	}

	@Test
	public void libraryUpgradeIsSelectiveAndUndoPreservesOtherSetups() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			SetupLibrary library = new SetupLibrary();
			SetupLibrary.Entry one = new SetupLibrary.Entry(OwnedGearTest.setup()),
					two = new SetupLibrary.Entry(OwnedGearTest.setup());
			library.setups.add(one);
			library.setups.add(two);
			host.saved = library.serialize(RuneLiteAPI.GSON);
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			panel.replaceLibraryItems(OwnedGearTest.item(1, "Bandos chestplate", 4),
					OwnedGearTest.item(2, "Fighter torso", 4), Collections.singleton(one.id));
			SetupLibrary changed = SetupLibrary.read(host.saved, RuneLiteAPI.GSON);
			assertEquals(2, SetupCodec.id(SetupCodec.setup(changed.find(one.id).portable).getAsJsonArray("eq").get(4)));
			assertEquals(1, SetupCodec.id(SetupCodec.setup(changed.find(two.id).portable).getAsJsonArray("eq").get(4)));
			panel.undoUpgrade();
			assertEquals(1,
					SetupCodec
							.id(SetupCodec.setup(SetupLibrary.read(host.saved, RuneLiteAPI.GSON).find(one.id).portable)
									.getAsJsonArray("eq").get(4)));
			panel.dispose();
		});
	}

	@Test
	public void alternativesStayInsideNarrowSidebar() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			try
			{
				for (int width : new int[]{220, 260})
				{
					Host host = new Host();
					StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
					panel.setSize(width, 900);
					panel.open(new SetupLibrary.Entry(OwnedGearTest.setup()));
					click(panel, "+ My gear alternatives");
					click(panel, "Check my Bank");
					layout(panel);
					layout(panel);
					Component choice = find(panel, "ownedChoice:eq:4");
					assertNotNull(choice);
					assertTrue(choice.getWidth() > 100);
					assertTrue(choice.getWidth() <= width);
					BufferedImage image = new BufferedImage(width, 900, BufferedImage.TYPE_INT_RGB);
					Graphics2D graphics = image.createGraphics();
					panel.printAll(graphics);
					graphics.dispose();
					File dir = new File("build/previews/owned-alternatives");
					dir.mkdirs();
					ImageIO.write(image, "png", new File(dir, width + "-alternatives.png"));
					panel.dispose();
				}
			}
			catch (Exception e)
			{
				throw new AssertionError(e);
			}
		});
	}

	@Test
	public void unrelatedNotesDoNotInvalidateAlternativesAndUndoCannotEraseLaterNotes() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			panel.open(new SetupLibrary.Entry(OwnedGearTest.setup()));
			click(panel, "Check my Bank");
			((JComboBox<?>) find(panel, "ownedChoice:eq:4")).setSelectedIndex(1);
			((JTextArea) find(panel, "loadoutNotes")).setText("New notes");
			click(panel, "Use selected alternatives");
			click(panel, "Save");
			assertEquals(2,
					SetupCodec
							.id(SetupCodec.setup(SetupLibrary.read(host.saved, RuneLiteAPI.GSON).setups.get(0).portable)
									.getAsJsonArray("eq").get(4)));
			assertEquals("New notes", ((JTextArea) find(panel, "loadoutNotes")).getText());
			((JTextArea) find(panel, "loadoutNotes")).setText("Later notes");
			try
			{
				panel.undoAlternatives();
				fail();
			}
			catch (IllegalStateException expected)
			{
			}
			assertEquals("Later notes", ((JTextArea) find(panel, "loadoutNotes")).getText());
			panel.dispose();
		});
	}

	@Test
	public void upgradeFailureLeavesSavedLibraryAndDraftIntact() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host()
			{
				@Override
				public void save(String scope, String text)
				{
					throw new IllegalStateException("Storage unavailable");
				}
			};
			SetupLibrary library = new SetupLibrary();
			SetupLibrary.Entry entry = new SetupLibrary.Entry(OwnedGearTest.setup());
			library.setups.add(entry);
			host.saved = library.serialize(RuneLiteAPI.GSON);
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			try
			{
				panel.replaceLibraryItems(OwnedGearTest.item(1, "Bandos chestplate", 4),
						OwnedGearTest.item(2, "Fighter torso", 4), Collections.singleton(entry.id));
				fail();
			}
			catch (IllegalStateException expected)
			{
			}
			assertEquals(1,
					SetupCodec.id(
							SetupCodec.setup(SetupLibrary.read(host.saved, RuneLiteAPI.GSON).find(entry.id).portable)
									.getAsJsonArray("eq").get(4)));
			panel.dispose();
		});
	}

	@Test
	public void movingAnAlphabeticalRowKeepsItsVisibleNeighbours() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			SetupLibrary library = new SetupLibrary();
			SetupLibrary.Entry b = new SetupLibrary.Entry(SetupCodec.blank("B"));
			SetupLibrary.Entry c = new SetupLibrary.Entry(SetupCodec.blank("C"));
			SetupLibrary.Entry a = new SetupLibrary.Entry(SetupCodec.blank("A"));
			library.setups.addAll(Arrays.asList(b, c, a));
			host.saved = library.serialize(RuneLiteAPI.GSON);
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			panel.moveSetup(b.id, -1);
			SetupLibrary result = SetupLibrary.read(host.saved, RuneLiteAPI.GSON);
			assertEquals(b.id, result.setups.get(0).id);
			assertEquals(a.id, result.setups.get(1).id);
			assertEquals(c.id, result.setups.get(2).id);
			assertEquals(LoadoutStudioConfig.LibraryOrder.MANUAL, host.order);
			panel.dispose();
		});
	}

	@Test
	public void recentAndManualOrderingPersistInOwnLibrary() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host()
			{
				@Override
				public LoadoutStudioConfig settings()
				{
					return new LoadoutStudioConfig()
					{
						@Override
						public LibraryOrder libraryOrder()
						{
							return LibraryOrder.RECENT;
						}
					};
				}
			};
			SetupLibrary library = new SetupLibrary();
			SetupLibrary.Entry one = new SetupLibrary.Entry(SetupCodec.blank("Zulrah")),
					two = new SetupLibrary.Entry(SetupCodec.blank("Vorkath"));
			library.setups.add(one);
			library.setups.add(two);
			host.saved = library.serialize(RuneLiteAPI.GSON);
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			panel.open(one);
			assertTrue(SetupLibrary.read(host.saved, RuneLiteAPI.GSON).find(one.id).lastOpened > 0);
			panel.moveSetup(two.id, -1);
			assertEquals(two.id, SetupLibrary.read(host.saved, RuneLiteAPI.GSON).setups.get(0).id);
			assertEquals(LoadoutStudioConfig.LibraryOrder.MANUAL, host.order);
			assertNull(find(panel, "librarySort"));
			panel.dispose();
		});
	}
}

/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;
import static org.junit.Assert.*;

import java.util.*;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;
import net.runelite.api.*;
import net.runelite.api.widgets.Widget;
import net.runelite.http.api.RuneLiteAPI;
import org.junit.Test;
public class NativeBankMenuTest
{
	/** Reproduce the client's parent==root assertion when another submenu opens. */
	private static class NativeMenu implements Menu
	{
		final int depth;
		final List<MenuEntry> entries = new ArrayList<>();
		NativeMenu(int depth)
		{
			this.depth = depth;
		}

		public MenuEntry createMenuEntry(int index)
		{
			if (entries.size() >= (depth == 0 ? 500 : 64))
				throw new IllegalStateException("Native menu is full");
			Entry e = new Entry(this);
			entries.add(index < 0 ? entries.size() : index, e);
			return e;
		}

		public MenuEntry[] getMenuEntries()
		{
			return entries.toArray(new MenuEntry[0]);
		}

		public void setMenuEntries(MenuEntry[] e)
		{
			entries.clear();
			entries.addAll(Arrays.asList(e));
		}

		public void removeMenuEntry(MenuEntry e)
		{
			entries.remove(e);
		}

		public int getMenuX()
		{
			return 0;
		}

		public int getMenuY()
		{
			return 0;
		}

		public int getMenuWidth()
		{
			return 0;
		}

		public int getMenuHeight()
		{
			return 0;
		}

		Entry find(String name)
		{
			return (Entry) entries.stream().filter(e -> e.getOption().equals(name)).findFirst()
					.orElseThrow(() -> new AssertionError(name));
		}
	}
	private static class Entry implements MenuEntry
	{
		final NativeMenu owner;
		String option = "", target = "";
		MenuAction type;
		int id, p0, p1, world, itemId;
		boolean force, deprioritized;
		Consumer<MenuEntry> click;
		NativeMenu sub;
		Entry(NativeMenu owner)
		{
			this.owner = owner;
		}

		public String getOption()
		{
			return option;
		}

		public MenuEntry setOption(String v)
		{
			option = v;
			return this;
		}

		public String getTarget()
		{
			return target;
		}

		public MenuEntry setTarget(String v)
		{
			target = v;
			return this;
		}

		public int getIdentifier()
		{
			return id;
		}

		public MenuEntry setIdentifier(int v)
		{
			id = v;
			return this;
		}

		public MenuAction getType()
		{
			return type;
		}

		public MenuEntry setType(MenuAction v)
		{
			type = v;
			return this;
		}

		public int getParam0()
		{
			return p0;
		}

		public MenuEntry setParam0(int v)
		{
			p0 = v;
			return this;
		}

		public int getParam1()
		{
			return p1;
		}

		public MenuEntry setParam1(int v)
		{
			p1 = v;
			return this;
		}

		public boolean isForceLeftClick()
		{
			return force;
		}

		public MenuEntry setForceLeftClick(boolean v)
		{
			force = v;
			return this;
		}

		public int getWorldViewId()
		{
			return world;
		}

		public MenuEntry setWorldViewId(int v)
		{
			world = v;
			return this;
		}

		public boolean isDeprioritized()
		{
			return deprioritized;
		}

		public MenuEntry setDeprioritized(boolean v)
		{
			deprioritized = v;
			return this;
		}

		public MenuEntry onClick(Consumer<MenuEntry> v)
		{
			click = v;
			return this;
		}

		public Consumer<MenuEntry> onClick()
		{
			return click;
		}

		public boolean isItemOp()
		{
			return false;
		}

		public int getItemOp()
		{
			return 0;
		}

		public int getItemId()
		{
			return itemId;
		}

		public MenuEntry setItemId(int v)
		{
			itemId = v;
			return this;
		}

		public Widget getWidget()
		{
			return null;
		}

		public NPC getNpc()
		{
			return null;
		}

		public Player getPlayer()
		{
			return null;
		}

		public Actor getActor()
		{
			return null;
		}

		public Menu getSubMenu()
		{
			return sub;
		}

		public Menu createSubMenu()
		{
			if (owner.depth != 0)
				throw new AssertionError("Native submenu parent must be root");
			sub = new NativeMenu(1);
			return sub;
		}

		public void deleteSubMenu()
		{
			sub = null;
		}

		void click()
		{
			assertNotNull(click);
			click.accept(this);
		}
	}
	@Test
	public void layoutAndSavedLinksNeverCreateSecondLevelMenusAndKeepNativeWornAction()
	{
		NativeMenu root = new NativeMenu(0);
		MenuEntry nativeEntry = root.createMenuEntry(-1).setOption("Show worn items").setType(MenuAction.CC_OP);
		List<String> opened = new ArrayList<>();
		StudioBankMenu.add(root, true, true, true,
				Collections.singletonList(new StudioPanel.BankSection("Bossing",
						Arrays.asList(new StudioPanel.QuickLink("one", "First"),
								new StudioPanel.QuickLink("two", "Second")))),
				action ->
				{
				}, opened::add);
		assertSame(nativeEntry, root.getMenuEntries()[0]);
		NativeMenu sub = root.find("Loadout:").sub;
		assertEquals(4, sub.entries.size());
		for (MenuEntry parent : root.entries)
			if (parent.getSubMenu() != null)
				for (MenuEntry entry : parent.getSubMenu().getMenuEntries())
				{
					assertNull(entry.getSubMenu());
					assertNotNull(entry.onClick());
				}
		sub.find("Layout: Preset");
		root.find("Show bank");
		sub.find("Layout: Zigzag (bottom first)");
		root.find("Loadout setups: Bossing").sub.find("Open: Second").click();
		assertEquals(Collections.singletonList("two"), opened);
	}

	@Test
	public void flatPresetZigzagClearAndReturnStillDispatchToTheCurrentDraft() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			BankMenuWorkflowTest.Host host = new BankMenuWorkflowTest.Host();
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			com.google.gson.JsonObject p = SetupCodec.blank("Flat menu");
			SetupCodec.setup(p).getAsJsonArray("inv").set(2, SetupCodec.item(560, 15000));
			SetupCodec.rebuildLayout(p);
			panel.newDraft(p);
			NativeMenu root = new NativeMenu(0);
			StudioBankMenu.add(root, true, false, true, Collections.emptyList(), a -> a.accept(panel), id -> fail());
			NativeMenu menu = root.find("Loadout:").sub;
			menu.find("Layout: Zigzag (bottom first)").click();
			assertTrue(host.explicit);
			assertEquals(BankLayouts.generate(p, BankLayouts.Mode.ZIGZAG, true), host.selectedBankSetup.get("layout"));
			menu.find("Clear filter").click();
			assertFalse(SetupCodec.setup(host.selectedBankSetup).get("fb").getAsBoolean());
			root.find("Return to loadout").click();
			assertTrue(SetupCodec.setup(host.selectedBankSetup).get("fb").getAsBoolean());
			panel.dispose();
		});
	}

	@Test
	public void largeSectionsKeepEverySetupInRootLevelPages()
	{
		NativeMenu root = new NativeMenu(0);
		List<StudioPanel.QuickLink> setups = new ArrayList<>();
		for (int i = 1; i <= 31; i++)
			setups.add(new StudioPanel.QuickLink("id" + i, "Setup " + i));
		List<String> opened = new ArrayList<>();
		StudioBankMenu.add(root, false, false, false,
				Collections.singletonList(new StudioPanel.BankSection("Clues", setups)), action -> fail(), opened::add);
		assertEquals(15, root.find("Loadout setups: Clues (1–15)").sub.entries.size());
		assertEquals(15, root.find("Loadout setups: Clues (16–30)").sub.entries.size());
		root.find("Loadout setups: Clues (31–31)").sub.find("Open: Setup 31").click();
		assertEquals(Collections.singletonList("id31"), opened);
	}

	@Test
	public void crowdedRootPreservesTheNativeActionAndDoesNotExceedCapacity()
	{
		NativeMenu root = new NativeMenu(0);
		for (int i = 0; i < 499; i++)
			root.createMenuEntry(-1).setOption("Existing " + i);
		MenuEntry worn = root.getMenuEntries()[498].setOption("Show worn items").setType(MenuAction.CC_OP);
		List<StudioPanel.BankSection> sections = List.of(new StudioPanel.BankSection("Raids",
				List.of(new StudioPanel.QuickLink("cox", "CoX"))));
		StudioBankMenu.add(root, true, true, true, sections, action ->
		{
		}, id -> fail());
		assertEquals(500, root.entries.size());
		assertSame(worn, root.entries.get(499));
		root.find("Show bank");
		StudioBankMenu.add(root, true, true, true, sections, action -> fail(), id -> fail());
		assertEquals(500, root.entries.size());
	}

	@Test
	public void menuTogglesKeepOnlyAllowedActionsAndNoSelectionCanStillOpenASavedSetup()
	{
		NativeMenu root = new NativeMenu(0);
		StudioBankMenu.add(root, true, false, false, Collections.emptyList(), a ->
		{
		}, id ->
		{
		});
		assertEquals(1, root.find("Loadout:").sub.entries.size());
		root.find("Return to loadout");
		NativeMenu empty = new NativeMenu(0);
		StudioBankMenu.add(empty, false, false, true, Collections.emptyList(), a -> fail(), id -> fail());
		assertEquals(0, empty.entries.size());
		NativeMenu links = new NativeMenu(0);
		List<String> opened = new ArrayList<>();
		SetupLibrary library = new SetupLibrary();
		SetupLibrary.Section section = new SetupLibrary.Section("Skilling");
		library.sections.add(section);
		library.sections.add(new SetupLibrary.Section("Empty"));
		for (int i = 0; i < 8; i++)
		{
			SetupLibrary.Entry entry = new SetupLibrary.Entry(SetupCodec.blank("Setup " + i));
			entry.section = section.id;
			entry.archived = i == 7;
			library.setups.add(entry);
		}
		SetupLibrary.Entry unfiled = new SetupLibrary.Entry(SetupCodec.blank("Unfiled setup"));
		library.setups.add(unfiled);
		StudioBankMenu.add(links, false, false, false, StudioPanel.bankSections(library), a -> fail(), opened::add);
		assertEquals(2, links.entries.size());
		NativeMenu skilling = links.find("Loadout setups: Skilling").sub;
		assertEquals(7, skilling.entries.size());
		skilling.find("Open: Setup 6").click();
		links.find("Loadout setups: Unfiled").sub.find("Open: Unfiled setup").click();
		assertEquals(Arrays.asList(library.setups.get(6).id, unfiled.id), opened);
	}
}

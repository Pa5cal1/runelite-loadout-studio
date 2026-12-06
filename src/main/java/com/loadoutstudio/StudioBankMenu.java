/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;
import java.util.List;
import java.util.function.Consumer;
import net.runelite.api.Menu;
import net.runelite.api.MenuAction;
/** The native client permits submenus only directly below the root menu. */
final class StudioBankMenu
{
	static final String SECTION_PREFIX = "Loadout setups: ";
	private static final int SETUPS_PER_SUBMENU = 15;
	// RuneLite 1.13.8 allocates 500 entries in the root minimenu.
	static final int ROOT_MENU_CAPACITY = 500;

	static void add(Menu root, boolean selected, boolean showingLoadout, boolean layouts,
			List<StudioPanel.BankSection> sections,
			Consumer<Consumer<StudioPanel>> dispatch, Consumer<String> open)
	{
		if (!selected && sections.isEmpty())
			return;
		int available = ROOT_MENU_CAPACITY - root.getMenuEntries().length;
		if (available <= 0)
			return;
		if (selected)
			available--;
		if (selected && available > 0)
		{
			// Reserve the native root slot for Show bank / Return to loadout first.
			Menu menu = root.createMenuEntry(-1).setOption("Loadout:").setType(MenuAction.RUNELITE).createSubMenu();
			available--;
			action(menu, "Clear filter", () -> dispatch.accept(StudioPanel::clearFromBankMenu));
			if (layouts)
			{
				action(menu, "Layout: Preset",
						() -> dispatch.accept(p -> p.layoutFromBankMenu(BankLayouts.Mode.PRESET, false)));
				action(menu, "Layout: Zigzag (top first)",
						() -> dispatch.accept(p -> p.layoutFromBankMenu(BankLayouts.Mode.ZIGZAG, false)));
				action(menu, "Layout: Zigzag (bottom first)",
						() -> dispatch.accept(p -> p.layoutFromBankMenu(BankLayouts.Mode.ZIGZAG, true)));
			}
		}
		for (int i = sections.size() - 1; i >= 0 && available > 0; i--)
		{
			StudioPanel.BankSection section = sections.get(i);
			int count = section.setups.size();
			for (int start = (count - 1) / SETUPS_PER_SUBMENU * SETUPS_PER_SUBMENU;
					count > 0 && start >= 0 && available > 0; start -= SETUPS_PER_SUBMENU)
			{
				int end = Math.min(count, start + SETUPS_PER_SUBMENU);
				String name = SECTION_PREFIX + menuName(section.name);
				if (count > SETUPS_PER_SUBMENU)
					name += " (" + (start + 1) + "–" + end + ")";
				Menu saved = root.createMenuEntry(-1).setOption(name).setType(MenuAction.RUNELITE).createSubMenu();
				available--;
				for (int j = end - 1; j >= start; j--)
				{
					StudioPanel.QuickLink link = section.setups.get(j);
					action(saved, "Open: " + menuName(link.name), () -> open.accept(link.id));
				}
			}
		}
		if (selected)
		{
			// Keep the existing default action at the top of the native menu.
			int index = Math.max(0, root.getMenuEntries().length - 1);
			root.createMenuEntry(index).setOption(showingLoadout ? "Show bank" : "Return to loadout")
					.setType(MenuAction.RUNELITE).onClick(e -> dispatch.accept(showingLoadout
							? StudioPanel::showBankFromMenu : StudioPanel::activateFromBankMenu));
		}
	}

	private static String menuName(String name)
	{
		return name.replace("<", "").replace(">", "");
	}

	private static void action(Menu menu, String label, Runnable callback)
	{
		menu.createMenuEntry(-1).setOption(label).setType(MenuAction.RUNELITE).onClick(e -> callback.run());
	}
}

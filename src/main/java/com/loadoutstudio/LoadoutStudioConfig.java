/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import net.runelite.client.config.*;

@ConfigGroup(LoadoutStudioConfig.GROUP)
public interface LoadoutStudioConfig extends Config
{
	String GROUP = "loadout-studio";
	@ConfigSection(
			name = "Default loadouts",
			description = "Defaults for new blank, captured and Wiki loadouts; saved and explicitly imported setups keep their own values",
			position = 0,
			closedByDefault = true)
	String defaults = "defaults";
	@ConfigSection(
			name = "Comparison",
			description = "General gear comparison preferences",
			position = 1,
			closedByDefault = true)
	String comparison = "comparison";
	@ConfigSection(
			name = "Sidebar",
			description = "Library and sidebar presentation",
			position = 2,
			closedByDefault = true)
	String sidebar = "sidebar";
	@ConfigSection(
			name = "Hotkeys",
			description = "Keyboard shortcuts",
			position = 3,
			closedByDefault = true)
	String hotkeys = "hotkeys";
	@ConfigSection(
			name = "Bank",
			description = "Bank menu preferences",
			position = 4,
			closedByDefault = true)
	String bank = "bank";

	@ConfigSection(
			name = "Wiki",
			description = "On-demand public sources; no startup or background requests",
			position = 5,
			closedByDefault = true)
	String wiki = "wiki";
	@ConfigSection(
			name = "Editing",
			description = "Chatbox and loadout editing",
			position = 6,
			closedByDefault = true)
	String editing = "editing";

	@ConfigSection(
			name = "DPS",
			description = "Calculator presets, NPC shortcut and in-game estimate",
			position = 8,
			closedByDefault = true)
	String dps = "dps";

	@ConfigSection(name = "DPS infobox", description = "Choose the layout and optional combat statistics",
			position = 9, closedByDefault = true)
	String dpsInfoboxSection = "dpsInfoboxSection";

	@ConfigItem(keyName = "dpsNpcMenu", name = "DPS on NPC menu",
			description = "Add a local calculator shortcut to NPC right-click menus", section = dps, position = 0)
	default boolean dpsNpcMenu()
	{
		return true;
	}

	@ConfigItem(keyName = "dpsInfobox", name = "Show DPS infobox",
			description = "Show estimated DPS outside the Bank. Selecting DPS on an NPC also shows your measured DPS during the fight.",
			section = dpsInfoboxSection, position = 0)
	default boolean dpsInfobox()
	{
		return false;
	}

	enum InfoboxMode
	{
		STANDARD("Standard"), MINI("Mini");

		private final String label;

		InfoboxMode(String label)
		{
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	@ConfigItem(keyName = "dpsInfoboxMode", name = "Display mode",
			description = "Mini shows the icon and DPS values. Hover for all available details.",
			section = dpsInfoboxSection, position = 1)
	default InfoboxMode dpsInfoboxMode()
	{
		return InfoboxMode.STANDARD;
	}

	@ConfigItem(keyName = "dpsInfoboxMaxHit", name = "Max hit",
			description = "Show max hit below the DPS rows in the standard layout",
			section = dpsInfoboxSection, position = 2)
	default boolean dpsInfoboxMaxHit()
	{
		return false;
	}

	@ConfigItem(keyName = "dpsInfoboxAccuracy", name = "Accuracy",
			description = "Show accuracy below the DPS rows in the standard layout",
			section = dpsInfoboxSection, position = 3)
	default boolean dpsInfoboxAccuracy()
	{
		return false;
	}

	@ConfigItem(keyName = "dpsInfoboxSpeed", name = "Attack speed",
			description = "Show attack speed below the DPS rows in the standard layout",
			section = dpsInfoboxSection, position = 4)
	default boolean dpsInfoboxSpeed()
	{
		return false;
	}

	@ConfigItem(keyName = "dpsInfoboxTtk", name = "Est. TTK",
			description = "Show est. ttk below the DPS rows in the standard layout",
			section = dpsInfoboxSection, position = 5)
	default boolean dpsInfoboxTtk()
	{
		return false;
	}

	@ConfigItem(keyName = "dpsInfoboxKph", name = "Est. KPH",
			description = "Show est. kph below the DPS rows in the standard layout",
			section = dpsInfoboxSection, position = 6)
	default boolean dpsInfoboxKph()
	{
		return false;
	}

	@ConfigItem(keyName = "dpsBarrelCombat", name = "Barrel: super combat",
			description = "Include super combat in the calculator pre-pot preset", section = dps, position = 1)
	default boolean dpsBarrelCombat()
	{
		return true;
	}

	@ConfigItem(keyName = "dpsBarrelRanging", name = "Barrel: ranging",
			description = "Include ranging potion in the calculator pre-pot preset", section = dps, position = 2)
	default boolean dpsBarrelRanging()
	{
		return true;
	}

	enum MagicBoost
	{
		NONE("None", 0, 0),
		POTION("Magic potion", 4, 0),
		IMBUED_HEART("Imbued heart", 1, 10),
		SATURATED_HEART("Saturated heart", 4, 10);

		private final String label;
		private final int flat;
		private final int percent;

		MagicBoost(String label, int flat, int percent)
		{
			this.label = label;
			this.flat = flat;
			this.percent = percent;
		}

		int level(int base)
		{
			return base + flat + base * percent / 100;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	@ConfigItem(keyName = "dpsDefaultMagicBoost", name = "Magic boost",
			description = "Select which Magic boost to use by default in the calculator", section = dps, position = 3)
	default MagicBoost dpsDefaultMagicBoost()
	{
		return MagicBoost.NONE;
	}

	@ConfigItem(keyName = "dpsBarrelMagicBoost", name = "Pre-pot magic",
			description = "Simulate this Magic boost when using the calculator pre-pot preset", section = dps, position = 4)
	default MagicBoost dpsBarrelMagicBoost()
	{
		return MagicBoost.POTION;
	}

	@ConfigItem(
			keyName = "wikiFreshDays",
			name = "Refresh source after days",
			description = "On opening a source, refresh if its stored copy is older than this many days. No background polling",
			section = wiki,
			position = 0)
	@Range(
			min = 1,
			max = 30)
	default int wikiFreshDays()
	{
		return 7;
	}

	@ConfigItem(
			keyName = "autoAlternatives",
			name = "Auto-find alternatives",
			description = "Automatically determine local alternatives after opening a setup or Bank change. Off keeps manual Refresh alternatives available; never contacts the Wiki",
			section = bank,
			position = 1)
	default boolean autoAlternatives()
	{
		return true;
	}

	@ConfigItem(
			keyName = "maxAlternatives",
			name = "Alternatives per item",
			description = "Maximum number of ranked source or bundled alternatives shown per missing item",
			section = bank,
			position = 2)
	@Range(
			min = 1,
			max = 5)
	default int maxAlternatives()
	{
		return 3;
	}

	@ConfigItem(
			keyName = "autoShowAlternatives",
			name = "Auto-expand alternatives",
			description = "Automatically expand the list when owned options exist; manual expansion remains available when off",
			section = bank,
			position = 3)
	default boolean autoShowAlternatives()
	{
		return false;
	}

	@ConfigItem(
			keyName = "defaultHighlight",
			name = "Default highlighting",
			description = "Highlight differences in new setups; use each setup's marker button to override",
			section = defaults,
			position = 6)
	default boolean defaultHighlight()
	{
		return true;
	}

	@ConfigItem(
			keyName = "defaultHighlightColor",
			name = "Default highlight color",
			description = "Difference border color for new setups",
			section = defaults,
			position = 7)
	default java.awt.Color defaultHighlightColor()
	{
		return java.awt.Color.RED;
	}

	@ConfigItem(
			keyName = "defaultMissingOnly",
			name = "Default missing items only",
			description = "Highlight missing Inventory items without enforcing slot order in new setups",
			section = defaults,
			position = 8)
	default boolean defaultMissingOnly()
	{
		return false;
	}

	@ConfigItem(
			keyName = "emptyQuantityInput",
			name = "Empty quantity input",
			description = "Open amount entry empty so a new quantity can be typed immediately",
			section = editing,
			position = 0)
	default boolean emptyQuantityInput()
	{
		return true;
	}

	@ConfigItem(
			keyName = "showAttackOption",
			name = "Show attack option",
			description = "Show the saved attack option under the loadout title",
			section = sidebar,
			position = 2)
	default boolean showAttackOption()
	{
		return true;
	}
	@ConfigSection(
			name = "Support",
			description = "Local session diagnostics; nothing is uploaded automatically",
			position = 7,
			closedByDefault = true)
	String support = "support";
	@ConfigItem(
			keyName = "localDiagnostics",
			name = "Record local diagnostics",
			description = "Keep bounded technical counters in memory only. Disabling clears the session; reports are reviewed and copied manually",
			section = support,
			position = 0)
	default boolean localDiagnostics()
	{
		return true;
	}

	@ConfigItem(
			keyName = "bankLayoutMenu",
			name = "Bank layout menu",
			description = "Add Loadout Studio layout actions to Show worn items; changes only this plugin's current draft",
			section = bank,
			position = 4)
	default boolean bankLayoutMenu()
	{
		return true;
	}

	@ConfigItem(
			keyName = "respectOtherBankFilters",
			name = "Respect other Bank filters",
			description = "Yield to another active Bank Tag. Choose our Filter Bank or Auto layout action to take over. For Inventory Setups also enable its Require Active Panel for Filtering option",
			section = bank,
			position = 5)
	default boolean respectOtherBankFilters()
	{
		return true;
	}
	enum LibraryOrder
	{
		ALPHABETICAL("Alphabetical"), RECENT("Recent"), FAVORITES("Favorites first"), MANUAL("Manual");
		private final String label;
		LibraryOrder(String label)
		{
			this.label = label;
		}

		public String toString()
		{
			return label;
		}
	}
	enum DefaultLayout
	{
		PRESET, ZIGZAG;
		public String toString()
		{
			return this == PRESET ? "Preset" : "Zigzag";
		}
	}
	enum StackRule
	{
		NONE("None", "Ignore amount"), EXACT("Standard", "Exactly"), MINIMUM("Less_Than",
				"At least"), MAXIMUM("Greater_Than", "At most");
		final String code, label;
		StackRule(String code, String label)
		{
			this.code = code;
			this.label = label;
		}

		public String toString()
		{
			return label;
		}
	}
	@ConfigItem(
			keyName = "defaultLayout",
			name = "Default layout",
			description = "Initial Bank layout for new blank, captured or Wiki loadouts",
			section = defaults,
			position = 0)
	default DefaultLayout defaultLayout()
	{
		return DefaultLayout.PRESET;
	}

	@ConfigItem(
			keyName = "defaultZigzagBottom",
			name = "Zigzag bottom row first",
			description = "Starting direction for new Zigzag layouts",
			section = defaults,
			position = 1)
	default boolean defaultZigzagBottom()
	{
		return false;
	}

	@ConfigItem(
			keyName = "defaultFilterBank",
			name = "Default Filter Bank",
			description = "Enable Bank filtering for new blank, captured and Wiki loadouts",
			section = defaults,
			position = 2)
	default boolean defaultFilterBank()
	{
		return true;
	}

	@ConfigItem(
			keyName = "defaultFuzzy",
			name = "Default Fuzzy",
			description = "Initial Fuzzy rule for new slots, captures and Wiki items; existing and imported slot rules are retained",
			section = defaults,
			position = 3)
	default boolean defaultFuzzy()
	{
		return false;
	}

	@ConfigItem(
			keyName = "defaultStackRule",
			name = "Default amount rule",
			description = "Initial amount comparison for newly captured and Wiki items; entering a quantity is an explicit slot edit",
			section = defaults,
			position = 4)
	default StackRule defaultStackRule()
	{
		return StackRule.NONE;
	}

	@ConfigItem(
			keyName = "captureAttackOption",
			name = "Capture attack option",
			description = "Include the current attack option in new gear captures; existing setups are unchanged",
			section = defaults,
			position = 5)
	default boolean captureAttackOption()
	{
		return true;
	}

	@ConfigItem(
			keyName = "ignoreAmmoQuantities",
			name = "Ignore Ammo quantities",
			description = "Ignore worn Ammo and Quiver stack sizes when comparing or exporting to other formats. Loadout Studio JSON keeps them",
			section = comparison,
			position = 0)
	default boolean ignoreAmmoQuantities()
	{
		return false;
	}

	@ConfigItem(
			keyName = "checkAlternativeStock",
			name = "Check replacement stock",
			description = "Check combined Inventory and Equipment amounts before applying owned replacements. Bank observations may be outdated; other storage is not included",
			section = comparison,
			position = 1)
	default boolean checkAlternativeStock()
	{
		return true;
	}

	@ConfigItem(
			keyName = "libraryOrder",
			name = "Library order",
			description = "Choose alphabetical, recent, favorite-first or manual library order",
			section = sidebar,
			position = 0)
	default LibraryOrder libraryOrder()
	{
		return LibraryOrder.ALPHABETICAL;
	}

	@ConfigItem(
			keyName = "filterHotkey",
			name = "Toggle Bank filter",
			description = "Toggle the active Loadout Studio filter while the Bank is open",
			section = hotkeys,
			position = 0)
	default Keybind filterHotkey()
	{
		return Keybind.NOT_SET;
	}

	@ConfigItem(
			keyName = "bankMenu",
			name = "Bank setup shortcuts",
			description = "Show saved setups by Library section on the Bank worn-items button",
			section = bank,
			position = 0)
	default boolean bankMenu()
	{
		return true;
	}

	static boolean isPreferenceKey(String key)
	{
		return java.util.Arrays.asList("localDiagnostics", "libraryOrder", "ignoreAmmoQuantities", "autoAlternatives",
				"autoShowAlternatives", "maxAlternatives", "showAttackOption").contains(key);
	}
}

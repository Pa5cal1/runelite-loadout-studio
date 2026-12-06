/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import static net.runelite.api.gameval.ItemID.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Searchable real item names, excluding bank placeholders and noted copies. */
final class ItemCatalogue
{
	private static final Map<String, Integer> NAME_ALIASES = nameAliases();

	private static Map<String, Integer> nameAliases()
	{
		Map<String, Integer> aliases = new HashMap<>(Map.ofEntries(
			Map.entry("abyssal bracelet(1)", JEWL_RUNERUNNING_BRACELET_1),
			Map.entry("abyssal bracelet(2)", JEWL_RUNERUNNING_BRACELET_2),
			Map.entry("abyssal bracelet(3)", JEWL_RUNERUNNING_BRACELET_3),
			Map.entry("abyssal bracelet(4)", JEWL_RUNERUNNING_BRACELET_4),
			Map.entry("abyssal bracelet(5)", JEWL_RUNERUNNING_BRACELET_5),
			Map.entry("abyssal dagger(p)", ABYSSAL_DAGGER_P),
			Map.entry("abyssal dagger(p+)", ABYSSAL_DAGGER_P_),
			Map.entry("abyssal dagger(p++)", ABYSSAL_DAGGER_P__),
			Map.entry("echo virtus top", VIRTUS_TOP_ORNAMENT)));
		addHeraldry(aliases, "arrav", POH_HELMET_ARRAV_ADAMANT, POH_HELMET_ARRAV_RUNE,
				POH_SHIELD_ARRAV_ADAMANT, POH_SHIELD_ARRAV_RUNE);
		addHeraldry(aliases, "asgarnia", POH_HELMET_ASGARNIA_ADAMANT, POH_HELMET_ASGARNIA_RUNE,
				POH_SHIELD_ASGARNIA_ADAMANT, POH_SHIELD_ASGARNIA_RUNE);
		addHeraldry(aliases, "dorgeshuun", POH_HELMET_DORGESHUUN_ADAMANT, POH_HELMET_DORGESHUUN_RUNE,
				POH_SHIELD_DORGESHUUN_ADAMANT, POH_SHIELD_DORGESHUUN_RUNE);
		addHeraldry(aliases, "dragon", POH_HELMET_DRAGON_ADAMANT, POH_HELMET_DRAGON_RUNE,
				POH_SHIELD_DRAGON_ADAMANT, POH_SHIELD_DRAGON_RUNE);
		addHeraldry(aliases, "fairy", POH_HELMET_FAIRY_ADAMANT, POH_HELMET_FAIRY_RUNE,
				POH_SHIELD_FAIRY_ADAMANT, POH_SHIELD_FAIRY_RUNE);
		addHeraldry(aliases, "guthix", POH_HELMET_GUTHIX_ADAMANT, POH_HELMET_GUTHIX_RUNE,
				POH_SHIELD_GUTHIX_ADAMANT, POH_SHIELD_GUTHIX_RUNE);
		addHeraldry(aliases, "ham", POH_HELMET_HAM_ADAMANT, POH_HELMET_HAM_RUNE,
				POH_SHIELD_HAM_ADAMANT, POH_SHIELD_HAM_RUNE);
		addHeraldry(aliases, "horse", POH_HELMET_HORSE_ADAMANT, POH_HELMET_HORSE_RUNE,
				POH_SHIELD_HORSE_ADAMANT, POH_SHIELD_HORSE_RUNE);
		addHeraldry(aliases, "jogre", POH_HELMET_JOGRE_ADAMANT, POH_HELMET_JOGRE_RUNE,
				POH_SHIELD_JOGRE_ADAMANT, POH_SHIELD_JOGRE_RUNE);
		addHeraldry(aliases, "kandarin", POH_HELMET_KANDARIN_ADAMANT, POH_HELMET_KANDARIN_RUNE,
				POH_SHIELD_KANDARIN_ADAMANT, POH_SHIELD_KANDARIN_RUNE);
		addHeraldry(aliases, "misthalin", POH_HELMET_MISTHALIN_ADAMANT, POH_HELMET_MISTHALIN_RUNE,
				POH_SHIELD_MISTHALIN_ADAMANT, POH_SHIELD_MISTHALIN_RUNE);
		addHeraldry(aliases, "money", POH_HELMET_MONEY_ADAMANT, POH_HELMET_MONEY_RUNE,
				POH_SHIELD_MONEY_ADAMANT, POH_SHIELD_MONEY_RUNE);
		addHeraldry(aliases, "saradomin", POH_HELMET_SARADOMIN_ADAMANT, POH_HELMET_SARADOMIN_RUNE,
				POH_SHIELD_SARADOMIN_ADAMANT, POH_SHIELD_SARADOMIN_RUNE);
		addHeraldry(aliases, "skull", POH_HELMET_SKULL_ADAMANT, POH_HELMET_SKULL_RUNE,
				POH_SHIELD_SKULL_ADAMANT, POH_SHIELD_SKULL_RUNE);
		addHeraldry(aliases, "varrock", POH_HELMET_VARROCK_ADAMANT, POH_HELMET_VARROCK_RUNE,
				POH_SHIELD_VARROCK_ADAMANT, POH_SHIELD_VARROCK_RUNE);
		addHeraldry(aliases, "zamorak", POH_HELMET_ZAMORAK_ADAMANT, POH_HELMET_ZAMORAK_RUNE,
				POH_SHIELD_ZAMORAK_ADAMANT, POH_SHIELD_ZAMORAK_RUNE);
		return Map.copyOf(aliases);
	}

	private static void addHeraldry(Map<String, Integer> aliases, String crest, int adamantHelm, int runeHelm,
			int adamantShield, int runeShield)
	{
		String suffix = "(" + crest + ")";
		aliases.put("adamant heraldic helm" + suffix, adamantHelm);
		aliases.put("rune heraldic helm" + suffix, runeHelm);
		aliases.put("adamant kiteshield" + suffix, adamantShield);
		aliases.put("rune kiteshield" + suffix, runeShield);
	}

	private final Map<Integer, StudioPanel.ItemInfo> items = new ConcurrentHashMap<>();
	private final Map<Integer, Integer> quality = new ConcurrentHashMap<>();
	private final Map<Integer, Integer> bankIds = new ConcurrentHashMap<>();
	private final java.util.Set<Integer> definitions = ConcurrentHashMap.newKeySet();
	private volatile boolean ready;
	private static int preferred(String name)
	{
		switch (name.toLowerCase(Locale.ROOT))
		{
			case "ultor ring":
				return net.runelite.api.gameval.ItemID.ULTOR_RING;
			case "venator ring":
				return net.runelite.api.gameval.ItemID.VENATOR_RING;
			case "magus ring":
				return net.runelite.api.gameval.ItemID.MAGUS_RING;
			case "bellator ring":
				return net.runelite.api.gameval.ItemID.BELLATOR_RING;
			case "void knight top":
			case "void top":
				return net.runelite.api.gameval.ItemID.PEST_VOID_KNIGHT_TOP;
			case "elite void top":
				return net.runelite.api.gameval.ItemID.ELITE_VOID_KNIGHT_TOP;
			case "elite void robe":
				return net.runelite.api.gameval.ItemID.ELITE_VOID_KNIGHT_ROBES;
			case "rune pouch":
				return net.runelite.api.gameval.ItemID.BH_RUNE_POUCH;
			case "divine rune pouch":
				return net.runelite.api.gameval.ItemID.DIVINE_RUNE_POUCH;
			case "dizana's quiver":
				return net.runelite.api.gameval.ItemID.DIZANAS_QUIVER_CHARGED;
			default:
				return -1;
		}
	}

	void add(int id, String membersName, boolean stackable, int noteTemplate, int placeholderTemplate)
	{
		if (id > 0 && membersName != null && !membersName.trim().isEmpty() && !membersName.equalsIgnoreCase("null"))
			definitions.add(id);
		if (id < 1 || id == net.runelite.api.gameval.ItemID.BETA_ITEM_2
				|| id == net.runelite.api.gameval.ItemID.BETA_ITEM_3
				|| id == net.runelite.api.gameval.ItemID.BETA_ITEM_4
				|| id == net.runelite.api.gameval.ItemID.BETA_ITEM_5
				|| id == net.runelite.api.gameval.ItemID.BR_ULTOR_RING
				|| id == net.runelite.api.gameval.ItemID.BR_MAGUS_RING || noteTemplate != -1
				|| placeholderTemplate != -1 || membersName == null || membersName.trim().isEmpty()
				|| membersName.equalsIgnoreCase("null"))
			return;
		items.put(id, new StudioPanel.ItemInfo(id, membersName, stackable, -1, null));
	}

	void bankId(int id, int canonical)
	{
		if (id > 0 && canonical > 0)
			bankIds.put(id, canonical);
	}

	int bankId(int id)
	{
		return bankIds.getOrDefault(id, id);
	}

	void indexed()
	{
		ready = true;
	}

	String exportError(com.google.gson.JsonObject portable)
	{
		if (!ready)
			return "Game item definitions are still loading. Wait for the login screen before exporting to another plugin.";
		java.util.Set<Integer> ids = new java.util.LinkedHashSet<>();
		for (com.google.gson.JsonElement item : BankLayouts.items(portable))
			if (SetupCodec.id(item) > 0)
				ids.add(SetupCodec.id(item));
		for (com.google.gson.JsonElement item : portable.getAsJsonArray("layout"))
			if (item.getAsInt() > 0)
				ids.add(item.getAsInt());
		for (int id : ids)
			if (!definitions.contains(id))
				return "Item ID " + id
						+ " is not a named item in this client. Replace it before exporting to another plugin. The draft is kept.";
		return null;
	}

	void add(int id, String name, boolean stackable, int note, int placeholder, int slot, boolean ge, boolean usable)
	{
		add(id, name, stackable, note, placeholder, slot, ge, usable, false);
	}

	void add(int id, String name, boolean stackable, int note, int placeholder, int slot, boolean ge, boolean usable,
			boolean twoHanded)
	{
		add(id, name, stackable, note, placeholder);
		if (items.containsKey(id))
		{
			items.put(id, new StudioPanel.ItemInfo(id, name, stackable, slot, null, twoHanded));
			quality.put(id, (ge ? 4 : 0) + (slot >= 0 ? 2 : 0) + (usable ? 1 : 0));
		}
	}

	/** An explicit native search choice is authoritative; preferences must never reject it. */
	static int selectionId(int id)
	{
		if (id < 1)
			throw new IllegalArgumentException("Choose an item first.");
		return id;
	}

	static int legacyRingId(int id, String name)
	{
		if (id == net.runelite.api.gameval.ItemID.BETA_ITEM_2 || id == net.runelite.api.gameval.ItemID.BETA_ITEM_3
				|| id == net.runelite.api.gameval.ItemID.BETA_ITEM_4
				|| id == net.runelite.api.gameval.ItemID.BETA_ITEM_5
				|| id == net.runelite.api.gameval.ItemID.BR_ULTOR_RING
				|| id == net.runelite.api.gameval.ItemID.BR_MAGUS_RING)
		{
			String key = name.toLowerCase(Locale.ROOT);
			if (key.equals("ultor ring") || key.equals("magus ring") || key.equals("bellator ring")
					|| key.equals("venator ring"))
				return preferred(name);
		}
		return id;
	}

	static String normalize(String name)
	{
		String result = name.replace('_', ' ').trim().replaceAll("\\s+", " ")
				.replaceAll("(?i)\\(([0-9]+) (?:charges?|doses?)\\)$", "($1)");
		if (result.equalsIgnoreCase("Teleport to house (tablet)"))
			return "Teleport to house";
		if (result.equalsIgnoreCase("God capes#Imbuing") || result.equalsIgnoreCase("Imbued god cape"))
			return "Imbued Guthix cape";
		if (result.equalsIgnoreCase("Void top"))
			return "Void knight top";
		return result;
	}

	private static String nameKey(String name)
	{
		return name.toLowerCase(Locale.ROOT).replace('’', '\'').replace(" (", "(");
	}

	StudioPanel.ItemInfo exact(String name)
	{
		StudioPanel.ItemInfo match = null;
		for (StudioPanel.ItemInfo item : items.values())
			if (item.name.equalsIgnoreCase(name.trim()))
			{
				if (match != null)
					return null; // Actual variants still need a user choice.
				match = item;
			}
		return match;
	}

	/** Same stable order as search results: first exact name, then lowest Item ID. */
	StudioPanel.ItemInfo firstExact(String name)
	{
		String base = normalize(name);
		String key = nameKey(base);
		StudioPanel.ItemInfo alias = items.get(NAME_ALIASES.getOrDefault(key, -1));
		if (alias != null && !AutomaticItemExclusions.avoidDefault(alias.id))
			return alias;
		StudioPanel.ItemInfo first = null;
		for (StudioPanel.ItemInfo item : items.values())
			if (!AutomaticItemExclusions.avoidDefault(item.id) && nameKey(item.name).equals(key)
					&& (first == null || rank(item, name) > rank(first, name)
							|| rank(item, name) == rank(first, name) && item.id < first.id))
				first = item;
		if (first == null)
		{
			java.util.regex.Pattern doses = java.util.regex.Pattern.compile(
					"(?i)^" + java.util.regex.Pattern.quote(base) + "\\s*\\(([0-9]{1,2})\\)$");
			int dose = -1;
			for (StudioPanel.ItemInfo item : items.values())
			{
				if (AutomaticItemExclusions.avoidDefault(item.id))
					continue;
				java.util.regex.Matcher m = doses.matcher(item.name);
				if (m.matches())
				{
					int candidate = Integer.parseInt(m.group(1));
					if (candidate > dose
							|| candidate == dose && (first == null || rank(item, name) > rank(first, name)))
					{
						first = item;
						dose = candidate;
					}
				}
			}
		}
		return first;
	}

	private int rank(StudioPanel.ItemInfo item, String name)
	{
		return (item.id == preferred(name) ? 100 : 0) + quality.getOrDefault(item.id, 0)
				- (AutomaticItemExclusions.contains(item.id) ? 16 : 0);
	}

	List<StudioPanel.ItemInfo> search(String query)
	{
		String normalized = normalize(query);
		String[] words = query.toLowerCase(Locale.ROOT).trim().split("\\s+");
		String key = nameKey(normalized);
		int exactAlias = NAME_ALIASES.getOrDefault(key, -1);
		List<StudioPanel.ItemInfo> result = new ArrayList<>();
		for (StudioPanel.ItemInfo item : items.values())
		{
			boolean match = true;
			for (String word : words)
				if (!item.name.toLowerCase(Locale.ROOT).contains(word) && !String.valueOf(item.id).equals(word))
					match = false;
			if (match || item.id == exactAlias || nameKey(item.name).equals(key))
				result.add(item);
		}
		result.sort(Comparator.comparing((StudioPanel.ItemInfo i) -> !Integer.toString(i.id).equals(normalized))
				.thenComparing(i -> i.id != exactAlias && !nameKey(i.name).equals(key))
				.thenComparing(i -> i.name).thenComparingInt(i -> i.id));
		return result.subList(0, Math.min(100, result.size()));
	}

	int size()
	{
		return items.size();
	}

	boolean matches(int id, String term)
	{
		StudioPanel.ItemInfo item = items.get(id);
		return item != null && item.name.toLowerCase(Locale.ROOT).contains(term.toLowerCase(Locale.ROOT));
	}

	boolean isEmpty()
	{
		return items.isEmpty();
	}

	void clear()
	{
		ready = false;
		items.clear();
		quality.clear();
		bankIds.clear();
		definitions.clear();
	}
}

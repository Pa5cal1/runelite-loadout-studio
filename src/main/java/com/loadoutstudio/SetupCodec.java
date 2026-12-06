/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.gameval.ItemID;

/** Portable data only. Never reads or modifies another plugin's configuration. */
public final class SetupCodec
{
	static final List<String> SPELLBOOKS = List.of("Standard", "Ancient", "Lunar", "Arceuus", "None");
	public static final int MAX_TEXT = 2_000_000;
	static final String BANK_TAG_TOO_LARGE = "Too many Bank Tag items.";
	static final int MAX_NOTES = 10_000;
	static final int MAX_EXTRA_ITEMS = 256;
	private final Gson gson;

	public SetupCodec(Gson gson)
	{
		this.gson = gson;
	}

	public static JsonArray empty(int size)
	{
		JsonArray result = new JsonArray();
		for (int i = 0; i < size; i++)
			result.add(JsonNull.INSTANCE);
		return result;
	}

	public static JsonObject blank(String name)
	{
		JsonObject s = new JsonObject();
		s.addProperty("name", name);
		s.add("inv", empty(28));
		s.add("eq", empty(14));
		s.add("rp", empty(4));
		s.add("qv", empty(1));
		s.add("afi", new JsonObject());
		s.addProperty("hc", "#FFFF0000");
		s.addProperty("hd", true);
		s.addProperty("fb", true);
		s.addProperty("sb", 4);
		s.addProperty("notes", "");
		JsonObject p = new JsonObject();
		p.add("setup", s);
		rebuildLayout(p);
		return p;
	}

	public static JsonObject setup(JsonObject p)
	{
		return p.getAsJsonObject("setup");
	}

	public static String name(JsonObject p)
	{
		return setup(p).get("name").getAsString();
	}

	public static int id(JsonElement e)
	{
		return e == null || e.isJsonNull() ? -1 : e.getAsJsonObject().get("id").getAsInt();
	}

	public static boolean unlimited(JsonElement e)
	{
		return e != null && e.isJsonObject() && e.getAsJsonObject().has("q")
				&& !e.getAsJsonObject().get("q").isJsonNull() && e.getAsJsonObject().get("q").getAsInt() == 0;
	}

	public static int quantity(JsonElement e)
	{
		if (e == null || e.isJsonNull())
			return 0;
		JsonElement q = e.getAsJsonObject().get("q");
		return q == null ? 1 : q.isJsonNull() ? 0 : q.getAsInt();
	}

	public static JsonObject item(int id, int quantity)
	{
		JsonObject item = new JsonObject();
		item.addProperty("id", id);
		if (quantity != 1)
			item.addProperty("q", quantity);
		return item;
	}

	static JsonElement effectivePouch(JsonElement item)
	{
		JsonElement copy = item.deepCopy();
		if (quantity(copy) > 16000)
			copy.getAsJsonObject().addProperty("q", 16000);
		return copy;
	}

	public static int parseQuantity(String text)
	{
		String value = text.trim().toLowerCase(java.util.Locale.ROOT).replace(",", "");
		if (!value.matches("[0-9]+(?:\\.[0-9]+)?k?"))
			throw new IllegalArgumentException("Enter a whole quantity, for example 15000 or 16k.");
		BigDecimal result = new BigDecimal(value.replace("k", ""));
		if (value.endsWith("k"))
			result = result.multiply(BigDecimal.valueOf(1000));
		try
		{
			int q = result.intValueExact();
			if (q > 0)
				return q;
		}
		catch (ArithmeticException ignored)
		{
		}
		throw new IllegalArgumentException("Quantity must be a positive whole number within the supported range.");
	}

	public JsonElement parse(String text)
	{
		if (text == null || text.length() > MAX_TEXT)
			throw new IllegalArgumentException("Import must be smaller than 2 MB.");
		int depth = 0;
		boolean quoted = false, escaped = false;
		for (char c : text.toCharArray())
		{
			if (quoted)
			{
				if (escaped)
					escaped = false;
				else if (c == '\\')
					escaped = true;
				else if (c == '"')
					quoted = false;
			}
			else if (c == '"')
				quoted = true;
			else if (c == '{' || c == '[')
			{
				if (++depth > 48)
					throw new IllegalArgumentException("Import nesting is excessive.");
			}
			else if (c == '}' || c == ']')
				depth--;
		}
		return gson.fromJson(text, JsonElement.class);
	}

	public List<JsonObject> importText(String text)
	{
		return importText(text, new ArrayList<>());
	}

	public List<JsonObject> importText(String text, List<String> warnings)
	{
		if (text == null || text.length() > MAX_TEXT || text.trim().isEmpty())
			throw new IllegalArgumentException("Paste setup JSON or Bank Tag text.");
		String trimmed = SetupExportText.unpack(text);
		List<JsonObject> result = new ArrayList<>();
		if (trimmed.startsWith("{") || trimmed.startsWith("["))
		{
			JsonElement input;
			try
			{
				input = parse(trimmed);
			}
			catch (com.google.gson.JsonParseException ex)
			{
				throw new IllegalArgumentException("Invalid JSON. Copy the complete export and try again.");
			}
			if (input.isJsonObject() && input.getAsJsonObject().has("bankTag"))
			{
				JsonElement bankTag = input.getAsJsonObject().get("bankTag");
				if (!bankTag.isJsonPrimitive() || !bankTag.getAsJsonPrimitive().isString())
					throw new IllegalArgumentException("Invalid Bank Tag text in this JSON.");
				return importText(bankTag.getAsString());
			}
			Iterable<JsonElement> entries = input.isJsonArray() ? input.getAsJsonArray() : Arrays.asList(input);
			for (JsonElement entry : entries)
			{
				if (result.size() >= 100)
					throw new IllegalArgumentException("Import at most 100 setups at once.");
				if (!entry.isJsonObject())
					throw new IllegalArgumentException("Unsupported JSON: expected a setup or a list of setups.");
				JsonObject p = entry.getAsJsonObject().deepCopy();
				if (p.has("loadoutStudio") && integer(p.get("loadoutStudio")) != 1)
					throw new IllegalArgumentException("Unsupported Loadout Studio setup version.");
				boolean external = !p.has("loadoutStudio");
				if (external && p.has("setup") && p.get("setup").isJsonObject())
				{
					removeSoulWarsTeamIcon(setup(p));
					fitInventorySetupLimits(p, warnings);
				}
				if (external)
					validate(p, true, true);
				else
					validateNative(p);
				normalizeOptionalContainers(p);
				defaultHighlight(p, !external);
				JsonObject setup = setup(p);
				if (!setup.has("notes"))
					setup.addProperty("notes", "");
				if (!setup.has("sb"))
					setup.addProperty("sb", 0);
				result.add(p);
			}
		}
		else
		{
			try
			{
				result.add(importBank(trimmed));
			}
			catch (IndexOutOfBoundsException | NumberFormatException ex)
			{
				throw new IllegalArgumentException("Invalid Bank Tag text. Copy the complete Bank Tag export and try again.");
			}
		}
		if (result.isEmpty())
			throw new IllegalArgumentException("No setups found.");
		return result;
	}

	/**
	 * Older builds stored Bolt Pouch arrays with up to 28 slots. Keep such stored setups readable: the four
	 * supported slots stay, extra bolts move to Additional filtered items while there is room.
	 */
	static boolean trimStoredBoltPouch(JsonObject p)
	{
		if (p == null || !p.has("setup") || !p.get("setup").isJsonObject())
			return false;
		JsonObject s = p.getAsJsonObject("setup");
		JsonElement pouch = s.get("bp");
		if (pouch == null || !pouch.isJsonArray() || pouch.getAsJsonArray().size() <= 4)
			return false;
		JsonArray slots = pouch.getAsJsonArray();
		if (!s.has("afi") || !s.get("afi").isJsonObject())
			s.add("afi", new JsonObject());
		JsonObject extra = s.getAsJsonObject("afi");
		JsonArray kept = new JsonArray();
		for (int i = 0; i < slots.size(); i++)
		{
			JsonElement item = slots.get(i);
			if (i < 4)
			{
				kept.add(item);
				continue;
			}
			if (item == null || !item.isJsonObject() || !item.getAsJsonObject().has("id"))
				continue;
			int id = integer(item.getAsJsonObject().get("id"));
			if (id <= 0)
				continue;
			String key = String.valueOf(id);
			if (extra.has(key) && extra.get(key).isJsonObject())
			{
				JsonObject existing = extra.getAsJsonObject(key);
				long total = (long) quantity(existing) + quantity(item);
				if (quantity(existing) > 0 && quantity(item) > 0)
					existing.addProperty("q", (int) Math.min(Integer.MAX_VALUE, total));
			}
			else if (extra.size() < 256)
				extra.add(key, item.deepCopy());
		}
		s.add("bp", kept);
		return true;
	}

	static void fitInventorySetupLimits(JsonObject p, List<String> warnings)
	{
		if (p == null || !p.has("setup") || !p.get("setup").isJsonObject())
			return;
		JsonObject s = setup(p);
		JsonElement label = s.get("name");
		String name = label != null && label.isJsonPrimitive() ? label.getAsString().replaceAll("\\p{Cntrl}", " ") : "";
		String prefix = "Inventory Setups " + name.substring(0, Math.min(50, name.length())) + ": ";
		JsonElement notes = s.get("notes");
		if (notes != null && notes.isJsonPrimitive() && notes.getAsJsonPrimitive().isString()
				&& notes.getAsString().length() > MAX_NOTES)
		{
			String text = notes.getAsString();
			int end = Character.isHighSurrogate(text.charAt(MAX_NOTES - 1)) ? MAX_NOTES - 1 : MAX_NOTES;
			s.addProperty("notes", text.substring(0, end));
			warnings.add(prefix + "Notes were shortened to 10,000 characters.");
		}
		JsonElement extra = s.get("afi");
		if (extra != null && extra.isJsonObject() && extra.getAsJsonObject().size() > MAX_EXTRA_ITEMS)
		{
			JsonObject kept = new JsonObject();
			int dropped = 0;
			for (Map.Entry<String, JsonElement> entry : extra.getAsJsonObject().entrySet())
				if (kept.size() < MAX_EXTRA_ITEMS)
					kept.add(entry.getKey(), entry.getValue());
				else
					dropped++;
			s.add("afi", kept);
			warnings.add(prefix + dropped + " Additional filtered items beyond " + MAX_EXTRA_ITEMS
					+ " were not copied.");
		}
	}

	static void exportFavorite(JsonObject p, boolean favorite)
	{
		if (favorite)
			setup(p).addProperty("fv", true);
		else
			setup(p).remove("fv");
	}

	static void defaultHighlight(JsonObject p, boolean enabled)
	{
		JsonObject s = setup(p);
		if (!s.has("hd"))
			s.addProperty("hd", enabled);
	}

	static void normalizeOptionalContainers(JsonObject p)
	{
		JsonObject s = setup(p);
		if (!s.has("rp") || s.get("rp").isJsonNull())
			s.add("rp", empty(4));
		if (!s.has("qv") || s.get("qv").isJsonNull())
			s.add("qv", empty(1));
		if (s.has("bp") && s.get("bp").isJsonNull())
			s.remove("bp");
		if (!s.has("afi") || s.get("afi").isJsonNull())
			s.add("afi", new JsonObject());
	}

	static void removeSoulWarsTeamIcon(JsonObject setup)
	{
		JsonElement equipment = setup.get("eq");
		int jawSlot = EquipmentInventorySlot.JAW.getSlotIdx();
		if (equipment == null || !equipment.isJsonArray() || equipment.getAsJsonArray().size() <= jawSlot)
			return;
		JsonArray slots = equipment.getAsJsonArray();
		JsonElement item = slots.get(jawSlot);
		if (!item.isJsonObject())
			return;
		JsonElement itemId = item.getAsJsonObject().get("id");
		if (itemId == null || !itemId.isJsonPrimitive() || !itemId.getAsJsonPrimitive().isNumber())
			return;
		String id = itemId.getAsString();
		if (id.equals(Integer.toString(ItemID.SOUL_WARS_PLAYERICON_BLUE))
				|| id.equals(Integer.toString(ItemID.SOUL_WARS_ICON_BLUE_NONE))
				|| id.equals(Integer.toString(ItemID.SOUL_WARS_PLAYERICON_RED))
				|| id.equals(Integer.toString(ItemID.SOUL_WARS_ICON_RED_NONE)))
			slots.set(jawSlot, JsonNull.INSTANCE);
	}

	static java.util.Set<Integer> normalizeWornLayout(JsonArray layout, Collection<Integer> itemIds)
	{
		java.util.Set<Integer> replaced = new java.util.LinkedHashSet<>();
		for (int worn : itemIds)
		{
			int bank = EquipmentVariants.wornBase(worn);
			if (bank == worn || itemIds.contains(bank) || layout.contains(new JsonPrimitive(worn)))
				continue;
			for (int i = 0; i < layout.size(); i++)
				if (layout.get(i).getAsInt() == bank)
				{
					layout.set(i, new JsonPrimitive(worn));
					replaced.add(worn);
				}
		}
		return replaced;
	}

	public static void validate(JsonObject p, boolean complete)
	{
		validate(p, complete, false);
	}

	static void validate(JsonObject p, boolean complete, boolean completeImportedLayout)
	{
		validate(p, complete, complete, completeImportedLayout);
	}

	static void validateNative(JsonObject p)
	{
		validate(p, false, true, false);
	}

	private static void validate(JsonObject p, boolean resolved, boolean complete, boolean completeImportedLayout)
	{
		if (p == null || !p.has("setup") || !p.get("setup").isJsonObject())
			throw new IllegalArgumentException("Missing setup object.");
		JsonObject s = setup(p);
		if (!s.has("name") || !s.get("name").isJsonPrimitive() || !s.get("name").getAsJsonPrimitive().isString())
			throw new IllegalArgumentException("Missing setup name.");
		for (String flag : Arrays.asList("fb", "hd", "uh", "fv"))
			validateBoolean(s, flag, false);
		String name = s.get("name").getAsString();
		if (name.trim().isEmpty() || name.length() > 50)
			throw new IllegalArgumentException("Setup name must contain 1–50 characters.");
		if (s.has("notes") && !s.get("notes").isJsonNull() && (!s.get("notes").isJsonPrimitive()
				|| !s.get("notes").getAsJsonPrimitive().isString() || s.get("notes").getAsString().length() > MAX_NOTES))
			throw new IllegalArgumentException("Notes must be text with at most 10,000 characters.");
		Map<String, Integer> limits = new LinkedHashMap<>();
		limits.put("inv", 28);
		limits.put("eq", 14);
		limits.put("rp", 4);
		limits.put("qv", 1);
		limits.put("bp", 4);
		List<Integer> ids = new ArrayList<>();
		for (Map.Entry<String, Integer> limit : limits.entrySet())
		{
			String k = limit.getKey();
			JsonElement value = s.get(k);
			if (value == null || value.isJsonNull())
			{
				if (k.equals("inv") || k.equals("eq"))
					throw new IllegalArgumentException("Missing " + k);
				else
					continue;
			}
			if (!value.isJsonArray() || value.getAsJsonArray().size() > limit.getValue()
					|| ((k.equals("inv") || k.equals("eq")) && value.getAsJsonArray().size() != limit.getValue()))
				throw new IllegalArgumentException("Invalid " + k + " slot count.");
			JsonArray slots = value.getAsJsonArray();
			for (int i = 0; i < slots.size(); i++)
			{
				JsonElement item = slots.get(i);
				checkExportQuantity(item, complete, k, i);
				validateItem(item, k.equals("rp"), resolved, ids);
			}
		}
		for (int unused : new int[]{6, 8, 11})
			if (!s.getAsJsonArray("eq").get(unused).isJsonNull())
				throw new IllegalArgumentException("Unused Equipment positions must be empty.");
		JsonElement extra = s.get("afi");
		if (extra != null && !extra.isJsonNull())
		{
			if (!extra.isJsonObject() || extra.getAsJsonObject().size() > MAX_EXTRA_ITEMS)
				throw new IllegalArgumentException("Invalid Additional filtered items.");
			int index = 0;
			for (Map.Entry<String, JsonElement> entry : extra.getAsJsonObject().entrySet())
			{
				checkExportQuantity(entry.getValue(), complete, "afi", index++);
				validateItem(entry.getValue(), false, resolved, ids);
			}
		}
		if (s.has("sb") && (integer(s.get("sb")) < 0 || integer(s.get("sb")) > 4))
			throw new IllegalArgumentException("Invalid Spellbook.");
		if (s.has("ao") && !s.get("ao").isJsonNull() && (!s.get("ao").isJsonPrimitive()
				|| !s.get("ao").getAsJsonPrimitive().isString() || s.get("ao").getAsString().length() > 80))
			throw new IllegalArgumentException("Invalid attack option.");
		if (!p.has("layout") || !p.get("layout").isJsonArray() || p.getAsJsonArray("layout").size() > 8192)
			throw new IllegalArgumentException("Missing or excessive Bank layout.");
		java.util.Set<Integer> layoutIds = new java.util.HashSet<>();
		JsonArray layout = p.getAsJsonArray("layout");
		for (JsonElement position : layout)
		{
			int id = integer(position);
			if (id == 0 || id < -1)
				throw new IllegalArgumentException("Invalid Bank layout item ID.");
			layoutIds.add(id);
		}
		if (complete && !layoutIds.containsAll(ids))
		{
			if (!completeImportedLayout)
				throw new IllegalArgumentException("The Bank layout is missing setup items.");
			// External layouts may use different item IDs than the saved equipment.
			java.util.Set<Integer> missing = new java.util.LinkedHashSet<>(ids);
			missing.removeAll(layoutIds);
			missing.removeAll(normalizeWornLayout(layout, ids));
			if (layout.size() + missing.size() > 8192)
				throw new IllegalArgumentException("Missing or excessive Bank layout.");
			missing.forEach(layout::add);
		}
	}

	static void validateBoolean(JsonObject object, String key, boolean required)
	{
		JsonElement value = object.get(key);
		if (value == null && !required)
			return;
		if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean())
			throw new IllegalArgumentException("Invalid " + key + ": expected true or false.");
	}

	static int integer(JsonElement e)
	{
		try
		{
			if (e == null || !e.isJsonPrimitive() || !e.getAsJsonPrimitive().isNumber())
				throw new ArithmeticException();
			return e.getAsBigDecimal().intValueExact();
		}
		catch (RuntimeException ex)
		{
			throw new IllegalArgumentException("Expected a whole number.");
		}
	}

	private static String containerName(String key)
	{
		switch (key)
		{
			case "inv": return "Inventory";
			case "eq": return "Equipment";
			case "rp": return "Rune Pouch";
			case "qv": return "Quiver";
			case "bp": return "Bolt Pouch";
			case "afi": return "Additional filtered items";
			default: return key;
		}
	}

	private static void checkExportQuantity(JsonElement slot, boolean complete, String container, int index)
	{
		if (!complete || slot == null || !slot.isJsonObject())
			return;
		JsonObject item = slot.getAsJsonObject();
		if (!item.has("q") || !item.get("q").isJsonNull())
			return;
		JsonElement label = item.get("label");
		String name = label != null && label.isJsonPrimitive() && label.getAsJsonPrimitive().isString()
				? " (" + label.getAsString() + ")" : "";
		String location = containerName(container) + " slot " + (index + 1);
		throw new MissingQuantity(container, index, "Enter the quantity for " + location + name + ".");
	}

	static final class MissingQuantity extends IllegalArgumentException
	{
		final String container;
		final int index;

		MissingQuantity(String container, int index, String message)
		{
			super(message);
			this.container = container;
			this.index = index;
		}
	}

	private static void validateItem(JsonElement e, boolean rune, boolean resolved, List<Integer> ids)
	{
		if (e == null || e.isJsonNull())
			return;
		if (!e.isJsonObject() || !e.getAsJsonObject().has("id"))
			throw new IllegalArgumentException("Invalid item.");
		JsonObject item = e.getAsJsonObject();
		validateBoolean(item, "f", false);
		SlotPreferences.validate(item);
		int id = integer(item.get("id"));
		if (id < 0 || (resolved && id == 0))
			throw new IllegalArgumentException("Resolve every Item ID before exporting.");
		if (id > 0)
			ids.add(id);
		if (item.has("q") && !item.get("q").isJsonNull())
		{
			int q = integer(item.get("q"));
			if (q < 0)
				throw new IllegalArgumentException(rune
						? "Rune pouch stacks must contain 0–16000 runes (0 ignores quantity)."
						: "Invalid item quantity.");
		}
		if (item.has("label") && (item.get("label").isJsonNull() || !item.get("label").isJsonPrimitive()
				|| !item.get("label").getAsJsonPrimitive().isString()
				|| item.get("label").getAsString().length() > 500))
			throw new IllegalArgumentException("Invalid item label.");
		if (item.has("choices"))
		{
			if (!item.get("choices").isJsonArray() || item.getAsJsonArray("choices").size() > 40)
				throw new IllegalArgumentException("Too many item alternatives.");
			for (JsonElement choice : item.getAsJsonArray("choices"))
				if (!choice.isJsonPrimitive() || !choice.getAsJsonPrimitive().isString()
						|| choice.getAsString().length() > 150)
					throw new IllegalArgumentException("Invalid item alternative.");
		}

		if (item.has("sc") && (!item.get("sc").isJsonPrimitive() || !item.get("sc").getAsJsonPrimitive().isString()
				|| !Arrays.asList("None", "Standard", "Less_Than", "Greater_Than")
						.contains(item.get("sc").getAsString())))
			throw new IllegalArgumentException("Invalid Stack comparison.");
	}

	public String inventory(JsonObject portable)
	{
		validate(portable, true);
		JsonObject copy = portable.deepCopy(), s = setup(copy);
		copy.remove("loadoutStudio");
		JsonArray cells = copy.getAsJsonArray("layout");
		for (int i = 0; i < cells.size(); i++)
			if (integer(cells.get(i)) > 0)
				cells.set(i, new JsonPrimitive(EquipmentVariants.wornBase(integer(cells.get(i)))));
		for (String key : Arrays.asList("inv", "eq", "rp", "qv", "bp"))
			if (s.has(key) && s.get(key).isJsonArray())
			{
				for (JsonElement item : s.getAsJsonArray(key))
				{
					if (key.equals("rp") && quantity(item) > 16000)
						item.getAsJsonObject().addProperty("q", 16000);
					if (unlimited(item))
						item.getAsJsonObject().addProperty("sc", "None");
					cleanItem(item);
				}
			}
		if (s.has("afi"))
			for (Map.Entry<String, JsonElement> entry : s.getAsJsonObject("afi").entrySet())
				cleanItem(entry.getValue());
		for (String key : Arrays.asList("rp", "qv", "bp"))
			if (s.has(key) && s.get(key).isJsonArray())
			{
				boolean populated = false;
				for (JsonElement e : s.getAsJsonArray(key))
					if (!e.isJsonNull())
						populated = true;
				if (!populated)
					s.remove(key);
			}
		return gson.toJson(copy);
	}

	public String inventory(JsonObject portable, boolean pretty)
	{
		String json = inventory(portable);
		return pretty ? gson.newBuilder().setPrettyPrinting().create().toJson(parse(json)) : json;
	}

	public String studio(JsonObject portable, boolean pretty, boolean compressed)
	{
		validateNative(portable);
		JsonObject copy = portable.deepCopy();
		copy.addProperty("loadoutStudio", 1);
		String json = (pretty && !compressed ? gson.newBuilder().setPrettyPrinting().create() : gson).toJson(copy);
		return compressed ? SetupExportText.compress(json) : json;
	}

	private static void cleanItem(JsonElement e)
	{
		if (e != null && e.isJsonObject())
		{
			e.getAsJsonObject().remove("label");
			e.getAsJsonObject().remove("choices");
			e.getAsJsonObject().remove(SlotPreferences.REQUIRED);
			e.getAsJsonObject().remove(SlotPreferences.PIN);
			e.getAsJsonObject().remove(SlotPreferences.EXCLUDE);
			if (quantity(e) == 1)
				e.getAsJsonObject().remove("q");
		}
	}

	public static void rebuildLayout(JsonObject p)
	{
		p.add("layout", BankLayouts.generate(p, BankLayouts.Mode.PRESET, false));
	}

	public String bank(JsonObject p, boolean legacy)
	{
		return bank(p, legacy, id -> id);
	}

	public String bank(JsonObject original, boolean legacy, java.util.function.IntUnaryOperator canonical)
	{
		JsonObject p = original.deepCopy();
		for (JsonElement item : BankLayouts.items(p))
			if (id(item) > 0)
			{
				int real = canonical.applyAsInt(id(item));
				if (real < 1)
					throw new IllegalArgumentException("Invalid canonical Bank item.");
				item.getAsJsonObject().addProperty("id", real);
			}
		JsonArray cells = p.getAsJsonArray("layout");
		if (cells != null)
			for (int i = 0; i < cells.size(); i++)
				if (integer(cells.get(i)) > 0)
				{
					int real = canonical.applyAsInt(integer(cells.get(i)));
					if (real < 1)
						throw new IllegalArgumentException("Invalid canonical Bank layout item.");
					cells.set(i, new com.google.gson.JsonPrimitive(real));
				}
		JsonObject s = setup(p);
		String name = name(p).replaceAll("[<>/:,\"\\r\\n]", " ").replaceAll("\\s+", " ").trim();
		if (name.isEmpty())
			throw new IllegalArgumentException("Enter a Bank Tag name.");
		Map<Integer, Boolean> tags = new LinkedHashMap<>();
		for (String k : Arrays.asList("inv", "eq", "rp", "qv", "bp"))
			if (s.has(k) && s.get(k).isJsonArray())
				for (JsonElement e : s.getAsJsonArray(k))
					addTag(tags, e);
		if (s.has("afi"))
			for (Map.Entry<String, JsonElement> entry : s.getAsJsonObject("afi").entrySet())
				addTag(tags, entry.getValue());
		JsonArray layout = p.getAsJsonArray("layout");
		if (layout == null || layout.size() > 8192)
			throw new IllegalArgumentException("Invalid Bank layout.");
		for (JsonElement e : layout)
		{
			int id = integer(e);
			if (id == 0 || id < -1)
				throw new IllegalArgumentException("Invalid layout ID.");
			if (id > 0)
				tags.putIfAbsent(id, false);
		}
		if (tags.isEmpty())
			throw new IllegalArgumentException("Add an item first.");
		int icon = id(s.getAsJsonArray("eq").get(3));
		if (icon < 1)
			icon = tags.keySet().iterator().next();
		StringBuilder out = new StringBuilder(
				legacy ? "banktaglayoutsplugin:" + name : "banktags,1," + name + "," + icon);
		if (legacy)
			for (int i = 0; i < layout.size(); i++)
				if (layout.get(i).getAsInt() > 0)
					out.append(',').append(layout.get(i).getAsInt()).append(':').append(i);
		if (legacy)
			out.append(",banktag:").append(name).append(',').append(icon);
		for (Map.Entry<Integer, Boolean> entry : tags.entrySet())
			out.append(',').append(entry.getValue() ? -entry.getKey() : entry.getKey());
		if (!legacy && layout.size() > 0)
		{
			out.append(",layout");
			for (int i = 0; i < layout.size(); i++)
				if (layout.get(i).getAsInt() > 0)
					out.append(',').append(i).append(',').append(layout.get(i).getAsInt());
		}
		return out.toString();
	}

	String mobileBank(JsonObject portable, java.util.function.IntUnaryOperator canonical)
	{
		JsonArray layout = portable.getAsJsonArray("layout");
		if (layout == null || layout.size() > 8192)
			throw new IllegalArgumentException("Invalid Bank layout.");
		Map<Integer, Integer> positions = new LinkedHashMap<>();
		java.util.Set<Integer> placed = new java.util.HashSet<>();
		int nextPosition = 0;
		for (int position = 0; position < layout.size(); position++)
		{
			int id = integer(layout.get(position));
			if (id == -1)
				continue;
			int bankId = mobileBankItemId(id, canonical);
			positions.put(position, bankId);
			placed.add(bankId);
			nextPosition = position + 1;
		}
		for (JsonElement item : BankLayouts.items(portable))
		{
			int bankId = mobileBankItemId(id(item), canonical);
			if (placed.add(bankId))
				positions.put(nextPosition++, bankId);
		}
		if (positions.isEmpty())
			throw new IllegalArgumentException("Add an item first.");
		// Official Bank Tag v1: item count followed by (item ID, column, row) triples.
		StringBuilder code = new StringBuilder("1,").append(positions.size());
		positions.forEach((position, id) ->
				code.append(',').append(id).append(',').append(position % 8).append(',').append(position / 8));
		return code.toString();
	}

	private static int mobileBankItemId(int id, java.util.function.IntUnaryOperator canonical)
	{
		if (id < 1)
			throw new IllegalArgumentException("Resolve every Item ID before Bank Tag export.");
		int bankId = canonical.applyAsInt(id);
		if (bankId < 1)
			throw new IllegalArgumentException("Invalid canonical Bank item.");
		return bankId;
	}

	private static void addTag(Map<Integer, Boolean> tags, JsonElement e)
	{
		if (e == null || e.isJsonNull())
			return;
		int id = id(e);
		if (id <= 0)
			throw new IllegalArgumentException("Resolve every Item ID before Bank Tag export.");
		boolean fuzzy = e.getAsJsonObject().has("f") && e.getAsJsonObject().get("f").getAsBoolean();
		if (fuzzy)
			id = net.runelite.client.game.ItemVariationMapping.map(id);
		tags.put(id, tags.getOrDefault(id, false) || fuzzy);
	}

	private JsonObject importBank(String text)
	{
		List<String> fields = csv(text);
		boolean legacy = fields.get(0).startsWith("banktaglayoutsplugin:");
		int i = 0;
		String name;
		int icon;
		List<int[]> pairs = new ArrayList<>();
		Map<Integer, Boolean> tags = new LinkedHashMap<>();
		if (legacy)
		{
			name = fields.get(i++).substring("banktaglayoutsplugin:".length());
			while (i < fields.size() && !fields.get(i).startsWith("banktag:"))
			{
				String[] pair = fields.get(i++).split(":");
				if (pair.length != 2)
					throw new IllegalArgumentException("Invalid layout pair.");
				pairs.add(new int[]{number(pair[1]), number(pair[0])});
			}
			if (i >= fields.size() || !fields.get(i++).equals("banktag:" + name))
				throw new IllegalArgumentException("Bank Tag names do not match.");
		}
		else
		{
			if (fields.get(i).equals("banktags"))
			{
				i++;
				if (!fields.get(i++).equals("1"))
					throw new IllegalArgumentException("Unsupported Bank Tag version.");
			}
			name = fields.get(i++);
		}
		icon = number(fields.get(i++));
		if (icon <= 0)
			throw new IllegalArgumentException("Invalid Bank Tag icon.");
		while (i < fields.size() && !fields.get(i).equals("layout"))
		{
			int id = number(fields.get(i++));
			if (id == 0 || id == Integer.MIN_VALUE)
				throw new IllegalArgumentException("Invalid Item ID.");
			tags.merge(Math.abs(id), id < 0, (a, b) -> a || b);
		}
		if (i < fields.size())
		{
			i++;
			while (i < fields.size())
			{
				if (i + 1 >= fields.size())
					throw new IllegalArgumentException("Incomplete layout pair.");
				pairs.add(new int[]{number(fields.get(i++)), number(fields.get(i++))});
			}
		}
		JsonObject p = blank(name.trim().substring(0, Math.min(50, name.trim().length()))), s = setup(p);
		JsonArray layout = new JsonArray();
		java.util.Set<Integer> seen = new java.util.HashSet<>();
		for (int[] pair : pairs)
		{
			if (pair[0] < 0 || pair[0] > 8191 || pair[1] < 1 || !seen.add(pair[0]))
				throw new IllegalArgumentException("Invalid or duplicate Bank position.");
			while (layout.size() <= pair[0])
				layout.add(-1);
			layout.set(pair[0], gson.toJsonTree(pair[1]));
		}
		Map<Integer, Boolean> planned = new LinkedHashMap<>();
		for (Map.Entry<Integer, Boolean> tag : tags.entrySet())
		{
			boolean placed = false;
			if (tag.getValue())
				for (int[] pair : pairs)
					if (net.runelite.client.game.ItemVariationMapping.map(pair[1]) == tag.getKey())
					{
						planned.put(pair[1], true);
						placed = true;
					}
			if (!placed)
				planned.merge(tag.getKey(), tag.getValue(), (a, b) -> a || b);
		}
		for (int[] pair : pairs)
			planned.putIfAbsent(pair[1], false);
		tags = planned;
		if (tags.size() > 284)
			throw new IllegalArgumentException(BANK_TAG_TOO_LARGE);
		int slot = 0;
		for (Map.Entry<Integer, Boolean> entry : tags.entrySet())
		{
			JsonObject item = item(entry.getKey(), 1);
			if (entry.getValue())
				item.addProperty("f", true);
			if (slot < 28)
				s.getAsJsonArray("inv").set(slot++, item);
			else
				s.getAsJsonObject("afi").add(String.valueOf(entry.getKey()), item);
			boolean included = false;
			for (JsonElement position : layout)
				if (position.getAsInt() == entry.getKey())
					included = true;
			if (!included)
				layout.add(entry.getKey());
		}
		p.add("layout", layout);
		s.addProperty("notes",
				"Imported from a Bank Tag. Equipment slots, quantities, Rune pouch contents and Spellbook are not stored in Bank Tags. Items start in Inventory, then Additional filtered items. Review before use.");
		validate(p, true);
		return p;
	}

	private static int number(String value)
	{
		try
		{
			return Integer.parseInt(value);
		}
		catch (RuntimeException e)
		{
			throw new IllegalArgumentException("Invalid Bank Tag number.");
		}
	}

	private static List<String> csv(String text)
	{
		List<String> fields = new ArrayList<>();
		StringBuilder field = new StringBuilder();
		boolean quoted = false, start = true;
		for (int i = 0; i < text.length(); i++)
		{
			char c = text.charAt(i);
			if (quoted)
			{
				if (c != '"')
					field.append(c);
				else if (i + 1 < text.length() && text.charAt(i + 1) == '"')
				{
					field.append('"');
					i++;
				}
				else
					quoted = false;
			}
			else if (c == '"' && start)
			{
				quoted = true;
				start = false;
			}
			else if (c == ',')
			{
				fields.add(field.toString());
				field.setLength(0);
				start = true;
			}
			else
			{
				field.append(c);
				start = false;
			}
		}
		if (quoted)
			throw new IllegalArgumentException("Unclosed CSV quote.");
		fields.add(field.toString());
		return fields;
	}
}

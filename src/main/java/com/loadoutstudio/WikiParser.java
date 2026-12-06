/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads concrete Wiki templates and their locally scoped, source-ordered recommendations. */
public final class WikiParser
{
	static final String IMPLICIT_QUANTITY = "wikiImplicitQ";
	private static final Pattern HIDDEN = Pattern.compile("(?is)<!--.*?(?:-->|\\z)|<ref\\b[^>]*/>"
			+ "|<ref\\b[^>]*>.*?</ref\\s*>|<nowiki\\s*/>|<nowiki\\s*>.*?(?:</nowiki\\s*>|\\z)"
			+ "|<pre\\b[^>]*>.*?(?:</pre\\s*>|\\z)");
	private static final Pattern HEADING = Pattern.compile("(?m)^={2,5}\\s*(.*?)\\s*={2,5}\\s*$");
	private static final Pattern TABBER = Pattern.compile("(?m)<tabber|</tabber>|^([^\\r\\n|{}<>=]{1,100})=\\s*$");
	private static final Pattern COMBINATION = Pattern.compile("\\s\\+\\s");
	private static final String EMPTY = "(?i)\\s*(?:none|empty|n/a|-)?\\s*";
	private static final String ATTRIBUTE = "(?is)(?:class|style|rowspan|colspan|align|width)\\s*=.*";
	private static final int MAX_PRESETS = 100;

	static final class Node
	{
		String kind;
		Map<String, String> fields = new LinkedHashMap<>();
		int start;
		int end;
	}

	private static final class Cell
	{
		String text;
		final boolean header;

		Cell(String text, boolean header)
		{
			this.text = text;
			this.header = header;
		}
	}

	/** Positions of section headings and tabber labels, computed once per page. */
	private static final class Page
	{
		private final List<Integer> headingAt = new ArrayList<>();
		private final List<String> headings = new ArrayList<>();
		private final List<Integer> tabAt = new ArrayList<>();
		private final List<String> tabs = new ArrayList<>();

		Page(String text)
		{
			Matcher heading = HEADING.matcher(text);
			while (heading.find())
			{
				headingAt.add(heading.start());
				headings.add(plain(heading.group(1)));
			}
			Matcher tabber = TABBER.matcher(text);
			boolean inside = false;
			while (tabber.find())
			{
				String token = tabber.group();
				if (token.startsWith("<"))
				{
					inside = !token.startsWith("</");
					tabAt.add(tabber.start());
					tabs.add("");
				}
				else if (inside)
				{
					tabAt.add(tabber.start());
					tabs.add(plain(tabber.group(1)));
				}
			}
		}

		private static int last(List<Integer> positions, int offset)
		{
			int index = Collections.binarySearch(positions, offset);
			return index >= 0 ? index : -index - 2;
		}

		String tabber(int offset)
		{
			int index = last(tabAt, offset);
			return index < 0 ? "" : tabs.get(index);
		}

		String heading(int offset)
		{
			int index = last(headingAt, offset - 1);
			return index < 0 ? "" : headings.get(index);
		}
	}

	private static boolean lineStart(String text, int index)
	{
		for (int i = index - 1; i >= 0; i--)
		{
			char c = text.charAt(i);
			if (c == '\n')
				return true;
			if (c != ' ' && c != '\t')
				return false;
		}
		return true;
	}

	private static boolean tableOpen(String text, int index)
	{
		return text.startsWith("{|", index) && lineStart(text, index);
	}

	private static boolean tableClose(String text, int index)
	{
		return text.startsWith("|}", index) && !text.startsWith("|}}", index) && lineStart(text, index);
	}

	public static List<String> split(String text, String delimiter)
	{
		List<String> result = new ArrayList<>();
		int braces = 0, links = 0, tables = 0, start = 0;
		for (int i = 0; i < text.length(); i++)
		{
			if (text.startsWith("{{", i))
			{
				braces++;
				i++;
			}
			else if (text.startsWith("}}", i))
			{
				braces = Math.max(0, braces - 1);
				i++;
			}
			else if (text.startsWith("[[", i))
			{
				links++;
				i++;
			}
			else if (text.startsWith("]]", i))
			{
				links = Math.max(0, links - 1);
				i++;
			}
			else if (tableOpen(text, i))
			{
				tables++;
				i++;
			}
			else if (tableClose(text, i))
			{
				tables = Math.max(0, tables - 1);
				i++;
			}
			else if (braces == 0 && links == 0 && tables == 0 && text.startsWith(delimiter, i))
			{
				result.add(text.substring(start, i));
				i += delimiter.length() - 1;
				start = i + 1;
			}
		}
		result.add(text.substring(start));
		return result;
	}

	/** Replaces comments, references, nowiki and pre blocks with spaces so offsets stay valid. */
	static String mask(String text)
	{
		Matcher hidden = HIDDEN.matcher(text);
		if (!hidden.find())
			return text;
		char[] chars = text.toCharArray();
		boolean more = true;
		while (more)
		{
			blank(chars, hidden.start(), hidden.end());
			more = hidden.find();
		}
		return new String(chars);
	}

	private static void blank(char[] chars, int start, int end)
	{
		for (int i = start; i < end; i++)
			if (chars[i] != '\n' && chars[i] != '\r')
				chars[i] = ' ';
	}

	private static String maskTemplates(String text, List<Node> nodes, Predicate<Node> masked)
	{
		char[] chars = null;
		for (Node node : nodes)
			if (masked.test(node))
			{
				if (chars == null)
					chars = text.toCharArray();
				blank(chars, node.start, node.end);
			}
		return chars == null ? text : new String(chars);
	}

	private static boolean isNote(Node node)
	{
		return node.kind.matches("(?:efn|refn)(?:[ -].*)?|r|cn|citation needed");
	}

	private static boolean insideNote(Node node, List<Node> nested)
	{
		for (Node parent : nested)
			if (parent != node && parent.start < node.start && parent.end >= node.end && isNote(parent))
				return true;
		return false;
	}

	private static final java.util.regex.Pattern LINK =
			java.util.regex.Pattern.compile("\\[\\[([^\\]|#]*)(#[^\\]|]*)?(?:\\|[^\\]]*)?]]");

	private static String linkTargets(String text)
	{
		String withoutFiles = text.replaceAll("(?i)\\[\\[(?:File|Image):[^\\]]*]]", "");
		return LINK.matcher(withoutFiles).replaceAll(match ->
		{
			String target = match.group(1) + (match.group(2) == null ? "" : match.group(2));
			String alias = ItemCatalogue.normalize(target);
			return java.util.regex.Matcher.quoteReplacement(
					match.group(2) != null && alias.indexOf('#') < 0 ? alias : match.group(1));
		});
	}

	static List<Node> nodes(String text)
	{
		List<Integer> stack = new ArrayList<>();
		List<Node> result = new ArrayList<>();
		for (int i = 0; i < text.length() - 1; i++)
		{
			if (text.startsWith("{{", i))
			{
				if (stack.size() >= 48)
					throw new IllegalArgumentException("Wiki nesting exceeds the supported limit.");
				stack.add(i++);
			}
			else if (text.startsWith("}}", i) && !stack.isEmpty())
			{
				int start = stack.remove(stack.size() - 1);
				Node node = new Node();
				node.start = start;
				node.end = i + 2;
				List<String> fields = split(text.substring(start + 2, i), "|");
				node.kind = fields.get(0).trim().replace('_', ' ').toLowerCase(Locale.ROOT);
				int positional = 1;
				for (String field : fields.subList(1, fields.size()))
				{
					List<String> pair = split(field, "=");
					if (pair.size() > 1)
						node.fields.put(pair.get(0).trim(), String.join("=", pair.subList(1, pair.size())).trim());
					else
						node.fields.put(String.valueOf(positional++), field.trim());
				}
				result.add(node);
				if (result.size() > 10000)
					throw new IllegalArgumentException("Too many Wiki templates.");
				i++;
			}
		}
		result.sort(java.util.Comparator.comparingInt(n -> n.start));
		return result;
	}

	public static String plain(String text)
	{
		return HIDDEN.matcher(text).replaceAll("").replaceAll("\\[\\[([^]|]+)\\|([^]]+)]]", "$2")
				.replaceAll("\\[\\[([^]]+)]]", "$1").replaceAll("<[^>]+>", "").replace("'''", "").replace("''", "")
				.replace("&amp;", "&").replace("&nbsp;", " ").trim();
	}

	private static boolean concrete(Node n)
	{
		return n.kind.equals("equipment") || n.kind.equals("inventory") || n.kind.equals("rune pouch");
	}

	/** Bundled source order, deliberately independent of live market prices. */
	static String defaultName(JsonObject item)
	{
		if (item.has("choices") && item.get("choices").isJsonArray() && item.getAsJsonArray("choices").size() > 0)
		{
			String chosen = item.has("label") ? item.get("label").getAsString() : "";
			return chosen.isBlank() ? item.getAsJsonArray("choices").get(0).getAsString() : chosen;
		}
		String name = item.has("label") ? item.get("label").getAsString() : "";
		String marker = name.trim().replace('_', ' ').replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
		if (marker.matches("\\{\\{ ?cheap food ?}}"))
			return "Manta ray";
		if (marker.matches("\\{\\{ ?cheap prayer ?}}"))
			return "Prayer potion(4)";
		return name;
	}

	private static JsonElement item(String raw, String explicit, boolean quantityRequired, List<String> hints)
	{
		if (raw == null || raw.matches(EMPTY))
			return JsonNull.INSTANCE;
		String value = raw.replace("&nbsp;", " ").replace("&amp;", "&");
		List<String> sections = split(value, "\\");
		List<String> parts = split(sections.get(0), ";");
		String names = parts.get(0);
		boolean noted = false;
		for (String flag : parts.subList(1, parts.size()))
			noted |= flag.trim().equalsIgnoreCase("n");
		String q = explicit == null ? "" : explicit.trim();
		if (sections.size() > 1)
		{
			List<String> quantityParts = split(sections.get(1), ";");
			q = quantityParts.get(0).trim();
			for (String flag : quantityParts.subList(1, quantityParts.size()))
				noted |= flag.trim().equalsIgnoreCase("n");
		}
		JsonObject item = SetupCodec.item(0, 1);
		item.addProperty("label", itemName(names));
		if (names.contains(" / "))
		{
			JsonArray options = new JsonArray();
			for (String option : names.split("\\s+/\\s+"))
			{
				String candidate = itemName(option);
				if (!candidate.isBlank())
					options.add(candidate);
			}
			if (options.size() > 1)
			{
				item.add("choices", options);
				item.addProperty("label", options.get(0).getAsString());
			}
		}
		Integer quantity = quantity(q);
		if (noted)
		{
			item.add("q", JsonNull.INSTANCE);
			hints.add("Noted on the Wiki: " + item.get("label").getAsString() + (q.isEmpty() ? "" : " x" + q));
		}
		else if (quantity != null)
			item.addProperty("q", quantity);
		else if (!q.isEmpty() || quantityRequired)
			item.add("q", JsonNull.INSTANCE);
		else
			item.addProperty(IMPLICIT_QUANTITY, true);
		return item;
	}

	/** A plain positive whole number; anything else (ranges, 1k, 0, overflow) is left for review. */
	private static Integer quantity(String text)
	{
		if (!text.matches("[0-9][0-9,]*"))
			return null;
		try
		{
			return SetupCodec.parseQuantity(text);
		}
		catch (IllegalArgumentException invalid)
		{
			return null;
		}
	}

	/** Stackable items without a Wiki quantity need a reviewed amount instead of 1. */
	static void resolvedQuantity(JsonObject item, boolean stackable)
	{
		if (item.has(IMPLICIT_QUANTITY) && stackable)
			item.add("q", JsonNull.INSTANCE);
		item.remove(IMPLICIT_QUANTITY);
	}

	/** A two-handed weapon leaves no room for a shield; the Wiki shield options move to Notes. */
	static void clearShield(JsonObject setup, String weapon)
	{
		JsonArray eq = setup.getAsJsonArray("eq");
		JsonElement shield = eq.get(5);
		if (shield == null || shield.isJsonNull())
			return;
		java.util.Set<String> options = new LinkedHashSet<>();
		JsonObject item = shield.getAsJsonObject();
		if (item.has("label"))
			options.add(item.get("label").getAsString());
		if (item.has("choices") && item.get("choices").isJsonArray())
			for (JsonElement choice : item.getAsJsonArray("choices"))
				options.add(choice.getAsString());
		eq.set(5, JsonNull.INSTANCE);
		String notes = setup.has("notes") ? setup.get("notes").getAsString() : "";
		setup.addProperty("notes", notes + (notes.isEmpty() ? "" : "\n") + "Shield left empty: " + weapon
				+ " is two-handed. Wiki shield options: " + String.join(" / ", options));
	}

	static String itemName(String raw)
	{
		String source = mask(raw);
		List<Node> nested = nodes(source);
		String value = null;
		for (Node node : nested)
			if ((node.kind.equals("plink") || node.kind.equals("item") || node.kind.equals("icon")
					|| node.kind.equals("rune")) && !insideNote(node, nested))
			{
				String first = node.fields.getOrDefault("1", "").trim();
				if (!first.isBlank())
				{
					int anchor = first.indexOf('#');
					String alias = anchor < 0 ? first : ItemCatalogue.normalize(first);
					// A concrete picture wins; otherwise keep an anchored target that is a known alias.
					value = anchor < 0 ? first
							: node.fields.containsKey("pic") ? node.fields.get("pic").trim()
							: alias.indexOf('#') < 0 ? alias : first.substring(0, anchor).trim();
					if (node.kind.equals("rune") && !value.toLowerCase(Locale.ROOT).endsWith(" rune"))
						value += " rune";
					break;
				}
			}
		if (value == null)
			value = plain(linkTargets(maskTemplates(source, nested, WikiParser::isNote)));
		value = value.replaceAll("(?i)\\s*\\((tablet|tab)\\)$", "").replaceAll("\\s*\\[.*?]", "").trim();
		return ItemCatalogue.normalize(value);
	}

	private static String namedVariant(Page page, String raw, int offset, String fallback)
	{
		String label = plain(raw).trim();
		if (label.isEmpty() || label.matches(
				"(?i)(?:wiki preset \\d+|(?:style|class|rowspan|colspan)\\s*=.*|item|slot|equipment|inventory)"))
		{
			String heading = page.heading(offset);
			label = heading.matches(
					"(?i)(equipment|inventory|recommended equipment|requirements|suggested skills|strategy|strategies)")
							? ""
							: heading;
		}
		return label.isEmpty() ? fallback : label;
	}

	private static String label(JsonElement item)
	{
		return item == null || item.isJsonNull() || !item.getAsJsonObject().has("label")
				? ""
				: item.getAsJsonObject().get("label").getAsString();
	}

	/** Bolts go to a carried Bolt pouch; arrows and other ammo, and bolts with a worn quiver, go to the Quiver. */
	private static boolean inBoltPouch(JsonObject setup, JsonElement ammo)
	{
		if (!label(ammo).matches("(?i).*\\bbolts?\\b.*"))
			return false;
		for (JsonElement item : setup.getAsJsonArray("inv"))
			if (label(item).toLowerCase(Locale.ROOT).contains("bolt pouch"))
				return true;
		return !GearContainers.isDizanasQuiver(label(setup.getAsJsonArray("eq").get(1)));
	}

	private static JsonObject fill(String title, String variant, String source, List<Node> nodes)
	{
		JsonObject p = SetupCodec.blank(title.isEmpty() ? variant : title), s = SetupCodec.setup(p);
		List<String> hints = new ArrayList<>();
		JsonElement extraAmmo = JsonNull.INSTANCE;
		String[] keys = {"head", "cape", "neck", "weapon", "body", "shield", "", "legs", "", "hands", "feet", "",
				"ring", "ammo"};
		for (Node node : nodes)
		{
			if (node.kind.equals("inventory"))
				for (int i = 0; i < 28; i++)
					s.getAsJsonArray("inv").set(i, item(node.fields.get(String.valueOf(i + 1)), null, false, hints));
			else if (node.kind.equals("equipment"))
			{
				for (int i = 0; i < 14; i++)
					if (!keys[i].isEmpty())
						s.getAsJsonArray("eq").set(i, item(equipmentField(node, keys[i]),
								node.fields.get(keys[i] + "quantity"), i == 13, hints));
				extraAmmo = item(node.fields.get("ammo2"), node.fields.get("ammo2quantity"), true, hints);
			}
			else if (node.kind.equals("rune pouch"))
				for (int i = 0; i < 4; i++)
					s.getAsJsonArray("rp").set(i, item(node.fields.get(String.valueOf(i + 1)), null, true, hints));
		}
		if (!extraAmmo.isJsonNull())
		{
			if (inBoltPouch(s, extraAmmo))
			{
				JsonArray pouch = SetupCodec.empty(4);
				pouch.set(0, extraAmmo);
				s.add("bp", pouch);
			}
			else
				s.getAsJsonArray("qv").set(0, extraAmmo);
		}
		// Concrete loadouts retain their selected gear and Inventory. The adjacent table
		// supplies alternatives, never a separate variant's or a global same-slot list.
		for (JsonObject ranked : recommendations(nodes, title, source))
		{
			JsonArray alternatives = SetupCodec.setup(ranked).getAsJsonArray("eq");
			for (int i = 0; i < alternatives.size(); i++)
			{
				JsonElement current = s.getAsJsonArray("eq").get(i), row = alternatives.get(i);
				if (!row.isJsonNull())
				{
					if (!current.isJsonNull())
						current.getAsJsonObject().add("choices",
								row.getAsJsonObject().getAsJsonArray("choices").deepCopy());
					else if (nodes.stream().noneMatch(n -> n.kind.equals("equipment")))
						s.getAsJsonArray("eq").set(i, row.deepCopy());
				}
			}
			for (String line : SetupCodec.setup(ranked).get("notes").getAsString().split("\\R"))
				if (line.startsWith("Special attack: "))
					hints.add(line);
		}
		StringBuilder notes = new StringBuilder("Source: " + source + "\nPreset: " + variant);
		for (String hint : new LinkedHashSet<>(hints))
			notes.append('\n').append(hint);
		s.addProperty("notes", notes.toString());
		SetupCodec.rebuildLayout(p);
		return p;
	}

	private static String equipmentField(Node node, String key)
	{
		if (node.fields.containsKey(key))
			return node.fields.get(key);
		String alias = key.equals("body")
				? "torso"
				: key.equals("hands") ? "gloves" : key.equals("feet") ? "boots" : key;
		return node.fields.get(alias);
	}

	public static String variant(JsonObject preset)
	{
		String notes = SetupCodec.setup(preset).get("notes").getAsString();
		for (String line : notes.split("\\R"))
			if (line.startsWith("Preset: "))
				return line.substring(8);
		return SetupCodec.name(preset);
	}

	public List<JsonObject> parse(String text, String pageTitle, String source)
	{
		if (text == null || text.length() > 1_500_000)
			throw new IllegalArgumentException("Wiki text must be smaller than 1.5 MB.");
		String title = plain(pageTitle).replace('_', ' ').split("(?i)/Strategies", 2)[0];
		if (title.length() > 50)
			title = title.substring(0, 50);
		text = mask(text);
		Page page = new Page(text);
		List<JsonObject> result = new ArrayList<>();
		List<int[]> used = new ArrayList<>();
		int search = 0;
		while ((search = nextTable(text, search)) >= 0)
		{
			int end = search + 2, depth = 1;
			while (end < text.length() - 1 && depth > 0)
			{
				if (tableOpen(text, end))
				{
					depth++;
					end++;
				}
				else if (tableClose(text, end))
				{
					depth--;
					end++;
				}
				end++;
			}
			if (depth != 0)
				break;
			Map<Integer, List<List<Node>>> columns = new LinkedHashMap<>();
			Map<Integer, String> headers = new HashMap<>();
			String table = text.substring(search + 2, end - 2);
			for (String row : split(table, "\n|-"))
			{
				List<Cell> cells = cells(row);
				boolean templates = cells.stream().anyMatch(cell -> cell.text.contains("{{"));
				for (int col = 0; col < cells.size(); col++)
				{
					Cell cell = cells.get(col);
					if (!cell.text.contains("{{"))
					{
						String name = plain(cell.text);
						boolean rowHeader = templates && cell.header && col == 0;
						if (!rowHeader && !name.isEmpty() && name.length() < 80 && !name.matches(ATTRIBUTE))
							headers.putIfAbsent(col, name);
						continue;
					}
					for (Node node : nodes(cell.text))
						if (concrete(node) || node.kind.equals("recommended equipment"))
						{
							List<List<Node>> groups = columns.computeIfAbsent(col, k -> new ArrayList<>());
							if (groups.isEmpty()
									|| groups.get(groups.size() - 1).stream().anyMatch(n -> n.kind.equals(node.kind)))
								groups.add(new ArrayList<>());
							groups.get(groups.size() - 1).add(node);
						}
				}
			}
			boolean setupTable = columns.values().stream().flatMap(List::stream)
					.anyMatch(group -> has(group, "inventory"));
			for (Map.Entry<Integer, List<List<Node>>> column : columns.entrySet())
				for (List<Node> group : column.getValue())
					if (has(group, "inventory") || setupTable && has(group, "equipment"))
					{
						add(result, fill(title, namedVariant(page, headers.getOrDefault(column.getKey(), ""), search,
								tierName(result.size())), source, group));
						used.add(new int[]{search, end});
					}
			search = end;
		}
		List<Node> all = nodes(text);
		List<Node> free = new ArrayList<>();
		for (Node node : all)
			if ((concrete(node) || node.kind.equals("recommended equipment"))
					&& used.stream().noneMatch(range -> range[0] <= node.start && node.start < range[1]))
				free.add(node);
		List<Node> group = new ArrayList<>();
		String variant = "";
		for (Node node : free)
		{
			String nextVariant = page.tabber(node.start);
			if (!group.isEmpty() && (!variant.equals(nextVariant) || has(group, node.kind)))
			{
				emit(result, group, variant, page, title, source);
				group = new ArrayList<>();
			}
			variant = nextVariant;
			group.add(node);
		}
		emit(result, group, variant, page, title, source);
		if (result.isEmpty())
			result.addAll(recommendations(all, title, source));
		if (result.isEmpty())
			throw new IllegalArgumentException(
					"No Equipment, Inventory or Recommended equipment templates found. Use the Builder or import a setup.");
		for (JsonObject preset : result)
		{
			String variantName = variant(preset);
			String name = title + " (" + variantName + ")";
			setupName(preset, name.length() > 50 ? name.substring(0, 50) : name);
		}
		return result;
	}

	private static int nextTable(String text, int from)
	{
		int index = text.indexOf("{|", from);
		while (index >= 0 && !tableOpen(text, index))
			index = text.indexOf("{|", index + 2);
		return index;
	}

	private static List<Cell> cells(String row)
	{
		List<Cell> cells = new ArrayList<>();
		for (String line : split(row, "\n"))
		{
			String trimmed = line.trim();
			if (trimmed.startsWith("|+") || trimmed.startsWith("|}"))
				continue;
			if (trimmed.startsWith("!"))
			{
				for (String header : split(trimmed.substring(1), "!!"))
					for (String cell : split(header, "||"))
						cells.add(new Cell(cellContent(cell), true));
			}
			else if (trimmed.startsWith("|"))
			{
				for (String cell : split(trimmed.substring(1), "||"))
					cells.add(new Cell(cellContent(cell), false));
			}
			else if (!cells.isEmpty())
				cells.get(cells.size() - 1).text += "\n" + line;
		}
		return cells;
	}

	private static String cellContent(String cell)
	{
		List<String> parts = split(cell, "|");
		if (parts.size() > 1 && parts.get(0).contains("=") && !parts.get(0).contains("{{")
				&& !parts.get(0).contains("[["))
			return String.join("|", parts.subList(1, parts.size()));
		return cell;
	}

	private static boolean has(List<Node> group, String kind)
	{
		return group.stream().anyMatch(n -> n.kind.equals(kind));
	}

	private static void emit(List<JsonObject> result, List<Node> group, String variant, Page page, String title,
			String source)
	{
		if (group.isEmpty())
			return;
		if (has(group, "inventory") || has(group, "equipment"))
			add(result, fill(title, namedVariant(page, variant, group.get(0).start, tierName(result.size())), source,
					group));
		else
			for (JsonObject preset : recommendations(group, title, source))
				add(result, preset);
	}

	private static void add(List<JsonObject> result, JsonObject preset)
	{
		if (result.size() >= MAX_PRESETS)
			throw new IllegalArgumentException("Too many presets on this page.");
		result.add(preset);
	}

	private static void setupName(JsonObject preset, String name)
	{
		SetupCodec.setup(preset).addProperty("name", name);
	}

	private static String tierName(int index)
	{
		return index == 0
				? "Max gear"
				: index == 1
						? "High-tier gear"
						: index == 2 ? "Mid-game gear" : index == 3 ? "Budget gear" : "Gear option " + (index + 1);
	}

	/** Remove only recognisable generated rank lines, preserving personal additions. */
	static String compactGeneratedNotes(String text)
	{
		if (text == null || !text.startsWith("Source: ") || !text.contains("\nPreset: "))
			return text;
		String marker = "\nWiki recommendation order (most to least effective); conditions:";
		int start = text.indexOf(marker), tail;
		if (start < 0)
		{
			start = text.indexOf("\nFirst listed items are selected by default. Gear alternatives only:");
			if (start < 0)
				return text;
			tail = text.indexOf('\n', start + 1);
			if (tail < 0)
				tail = text.length();
		}
		else
			tail = start + marker.length();
		String head = text.substring(0, start).replace("\nReview Item IDs, quantities and Spellbook before use.", "");
		StringBuilder result = new StringBuilder(head);
		for (String line : text.substring(tail).split("\\R"))
			if (!line.isBlank()
					&& !line.matches(
							"(?i)^(head|cape|neck|weapon|body|shield|legs|hands|feet|ring|ammo) rank [0-9]+:.*")
					&& !line.equals("See the source page for remaining conditions."))
				result.append('\n').append(line);
		return result.toString();
	}

	/** The first listed recommendation is the default; conditions and alternatives remain editable. */
	private static List<JsonObject> recommendations(List<Node> tables, String title, String source)
	{
		List<JsonObject> result = new ArrayList<>();
		String[] keys = {"head", "cape", "neck", "weapon", "body", "shield", "", "legs", "", "hands", "feet", "",
				"ring", "ammo"};
		for (Node table : tables)
			if (table.kind.equals("recommended equipment"))
			{
				if (result.size() >= 100)
					throw new IllegalArgumentException("Too many recommendation tables.");
				String style = plain(table.fields.getOrDefault("style", "Gear")
						.replaceAll("(?i)\\[\\[(?:File|Image):[^\\]]+]]", ""));
				if (style.isBlank())
					style = "Gear";
				if (style.length() > 80)
					style = style.substring(0, 80);
				JsonObject p = SetupCodec.blank(title);
				JsonObject setup = SetupCodec.setup(p);
				StringBuilder notes = new StringBuilder(
						"Source: " + source + "\nPreset: Recommended " + style + " (first choices)");
				int populated = 0;
				for (int i = 0; i < keys.length; i++)
					if (!keys[i].isEmpty())
					{
						JsonArray choices = new JsonArray();
						java.util.Set<String> names = new LinkedHashSet<>();
						boolean hasRecommendation = false;
						for (String parameter : i == 3 ? new String[]{"weapon", "2h"} : new String[]{keys[i]})
							for (int rank = 1; rank <= 10; rank++)
							{
								String value = table.fields.get(parameter + rank);
								if (value == null || value.matches(EMPTY))
									continue;
								hasRecommendation = true;
								recommendedNames(value, names);
							}
						if (!hasRecommendation)
							continue;
						for (String name : names)
							if (choices.size() < 40)
								choices.add(name);
						JsonObject item = SetupCodec.item(0, 1);
						item.addProperty("label",
								choices.size() > 0
										? choices.get(0).getAsString()
										: "Choose " + keys[i] + " · " + style);
						item.add("choices", choices);
						if (i == 13)
							item.add("q", JsonNull.INSTANCE);
						setup.getAsJsonArray("eq").set(i, item);
						populated++;
					}
				java.util.Set<String> special = new LinkedHashSet<>();
				for (int rank = 1; rank <= 10; rank++)
				{
					String value = table.fields.get("special" + rank);
					if (value != null && !value.matches(EMPTY))
						recommendedNames(value, special);
				}
				if (!special.isEmpty())
					notes.append("\nSpecial attack: ").append(String.join(" / ", special));
				if (populated > 0)
				{
					String detail = notes.toString();
					setup.addProperty("notes",
							detail.length() > 10000
									? detail.substring(0, 9900) + "\nSee the source page for remaining conditions."
									: detail);
					SetupCodec.rebuildLayout(p);
					result.add(p);
				}
			}
		return result;
	}

	/**
	 * Item names of one ranked value. Only " + " between components marks a combination, whose first component
	 * represents the slot; read the linked source for the full combination.
	 */
	private static void recommendedNames(String value, java.util.Set<String> names)
	{
		String source = mask(value);
		List<Node> nested = nodes(source);
		String bare = maskTemplates(source, nested, node -> true);
		boolean combination = COMBINATION.matcher(bare.replaceAll("\\[\\[[^\\]]*]]", " ")).find();
		boolean found = false;
		for (Node item : nested)
			if (item.kind.equals("plink") && !insideNote(item, nested))
			{
				String name = itemName(source.substring(item.start, item.end));
				if (!name.isEmpty() && name.length() < 150)
				{
					names.add(name);
					found = true;
					if (combination)
						break;
				}
			}
		if (found)
			return;
		for (String part : plain(linkTargets(bare)).split(combination ? "\\s+\\+\\s+" : "\\s+/\\s+"))
		{
			String name = itemName(part);
			if (name.matches(".*[A-Za-z0-9].*") && name.length() < 150)
				names.add(name);
			if (combination)
				break;
		}
	}

}

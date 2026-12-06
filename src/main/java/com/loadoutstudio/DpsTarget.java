/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.runelite.api.gameval.ItemID;

/**
 * Combat statistics for every attackable NPC version on the OSRS Wiki, bundled as dps-npcs.tsv.
 * Regenerate the table with scripts/generate-dps-npcs.py.
 */
final class DpsTarget
{
	enum RangedDefence
	{
		LIGHT, STANDARD, HEAVY
	}

	private static final String DATA = "dps-npcs.tsv";
	private static final int COLUMNS = 16;
	static final List<DpsTarget> PRESETS;
	private static final Map<Integer, DpsTarget> BY_ID;

	static
	{
		List<DpsTarget> targets = new ArrayList<>();
		Map<Integer, DpsTarget> byId = new HashMap<>();
		try (InputStream in = DpsTarget.class.getResourceAsStream(DATA))
		{
			if (in == null)
				throw new IllegalStateException("Missing " + DATA);
			BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
			boolean header = true;
			for (String line = reader.readLine(); line != null; line = reader.readLine())
			{
				if (line.isEmpty() || line.startsWith("#"))
					continue;
				if (header)
				{
					header = false;
					continue;
				}
				DpsTarget target = parse(line);
				targets.add(target);
				for (String id : line.substring(line.lastIndexOf('\t') + 1).split(","))
					if (!id.isEmpty())
						byId.put(Integer.parseInt(id), target);
			}
		}
		catch (IOException ex)
		{
			throw new IllegalStateException("Could not read " + DATA, ex);
		}
		for (DpsTarget target : targets)
			for (int id : target.ids)
				byId.putIfAbsent(id, target);
		PRESETS = Collections.unmodifiableList(targets);
		BY_ID = Collections.unmodifiableMap(byId);
	}

	static DpsTarget parse(String line)
	{
		String[] f = line.split("\t", -1);
		if (f.length != COLUMNS)
			throw new IllegalArgumentException("Invalid NPC statistics row: " + line);
		String[] idText = f[1].isEmpty() ? new String[0] : f[1].split(",");
		int[] ids = new int[idText.length];
		for (int i = 0; i < ids.length; i++)
			ids[i] = Integer.parseInt(idText[i]);
		Set<String> attributes = f[14].isEmpty() ? Collections.emptySet() : new LinkedHashSet<>();
		for (String attribute : f[14].split(","))
			if (!attribute.isEmpty())
				attributes.add(attribute);
		return new DpsTarget(f[0], ids, Integer.parseInt(f[2]), Integer.parseInt(f[4]), Integer.parseInt(f[5]),
				Integer.parseInt(f[6]), Integer.parseInt(f[3]), Integer.parseInt(f[7]), Integer.parseInt(f[8]),
				Integer.parseInt(f[9]), Integer.parseInt(f[10]), Integer.parseInt(f[11]), Integer.parseInt(f[12]),
				Integer.parseInt(f[13]), attributes);
	}

	static DpsTarget forNpc(int id)
	{
		return BY_ID.get(id);
	}

	final String name;
	final int hitpoints;
	final int size;
	final int level;
	private final int[] ids;
	private final Set<String> attributes;
	private final int defence;
	private final int magic;
	private final int stab;
	private final int slash;
	private final int crush;
	private final int magicBonus;
	private final int light;
	private final int standard;
	private final int heavy;

	private DpsTarget(String name, int[] ids, int level, int hitpoints, int defence, int magic, int size, int stab,
			int slash, int crush, int magicBonus, int light, int standard, int heavy, Set<String> attributes)
	{
		this.name = name;
		this.ids = ids.clone();
		this.level = level;
		this.hitpoints = hitpoints;
		this.defence = defence;
		this.magic = magic;
		this.size = size;
		this.stab = stab;
		this.slash = slash;
		this.crush = crush;
		this.magicBonus = magicBonus;
		this.light = light;
		this.standard = standard;
		this.heavy = heavy;
		this.attributes = attributes.isEmpty() ? Collections.emptySet() : Collections.unmodifiableSet(attributes);
	}

	int effectiveDefence(CombatEstimate.Style style)
	{
		return (style == CombatEstimate.Style.MAGIC ? magic : defence) + 9;
	}

	boolean undead()
	{
		return attributes.contains("undead");
	}

	Set<String> attributes()
	{
		return attributes;
	}

	int[] ids()
	{
		return ids.clone();
	}

	/** Lower ranks first: exact name, then base name, then names starting with the query. */
	int searchRank(String query)
	{
		String label = name.toLowerCase(Locale.ROOT);
		if (label.equals(query))
			return 0;
		if (baseName().toLowerCase(Locale.ROOT).equals(query))
			return 1;
		return label.startsWith(query) ? 2 : 3;
	}

	boolean matches(String query)
	{
		if (query.isEmpty())
			return true;
		String label = name.toLowerCase(Locale.ROOT);
		for (String part : query.split("\\s+"))
			if (!label.contains(part))
				return false;
		return true;
	}

	private String baseName()
	{
		int variant = name.indexOf(" (");
		return variant < 0 ? name : name.substring(0, variant);
	}

	int petItemId()
	{
		switch (baseName())
		{
			case "Vorkath":
				return ItemID.VORKATHPET;
			case "Sarachnis":
				return ItemID.SARACHNISPET;
			default:
				return -1;
		}
	}

	URL portrait()
	{
		String file = baseName().toLowerCase(Locale.ROOT).replace(' ', '-') + ".png";
		return DpsTarget.class.getResource("dps-targets/" + file);
	}

	int bonus(CombatEstimate.Style style, RangedDefence ranged)
	{
		switch (style)
		{
			case STAB:
				return stab;
			case SLASH:
				return slash;
			case CRUSH:
				return crush;
			case MAGIC:
				return magicBonus;
			default:
				return ranged == RangedDefence.LIGHT ? light : ranged == RangedDefence.HEAVY ? heavy : standard;
		}
	}

	@Override
	public String toString()
	{
		return name;
	}
}

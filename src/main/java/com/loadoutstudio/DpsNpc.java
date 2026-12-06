/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import java.util.Arrays;
import java.util.Locale;
import net.runelite.api.NPCComposition;

final class DpsNpc
{
	final int id;
	final String name;
	final int level;
	final int size;
	final DpsTarget profile;
	final int hitpoints;
	private final int defence;
	private final int magic;

	DpsNpc(DpsTarget profile)
	{
		this(-1, profile.name, -1, profile.size, profile);
	}

	DpsNpc(int id, String name, int level, int size, DpsTarget profile)
	{
		this(id, name, level, size, profile, null);
	}

	DpsNpc(int id, String name, int level, int size, DpsTarget profile, int[] stats)
	{
		this.id = id;
		this.name = name;
		this.level = level;
		this.size = size;
		this.profile = profile;
		// Decorative definitions can carry a default array of six ones.
		boolean hasCombatStats = level > 0 && stats != null && stats.length > NPCComposition.STAT_MAGIC
				&& Arrays.stream(stats).anyMatch(stat -> stat > 1);
		hitpoints = hasCombatStats ? stats[NPCComposition.STAT_HITPOINTS] : 0;
		defence = hasCombatStats ? stats[NPCComposition.STAT_DEFENCE] : -1;
		magic = hasCombatStats ? stats[NPCComposition.STAT_MAGIC] : -1;
	}

	static DpsNpc from(NPCComposition npc)
	{
		return new DpsNpc(npc.getId(), npc.getName(), npc.getCombatLevel(), Math.max(1, npc.getSize()),
				DpsTarget.forNpc(npc.getId()), npc.getStats());
	}

	String effectiveDefence(CombatEstimate.Style style)
	{
		int level = style == CombatEstimate.Style.MAGIC ? magic : defence;
		return level < 0 ? "" : Integer.toString(level + 9);
	}

	boolean matches(String query)
	{
		if (query.chars().allMatch(Character::isDigit))
			return Integer.toString(id).equals(query) || Integer.toString(level).equals(query);
		String label = toString().toLowerCase(Locale.ROOT);
		return Arrays.stream(query.split("\\s+")).allMatch(label::contains);
	}

	@Override
	public String toString()
	{
		return id < 0 ? name : name + " (" + (level > 0 ? "lvl " + level + ", " : "") + "ID " + id + ")";
	}
}

/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import static net.runelite.api.gameval.ItemID.*;

import net.runelite.api.EquipmentInventorySlot;

/** Void Knight set effects, following the OSRS Wiki DPS calculator (osrs-dps-calc). Broken pieces do not count. */
final class DpsVoid
{
	enum Set
	{
		NONE, MELEE, RANGED, MAGIC
	}

	private DpsVoid()
	{
	}

	static Set set(int[] equipment)
	{
		if (!robes(equipment, false))
			return Set.NONE;
		switch (equipment[EquipmentInventorySlot.HEAD.getSlotIdx()])
		{
			case GAME_PEST_MELEE_HELM:
			case GAME_PEST_MELEE_HELM_TROUVER:
			case LEAGUE_3_VOID_MELEE_HELM:
			case LEAGUE_3_VOID_MELEE_HELM_TROUVER:
				return Set.MELEE;
			case GAME_PEST_ARCHER_HELM:
			case GAME_PEST_ARCHER_HELM_TROUVER:
			case LEAGUE_3_VOID_RANGE_HELM:
			case LEAGUE_3_VOID_RANGE_HELM_TROUVER:
				return Set.RANGED;
			case GAME_PEST_MAGE_HELM:
			case GAME_PEST_MAGE_HELM_TROUVER:
			case LEAGUE_3_VOID_MAGE_HELM:
			case LEAGUE_3_VOID_MAGE_HELM_TROUVER:
				return Set.MAGIC;
			default:
				return Set.NONE;
		}
	}

	/** Elite top and robe with Void Knight gloves. */
	static boolean elite(int[] equipment)
	{
		return robes(equipment, true);
	}

	private static boolean robes(int[] equipment, boolean eliteOnly)
	{
		return top(equipment[EquipmentInventorySlot.BODY.getSlotIdx()], eliteOnly)
				&& robe(equipment[EquipmentInventorySlot.LEGS.getSlotIdx()], eliteOnly)
				&& gloves(equipment[EquipmentInventorySlot.GLOVES.getSlotIdx()]);
	}

	private static boolean top(int id, boolean eliteOnly)
	{
		switch (id)
		{
			case ELITE_VOID_KNIGHT_TOP:
			case ELITE_VOID_KNIGHT_TOP_TROUVER:
			case LEAGUE_3_VOID_KNIGHT_TOP_ELITE:
			case LEAGUE_3_VOID_KNIGHT_TOP_ELITE_TROUVER:
				return true;
			case PEST_VOID_KNIGHT_TOP:
			case PEST_VOID_KNIGHT_TOP_TROUVER:
			case LEAGUE_3_VOID_KNIGHT_TOP:
			case LEAGUE_3_VOID_KNIGHT_TOP_TROUVER:
				return !eliteOnly;
			default:
				return false;
		}
	}

	private static boolean robe(int id, boolean eliteOnly)
	{
		switch (id)
		{
			case ELITE_VOID_KNIGHT_ROBES:
			case ELITE_VOID_KNIGHT_ROBES_TROUVER:
			case LEAGUE_3_VOID_KNIGHT_ROBES_ELITE:
			case LEAGUE_3_VOID_KNIGHT_ROBES_ELITE_TROUVER:
				return true;
			case PEST_VOID_KNIGHT_ROBES:
			case PEST_VOID_KNIGHT_ROBES_TROUVER:
			case LEAGUE_3_VOID_KNIGHT_ROBES:
			case LEAGUE_3_VOID_KNIGHT_ROBES_TROUVER:
				return !eliteOnly;
			default:
				return false;
		}
	}

	private static boolean gloves(int id)
	{
		return id == PEST_VOID_KNIGHT_GLOVES || id == PEST_VOID_KNIGHT_GLOVES_TROUVER
				|| id == LEAGUE_3_VOID_KNIGHT_GLOVES || id == LEAGUE_3_VOID_KNIGHT_GLOVES_TROUVER;
	}

	/** Effective attack level after the set effect, applied after prayer, stance and the +8/+9 constant. */
	static int attack(Set set, CombatEstimate.Style style, int effective)
	{
		if (style == CombatEstimate.Style.MAGIC)
			return set == Set.MAGIC ? effective * 29 / 20 : effective;
		if (style == CombatEstimate.Style.RANGED)
			return set == Set.RANGED ? effective * 11 / 10 : effective;
		return set == Set.MELEE ? effective * 11 / 10 : effective;
	}

	/** Effective strength level for melee and ranged; magic damage uses {@link #magicDamage}. */
	static int strength(Set set, boolean elite, CombatEstimate.Style style, int effective)
	{
		if (style == CombatEstimate.Style.RANGED)
			return set != Set.RANGED ? effective : elite ? effective * 9 / 8 : effective * 11 / 10;
		if (style == CombatEstimate.Style.MAGIC)
			return effective;
		return set == Set.MELEE ? effective * 11 / 10 : effective;
	}

	/** Elite magic void adds 5% magic damage. */
	static double magicDamage(Set set, boolean elite)
	{
		return set == Set.MAGIC && elite ? 5 : 0;
	}
}

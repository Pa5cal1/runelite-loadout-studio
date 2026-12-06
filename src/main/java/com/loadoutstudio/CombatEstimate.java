/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import net.runelite.api.gameval.ItemID;

final class CombatEstimate
{
	enum Style
	{
		STAB, SLASH, CRUSH, RANGED, MAGIC
	}

	enum Stance
	{
		ACCURATE("Accurate", 3, 0),
		AGGRESSIVE("Aggressive", 0, 3),
		CONTROLLED("Controlled", 1, 1),
		DEFENSIVE("Defensive", 0, 0),
		RANGED_ACCURATE("Accurate", 3, 3),
		RAPID("Rapid", 0, 0),
		LONGRANGE("Longrange", 0, 0),
		// Magic uses +9 instead of +8; the extra level is part of the magic stance bonuses.
		CAST("Cast", 1, 0),
		POWERED_ACCURATE("Accurate powered", 3, 0),
		POWERED_LONGRANGE("Longrange powered", 1, 0);

		private final String label;
		final int attackBonus;
		final int damageBonus;

		Stance(String label, int attackBonus, int damageBonus)
		{
			this.label = label;
			this.attackBonus = attackBonus;
			this.damageBonus = damageBonus;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	enum Prayer
	{
		NONE("None", 100, 100, 0),
		CHIVALRY("Chivalry", 115, 118, 0),
		PIETY("Piety", 120, 123, 0),
		EAGLE_EYE("Eagle Eye", 115, 115, 0),
		RIGOUR("Rigour", 120, 123, 0),
		MYSTIC_MIGHT("Mystic Might", 115, 100, 2),
		AUGURY("Augury", 125, 100, 4);

		private final String label;
		final int attackPercent;
		final int damagePercent;
		final int magicDamage;

		Prayer(String label, int attackPercent, int damagePercent, int magicDamage)
		{
			this.label = label;
			this.attackPercent = attackPercent;
			this.damagePercent = damagePercent;
			this.magicDamage = magicDamage;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	final int maxHit;
	final int ticks;
	final double accuracy;
	final double averageDamage;
	final double dps;

	CombatEstimate(long attackRoll, long defenceRoll, int maxHit, int ticks)
	{
		this(hitChance(attackRoll, defenceRoll), maxHit, hitChance(attackRoll, defenceRoll) * averageHit(maxHit), ticks);
	}

	private CombatEstimate(double accuracy, int maxHit, double expectedDamage, int ticks)
	{
		this.accuracy = accuracy;
		this.maxHit = maxHit;
		this.ticks = ticks;
		averageDamage = expectedDamage;
		dps = expectedDamage / (ticks * 0.6);
	}

	private static double hitChance(long attackRoll, long defenceRoll)
	{
		long attack = attackRoll < 0 ? Math.min(0, attackRoll + 2) : attackRoll;
		long defence = defenceRoll < 0 ? Math.min(0, defenceRoll + 2) : defenceRoll;
		if (attack >= 0 && defence >= 0)
			return standardChance(attack, defence);
		if (defence < 0)
			return attack >= 0 ? 1 - 1.0 / (1 - defence) / (attack + 1) : standardChance(-defence, -attack);
		return 0;
	}

	private static double standardChance(long attack, long defence)
	{
		return attack > defence
				? 1 - (defence + 2.0) / (2 * (attack + 1))
				: attack / (2.0 * (defence + 1));
	}

	private static double averageHit(int maxHit)
	{
		// A successful damage roll of zero becomes one for standard attacks.
		return maxHit == 0 ? 0 : maxHit / 2.0 + 1.0 / (maxHit + 1);
	}

	static CombatEstimate fang(long attack, long defence, int maxHit, int ticks, boolean stab, boolean tombs)
	{
		double chance = hitChance(attack, defence);
		if (stab)
			chance = tombs ? 1 - (1 - chance) * (1 - chance) : fangChance(attack, defence);
		int minimum = maxHit * 15 / 100;
		int maximum = maxHit - minimum;
		double expected = (minimum + maximum) / 2.0;
		if (minimum == 0 && maximum > 0)
			expected += 1.0 / (maximum + 1);
		return new CombatEstimate(chance, maximum, chance * expected, ticks);
	}

	private static double fangChance(long attackRoll, long defenceRoll)
	{
		long attack = attackRoll < 0 ? Math.min(0, attackRoll + 2) : attackRoll;
		long defence = defenceRoll < 0 ? Math.min(0, defenceRoll + 2) : defenceRoll;
		if (attack >= 0 && defence >= 0)
			return attack >= defence
					? 1 - (defence + 2.0) * (2 * defence + 3.0) / (6 * Math.pow(attack + 1.0, 2))
					: attack * (4 * attack + 5.0) / (6 * (attack + 1.0) * (defence + 1));
		if (attack >= 0)
			return 1 - 1.0 / (1 - defence) / (attack + 1);
		if (defence >= 0)
			return 0;
		long swappedAttack = -defence;
		long swappedDefence = -attack;
		return swappedAttack < swappedDefence
				? swappedAttack * (6.0 * swappedDefence - 2 * swappedAttack + 5) / (6 * Math.pow(swappedDefence + 1.0, 2))
				: 1 - (swappedDefence + 2.0) * (2 * swappedDefence + 3.0) / (6 * (swappedDefence + 1.0) * (swappedAttack + 1));
	}

	static CombatEstimate scythe(long attack, long defence, int maxHit, int ticks, int size)
	{
		double chance = hitChance(attack, defence);
		double expected = 0;
		int maximum = 0;
		for (int hit = 0; hit < Math.min(size, 3); hit++)
		{
			int hitMax = maxHit >> hit;
			maximum += hitMax;
			expected += averageHit(hitMax);
		}
		return new CombatEstimate(chance, maximum, chance * expected, ticks);
	}

	static CombatEstimate diamondBolts(long attack, long defence, int maxHit, int ticks, boolean kandarin, boolean zaryte)
	{
		return diamondBolts(attack, defence, maxHit, ticks, kandarin, zaryte, false);
	}

	/** Ascension crossbows halve the effect chance (osrs-dps-calc ascensionsFactor). */
	static CombatEstimate diamondBolts(long attack, long defence, int maxHit, int ticks, boolean kandarin, boolean zaryte,
			boolean ascension)
	{
		double chance = hitChance(attack, defence);
		double proc = (kandarin ? 0.11 : 0.10) * (ascension ? 0.5 : 1.0);
		int procMax = maxHit * (zaryte ? 126 : 115) / 100;
		double expected = (1 - proc) * chance * averageHit(maxHit) + proc * procMax / 2.0;
		return new CombatEstimate(proc + (1 - proc) * chance, procMax, expected, ticks);
	}

	static CombatEstimate rubyBolts(long attack, long defence, int maxHit, int ticks, int targetHp,
			boolean kandarin, boolean zaryte)
	{
		double chance = hitChance(attack, defence);
		double proc = kandarin ? 0.066 : 0.06;
		int procHit = Math.min(zaryte ? 110 : 100, targetHp * (zaryte ? 22 : 20) / 100);
		double expected = (1 - proc) * chance * averageHit(maxHit) + proc * procHit;
		return new CombatEstimate(proc + (1 - proc) * chance, Math.max(maxHit, procHit), expected, ticks);
	}

	static long roll(int effectiveLevel, int bonus)
	{
		return (long) effectiveLevel * (bonus + 64);
	}

	static boolean hasSlayerHeadgear(int id, Style style)
	{
		int helmet = EquipmentVariants.slayerBase(id);
		boolean imbued = helmet == ItemID.SLAYER_HELM_I
				|| id >= ItemID.NZONE_BLACK_MASK_10 && id <= ItemID.NZONE_BLACK_MASK
				|| id >= ItemID.SW_BLACK_MASK_10 && id <= ItemID.SW_BLACK_MASK
				|| id >= ItemID.PVPA_BLACK_MASK_10 && id <= ItemID.PVPA_BLACK_MASK;
		boolean melee = style != Style.MAGIC && style != Style.RANGED;
		return imbued || melee && (helmet == ItemID.SLAYER_HELM
				|| id >= ItemID.HARMLESS_BLACK_MASK_10 && id <= ItemID.HARMLESS_BLACK_MASK && (id & 1) == 1);
	}

	static int salveBonus(int id, Style style)
	{
		switch (id)
		{
			case ItemID.NZONE_SALVE_AMULET_E:
			case ItemID.SW_SALVE_AMULET_E:
			case ItemID.PVPA_SALVE_AMULET_E:
				return 20;
			case ItemID.NZONE_SALVE_AMULET:
			case ItemID.SW_SALVE_AMULET:
			case ItemID.PVPA_SALVE_AMULET:
				return 15;
			case ItemID.LOTR_CRYSTALSHARD_NECKLACE_UPGRADE:
				return style == Style.RANGED || style == Style.MAGIC ? 0 : 20;
			case ItemID.CRYSTALSHARD_NECKLACE:
				return style == Style.RANGED || style == Style.MAGIC ? 0 : 15;
			default:
				return 0;
		}
	}

	static int effectiveLevel(int boostedLevel, int prayerPercent, int stanceBonus)
	{
		return boostedLevel * prayerPercent / 100 + stanceBonus + 8;
	}

	static int physicalMaxHit(int effectiveLevel, int strengthBonus)
	{
		return (int) Math.max(0, (roll(effectiveLevel, strengthBonus) + 320) / 640);
	}

	static int poweredBaseHit(int weapon, int magicLevel)
	{
		switch (weapon)
		{
			case ItemID.SANGUINESTI_STAFF:
			case ItemID.SANGUINESTI_STAFF_OR:
				return Math.max(1, magicLevel / 3);
			case ItemID.TUMEKENS_SHADOW:
				return Math.max(1, magicLevel / 3 + 1);
			case ItemID.WILD_CAVE_ACCURSED_CHARGED:
				return Math.max(1, magicLevel / 3 - 6);
			case ItemID.WILD_CAVE_SCEPTRE_CHARGED:
				return Math.max(1, magicLevel / 3 - 8);
			case ItemID.WARPED_SCEPTRE:
				return Math.max(1, (8 * magicLevel + 96) / 37);
			case ItemID.EYE_OF_AYAK:
				return Math.max(1, magicLevel / 3 - 6);
			case ItemID.GREEN_SALAMANDER:
				return salamanderBaseHit(magicLevel, 56);
			case ItemID.ORANGE_SALAMANDER:
				return salamanderBaseHit(magicLevel, 59);
			case ItemID.RED_SALAMANDER:
				return salamanderBaseHit(magicLevel, 77);
			case ItemID.BLACK_SALAMANDER:
				return salamanderBaseHit(magicLevel, 92);
			case ItemID.MOUNTAIN_SALAMANDER:
				return salamanderBaseHit(magicLevel, 104);
			case ItemID.TOTS:
			case ItemID.TOTS_CHARGED:
			case ItemID.TOTS_I_CHARGED:
			case ItemID.TOTS_ORN:
			case ItemID.TOTS_CHARGED_ORN:
			case ItemID.TOTS_I_CHARGED_ORN:
				return Math.max(1, magicLevel / 3 - 5);
			case ItemID.TOXIC_TOTS_CHARGED:
			case ItemID.TOXIC_TOTS_I_CHARGED:
			case ItemID.TOXIC_TOTS_CHARGED_ORN:
			case ItemID.TOXIC_TOTS_I_CHARGED_ORN:
				return Math.max(1, magicLevel / 3 - 2);
			default:
				return 0;
		}
	}

	static boolean isSalamander(int weapon)
	{
		return weapon == ItemID.GREEN_SALAMANDER || weapon == ItemID.ORANGE_SALAMANDER || weapon == ItemID.RED_SALAMANDER
				|| weapon == ItemID.BLACK_SALAMANDER || weapon == ItemID.MOUNTAIN_SALAMANDER;
	}

	private static int salamanderBaseHit(int magicLevel, int strength)
	{
		return (magicLevel * (strength + 64) + 320) / 640;
	}
}

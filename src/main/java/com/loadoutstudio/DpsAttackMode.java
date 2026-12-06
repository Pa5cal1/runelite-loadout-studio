/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import java.util.List;

final class DpsAttackMode
{
	final CombatEstimate.Style style;
	final CombatEstimate.Stance stance;
	final DpsTarget.RangedDefence rangedDefence;

	DpsAttackMode(CombatEstimate.Style style, CombatEstimate.Stance stance, DpsTarget.RangedDefence rangedDefence)
	{
		this.style = style;
		this.stance = stance;
		this.rangedDefence = rangedDefence;
	}

	/** Maps a saved combat option name, as captured from the combat tab, to an attack mode for the given weapon. */
	static DpsAttackMode fromOption(String option, int weapon)
	{
		DpsAttackMode mode = mapOption(option, weapon);
		return mode != null && fits(mode, weapon) ? mode : null;
	}

	/** A saved option can be stale after a weapon swap; ignore it when it clearly cannot work with the weapon. */
	private static boolean fits(DpsAttackMode mode, int weapon)
	{
		boolean powered = CombatEstimate.poweredBaseHit(weapon, 99) > 0 && !CombatEstimate.isSalamander(weapon);
		switch (mode.style)
		{
			case MAGIC:
				return mode.stance != CombatEstimate.Stance.CAST || !powered;
			case RANGED:
				return weapon > 0 && !powered;
			default:
				return !powered && (!DpsAmmo.firesAmmo(weapon) || CombatEstimate.isSalamander(weapon));
		}
	}

	private static DpsAttackMode mapOption(String option, int weapon)
	{
		switch (option)
		{
			case "Cast":
			case "D. Cast":
			case "Blaze":
				return new DpsAttackMode(CombatEstimate.Style.MAGIC, CombatEstimate.Stance.CAST, null);
			case "Rapid":
			case "Medium fuse":
				return new DpsAttackMode(CombatEstimate.Style.RANGED, CombatEstimate.Stance.RAPID, null);
			case "Short fuse":
			case "Flare":
				return new DpsAttackMode(CombatEstimate.Style.RANGED, CombatEstimate.Stance.RANGED_ACCURATE, null);
			case "Long fuse":
				return new DpsAttackMode(CombatEstimate.Style.RANGED, CombatEstimate.Stance.LONGRANGE, null);
			case "Scorch":
				return new DpsAttackMode(CombatEstimate.Style.SLASH, CombatEstimate.Stance.AGGRESSIVE, null);
			case "Accurate":
			case "Longrange":
				boolean accurate = option.equals("Accurate");
				if (CombatEstimate.poweredBaseHit(weapon, 99) > 0 && !CombatEstimate.isSalamander(weapon))
					return new DpsAttackMode(CombatEstimate.Style.MAGIC, accurate ? CombatEstimate.Stance.POWERED_ACCURATE
							: CombatEstimate.Stance.POWERED_LONGRANGE, null);
				// Melee weapons never name their buttons Accurate or Longrange, so any other weapon is ranged.
				return weapon > 0 ? new DpsAttackMode(CombatEstimate.Style.RANGED,
						accurate ? CombatEstimate.Stance.RANGED_ACCURATE : CombatEstimate.Stance.LONGRANGE, null) : null;
			case "Stab":
			case "Lunge":
			case "Impale":
				return new DpsAttackMode(CombatEstimate.Style.STAB, null, null);
			case "Slash":
			case "Chop":
			case "Hack":
			case "Swipe":
			case "Reap":
			case "Lash":
			case "Flick":
				return new DpsAttackMode(CombatEstimate.Style.SLASH, null, null);
			case "Crush":
			case "Pound":
			case "Pummel":
			case "Smash":
			case "Bash":
			case "Punch":
			case "Kick":
			case "Focus":
				return new DpsAttackMode(CombatEstimate.Style.CRUSH, null, null);
			default:
				return null;
		}
	}

	static DpsAttackMode fromTooltip(String tooltip)
	{
		List<String> lines = List.of(tooltip.split("<br>", -1));
		String stance = lines.get(0);
		if (lines.contains("(Ranged XP)"))
		{
			DpsTarget.RangedDefence type = lines.contains("(Light)") ? DpsTarget.RangedDefence.LIGHT
					: lines.contains("(Heavy)") ? DpsTarget.RangedDefence.HEAVY
					: lines.contains("(Standard)") ? DpsTarget.RangedDefence.STANDARD : null;
			if (type == null)
				return null;
			switch (stance)
			{
				case "(Accurate)":
					return new DpsAttackMode(CombatEstimate.Style.RANGED, CombatEstimate.Stance.RANGED_ACCURATE, type);
				case "(Rapid)":
					return new DpsAttackMode(CombatEstimate.Style.RANGED, CombatEstimate.Stance.RAPID, type);
				case "(Longrange)":
					return new DpsAttackMode(CombatEstimate.Style.RANGED, CombatEstimate.Stance.LONGRANGE, type);
				default:
					return null;
			}
		}
		if (lines.contains("(Magic XP)"))
		{
			if (stance.equals("(Accurate)") || stance.equals("(Longrange)"))
				return new DpsAttackMode(CombatEstimate.Style.MAGIC,
						stance.equals("(Accurate)") ? CombatEstimate.Stance.POWERED_ACCURATE
								: CombatEstimate.Stance.POWERED_LONGRANGE, null);
			return null;
		}
		CombatEstimate.Style style = lines.contains("(Stab)") ? CombatEstimate.Style.STAB
				: lines.contains("(Slash)") ? CombatEstimate.Style.SLASH
				: lines.contains("(Crush)") ? CombatEstimate.Style.CRUSH : null;
		if (style == null)
			return null;
		switch (stance)
		{
			case "(Accurate)":
				return new DpsAttackMode(style, CombatEstimate.Stance.ACCURATE, null);
			case "(Aggressive)":
				return new DpsAttackMode(style, CombatEstimate.Stance.AGGRESSIVE, null);
			case "(Controlled)":
				return new DpsAttackMode(style, CombatEstimate.Stance.CONTROLLED, null);
			case "(Defensive)":
				return new DpsAttackMode(style, CombatEstimate.Stance.DEFENSIVE, null);
			default:
				return null;
		}
	}
}

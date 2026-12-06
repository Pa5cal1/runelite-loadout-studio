/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import java.util.EnumMap;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.gameval.ItemID;

/** Expected damage for one target and attack mode, reusable across equipment sets. */
final class DpsScenario
{
	static final class Gear
	{
		final EnumMap<CombatEstimate.Style, Integer> attack = new EnumMap<>(CombatEstimate.Style.class);
		int meleeStrength;
		int rangedStrength;
		int ticks;
		int weaponRangedAttack;
		double magicDamage;
		String error;
	}

	private final CombatEstimate.Style selected;
	private final CombatEstimate.Stance selectedStance;
	private final CombatEstimate.Prayer selectedPrayer;
	private final int effectiveAttack;
	private final int effectiveDamage;
	private final long defenceRoll;
	private final int baseHit;
	private final int tridentHit;
	private final int override;
	private final int size;
	private final int rubyHp;
	private final boolean onTask;
	private final boolean undead;
	private final boolean inTombs;
	private final boolean diary;

	DpsScenario(CombatEstimate.Style selected, CombatEstimate.Stance selectedStance,
			CombatEstimate.Prayer selectedPrayer, int effectiveAttack, int effectiveDamage, long defenceRoll,
			int baseHit, int tridentHit, int override, int size, int rubyHp, boolean onTask, boolean undead,
			boolean inTombs, boolean diary)
	{
		this.selected = selected;
		this.selectedStance = selectedStance;
		this.selectedPrayer = selectedPrayer;
		this.effectiveAttack = effectiveAttack;
		this.effectiveDamage = effectiveDamage;
		this.defenceRoll = defenceRoll;
		this.baseHit = baseHit;
		this.tridentHit = tridentHit;
		this.override = override;
		this.size = size;
		this.rubyHp = rubyHp;
		this.onTask = onTask;
		this.undead = undead;
		this.inTombs = inTombs;
		this.diary = diary;
	}

	static final class AmmunitionException extends IllegalArgumentException
	{
		AmmunitionException(boolean missing)
		{
			super(missing ? "Choose ammunition for this weapon." : "This weapon cannot use the selected ammunition.");
		}
	}

	CombatEstimate apply(int[] candidate, Gear gear)
	{
		boolean magic = selected == CombatEstimate.Style.MAGIC;
		boolean ranged = selected == CombatEstimate.Style.RANGED;
		int weapon = candidate[EquipmentInventorySlot.WEAPON.getSlotIdx()];
		if (ranged && weapon <= 0)
			throw new IllegalArgumentException("Choose a ranged weapon.");
		int ammo = candidate[EquipmentInventorySlot.AMMO.getSlotIdx()];
		DpsAmmo.Applicability ammoStatus = DpsAmmo.applicability(weapon, ammo);
		if (ranged && ammoStatus == DpsAmmo.Applicability.INVALID)
			throw new AmmunitionException(ammo <= 0);
		boolean usesAmmo = ranged && ammoStatus == DpsAmmo.Applicability.COMPATIBLE;
		if (gear.error != null)
			throw new IllegalArgumentException(gear.error);
		boolean unarmedMelee = !magic && !ranged && weapon <= 0;
		int ticks = override != 0 ? override : unarmedMelee || tridentHit > 0 && gear.ticks <= 0 ? 4
				: gear.ticks - (selectedStance == CombatEstimate.Stance.RAPID ? 1 : 0);
		if (ticks <= 0)
			throw new IllegalArgumentException("Enter attack ticks for this weapon.");
		int salve = undead ? CombatEstimate.salveBonus(candidate[EquipmentInventorySlot.AMULET.getSlotIdx()],
				selected) : 0;
		boolean slayer = onTask && salve == 0
				&& CombatEstimate.hasSlayerHeadgear(candidate[EquipmentInventorySlot.HEAD.getSlotIdx()], selected);
		DpsVoid.Set voidSet = DpsVoid.set(candidate);
		boolean eliteVoid = DpsVoid.elite(candidate);
		boolean shadow = magic && tridentHit > 0 && weapon == ItemID.TUMEKENS_SHADOW;
		boolean atlatl = ranged && weapon == ItemID.ECLIPSE_ATLATL;
		double magicDamage = (shadow ? Math.min(100, gear.magicDamage * 3) : gear.magicDamage)
				+ DpsVoid.magicDamage(voidSet, eliteVoid);
		int maxHit = magic
				? Math.max(0, (int) Math.floor(baseHit * (100 + magicDamage + selectedPrayer.magicDamage + salve) / 100))
				: CombatEstimate.physicalMaxHit(DpsVoid.strength(voidSet, eliteVoid, selected, effectiveDamage),
						ranged && !atlatl ? gear.rangedStrength : gear.meleeStrength);
		int attackBonus = gear.attack.getOrDefault(selected, 0) * (shadow ? 3 : 1);
		long attackRoll = CombatEstimate.roll(DpsVoid.attack(voidSet, selected, effectiveAttack), attackBonus);
		int[] accuracyBoost = boost(salve, slayer, ranged, magic);
		attackRoll = attackRoll * accuracyBoost[0] / accuracyBoost[1];
		if (atlatl)
		{
			int meleeSalve = undead ? CombatEstimate.salveBonus(candidate[EquipmentInventorySlot.AMULET.getSlotIdx()],
					CombatEstimate.Style.STAB) : 0;
			boolean meleeSlayer = onTask && meleeSalve == 0 && CombatEstimate.hasSlayerHeadgear(
					candidate[EquipmentInventorySlot.HEAD.getSlotIdx()], CombatEstimate.Style.STAB);
			int[] damageBoost = boost(meleeSalve, meleeSlayer, false, false);
			maxHit = maxHit * damageBoost[0] / damageBoost[1];
		}
		else if (!magic || salve == 0)
			maxHit = maxHit * accuracyBoost[0] / accuracyBoost[1];
		if (!magic && !ranged && isFang(weapon))
			return CombatEstimate.fang(attackRoll, defenceRoll, maxHit, ticks,
					selected == CombatEstimate.Style.STAB, inTombs);
		if (!magic && !ranged && isScythe(weapon))
			return CombatEstimate.scythe(attackRoll, defenceRoll, maxHit, ticks, size);
		if (usesAmmo && rubyHp > 0 && isRubyBolt(ammo))
			return CombatEstimate.rubyBolts(attackRoll, defenceRoll, maxHit, ticks, rubyHp, diary,
					weapon == ItemID.ZARYTE_XBOW);
		if (usesAmmo && (ammo == ItemID.DRAGON_BOLTS_ENCHANTED_DIAMOND
				|| ammo == ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_DIAMOND_ENCHANTED
				|| ammo == ItemID.ASCENSION_BOLTS_DIAMOND_ENCHANTED))
			return CombatEstimate.diamondBolts(attackRoll, defenceRoll, maxHit, ticks, diary,
					weapon == ItemID.ZARYTE_XBOW, weapon == ItemID.ASCENSION_CROSSBOWS);
		return new CombatEstimate(attackRoll, defenceRoll, maxHit, ticks);
	}

	private static int[] boost(int salve, boolean slayer, boolean ranged, boolean magic)
	{
		if (salve == 20)
			return new int[]{6, 5};
		if (salve == 15 && !magic || slayer && !ranged && !magic)
			return new int[]{7, 6};
		if (salve > 0 || slayer)
			return new int[]{23, 20};
		return new int[]{1, 1};
	}

	static boolean isToxicBlowpipe(int id)
	{
		return id == ItemID.TOXIC_BLOWPIPE_LOADED || id == ItemID.TOXIC_BLOWPIPE_LOADED_ORNAMENT
				|| id == ItemID.DRYGORE_BLOWPIPE_LOADED;
	}

	static boolean isRubyBolt(int id)
	{
		return id == ItemID.DRAGON_BOLTS_ENCHANTED_RUBY
				|| id == ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_RUBY_ENCHANTED;
	}

	static boolean isScythe(int id)
	{
		return id == ItemID.SCYTHE_OF_VITUR || id == ItemID.SCYTHE_OF_VITUR_OR || id == ItemID.SCYTHE_OF_VITUR_BL;
	}

	static boolean isFang(int id)
	{
		return id == ItemID.OSMUMTENS_FANG || id == ItemID.OSMUMTENS_FANG_ORNAMENT;
	}
}

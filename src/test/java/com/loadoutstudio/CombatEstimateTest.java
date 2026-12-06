/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import org.junit.Test;
import net.runelite.api.gameval.ItemID;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.fail;
import static org.junit.Assert.assertTrue;

public class CombatEstimateTest
{
	@Test
	public void onlyCompatibleAmmoContributesBonusesOrEnchantedBoltEffects()
	{
		DpsScenario.Gear gear = new DpsScenario.Gear();
		gear.ticks = 5;
		gear.rangedStrength = 100;
		DpsScenario scenario = new DpsScenario(CombatEstimate.Style.RANGED, CombatEstimate.Stance.RAPID,
				CombatEstimate.Prayer.NONE, 107, 107, 1000, 0, 0, 0, 1, 500, false, false, false, false);
		int[] setup = new int[14];
		setup[3] = ItemID.BOW_OF_FAERDHINEN;
		CombatEstimate bow = scenario.apply(setup, gear);
		for (int bolt : new int[]{ItemID.DRAGON_BOLTS_ENCHANTED_RUBY, ItemID.DRAGON_BOLTS_ENCHANTED_DIAMOND})
		{
			setup[13] = bolt;
			assertFalse(DpsAmmo.appliesToSlot(setup, 13));
			assertEquals(bow.dps, scenario.apply(setup, gear).dps, 0);
		}
		setup[3] = ItemID.XBOWS_CROSSBOW_RUNITE;
		setup[13] = ItemID.DRAGON_BOLTS_ENCHANTED_RUBY;
		assertFalse(DpsAmmo.appliesToSlot(setup, 13));
		assertAmmunitionError("This weapon cannot use the selected ammunition.", scenario, setup, gear);
		setup[3] = ItemID.DRAGONHUNTER_XBOW_VORKATH;
		assertTrue(DpsAmmo.appliesToSlot(setup, 13));
		assertEquals(100, scenario.apply(setup, gear).maxHit);
		assertTrue(DpsAmmo.canFire(ItemID.TWISTED_BOW, ItemID.DRAGON_ARROW));
		assertFalse(DpsAmmo.canFire(ItemID.MAGIC_SHORTBOW, ItemID.DRAGON_ARROW));
		assertTrue(DpsAmmo.canFire(ItemID.HEAVY_BALLISTA, ItemID.DRAGON_JAVELIN));
		assertFalse(DpsAmmo.canFire(ItemID.HEAVY_BALLISTA, ItemID.DRAGON_ARROW));
		setup[3] = ItemID.TOXIC_BLOWPIPE_LOADED;
		assertFalse(DpsAmmo.appliesToSlot(setup, 13));
		// The separate virtual dart slot is already checked by the calculator.
		assertTrue(DpsAmmo.appliesToSlot(setup, 14));
	}

	@Test
	public void boneCrossbowRejectsTippedMetalBolts()
	{
		int weapon = ItemID.DTTD_BONE_CROSSBOW;
		assertTrue(DpsAmmo.canFire(weapon, ItemID.DTTD_BONE_CROSSBOW_BOLT));
		assertTrue(DpsAmmo.canFire(weapon, ItemID.XBOWS_CROSSBOW_BOLTS_IRON_POISONED_));
		assertFalse(DpsAmmo.canFire(weapon, ItemID.XBOWS_CROSSBOW_BOLTS_BRONZE_TIPPED_OPAL_ENCHANTED));
		assertFalse(DpsAmmo.canFire(weapon, ItemID.XBOWS_CROSSBOW_BOLTS_SILVER));
	}

	@Test
	public void unarmedMeleeDefaultsToFourTicksAndHonoursAnOverride()
	{
		DpsScenario.Gear gear = new DpsScenario.Gear();
		int[] equipment = new int[14];
		for (int override : new int[]{0, 6})
		{
			DpsScenario scenario = new DpsScenario(CombatEstimate.Style.CRUSH, CombatEstimate.Stance.ACCURATE,
					CombatEstimate.Prayer.NONE, 107, 107, 1000, 1, 0, override, 1, 0, false, false, false, false);
			assertEquals(override == 0 ? 4 : override, scenario.apply(equipment, gear).ticks);
		}
	}

	@Test
	public void mapsClientCombatTooltipsWithoutInferringAmbiguousModes()
	{
		DpsAttackMode melee = DpsAttackMode.fromTooltip("(Controlled)<br>(Stab)<br>(Shared XP)");
		assertEquals(CombatEstimate.Style.STAB, melee.style);
		assertEquals(CombatEstimate.Stance.CONTROLLED, melee.stance);
		DpsAttackMode powered = DpsAttackMode.fromTooltip("(Longrange)<br>(Magic XP)<br>(Defence XP)");
		assertEquals(CombatEstimate.Style.MAGIC, powered.style);
		assertEquals(CombatEstimate.Stance.POWERED_LONGRANGE, powered.stance);
		assertNull(DpsAttackMode.fromTooltip("No attacking!"));
		assertNull(DpsAttackMode.fromTooltip(""));
	}

	@Test
	public void rangedModesDistinguishLightStandardAndHeavyDefence()
	{
		DpsAttackMode light = DpsAttackMode.fromTooltip("(Accurate)<br>(Light)<br>(Ranged XP)");
		DpsAttackMode standard = DpsAttackMode.fromTooltip("(Rapid)<br>(Standard)<br>(Ranged XP)");
		DpsAttackMode heavy = DpsAttackMode.fromTooltip("(Longrange)<br>(Heavy)<br>(Ranged XP)<br>(Defence XP)");
		assertEquals(DpsTarget.RangedDefence.LIGHT, light.rangedDefence);
		assertEquals(DpsTarget.RangedDefence.STANDARD, standard.rangedDefence);
		assertEquals(DpsTarget.RangedDefence.HEAVY, heavy.rangedDefence);
		assertEquals(CombatEstimate.Stance.RANGED_ACCURATE, light.stance);
		assertEquals(CombatEstimate.Stance.RAPID, standard.stance);
		assertEquals(CombatEstimate.Stance.LONGRANGE, heavy.stance);
		assertNull(DpsAttackMode.fromTooltip("(Accurate)<br>(Ranged)<br>(Ranged XP)"));
		assertNull(DpsAttackMode.fromTooltip("(Short fuse)<br>(Heavy)<br>(Ranged XP)"));
	}

	@Test
	public void scenarioUsesTheCandidateAmmoAndAttackTempo()
	{
		DpsScenario.Gear gear = new DpsScenario.Gear();
		gear.ticks = 5;
		gear.rangedStrength = 100;
		gear.attack.put(CombatEstimate.Style.RANGED, 70);
		DpsScenario scenario = new DpsScenario(CombatEstimate.Style.RANGED, CombatEstimate.Stance.RAPID,
				CombatEstimate.Prayer.NONE, 107, 107, 1000, 99, 0, 0, 1, 400, false, false, false, false);
		int[] candidate = new int[14];
		candidate[3] = ItemID.XBOWS_CROSSBOW_RUNITE;
		candidate[13] = ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_RUBY_ENCHANTED;
		CombatEstimate ruby = scenario.apply(candidate, gear);
		assertEquals(4, ruby.ticks);
		assertEquals(80, ruby.maxHit);
		candidate[13] = -1;
		assertAmmunitionError("Choose ammunition for this weapon.", scenario, candidate, gear);
		candidate[13] = ItemID.XBOWS_CROSSBOW_BOLTS_RUNITE;
		assertEquals(27, scenario.apply(candidate, gear).maxHit);
	}

	@Test
	public void twistedBowRequiresUsableArrows()
	{
		DpsScenario.Gear gear = new DpsScenario.Gear();
		gear.ticks = 5;
		DpsScenario scenario = new DpsScenario(CombatEstimate.Style.RANGED, CombatEstimate.Stance.RAPID,
				CombatEstimate.Prayer.NONE, 107, 107, 1000, 0, 0, 0, 1, 500, false, false, false, false);
		int[] setup = new int[14];
		setup[3] = ItemID.TWISTED_BOW;
		assertAmmunitionError("Choose ammunition for this weapon.", scenario, setup, gear);
		setup[13] = ItemID.DRAGON_BOLTS;
		assertAmmunitionError("This weapon cannot use the selected ammunition.", scenario, setup, gear);
		setup[13] = ItemID.DRAGON_ARROW;
		assertTrue(scenario.apply(setup, gear).dps > 0);
	}

	private static void assertAmmunitionError(String message, DpsScenario scenario, int[] setup, DpsScenario.Gear gear)
	{
		try
		{
			scenario.apply(setup, gear);
			fail("Expected ammunition validation to stop the calculation.");
		}
		catch (IllegalArgumentException error)
		{
			assertEquals(message, error.getMessage());
		}
	}

	@Test
	public void potionBoostsUseBaseLevelsAndRoundDown()
	{
		assertEquals(118, DpsBoost.SUPER_COMBAT.level(99, true));
		assertEquals(112, DpsBoost.RANGING.level(99, true));
		assertEquals(103, LoadoutStudioConfig.MagicBoost.POTION.level(99));
		assertEquals(109, LoadoutStudioConfig.MagicBoost.IMBUED_HEART.level(99));
		assertEquals(112, LoadoutStudioConfig.MagicBoost.SATURATED_HEART.level(99));
		assertEquals(99, DpsBoost.SUPER_COMBAT.level(99, false));
	}

	@Test
	public void targetsUseDifferentRangedDefenceForBoltsAndArrows()
	{
		DpsTarget dragon = DpsTarget.PRESETS.stream().filter(target -> target.name.equals("Blue dragon (1)"))
				.findFirst().orElseThrow();
		assertEquals(104, dragon.effectiveDefence(CombatEstimate.Style.RANGED));
		assertEquals(10, dragon.bonus(CombatEstimate.Style.RANGED, DpsTarget.RangedDefence.HEAVY));
		assertEquals(50, dragon.bonus(CombatEstimate.Style.RANGED, DpsTarget.RangedDefence.STANDARD));
	}

	@Test
	public void averagesFangRerollsScytheSplatsAndCrossbowProcs()
	{
		CombatEstimate standard = new CombatEstimate(2, 3, 40, 5);
		CombatEstimate fang = CombatEstimate.fang(2, 3, 40, 5, true, false);
		assertEquals(34, fang.maxHit);
		assertEquals(26.0 / 72, fang.accuracy, 1e-12);
		assertEquals(0.4375, CombatEstimate.fang(2, 3, 40, 5, true, true).accuracy, 1e-12);
		assertEquals(40, CombatEstimate.scythe(2, 3, 40, 5, 1).maxHit);
		assertEquals(70, CombatEstimate.scythe(2, 3, 40, 5, 3).maxHit);
		assertEquals(46, CombatEstimate.diamondBolts(2, 3, 40, 5, false, false).maxHit);
		assertEquals(100, CombatEstimate.rubyBolts(2, 3, 40, 5, 750, false, false).maxHit);
		assertEquals(standard.dps * 0.94 + 2,
				CombatEstimate.rubyBolts(2, 3, 40, 5, 750, false, false).dps, 1e-12);
	}

	@Test
	public void standardMaxHitsMatchTheWikiBasicRollFixtures()
	{
		assertEquals(2, CombatEstimate.physicalMaxHit(CombatEstimate.effectiveLevel(1, 100, 0), 82));
		assertEquals(24, CombatEstimate.physicalMaxHit(CombatEstimate.effectiveLevel(99, 100, 0), 82));
		assertEquals(3, CombatEstimate.physicalMaxHit(CombatEstimate.effectiveLevel(1, 100, 3), 106));
		assertEquals(29, CombatEstimate.physicalMaxHit(CombatEstimate.effectiveLevel(99, 100, 3), 106));
		assertEquals(1, CombatEstimate.poweredBaseHit(ItemID.TOTS_CHARGED, 1));
		assertEquals(28, CombatEstimate.poweredBaseHit(ItemID.TOTS_CHARGED, 99));
		assertEquals(31, CombatEstimate.poweredBaseHit(ItemID.TOXIC_TOTS_I_CHARGED, 99));
		assertEquals(28, CombatEstimate.poweredBaseHit(ItemID.TOTS, 99));
		assertEquals(0, CombatEstimate.poweredBaseHit(ItemID.TOTS_UNCHARGED, 99));
	}

	@Test
	public void floorsPrayerBonusBeforeAddingStanceAndBase()
	{
		assertEquals(126, CombatEstimate.effectiveLevel(99, 120, 0));
		assertEquals(132, CombatEstimate.effectiveLevel(99, 123, 3));
		assertEquals(110, CombatEstimate.effectiveLevel(99, 100, 3));
	}

	@Test
	public void usesInclusiveRollsAndSuccessfulMinimumHit()
	{
		assertEquals(21131, CombatEstimate.roll(113, 123));
		assertEquals(36, CombatEstimate.physicalMaxHit(128, 116));
		CombatEstimate estimate = new CombatEstimate(21131, 19716, 36, 4);
		assertEquals(1 - 19718.0 / 42264, estimate.accuracy, 1e-12);
		assertEquals(estimate.accuracy * (18 + 1.0 / 37) / 2.4, estimate.dps, 1e-12);
		assertEquals(0.25, new CombatEstimate(2, 3, 1, 4).accuracy, 1e-12);
	}
}

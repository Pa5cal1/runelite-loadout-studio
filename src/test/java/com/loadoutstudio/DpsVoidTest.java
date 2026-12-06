/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;
import static net.runelite.api.gameval.ItemID.*;
import static org.junit.Assert.*;

import java.util.Arrays;
import net.runelite.api.EquipmentInventorySlot;
import org.junit.Test;
public class DpsVoidTest
{
	private static int[] gear(int helm, int top, int robe, int gloves)
	{
		int[] items = new int[14];
		Arrays.fill(items, -1);
		items[EquipmentInventorySlot.HEAD.getSlotIdx()] = helm;
		items[EquipmentInventorySlot.BODY.getSlotIdx()] = top;
		items[EquipmentInventorySlot.LEGS.getSlotIdx()] = robe;
		items[EquipmentInventorySlot.GLOVES.getSlotIdx()] = gloves;
		return items;
	}

	@Test
	public void recognisesEachSetIncludingLockedAndOrnamentPieces()
	{
		assertEquals(DpsVoid.Set.MELEE, DpsVoid.set(gear(GAME_PEST_MELEE_HELM, PEST_VOID_KNIGHT_TOP,
				PEST_VOID_KNIGHT_ROBES, PEST_VOID_KNIGHT_GLOVES)));
		assertEquals(DpsVoid.Set.RANGED, DpsVoid.set(gear(GAME_PEST_ARCHER_HELM_TROUVER, ELITE_VOID_KNIGHT_TOP,
				ELITE_VOID_KNIGHT_ROBES_TROUVER, LEAGUE_3_VOID_KNIGHT_GLOVES)));
		assertEquals(DpsVoid.Set.MAGIC, DpsVoid.set(gear(LEAGUE_3_VOID_MAGE_HELM, LEAGUE_3_VOID_KNIGHT_TOP_ELITE,
				LEAGUE_3_VOID_KNIGHT_ROBES_ELITE, PEST_VOID_KNIGHT_GLOVES)));
		assertTrue(DpsVoid.elite(gear(GAME_PEST_MAGE_HELM, ELITE_VOID_KNIGHT_TOP, ELITE_VOID_KNIGHT_ROBES,
				PEST_VOID_KNIGHT_GLOVES)));
		assertFalse(DpsVoid.elite(gear(GAME_PEST_MAGE_HELM, PEST_VOID_KNIGHT_TOP, ELITE_VOID_KNIGHT_ROBES,
				PEST_VOID_KNIGHT_GLOVES)));
	}

	@Test
	public void brokenOrMissingPiecesGiveNoEffect()
	{
		assertEquals(DpsVoid.Set.NONE, DpsVoid.set(gear(GAME_PEST_MELEE_HELM, PEST_VOID_KNIGHT_TOP_BROKEN,
				PEST_VOID_KNIGHT_ROBES, PEST_VOID_KNIGHT_GLOVES)));
		assertEquals(DpsVoid.Set.NONE, DpsVoid.set(gear(GAME_PEST_MELEE_HELM, PEST_VOID_KNIGHT_TOP,
				PEST_VOID_KNIGHT_ROBES, -1)));
		assertEquals(DpsVoid.Set.NONE, DpsVoid.set(gear(-1, PEST_VOID_KNIGHT_TOP, PEST_VOID_KNIGHT_ROBES,
				PEST_VOID_KNIGHT_GLOVES)));
	}

	@Test
	public void multipliersMatchTheWikiCalculator()
	{
		assertEquals(110, DpsVoid.attack(DpsVoid.Set.MELEE, CombatEstimate.Style.SLASH, 100));
		assertEquals(110, DpsVoid.strength(DpsVoid.Set.MELEE, false, CombatEstimate.Style.SLASH, 100));
		assertEquals(100, DpsVoid.attack(DpsVoid.Set.MELEE, CombatEstimate.Style.RANGED, 100));
		assertEquals(110, DpsVoid.attack(DpsVoid.Set.RANGED, CombatEstimate.Style.RANGED, 100));
		assertEquals(110, DpsVoid.strength(DpsVoid.Set.RANGED, false, CombatEstimate.Style.RANGED, 100));
		assertEquals(112, DpsVoid.strength(DpsVoid.Set.RANGED, true, CombatEstimate.Style.RANGED, 100));
		assertEquals(145, DpsVoid.attack(DpsVoid.Set.MAGIC, CombatEstimate.Style.MAGIC, 100));
		assertEquals(5, DpsVoid.magicDamage(DpsVoid.Set.MAGIC, true), 0.0);
		assertEquals(0, DpsVoid.magicDamage(DpsVoid.Set.MAGIC, false), 0.0);
		assertEquals(0, DpsVoid.magicDamage(DpsVoid.Set.RANGED, true), 0.0);
	}

	@Test
	public void scenarioAppliesTheSetToTheCandidateGear()
	{
		DpsScenario scenario = new DpsScenario(CombatEstimate.Style.SLASH, CombatEstimate.Stance.ACCURATE,
				CombatEstimate.Prayer.values()[0], 100, 100, 10_000, 0, 0, 4, 1, 0, false, false, false, false);
		DpsScenario.Gear stats = new DpsScenario.Gear();
		stats.meleeStrength = 100;
		stats.ticks = 4;
		stats.attack.put(CombatEstimate.Style.SLASH, 100);
		int[] plain = gear(-1, -1, -1, -1);
		int[] melee = gear(GAME_PEST_MELEE_HELM, PEST_VOID_KNIGHT_TOP, PEST_VOID_KNIGHT_ROBES, PEST_VOID_KNIGHT_GLOVES);
		CombatEstimate without = scenario.apply(plain, stats);
		CombatEstimate with = scenario.apply(melee, stats);
		assertEquals(CombatEstimate.physicalMaxHit(100, 100), without.maxHit);
		assertEquals(CombatEstimate.physicalMaxHit(110, 100), with.maxHit);
		assertTrue(with.accuracy > without.accuracy);
	}
}

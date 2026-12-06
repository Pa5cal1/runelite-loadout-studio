/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;
import static org.junit.Assert.*;
import static net.runelite.api.gameval.ItemID.*;

import com.google.gson.*;
import java.util.*;
import net.runelite.api.gameval.NpcID;
import net.runelite.http.api.RuneLiteAPI;
import org.junit.Test;
public class GameDataCoverageTest
{
	@Test
	public void bundledStatisticsCoverOrdinaryNpcsAndBosses()
	{
		assertTrue(DpsTarget.PRESETS.size() > 3000);
		DpsTarget cow = DpsTarget.forNpc(NpcID.COW);
		assertNotNull(cow);
		assertEquals(-21, cow.bonus(CombatEstimate.Style.CRUSH, DpsTarget.RangedDefence.STANDARD));
		assertNotNull(DpsTarget.forNpc(NpcID.CHICKEN));
		assertNotNull(DpsTarget.forNpc(NpcID.GOBLIN));
		DpsTarget vorkath = DpsTarget.forNpc(NpcID.VORKATH);
		assertEquals("Vorkath (Post-quest)", vorkath.name);
		assertEquals(223, vorkath.effectiveDefence(CombatEstimate.Style.SLASH));
		assertTrue(vorkath.undead());
		assertFalse(cow.undead());
		assertEquals(VORKATHPET, vorkath.petItemId());
		assertEquals("Araxxor (In combat)", DpsTarget.forNpc(NpcID.ARAXXOR).name);
		assertEquals("The Leviathan (Post-quest)", DpsTarget.forNpc(12214).name);
		assertEquals("Great Olm (Head (Normal))", DpsTarget.forNpc(7551).name);
		assertEquals("Vardorvis (Post-quest)", DpsTarget.forNpc(12223).name);
		assertEquals(224, DpsTarget.forNpc(12223).effectiveDefence(CombatEstimate.Style.SLASH));
		Set<String> names = new HashSet<>();
		for (DpsTarget target : DpsTarget.PRESETS)
		{
			assertTrue(target.name, names.add(target.name));
			assertTrue(target.name, target.ids().length > 0);
			assertTrue(target.name, target.size >= 1);
		}
	}

	@Test
	public void npcRowsRejectMalformedData()
	{
		try
		{
			DpsTarget.parse("Broken\t1\t2");
			fail("A short row must be rejected.");
		}
		catch (IllegalArgumentException expected)
		{
			// expected
		}
	}

	@Test
	public void ammunitionRulesCoverRecentlyAuditedWeapons()
	{
		assertTrue(DpsAmmo.canFire(PAINTED_SHORTBOW, BRONZE_ARROW));
		assertFalse(DpsAmmo.canFire(PAINTED_SHORTBOW, STEEL_ARROW));
		assertTrue(DpsAmmo.canFire(LEAGUE_3_RUNE_XBOW, XBOWS_CROSSBOW_BOLTS_RUNITE));
		assertTrue(DpsAmmo.canFire(BH_XBOWS_CROSSBOW_DRAGON_CORRUPTED, DRAGON_BOLTS));
		assertTrue(DpsAmmo.canFire(MYQ6_BALLISTA, MYQ6_JAVELIN));
		assertFalse(DpsAmmo.canFire(MYQ6_BALLISTA, RUNE_JAVELIN));
		assertTrue(DpsAmmo.canFire(TWISTED_BOW, CASTLEWARS_ARROW));
		assertTrue(DpsAmmo.canFire(XBOWS_CROSSBOW_DRAGON, CASTLEWARS_BOLT));
		assertFalse(DpsAmmo.canFire(XBOWS_CROSSBOW_RUNITE, CASTLEWARS_BOLT));
		assertTrue(DpsAmmo.canFire(CROSSBOW, BARBED_BOLT));
		assertEquals(DpsAmmo.Applicability.NOT_REQUIRED, DpsAmmo.applicability(DEADMAN_STARTER_BOW, -1));
	}

	@Test
	public void chargedTridentVariantsHaveTheirBuiltInSpell()
	{
		for (int trident : new int[]{TOTS, TOTS_ORN, TOTS_CHARGED_ORN, TOTS_I_CHARGED_ORN})
			assertEquals(28, CombatEstimate.poweredBaseHit(trident, 99));
		for (int trident : new int[]{TOXIC_TOTS_CHARGED_ORN, TOXIC_TOTS_I_CHARGED_ORN})
			assertEquals(31, CombatEstimate.poweredBaseHit(trident, 99));
		assertEquals(0, CombatEstimate.poweredBaseHit(TOXIC_TOTS_UNCHARGED, 99));
		assertTrue(DpsScenario.isToxicBlowpipe(DRYGORE_BLOWPIPE_LOADED));
	}

	@Test
	public void ascensionCrossbowsHalveTheDiamondEffectChance()
	{
		CombatEstimate normal = CombatEstimate.diamondBolts(1000, 1000, 40, 5, false, false, false);
		CombatEstimate ascension = CombatEstimate.diamondBolts(1000, 1000, 40, 5, false, false, true);
		assertTrue(ascension.dps < normal.dps);
		assertEquals(normal.maxHit, ascension.maxHit);
	}

	@Test
	public void malformedImportsGiveReadableMessages()
	{
		SetupCodec codec = new SetupCodec(RuneLiteAPI.GSON);
		for (String text : new String[]{"abc", "banktags", "[1]"})
			try
			{
				codec.importText(text);
				fail(text);
			}
			catch (IllegalArgumentException expected)
			{
				assertFalse(text, expected.getMessage().contains("out of bounds"));
				assertFalse(text, expected.getMessage().startsWith("Not a JSON"));
			}
	}

	@Test
	public void sharedBundlesImportArchivedSetupsAsVisibleCopiesWithinCapacity()
	{
		SetupLibrary source = new SetupLibrary();
		SetupLibrary.Entry archived = new SetupLibrary.Entry(SetupCodec.blank("Old"));
		archived.archived = true;
		source.setups.add(archived);
		SetupLibrary target = new SetupLibrary();
		LibraryTools.merge(target, source, RuneLiteAPI.GSON);
		assertFalse(target.setups.get(0).archived);
		SetupLibrary full = new SetupLibrary();
		for (int i = 0; i < SetupLibrary.MAX_SETUPS; i++)
			full.setups.add(new SetupLibrary.Entry(SetupCodec.blank("S" + i)));
		try
		{
			LibraryTools.merge(full, source, RuneLiteAPI.GSON);
			fail("A full Library must refuse the import.");
		}
		catch (IllegalArgumentException expected)
		{
			assertTrue(expected.getMessage().contains("0 are free"));
		}
	}
}

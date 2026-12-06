/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;
import static org.junit.Assert.*;
import static net.runelite.api.gameval.ItemID.*;

import com.google.gson.*;
import java.awt.datatransfer.DataFlavor;
import java.util.*;
import javax.swing.*;
import net.runelite.http.api.RuneLiteAPI;
import org.junit.Test;
public class ReviewRegressionTest
{
	static class RecoveryHost extends OwnedGearPanelTest.Host
	{
		String recovery;

		@Override
		public String readRecovery(String scope, String owner)
		{
			return recovery;
		}

		@Override
		public void saveRecovery(String scope, String owner, String text)
		{
			recovery = text;
		}
	}

	@Test
	public void restoringADraftDropsUndoFromAnotherSetup() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			RecoveryHost h = new RecoveryHost();
			JsonObject other = SetupCodec.blank("Recovered setup");
			h.recovery = DraftRecovery.encode(other, null, null, false, BankLayouts.Mode.CUSTOM, false, false,
					RuneLiteAPI.GSON);
			StudioPanel panel = new StudioPanel(h, RuneLiteAPI.GSON);
			JsonObject p = OwnedGearTest.setup();
			panel.open(new SetupLibrary.Entry(p));
			OwnedGear.Proposal proposal = h.owned.alternatives(p, n -> null).get(0);
			panel.applyAlternatives(Collections.singletonMap(proposal, proposal.choices.get(0)));
			((JButton) RecoveryAndImportPanelTest.find(panel, "restoreDraft")).doClick();
			assertEquals("Recovered setup", SetupCodec.name(h.selectedBankSetup));
			try
			{
				panel.undoAlternatives();
				fail("Undo from the previous setup must not apply to the restored draft.");
			}
			catch (IllegalStateException expected)
			{
				// expected
			}
			assertEquals("Recovered setup", SetupCodec.name(h.selectedBankSetup));
			panel.dispose();
		});
	}

	@Test
	public void storedLibrariesWithOldBoltPouchSlotsStayReadable()
	{
		JsonObject portable = SetupCodec.blank("Old pouch");
		JsonArray pouch = SetupCodec.empty(6);
		pouch.set(0, SetupCodec.item(BOLT, 10));
		pouch.set(5, SetupCodec.item(XBOWS_CROSSBOW_BOLTS_BLURITE, 30));
		SetupCodec.setup(portable).add("bp", pouch);
		SetupCodec.setup(portable).getAsJsonArray("inv").set(0, SetupCodec.item(XBOWS_BOLT_POUCH, 1));
		JsonObject library = new JsonObject();
		library.addProperty("version", 1);
		library.add("sections", new JsonArray());
		JsonObject entry = new JsonObject();
		entry.addProperty("id", "a");
		entry.add("portable", portable);
		JsonArray setups = new JsonArray();
		setups.add(entry);
		library.add("setups", setups);
		SetupLibrary read = SetupLibrary.read(RuneLiteAPI.GSON.toJson(library), RuneLiteAPI.GSON);
		JsonObject setup = SetupCodec.setup(read.setups.get(0).portable);
		assertEquals(4, setup.getAsJsonArray("bp").size());
		assertEquals(BOLT, SetupCodec.id(setup.getAsJsonArray("bp").get(0)));
		assertEquals(30, SetupCodec.quantity(setup.getAsJsonObject("afi")
				.get(String.valueOf(XBOWS_CROSSBOW_BOLTS_BLURITE))));
	}

	@Test
	public void backupOfAnUnreadableLibraryCopiesTheStoredData() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			OwnedGearPanelTest.Host h = new OwnedGearPanelTest.Host();
			h.saved = "{\"version\":1,\"sections\":[],\"setups\":[{\"id\":\"x\"}]}";
			StudioPanel panel = new StudioPanel(h, RuneLiteAPI.GSON);
			((JButton) RecoveryAndImportPanelTest.find(panel, "Copy library backup")).doClick();
			try
			{
				Object copied = panel.getToolkit().getSystemClipboard().getData(DataFlavor.stringFlavor);
				assertEquals(h.saved, copied);
			}
			catch (Exception headless)
			{
				// No system clipboard in this environment; the stored data must still be unchanged.
			}
			assertEquals("{\"version\":1,\"sections\":[],\"setups\":[{\"id\":\"x\"}]}", h.saved);
			panel.dispose();
		});
	}

	@Test
	public void actualDpsCountsOneAttackIntervalBeforeTheFirstHit()
	{
		DpsNpc target = new DpsNpc(1174, "Chicken", 1, 1, null);
		DpsKillMeasurement measurement = new DpsKillMeasurement();
		measurement.hit(10, 10);
		measurement.captureBaseline(new DpsOverlay.Result("Chicken", -1, 4.17, null, Map.of(), target, 4), target);
		measurement.hit(14, 10);
		assertEquals(20 / (8 * 0.6), measurement.dps(14), 0.001);
	}

	@Test
	public void castUsesTheMagicBasePlusNine()
	{
		assertEquals(108, CombatEstimate.effectiveLevel(99, 100, CombatEstimate.Stance.CAST.attackBonus));
		assertEquals(110, CombatEstimate.effectiveLevel(99, 100, CombatEstimate.Stance.POWERED_ACCURATE.attackBonus));
	}

	@Test
	public void stockedStackClaimsTheLayoutCellBeforeAPlaceholder()
	{
		int[] positions = BankViewPlan.positions(new int[]{100, 101}, new int[]{50}, id -> 50, new int[]{0, 5});
		assertEquals(0, positions[1]);
		assertEquals(1, positions[0]);
	}

	@Test
	public void wornOnlyModelsMatchTheirBankItem()
	{
		assertTrue(SetupComparison.matches(SetupCodec.item(SKILLCAPE_MAX, 1), SetupCodec.item(SKILLCAPE_MAX_WORN, 1),
				true, id -> id));
		assertTrue(SetupComparison.matches(SetupCodec.item(GRACEFUL_HOOD_WORN, 1), SetupCodec.item(GRACEFUL_HOOD, 1),
				true, id -> id));
		assertFalse(SetupComparison.matches(SetupCodec.item(GRACEFUL_HOOD, 1), SetupCodec.item(GRACEFUL_CAPE, 1),
				true, id -> id));
	}

	@Test
	public void alternativesUseTheTotalDemandAcrossSlots()
	{
		JsonObject setup = SetupCodec.blank("Food");
		for (int i = 0; i < 5; i++)
			SetupCodec.setup(setup).getAsJsonArray("inv").set(i, SetupCodec.item(SHARK, 1));
		Map<Integer, Integer> amounts = new LinkedHashMap<>();
		amounts.put(SHARK, 3);
		amounts.put(MONKFISH, 200);
		Map<Integer, StudioPanel.ItemInfo> items = new LinkedHashMap<>();
		items.put(SHARK, new StudioPanel.ItemInfo(SHARK, "Shark", false, -1, null));
		items.put(MONKFISH, new StudioPanel.ItemInfo(MONKFISH, "Monkfish", false, -1, null));
		OwnedGear gear = new OwnedGear(amounts, items, 123, true);
		List<OwnedGear.Proposal> proposals = gear.alternatives(setup, name -> null);
		assertEquals(2, proposals.size());
		assertEquals(3, proposals.get(0).index);
		assertEquals(4, proposals.get(1).index);
	}

	@Test
	public void wikiUserAgentNamesTheBuildVersion() throws Exception
	{
		String gradle = new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("build.gradle")),
				java.nio.charset.StandardCharsets.UTF_8);
		java.util.regex.Matcher version = java.util.regex.Pattern.compile("(?m)^version = '([^']+)'").matcher(gradle);
		assertTrue(version.find());
		assertEquals(version.group(1), WikiClient.VERSION);
		assertEquals(version.group(1), StudioDiagnostics.VERSION);
		assertTrue(WikiClient.USER_AGENT.startsWith("LoadoutStudio/" + version.group(1) + " "));
	}
}

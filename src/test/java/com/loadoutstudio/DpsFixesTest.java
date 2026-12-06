/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonObject;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.http.api.RuneLiteAPI;
import org.junit.Test;

public class DpsFixesTest
{
	private static final int[] LEVELS = {70, 80, 90, 95};

	private static class GearHost extends PanelTest.FakeHost
	{
		final List<Consumer<DpsScenario.Gear>> pending = new ArrayList<>();
		DpsOverlay.Result published;
		boolean defer;

		@Override
		public void dpsResult(DpsOverlay.Result result)
		{
			published = result;
		}

		@Override
		public void dpsGear(int[] ids, Consumer<DpsScenario.Gear> callback)
		{
			if (defer)
			{
				pending.add(callback);
				return;
			}
			callback.accept(stats(ids));
		}

		static DpsScenario.Gear stats(int[] ids)
		{
			DpsScenario.Gear gear = new DpsScenario.Gear();
			int weapon = ids[3];
			gear.ticks = weapon == ItemID.ABYSSAL_WHIP || weapon == ItemID.TOXIC_BLOWPIPE_LOADED ? 4 : 5;
			gear.attack.put(CombatEstimate.Style.SLASH, 82);
			gear.attack.put(CombatEstimate.Style.STAB, 82);
			gear.meleeStrength = 82;
			gear.attack.put(CombatEstimate.Style.RANGED, 90);
			gear.rangedStrength = 100;
			gear.weaponRangedAttack = weapon == ItemID.ABYSSAL_WHIP || weapon <= 0 ? 0 : 69;
			return gear;
		}
	}

	private static JsonObject gear(int weapon, int ammo)
	{
		JsonObject setup = SetupCodec.blank("Gear " + weapon);
		SetupCodec.setup(setup).getAsJsonArray("eq").set(3, SetupCodec.item(weapon, 1));
		if (ammo > 0)
			SetupCodec.setup(setup).getAsJsonArray("eq").set(13, SetupCodec.item(ammo, 100));
		return setup;
	}

	private static DpsAttackMode rapid()
	{
		return DpsAttackMode.fromTooltip("(Rapid)<br>(Heavy)<br>(Ranged XP)");
	}

	private static DpsAttackMode melee(CombatEstimate.Style style)
	{
		return new DpsAttackMode(style, CombatEstimate.Stance.ACCURATE, null);
	}

	private static DpsPanel panel(GearHost host)
	{
		return new DpsPanel(host, (text, tip) ->
		{
		});
	}

	private static JTextField field(Container panel, String name)
	{
		return (JTextField) OwnedGearPanelTest.find(panel, name);
	}

	@SuppressWarnings("unchecked")
	private static <T> JComboBox<T> combo(Container panel, String name)
	{
		return (JComboBox<T>) OwnedGearPanelTest.find(panel, name);
	}

	private static String headline(Container panel)
	{
		return ((JLabel) OwnedGearPanelTest.find(panel, "dpsHeadline")).getText();
	}

	private static String notice(Container panel)
	{
		Component notice = OwnedGearPanelTest.find(panel, "dpsResultNotice");
		return notice.isVisible() ? ((JTextArea) notice).getText() : "";
	}

	private static DpsNpc abyssal()
	{
		return new DpsNpc(DpsTarget.forNpc(NpcID.SLAYER_ABYSSAL));
	}

	private static void awaitRecalculation() throws Exception
	{
		CompletableFuture<Void> elapsed = new CompletableFuture<>();
		SwingUtilities.invokeAndWait(() ->
		{
			Timer check = new Timer(450, e -> elapsed.complete(null));
			check.setRepeats(false);
			check.start();
		});
		elapsed.get(3, TimeUnit.SECONDS);
	}

	@Test
	public void trackedMeasurementKeepsTheWornInfoboxWhileBrowsingOtherSources() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			GearHost host = new GearHost();
			DpsPanel panel = panel(host);
			panel.openNpc(abyssal(), gear(ItemID.XBOWS_CROSSBOW_RUNITE, ItemID.XBOWS_CROSSBOW_BOLTS_RUNITE), LEVELS,
					rapid());
			DpsOverlay.Result worn = host.published;
			assertNotNull(worn);
			panel.useSavedGear(gear(ItemID.DRAGONHUNTER_XBOW, ItemID.XBOWS_CROSSBOW_BOLTS_RUNITE), "Saved");
			assertSame(worn, host.published);
			field(panel, "dpsTargetHp").setText("1000");
			assertSame(worn, host.published);
			combo(panel, "dpsStyle").setSelectedItem(CombatEstimate.Style.STAB);
			assertSame(worn, host.published);
			panel.dispose();
		});
	}

	@Test
	public void endedMeasurementLetsOtherSourcesReplaceTheInfoboxAgain() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			GearHost host = new GearHost();
			StudioPanel studio = new StudioPanel(host, RuneLiteAPI.GSON);
			try
			{
				studio.openNpcDps(abyssal(), gear(ItemID.XBOWS_CROSSBOW_RUNITE, ItemID.XBOWS_CROSSBOW_BOLTS_RUNITE),
						LEVELS, rapid());
				DpsOverlay.Result worn = host.published;
				assertNotNull(worn.trackedNpc);
				studio.dpsMeasurementEnded();
				DpsPanel panel = (DpsPanel) OwnedGearPanelTest.find(studio, "dpsCalculator");
				panel.useSavedGear(gear(ItemID.DRAGONHUNTER_XBOW, ItemID.XBOWS_CROSSBOW_BOLTS_RUNITE), "Saved");
				assertNotNull(host.published);
				assertNotSame(worn, host.published);
				assertNull(host.published.trackedNpc);
			}
			finally
			{
				studio.dispose();
			}
		});
	}

	@Test
	public void changingAttackCategoryClearsOrRefillsStyleSpecificInputs() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			GearHost host = new GearHost();
			DpsPanel panel = panel(host);
			JComboBox<CombatEstimate.Style> style = combo(panel, "dpsStyle");
			JTextField attack = field(panel, "dpsAttack");
			JTextField strength = field(panel, "dpsStrength");
			JTextField defence = field(panel, "dpsDefence");
			style.setSelectedItem(CombatEstimate.Style.STAB);
			field(panel, "dpsTarget").setText("Training dummy");
			defence.setText("50");
			attack.setText("80");
			strength.setText("85");
			style.setSelectedItem(CombatEstimate.Style.SLASH);
			assertEquals("80", attack.getText());
			assertEquals("85", strength.getText());
			assertEquals("50", defence.getText());
			style.setSelectedItem(CombatEstimate.Style.MAGIC);
			assertEquals("", attack.getText());
			assertEquals("", strength.getText());
			assertEquals("", defence.getText());
			strength.setText("30");
			style.setSelectedItem(CombatEstimate.Style.RANGED);
			assertEquals("", strength.getText());

			panel.openNpc(abyssal(), gear(ItemID.ABYSSAL_WHIP, -1), LEVELS, melee(CombatEstimate.Style.SLASH));
			assertEquals("70", attack.getText());
			assertEquals("80", strength.getText());
			style.setSelectedItem(CombatEstimate.Style.MAGIC);
			assertEquals("95", attack.getText());
			assertEquals("", strength.getText());
			style.setSelectedItem(CombatEstimate.Style.RANGED);
			assertEquals("90", strength.getText());
			panel.dispose();
		});
	}

	@Test
	public void savedAttackOptionPicksTheStyleAndMismatchedWeaponsAreRejected() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			GearHost host = new GearHost();
			DpsPanel panel = panel(host);
			JComboBox<CombatEstimate.Style> style = combo(panel, "dpsStyle");
			JComboBox<CombatEstimate.Stance> stance = combo(panel, "dpsStance");
			panel.openNpc(abyssal(), gear(ItemID.XBOWS_CROSSBOW_RUNITE, ItemID.XBOWS_CROSSBOW_BOLTS_RUNITE), LEVELS,
					rapid());
			assertTrue(headline(panel).endsWith(" DPS"));

			JsonObject whip = gear(ItemID.ABYSSAL_WHIP, -1);
			SetupCodec.setup(whip).addProperty("ao", "Flick");
			panel.useSavedGear(whip, "Whip");
			assertEquals(CombatEstimate.Style.SLASH, style.getSelectedItem());
			assertTrue(headline(panel).endsWith(" DPS"));

			JsonObject bow = gear(ItemID.MAGIC_SHORTBOW, ItemID.RUNE_ARROW);
			SetupCodec.setup(bow).addProperty("ao", "Rapid");
			panel.useSavedGear(bow, "Bow");
			assertEquals(CombatEstimate.Style.RANGED, style.getSelectedItem());
			assertEquals(CombatEstimate.Stance.RAPID, stance.getSelectedItem());
			assertTrue(headline(panel).endsWith(" DPS"));

			panel.useSavedGear(gear(ItemID.ABYSSAL_WHIP, -1), "Whip without option");
			assertEquals("Check attack style", headline(panel));
			assertTrue(notice(panel).contains("ranged weapon"));

			style.setSelectedItem(CombatEstimate.Style.STAB);
			panel.useSavedGear(gear(ItemID.MAGIC_SHORTBOW, ItemID.RUNE_ARROW), "Bow without option");
			OwnedGearPanelTest.click(panel, "dpsCalculate");
			assertEquals("Check attack style", headline(panel));
			panel.dispose();
		});
	}

	@Test
	public void manualOverrideIsNotReplacedByPresetValuesOnStyleChanges() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			GearHost host = new GearHost();
			DpsPanel panel = panel(host);
			panel.openNpc(new DpsNpc(DpsTarget.forNpc(8059)), gear(ItemID.ABYSSAL_WHIP, -1), LEVELS,
					melee(CombatEstimate.Style.STAB));
			JTextField defence = field(panel, "dpsDefence");
			assertEquals("223", defence.getText());
			JCheckBox manual = (JCheckBox) OwnedGearPanelTest.find(panel, "Manual target stats");
			manual.doClick();
			defence.setText("300");
			combo(panel, "dpsStyle").setSelectedItem(CombatEstimate.Style.SLASH);
			assertEquals("300", defence.getText());
			combo(panel, "dpsStyle").setSelectedItem(CombatEstimate.Style.RANGED);
			assertEquals("300", defence.getText());
			combo(panel, "dpsRangedDefence").setSelectedItem(DpsTarget.RangedDefence.LIGHT);
			assertEquals("300", defence.getText());
			manual.doClick();
			assertEquals("223", defence.getText());
			panel.dispose();
		});
	}

	@Test
	public void negativeDefenceRollsFollowTheWikiCalculator()
	{
		assertEquals(-360, CombatEstimate.roll(10, -100));
		assertEquals(1 - 1.0 / 359 / 1001, new CombatEstimate(1000, -360, 10, 4).accuracy, 1e-12);
		assertEquals(1 - 100.0 / 718, new CombatEstimate(-100, -360, 10, 4).accuracy, 1e-12);
		assertEquals(0, new CombatEstimate(-100, 360, 10, 4).accuracy, 1e-12);
		assertEquals(1 - 1.0 / 359 / 1001, CombatEstimate.fang(1000, -360, 40, 5, true, false).accuracy, 1e-12);
		assertEquals(0, CombatEstimate.physicalMaxHit(10, -100));
	}

	@Test
	public void bundledTargetsWithVeryLowDefenceBonusesCalculate() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			GearHost host = new GearHost();
			DpsPanel panel = panel(host);
			DpsTarget sleepwalker = DpsTarget.PRESETS.stream()
					.filter(target -> target.name.equals("Sleepwalker (monster) (1)")).findFirst().orElseThrow();
			panel.openNpc(new DpsNpc(sleepwalker), gear(ItemID.ABYSSAL_WHIP, -1), LEVELS,
					melee(CombatEstimate.Style.SLASH));
			assertEquals("-100", field(panel, "dpsDefenceBonus").getText());
			assertTrue(headline(panel), headline(panel).endsWith(" DPS"));
			field(panel, "dpsTargetHp").setText("0");
			OwnedGearPanelTest.click(panel, "dpsCalculate");
			assertEquals("Target HP must be between 1 and 10000.", notice(panel));
			panel.dispose();
		});
	}

	@Test
	public void failedOrPendingCalculationsRecalculateAfterAnOptionChange() throws Exception
	{
		GearHost host = new GearHost();
		DpsPanel[] holder = new DpsPanel[1];
		SwingUtilities.invokeAndWait(() ->
		{
			DpsPanel panel = panel(host);
			holder[0] = panel;
			panel.openNpc(abyssal(), gear(ItemID.TOXIC_BLOWPIPE_LOADED, -1), LEVELS, rapid());
			assertEquals("Choose the darts loaded in the blowpipe.", notice(panel));
			combo(panel, "dpsDarts").setSelectedIndex(7);
		});
		awaitRecalculation();
		SwingUtilities.invokeAndWait(() ->
		{
			DpsPanel panel = holder[0];
			assertTrue(headline(panel), headline(panel).endsWith(" DPS"));
			JsonObject quiver = gear(ItemID.TWISTED_BOW, -1);
			SetupCodec.setup(quiver).getAsJsonArray("qv").set(0, SetupCodec.item(ItemID.DRAGON_ARROW, 100));
			panel.useSavedGear(quiver, "Quiver");
			assertTrue(headline(panel).endsWith(" DPS"));
			((JCheckBox) OwnedGearPanelTest.find(panel, "dpsUseSavedQuiver")).doClick();
		});
		awaitRecalculation();
		SwingUtilities.invokeAndWait(() ->
		{
			DpsPanel panel = holder[0];
			assertEquals("Check gear", headline(panel));
			((JCheckBox) OwnedGearPanelTest.find(panel, "dpsUseSavedQuiver")).doClick();
		});
		awaitRecalculation();
		SwingUtilities.invokeAndWait(() ->
		{
			DpsPanel panel = holder[0];
			assertTrue(headline(panel), headline(panel).endsWith(" DPS"));
			panel.useSavedGear(gear(ItemID.ABYSSAL_WHIP, -1), "Whip");
			combo(panel, "dpsStyle").setSelectedItem(CombatEstimate.Style.SLASH);
			assertFalse(headline(panel).endsWith(" DPS"));
		});
		awaitRecalculation();
		SwingUtilities.invokeAndWait(() ->
		{
			DpsPanel panel = holder[0];
			assertTrue(headline(panel), headline(panel).endsWith(" DPS"));
			host.defer = true;
			OwnedGearPanelTest.click(panel, "dpsCalculate");
			assertEquals(1, host.pending.size());
			combo(panel, "dpsStance").setSelectedIndex(1);
		});
		awaitRecalculation();
		SwingUtilities.invokeAndWait(() ->
		{
			assertEquals(2, host.pending.size());
			holder[0].dispose();
		});
	}

	@Test
	public void magicWithoutBaseHitAsksForTheSpellHit() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			GearHost host = new GearHost();
			DpsPanel panel = panel(host);
			panel.openNpc(abyssal(), gear(ItemID.STAFF_OF_AIR, -1), LEVELS,
					new DpsAttackMode(CombatEstimate.Style.MAGIC, CombatEstimate.Stance.CAST, null));
			assertEquals("Enter the base spell hit of the autocast spell.", notice(panel));
			panel.openNpc(abyssal(), gear(ItemID.STAFF_OF_AIR, -1), LEVELS,
					new DpsAttackMode(CombatEstimate.Style.MAGIC, CombatEstimate.Stance.POWERED_ACCURATE, null));
			assertEquals("Enter the base hit of the weapon's built-in spell.", notice(panel));
			panel.openNpc(abyssal(), gear(ItemID.SANGUINESTI_STAFF, -1), LEVELS,
					new DpsAttackMode(CombatEstimate.Style.MAGIC, CombatEstimate.Stance.POWERED_ACCURATE, null));
			assertTrue(headline(panel), headline(panel).endsWith(" DPS"));
			panel.dispose();
		});
	}

	@Test
	public void poweredStavesAndSalamandersHaveTheirBuiltInSpell()
	{
		assertEquals(33, CombatEstimate.poweredBaseHit(ItemID.SANGUINESTI_STAFF, 99));
		assertEquals(33, CombatEstimate.poweredBaseHit(ItemID.SANGUINESTI_STAFF_OR, 99));
		assertEquals(34, CombatEstimate.poweredBaseHit(ItemID.TUMEKENS_SHADOW, 99));
		assertEquals(27, CombatEstimate.poweredBaseHit(ItemID.WILD_CAVE_ACCURSED_CHARGED, 99));
		assertEquals(25, CombatEstimate.poweredBaseHit(ItemID.WILD_CAVE_SCEPTRE_CHARGED, 99));
		assertEquals(24, CombatEstimate.poweredBaseHit(ItemID.WARPED_SCEPTRE, 99));
		assertEquals(27, CombatEstimate.poweredBaseHit(ItemID.EYE_OF_AYAK, 99));
		assertEquals(0, CombatEstimate.poweredBaseHit(ItemID.SANGUINESTI_STAFF_UNCHARGED, 99));
		assertEquals(0, CombatEstimate.poweredBaseHit(ItemID.WILD_CAVE_ACCURSED_CHARGED_RECOL, 99));
		assertEquals(19, CombatEstimate.poweredBaseHit(ItemID.GREEN_SALAMANDER, 99));
		assertEquals(19, CombatEstimate.poweredBaseHit(ItemID.ORANGE_SALAMANDER, 99));
		assertEquals(22, CombatEstimate.poweredBaseHit(ItemID.RED_SALAMANDER, 99));
		assertEquals(24, CombatEstimate.poweredBaseHit(ItemID.BLACK_SALAMANDER, 99));
		assertEquals(26, CombatEstimate.poweredBaseHit(ItemID.MOUNTAIN_SALAMANDER, 99));
	}

	@Test
	public void shadowTriplesMagicBonusesAndPoweredStavesUseWeaponSpeed()
	{
		DpsScenario.Gear gear = new DpsScenario.Gear();
		gear.ticks = 5;
		gear.magicDamage = 10;
		gear.attack.put(CombatEstimate.Style.MAGIC, 35);
		DpsScenario scenario = new DpsScenario(CombatEstimate.Style.MAGIC, CombatEstimate.Stance.POWERED_ACCURATE,
				CombatEstimate.Prayer.NONE, 100, 0, 1000, 34, 34, 0, 1, 0, false, false, false, false);
		int[] candidate = new int[14];
		candidate[3] = ItemID.TUMEKENS_SHADOW;
		CombatEstimate shadow = scenario.apply(candidate, gear);
		assertEquals(5, shadow.ticks);
		assertEquals(44, shadow.maxHit);
		assertEquals(new CombatEstimate(100L * (105 + 64), 1000, 44, 5).accuracy, shadow.accuracy, 1e-12);
		gear.magicDamage = 40;
		assertEquals(68, scenario.apply(candidate, gear).maxHit);
	}

	@Test
	public void atlatlScalesWithStrengthAndMeleeHeadgear()
	{
		DpsScenario.Gear gear = new DpsScenario.Gear();
		gear.ticks = 4;
		gear.meleeStrength = 100;
		gear.rangedStrength = 0;
		gear.attack.put(CombatEstimate.Style.RANGED, 87);
		int[] candidate = new int[14];
		candidate[3] = ItemID.ECLIPSE_ATLATL;
		candidate[13] = ItemID.ATLATL_DART;
		DpsScenario plain = new DpsScenario(CombatEstimate.Style.RANGED, CombatEstimate.Stance.RAPID,
				CombatEstimate.Prayer.NONE, 107, 120, 1000, 0, 0, 0, 1, 0, false, false, false, false);
		CombatEstimate base = plain.apply(candidate, gear);
		assertEquals(31, base.maxHit);
		candidate[0] = ItemID.SLAYER_HELM;
		DpsScenario task = new DpsScenario(CombatEstimate.Style.RANGED, CombatEstimate.Stance.RAPID,
				CombatEstimate.Prayer.NONE, 107, 120, 1000, 0, 0, 0, 1, 0, true, false, false, false);
		CombatEstimate onTask = task.apply(candidate, gear);
		assertEquals(31 * 7 / 6, onTask.maxHit);
		assertEquals(base.accuracy, onTask.accuracy, 1e-12);
	}

	@Test
	public void atlatlUsesTheStrengthLevelInThePanel() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			GearHost host = new GearHost();
			DpsPanel panel = panel(host);
			panel.openNpc(abyssal(), gear(ItemID.ECLIPSE_ATLATL, ItemID.ATLATL_DART), new int[]{99, 80, 99, 99},
					rapid());
			JTextField attack = field(panel, "dpsAttack");
			assertTrue(attack.getParent().isVisible());
			assertEquals("80", attack.getText());
			assertTrue(OwnedGearPanelTest.find(panel, "Base Strength") != null);
			int expected = CombatEstimate.physicalMaxHit(CombatEstimate.effectiveLevel(80, 100, 0), 82);
			String accuracy = ((JLabel) OwnedGearPanelTest.find(panel, "dpsAccuracy")).getText();
			assertTrue(accuracy, accuracy.startsWith("Max hit " + expected + " "));
			panel.dispose();
		});
	}

	@Test
	public void comparedSetupWithoutQuiverAmmoIsNamedCorrectly() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			GearHost host = new GearHost();
			DpsPanel panel = panel(host);
			JsonObject quiver = gear(ItemID.TWISTED_BOW, -1);
			SetupCodec.setup(quiver).getAsJsonArray("qv").set(0, SetupCodec.item(ItemID.DRAGON_ARROW, 100));
			panel.openNpc(abyssal(), quiver, LEVELS, rapid());
			assertTrue(panel.ready());
			String[] failure = {null};
			panel.evaluateRelatedGear(gear(ItemID.TWISTED_BOW, -1), dps ->
			{
			}, message -> failure[0] = message);
			assertEquals("The compared setup has no resolved quiver ammo.", failure[0]);
			panel.dispose();
		});
	}

	@Test
	public void dizanasQuiverNamesIncludeMaxCapes()
	{
		assertTrue(GearContainers.isDizanasQuiver("Dizana's quiver"));
		assertTrue(GearContainers.isDizanasQuiver("Blessed dizana's quiver"));
		assertTrue(GearContainers.isDizanasQuiver("Dizana's max cape"));
		assertFalse(GearContainers.isDizanasQuiver("Ava's assembler"));
		assertFalse(GearContainers.isDizanasQuiver("Max cape"));
	}
}

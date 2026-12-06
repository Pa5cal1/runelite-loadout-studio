/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonObject;
import java.awt.Component;
import java.awt.Container;
import java.awt.LayoutManager2;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.NpcID;
import net.runelite.http.api.RuneLiteAPI;
import org.junit.Test;

public class DpsPanelTest
{
	@Test
	public void missingAmmunitionOffersTheExistingGearPickerAndClearsAfterRecovery() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			DpsPanel panel = new DpsPanel(new PanelTest.FakeHost()
			{
				@Override
				public void dpsGear(int[] ids, Consumer<DpsScenario.Gear> callback)
				{
					DpsScenario.Gear gear = new DpsScenario.Gear();
					gear.ticks = 5;
					callback.accept(gear);
				}
			}, (text, tip) ->
			{
			});
			JsonObject setup = SetupCodec.blank("Gear");
			SetupCodec.setup(setup).getAsJsonArray("eq").set(3, SetupCodec.item(ItemID.TWISTED_BOW, 1));
			JsonObject withArrows = setup.deepCopy();
			SetupCodec.setup(withArrows).getAsJsonArray("eq").set(13, SetupCodec.item(ItemID.DRAGON_ARROW, 100));
			panel.addGearPicker(button -> panel.useSavedGear(withArrows, "Twisted bow with arrows"), () ->
			{
			});
			DpsAttackMode rapid = DpsAttackMode.fromTooltip("(Rapid)<br>(Standard)<br>(Ranged XP)");
			panel.openNpc(new DpsNpc(DpsTarget.forNpc(net.runelite.api.gameval.NpcID.SLAYER_ABYSSAL)), setup, new int[]{99, 99, 99, 99}, rapid);
			JButton source = (JButton) OwnedGearPanelTest.find(panel, "dpsGearSource");
			JTextArea notice = (JTextArea) OwnedGearPanelTest.find(panel, "dpsGearNotice");
			assertEquals("Change gear source…", source.getText());
			assertEquals("Choose ammunition for this weapon.", notice.getText());
			assertTrue(notice.isVisible());
			assertSame(source.getParent(), notice.getParent());
			source.doClick();
			assertEquals("Twisted bow with arrows", source.getText());
			assertFalse(notice.isVisible());
			assertTrue(((JLabel) OwnedGearPanelTest.find(panel, "dpsHeadline")).getText().contains("DPS"));
		});
	}

	@Test
	public void switchingFromQuiverToOrdinaryAmmoCalculatesAgain() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			DpsPanel panel = new DpsPanel(new PanelTest.FakeHost()
			{
				@Override
				public void dpsGear(int[] ids, Consumer<DpsScenario.Gear> callback)
				{
					DpsScenario.Gear gear = new DpsScenario.Gear();
					gear.ticks = 5;
					callback.accept(gear);
				}
			}, (text, tip) ->
			{
			});
			JsonObject quiver = SetupCodec.blank("Quiver setup");
			SetupCodec.setup(quiver).getAsJsonArray("eq").set(3, SetupCodec.item(ItemID.TWISTED_BOW, 1));
			JsonObject worn = quiver.deepCopy();
			SetupCodec.setup(quiver).getAsJsonArray("qv").set(0, SetupCodec.item(ItemID.DRAGON_ARROW, 100));
			SetupCodec.setup(worn).getAsJsonArray("eq").set(13, SetupCodec.item(ItemID.DRAGON_ARROW, 100));
			panel.openNpc(new DpsNpc(DpsTarget.forNpc(net.runelite.api.gameval.NpcID.SLAYER_ABYSSAL)), quiver, new int[]{99, 99, 99, 99},
					DpsAttackMode.fromTooltip("(Rapid)<br>(Standard)<br>(Ranged XP)"));
			JCheckBox useQuiver = (JCheckBox) OwnedGearPanelTest.find(panel, "Use saved quiver ammo");
			assertTrue(useQuiver.isSelected());
			panel.useSavedGear(worn, "Ammo slot setup");
			assertFalse(useQuiver.isSelected());
			assertTrue(((JLabel) OwnedGearPanelTest.find(panel, "dpsHeadline")).getText().contains("DPS"));
		});
	}

	@Test
	public void resetsRubyBoltHpAndCapsItAtTheNewTargetsMaxHp() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			DpsOverlay.Result[] published = {null};
			StudioPanel panel = new StudioPanel(new PanelTest.FakeHost()
			{
				@Override
				public void dpsGear(int[] ids, Consumer<DpsScenario.Gear> callback)
				{
					DpsScenario.Gear gear = new DpsScenario.Gear();
					gear.ticks = 5;
					callback.accept(gear);
				}

				@Override
				public void dpsResult(DpsOverlay.Result result)
				{
					published[0] = result;
				}
			}, RuneLiteAPI.GSON);
			try
			{
				JsonObject setup = SetupCodec.blank("Gear");
				SetupCodec.setup(setup).getAsJsonArray("eq").set(3, SetupCodec.item(ItemID.XBOWS_CROSSBOW_RUNITE, 1));
				SetupCodec.setup(setup).getAsJsonArray("eq").set(13,
						SetupCodec.item(ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_RUBY_ENCHANTED, 1));
				DpsAttackMode rapid = DpsAttackMode.fromTooltip("(Rapid)<br>(Heavy)<br>(Ranged XP)");
				int[] levels = {99, 99, 99, 99};
				panel.openNpcDps(new DpsNpc(DpsTarget.forNpc(8059)), setup, levels, rapid);
				set(panel, "dpsRubyTargetHp", "500");
				OwnedGearPanelTest.click(panel, "dpsCalculate");
				assertEquals("100", published[0].metrics.get(DpsOverlay.Metric.MAX_HIT));

				panel.openNpcDps(new DpsNpc(DpsTarget.forNpc(NpcID.COW)), setup, levels, rapid);
				JTextField currentHp = (JTextField) OptimizationLayoutTest.find(panel, "dpsRubyTargetHp");
				assertEquals("", currentHp.getText());
				currentHp.setText("8");
				OwnedGearPanelTest.click(panel, "dpsCalculate");
				String maxHit = published[0].metrics.get(DpsOverlay.Metric.MAX_HIT);
				currentHp.setText("500");
				OwnedGearPanelTest.click(panel, "dpsCalculate");
				assertEquals(maxHit, published[0].metrics.get(DpsOverlay.Metric.MAX_HIT));
				assertEquals("8", currentHp.getText());
			}
			finally
			{
				panel.dispose();
			}
		});
	}

	@Test
	public void changingTargetOrGearSourceClosesThePreviousComparison() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			DpsPanel panel = new DpsPanel(new PanelTest.FakeHost()
			{
				@Override
				public void dpsGear(int[] ids, Consumer<DpsScenario.Gear> callback)
				{
					DpsScenario.Gear gear = new DpsScenario.Gear();
					gear.attack.put(CombatEstimate.Style.RANGED, 90);
					gear.rangedStrength = 100;
					gear.ticks = 5;
					callback.accept(gear);
				}
			}, (text, tip) ->
			{
			});
			JsonObject setup = SetupCodec.blank("Gear");
			SetupCodec.setup(setup).getAsJsonArray("eq").set(3, SetupCodec.item(ItemID.XBOWS_CROSSBOW_RUNITE, 1));
			SetupCodec.setup(setup).getAsJsonArray("eq").set(13, SetupCodec.item(ItemID.XBOWS_CROSSBOW_BOLTS_RUNITE, 1));
			DpsAttackMode rapid = DpsAttackMode.fromTooltip("(Rapid)<br>(Heavy)<br>(Ranged XP)");
			int[] levels = {99, 99, 99, 99};
			panel.openNpc(new DpsNpc(DpsTarget.forNpc(net.runelite.api.gameval.NpcID.SLAYER_ABYSSAL)), setup, levels, rapid);
			Container comparison = OwnedGearPanelTest.find(panel, "comparisonNames").getParent();
			Runnable showComparison = () -> panel.showComparison(panel.comparisonVersion(),
					"First → Second", "", "", "Items and quantities match.");
			Runnable[] changes = {
				() -> panel.openNpc(new DpsNpc(DpsTarget.PRESETS.get(1)), setup, levels, rapid),
				() -> ((JComboBox<?>) OwnedGearPanelTest.find(panel, "dpsTargetPresets")).setSelectedIndex(0),
				() -> panel.useSavedGear(setup, "Saved setup"),
				() -> panel.useBuilder(setup),
				() -> panel.useSetup(setup, true)
			};
			for (Runnable change : changes)
			{
				panel.compareAfterCalculation(showComparison);
				assertTrue(comparison.isVisible());
				long previous = panel.comparisonVersion();
				change.run();
				panel.showComparison(previous, "Stale", "", "", "Items and quantities match.");
				OwnedGearPanelTest.click(panel, "dpsCalculate");
				assertFalse(comparison.isVisible());
				assertTrue(((JLabel) OwnedGearPanelTest.find(panel, "dpsHeadline")).getText().contains("DPS"));
			}
		});
	}

	@Test
	public void delayedGearResponseCannotOverwriteANewerNpcEstimate() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			List<Consumer<DpsScenario.Gear>> pending = new ArrayList<>();
			DpsOverlay.Result[] published = {null};
			StudioPanel panel = new StudioPanel(new PanelTest.FakeHost()
			{
				@Override
				public void dpsGear(int[] ids, Consumer<DpsScenario.Gear> callback)
				{
					pending.add(callback);
				}

				@Override
				public void dpsResult(DpsOverlay.Result result)
				{
					published[0] = result;
				}
			}, RuneLiteAPI.GSON);
			try
			{
				JsonObject setup = SetupCodec.blank("Gear");
				SetupCodec.setup(setup).getAsJsonArray("eq").set(3, SetupCodec.item(ItemID.XBOWS_CROSSBOW_RUNITE, 1));
				SetupCodec.setup(setup).getAsJsonArray("eq").set(13,
						SetupCodec.item(ItemID.XBOWS_CROSSBOW_BOLTS_RUNITE, 1));
				DpsAttackMode rapid = DpsAttackMode.fromTooltip("(Rapid)<br>(Heavy)<br>(Ranged XP)");
				DpsNpc first = new DpsNpc(DpsTarget.forNpc(net.runelite.api.gameval.NpcID.SLAYER_ABYSSAL));
				DpsNpc current = new DpsNpc(DpsTarget.forNpc(net.runelite.api.gameval.NpcID.SLAYER_ABYSSAL));
				int[] levels = {99, 99, 99, 99};
				panel.openNpcDps(first, setup, levels, rapid);
				panel.openNpcDps(current, setup, levels, rapid);
				assertEquals(2, pending.size());
				DpsScenario.Gear gear = new DpsScenario.Gear();
				gear.attack.put(CombatEstimate.Style.RANGED, 90);
				gear.rangedStrength = 100;
				gear.ticks = 5;
				pending.get(1).accept(gear);
				DpsOverlay.Result result = published[0];
				assertSame(current, result.trackedNpc);
				pending.get(0).accept(gear);
				assertSame(result, published[0]);
			}
			finally
			{
				panel.dispose();
			}
		});
	}

	@Test
	public void npcShortcutUsesLiveModeAndBindsManualEstimatesToExactSelection() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			DpsOverlay.Result[] published = {null};
			int[] evaluations = {0};
			PanelTest.FakeHost host = new PanelTest.FakeHost()
			{
				@Override
				public void dpsGear(int[] ids, Consumer<DpsScenario.Gear> callback)
				{
					evaluations[0]++;
					DpsScenario.Gear gear = new DpsScenario.Gear();
					gear.attack.put(CombatEstimate.Style.RANGED, 90);
					gear.rangedStrength = 100;
					gear.ticks = 5;
					callback.accept(gear);
				}

				@Override
				public void dpsResult(DpsOverlay.Result result)
				{
					published[0] = result;
				}
			};
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			try
			{
				JsonObject setup = SetupCodec.blank("Gear");
				SetupCodec.setup(setup).getAsJsonArray("eq").set(3, SetupCodec.item(ItemID.XBOWS_CROSSBOW_RUNITE, 1));
				SetupCodec.setup(setup).getAsJsonArray("eq").set(13,
						SetupCodec.item(ItemID.XBOWS_CROSSBOW_BOLTS_RUNITE, 1));
				DpsNpc preset = new DpsNpc(DpsTarget.forNpc(net.runelite.api.gameval.NpcID.SLAYER_ABYSSAL));
				DpsAttackMode rapid = DpsAttackMode.fromTooltip("(Rapid)<br>(Heavy)<br>(Ranged XP)");
				panel.openNpcDps(preset, setup, new int[]{99, 99, 99, 99}, rapid);
				JComboBox<?> style = (JComboBox<?>) OptimizationLayoutTest.find(panel, "dpsStyle");
				JComboBox<?> stance = (JComboBox<?>) OptimizationLayoutTest.find(panel, "dpsStance");
				JComboBox<?> ranged = (JComboBox<?>) OptimizationLayoutTest.find(panel, "dpsRangedDefence");
				assertEquals(CombatEstimate.Style.RANGED, style.getSelectedItem());
				assertEquals(CombatEstimate.Stance.RAPID, stance.getSelectedItem());
				assertEquals(DpsTarget.RangedDefence.HEAVY, ranged.getSelectedItem());
				assertEquals("2.4s", published[0].metrics.get(DpsOverlay.Metric.SPEED));
				assertSame(preset, published[0].trackedNpc);
				JCheckBox quiver = (JCheckBox) OptimizationLayoutTest.find(panel, "dpsUseSavedQuiver");
				JsonObject quiverOnly = setup.deepCopy();
				SetupCodec.setup(quiverOnly).getAsJsonArray("eq").set(13, com.google.gson.JsonNull.INSTANCE);
				SetupCodec.setup(quiverOnly).getAsJsonArray("qv").set(0,
						SetupCodec.item(ItemID.XBOWS_CROSSBOW_BOLTS_RUNITE, 1));
				panel.openNpcDps(preset, quiverOnly, new int[]{99, 99, 99, 99}, rapid);
				assertTrue(quiver.isSelected());
				assertNotNull(published[0]);
				set(panel, "dpsAttackTicks", "5");
				OwnedGearPanelTest.click(panel, "dpsCalculate");
				assertEquals("3.0s", published[0].metrics.get(DpsOverlay.Metric.SPEED));
				JsonObject nextGear = setup.deepCopy();
				SetupCodec.setup(nextGear).getAsJsonArray("eq").set(3, SetupCodec.item(ItemID.DRAGONHUNTER_XBOW, 1));
				panel.openNpcDps(preset, nextGear, new int[]{99, 99, 99, 99}, rapid);
				assertFalse(quiver.isSelected());
				assertEquals("", ((JTextField) OptimizationLayoutTest.find(panel, "dpsAttackTicks")).getText());
				assertEquals("2.4s", published[0].metrics.get(DpsOverlay.Metric.SPEED));

				DpsNpc manual = new DpsNpc(1174, "Chicken", 1, 1, null, new int[]{1, 1, 1, 3, 1, 1});
				panel.openNpcDps(manual, setup, new int[]{99, 99, 99, 99}, rapid);
				assertNull(published[0]);
				set(panel, "dpsDefenceBonus", "-42");
				OwnedGearPanelTest.click(panel, "dpsCalculate");
				assertSame(manual, published[0].trackedNpc);
				ranged.setSelectedItem(DpsTarget.RangedDefence.LIGHT);
				assertEquals("", ((JTextField) OptimizationLayoutTest.find(panel, "dpsDefenceBonus")).getText());
				set(panel, "dpsDefenceBonus", "-37");
				style.setSelectedItem(CombatEstimate.Style.STAB);
				assertEquals("", ((JTextField) OptimizationLayoutTest.find(panel, "dpsDefenceBonus")).getText());
				assertNull(published[0]);

				int before = evaluations[0];
				panel.openNpcDps(preset, setup, new int[]{99, 99, 99, 99}, null);
				assertNull(style.getSelectedItem());
				assertEquals(before, evaluations[0]);
				assertEquals("Choose attack style", ((JLabel) OptimizationLayoutTest.find(panel, "dpsHeadline")).getText());
			}
			finally
			{
				panel.dispose();
			}
		});
	}

	@Test
	public void gameNpcLookupKeepsVariantsAndRequiresStatsForUnknownProfiles() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			DpsNpc chicken = new DpsNpc(1173, "Chicken", 1, 1, DpsTarget.forNpc(1173));
			DpsNpc otherChicken = new DpsNpc(64001, "Chicken", 1, 1, null, new int[]{1, 1, 1, 3, 1, 1});
			PanelTest.FakeHost host = new PanelTest.FakeHost()
			{
				@Override
				public void dpsNpcs(String query, Consumer<List<DpsNpc>> callback)
				{
					callback.accept(List.of(chicken, otherChicken).stream().filter(npc -> npc.matches(query))
							.collect(java.util.stream.Collectors.toList()));
				}
			};
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			try
			{
				panel.setSize(260, 1000);
				OwnedGearPanelTest.click(panel, "nav:DPS");
				set(panel, "dpsTargetSearch", "chicken 1");
				JComboBox<?> choices = (JComboBox<?>) OptimizationLayoutTest.find(panel, "dpsTargetPresets");
				assertEquals(2, choices.getItemCount());
				set(panel, "dpsTargetSearch", "1173");
				assertEquals(1, choices.getItemCount());
				choices.setSelectedIndex(0);
				assertEquals("-42", ((JTextField) OptimizationLayoutTest.find(panel, "dpsDefenceBonus")).getText());
				set(panel, "dpsTargetSearch", "64001");
				choices.setSelectedIndex(0);
				assertEquals("Chicken", ((JTextField) OptimizationLayoutTest.find(panel, "dpsTarget")).getText());
				assertEquals("10", ((JTextField) OptimizationLayoutTest.find(panel, "dpsDefence")).getText());
				assertEquals("3", ((JTextField) OptimizationLayoutTest.find(panel, "dpsTargetHp")).getText());
				assertEquals("", ((JTextField) OptimizationLayoutTest.find(panel, "dpsDefenceBonus")).getText());
				assertEquals("Enter defence bonus",
						((JLabel) OptimizationLayoutTest.find(panel, "dpsHeadline")).getText());
				preview(panel, "dps-npc-lookup");
				panel.openNpcDps(new DpsNpc(119, "Example NPC", 40, 1, null, new int[]{10, 20, 10, 25, 1, 30}),
						SetupCodec.blank("Gear"), new int[]{99, 99, 99, 99},
						new DpsAttackMode(CombatEstimate.Style.STAB, CombatEstimate.Stance.ACCURATE, null));
				JComboBox<?> style = (JComboBox<?>) OptimizationLayoutTest.find(panel, "dpsStyle");
				JTextField defence = (JTextField) OptimizationLayoutTest.find(panel, "dpsDefence");
				assertEquals("29", defence.getText());
				style.setSelectedItem(CombatEstimate.Style.MAGIC);
				assertEquals("39", defence.getText());
				assertEquals("", ((JTextField) OptimizationLayoutTest.find(panel, "dpsDefenceBonus")).getText());
				defence.setText("77");
				style.setSelectedItem(CombatEstimate.Style.STAB);
				assertEquals("77", defence.getText());
			}
			finally
			{
				panel.dispose();
			}
		});
	}
	@Test
	public void calculatesFromBuilderEquipmentAndClearsStaleSummary() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			PanelTest.FakeHost host = new PanelTest.FakeHost()
			{
				@Override
				public void dpsGear(int[] ids, Consumer<DpsScenario.Gear> callback)
				{
					assertEquals(4151, ids[3]);
					DpsScenario.Gear gear = new DpsScenario.Gear();
					gear.attack.put(CombatEstimate.Style.SLASH, 82);
					gear.meleeStrength = 82;
					if (ids[0] > 0)
						gear.meleeStrength += 20;
					gear.ticks = 4;
					callback.accept(gear);
				}
			};
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			try
			{
				panel.setSize(260, 1000);
				JsonObject setup = SetupCodec.blank("Abyssal whip");
				SetupCodec.setup(setup).getAsJsonArray("eq").set(3, SetupCodec.item(4151, 1));
				SetupCodec.rebuildLayout(setup);
				panel.newDraft(setup);
				OwnedGearPanelTest.click(panel, "nav:DPS");
				((JComboBox<?>) OptimizationLayoutTest.find(panel, "dpsStyle"))
						.setSelectedItem(CombatEstimate.Style.SLASH);
				set(panel, "dpsTargetSearch", "vorkath");
				JComboBox<?> presets = (JComboBox<?>) OptimizationLayoutTest.find(panel, "dpsTargetPresets");
				assertEquals(2, presets.getItemCount());
				assertEquals("Vorkath (Post-quest)", presets.getItemAt(1).toString());
				presets.setSelectedIndex(1);
				JLabel portrait = (JLabel) OptimizationLayoutTest.find(panel, "dpsTargetPortrait");
				assertNotNull(portrait.getIcon());
				assertTrue(portrait.getIcon().getIconWidth() <= 150);
				assertEquals("223", ((JTextField) OptimizationLayoutTest.find(panel, "dpsDefence")).getText());
				assertEquals("108", ((JTextField) OptimizationLayoutTest.find(panel, "dpsDefenceBonus")).getText());
				JButton advanced = (JButton) OptimizationLayoutTest.find(panel, "dpsAdvanced");
				assertEquals("+ Advanced options", advanced.getText());
				advanced.doClick();
				assertEquals("− Advanced options", advanced.getText());
				advanced.doClick();
				set(panel, "dpsAttack", "99");
				set(panel, "dpsStrength", "99");
				preview(panel, "dps-input");
				OwnedGearPanelTest.click(panel, "dpsCalculate");
				preview(panel, "dps-result");
				OwnedGearPanelTest.click(panel, "nav:Builder");
				JButton summary = (JButton) OptimizationLayoutTest.find(panel, "builderDpsSummary");
				assertTrue(summary.getText().contains("Max 24"));
				assertEquals("Vorkath (Post-quest)", summary.getToolTipText());
				DpsPanel calculator = (DpsPanel) OptimizationLayoutTest.find(panel, "dpsCalculator");
				calculator.alternative(0, 1163, delta -> assertTrue(delta.startsWith("+0.")));
				preview(panel, "dps-builder");
				panel.newDraft(SetupCodec.blank("New equipment"));
				assertEquals("DPS", summary.getText());
				openNpc(panel, DpsTarget.forNpc(8059), "Vorkath", setup, new int[]{80, 81, 82, 83}, CombatEstimate.Style.SLASH);
				assertEquals("80", ((JTextField) OptimizationLayoutTest.find(panel, "dpsAttack")).getText());
				assertEquals("81", ((JTextField) OptimizationLayoutTest.find(panel, "dpsStrength")).getText());
				assertEquals("223", ((JTextField) OptimizationLayoutTest.find(panel, "dpsDefence")).getText());
				DpsTarget cow = DpsTarget.forNpc(net.runelite.api.gameval.NpcID.COW2);
				assertEquals("Cow (2)", cow.name);
				openNpc(panel, cow, "Cow", setup, new int[]{80, 81, 82, 83}, CombatEstimate.Style.SLASH);
				assertEquals(cow, ((DpsNpc) presets.getSelectedItem()).profile);
				assertEquals("10", ((JTextField) OptimizationLayoutTest.find(panel, "dpsDefence")).getText());
				assertEquals("-21", ((JTextField) OptimizationLayoutTest.find(panel, "dpsDefenceBonus")).getText());
				assertTrue(((JLabel) OptimizationLayoutTest.find(panel, "dpsHeadline")).getText().contains("DPS"));
				preview(panel, "dps-cow");
				set(panel, "dpsTargetSearch", "cow");
				assertEquals("Cow (1)", presets.getItemAt(0).toString());
				assertTrue(presets.getItemCount() > 1);
				set(panel, "dpsTargetSearch", "zulrah");
				assertEquals(3, presets.getItemCount());
				openNpc(panel, null, "Unknown NPC", setup, new int[]{80, 81, 82, 83}, CombatEstimate.Style.SLASH);
				assertNull(presets.getSelectedItem());
				openNpc(panel, DpsTarget.forNpc(8059), "Vorkath", setup, new int[]{80, 81, 82, 83}, CombatEstimate.Style.SLASH);
				JLabel headline = (JLabel) OptimizationLayoutTest.find(panel, "dpsHeadline");
				assertTrue(headline.getText().endsWith(" DPS"));
				assertEquals("Vorkath (Post-quest)", headline.getToolTipText());
				assertEquals("DPS", summary.getText());
				calculator.useSavedGear(setup, "Saved whip");
				assertTrue(headline.getText().endsWith(" DPS"));
			}
			finally
			{
				panel.dispose();
			}
		});
	}

	@Test
	public void taskChangesEstimateAndInfoboxOnlyComparesCompatibleWornGear() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			DpsOverlay.Result[] overlay = {null};
			int[] worn = new int[14];
			java.util.Arrays.fill(worn, -1);
			worn[3] = 4151;
			PanelTest.FakeHost host = new PanelTest.FakeHost()
			{
				@Override
				public void dpsResult(DpsOverlay.Result result)
				{
					overlay[0] = result;
				}

				@Override
				public void dpsWornGear(Consumer<int[]> callback)
				{
					callback.accept(worn);
				}

				@Override
				public void dpsGear(int[] ids, Consumer<DpsScenario.Gear> callback)
				{
					DpsScenario.Gear gear = new DpsScenario.Gear();
					gear.attack.put(CombatEstimate.Style.STAB, 82);
					gear.meleeStrength = 82;
					gear.ticks = 4;
					callback.accept(gear);
				}
			};
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			try
			{
				JsonObject setup = SetupCodec.blank("Task gear");
				SetupCodec.setup(setup).getAsJsonArray("eq").set(3, SetupCodec.item(4151, 1));
				SetupCodec.setup(setup).getAsJsonArray("eq").set(0,
						SetupCodec.item(net.runelite.api.gameval.ItemID.SLAYER_HELM, 1));
				openNpc(panel, DpsTarget.forNpc(net.runelite.api.gameval.NpcID.SLAYER_ABYSSAL), "Abyssal demon", setup, new int[]{99, 99, 99, 99}, CombatEstimate.Style.STAB);
				JLabel accuracy = (JLabel) OptimizationLayoutTest.find(panel, "dpsAccuracy");
				JLabel timing = (JLabel) OptimizationLayoutTest.find(panel, "dpsKillTime");
				assertTrue(accuracy.getText().contains("Max hit 24"));
				assertEquals(-1, overlay[0].petItemId);
				assertTrue(timing.isVisible());
				assertTrue(timing.getText().contains("Est. TTK"));
				JCheckBox task = (JCheckBox) OptimizationLayoutTest.find(panel, "dpsSlayerTask");
				task.doClick();
				assertTrue(accuracy.getText().contains("Max hit 28"));
				assertTrue(Double.parseDouble(overlay[0].comparison) > 0);
				worn[3] = 11802;
				OwnedGearPanelTest.click(panel, "dpsCalculate");
				assertEquals("", overlay[0].comparison);
				set(panel, "dpsTarget", "Manual target");
				assertTrue(!task.isSelected());
				OwnedGearPanelTest.click(panel, "dpsCalculate");
				assertTrue(!timing.isVisible());
				set(panel, "dpsAttack", "");
				org.junit.Assert.assertNull(overlay[0]);
				openNpc(panel, DpsTarget.forNpc(8059), "Vorkath", setup, new int[]{99, 99, 99, 99}, CombatEstimate.Style.STAB);
				assertEquals(net.runelite.api.gameval.ItemID.VORKATHPET, overlay[0].petItemId);
			}
			finally
			{
				panel.dispose();
			}
		});
	}

	private static void openNpc(StudioPanel panel, DpsTarget target, String name, JsonObject setup, int[] levels,
			CombatEstimate.Style style)
	{
		panel.openNpcDps(new DpsNpc(-1, name, -1, 1, target), setup, levels,
				new DpsAttackMode(style, CombatEstimate.Stance.ACCURATE, null));
	}

	private static void set(StudioPanel panel, String name, String value)
	{
		((JTextField) OptimizationLayoutTest.find(panel, name)).setText(value);
	}

	private static void preview(StudioPanel panel, String name)
	{
		try
		{
			invalidateLayouts(panel);
			OptimizationLayoutTest.preview(panel, name);
		}
		catch (Exception ex)
		{
			throw new AssertionError(ex);
		}
	}

	private static void invalidateLayouts(Container container)
	{
		if (container.getLayout() instanceof LayoutManager2)
			((LayoutManager2) container.getLayout()).invalidateLayout(container);
		for (Component child : container.getComponents())
			if (child instanceof Container)
				invalidateLayouts((Container) child);
	}
}

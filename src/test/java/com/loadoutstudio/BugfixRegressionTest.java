/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import static org.junit.Assert.*;

import com.google.gson.*;
import java.awt.Component;
import java.awt.Container;
import java.util.*;
import java.util.function.Consumer;
import javax.swing.*;
import net.runelite.http.api.RuneLiteAPI;
import org.junit.Test;

public class BugfixRegressionTest
{
	@Test
	public void lateWikiChoiceCannotReplaceAnEditedBankLayout() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			final Consumer<String>[] ready = new Consumer[1];
			OwnedGearPanelTest.Host host = new OwnedGearPanelTest.Host()
			{
				@Override
				public void whenItemsReady(Consumer<String> callback)
				{
					ready[0] = callback;
				}
			};
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			try
			{
				JsonObject p = SetupCodec.blank("Edited");
				SetupCodec.setup(p).getAsJsonArray("inv").set(0, SetupCodec.item(560, 1));
				SetupCodec.rebuildLayout(p);
				panel.newDraft(p);
				panel.openWikiPreset(SetupCodec.blank("Late Wiki"));
				JsonArray changed = new JsonArray();
				changed.add(560);
				host.layout.accept(changed);
				ready[0].accept(null);
				assertEquals("Edited", SetupCodec.name(host.selectedBankSetup));
				assertTrue(panel.autoSaveNow());
				assertEquals("Edited",
						SetupCodec.name(SetupLibrary.read(host.saved, RuneLiteAPI.GSON).setups.get(0).portable));
			}
			finally
			{
				panel.dispose();
			}
		});
	}

	@Test
	public void comparisonIncludesExtraItemsSpellbookAndAttackOption() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			StudioPanel panel = new StudioPanel(new PanelTest.FakeHost(), RuneLiteAPI.GSON);
			try
			{
				JsonObject first = SetupCodec.blank("A"), second = first.deepCopy();
				SetupCodec.setup(second).getAsJsonObject("afi").add("560", SetupCodec.item(560, 1));
				SetupCodec.setup(second).addProperty("sb", 1);
				SetupCodec.setup(second).addProperty("ao", "Stab");
				String changes = panel.savedSetupChanges(first, second);
				assertTrue(changes.contains("Additional filtered items"));
				assertTrue(changes.contains("Spellbook"));
				assertTrue(changes.contains("Attack option"));
				assertFalse(changes.contains("match."));
			}
			finally
			{
				panel.dispose();
			}
		});
	}

	@Test
	public void prayerChangeRecalculatesWithoutAnotherCalculateClick() throws Exception
	{
		java.util.concurrent.CompletableFuture<Void> recalculated = new java.util.concurrent.CompletableFuture<>();
		DpsPanel[] panel = new DpsPanel[1];
		SwingUtilities.invokeAndWait(() ->
		{
			panel[0] = new DpsPanel(new PanelTest.FakeHost()
			{
				int reads;
				@Override
				public void dpsGear(int[] ids, Consumer<DpsScenario.Gear> callback)
				{
					DpsScenario.Gear gear = new DpsScenario.Gear();
					gear.ticks = 4;
					gear.meleeStrength = 80;
					callback.accept(gear);
					if (++reads == 2)
						recalculated.complete(null);
				}
			}, (text, tip) ->
			{
			});
			JsonObject p = SetupCodec.blank("Gear");
			SetupCodec.setup(p).getAsJsonArray("eq").set(3, SetupCodec.item(4151, 1));
			panel[0].openNpc(new DpsNpc(DpsTarget.forNpc(net.runelite.api.gameval.NpcID.SLAYER_ABYSSAL)), p, new int[]{99, 99, 99, 99},
					new DpsAttackMode(CombatEstimate.Style.SLASH, CombatEstimate.Stance.ACCURATE, null));
			for (Component c : all(panel[0]))
				if (c instanceof JComboBox && ((JComboBox<?>) c).getSelectedItem() == CombatEstimate.Prayer.NONE)
					((JComboBox<?>) c).setSelectedIndex(1);
		});
		try
		{
			recalculated.get(3, java.util.concurrent.TimeUnit.SECONDS);
		}
		finally
		{
			SwingUtilities.invokeAndWait(() -> panel[0].dispose());
		}
	}

	private static List<Component> all(Container root)
	{
		List<Component> result = new ArrayList<>();
		for (Component child : root.getComponents())
		{
			result.add(child);
			if (child instanceof Container)
				result.addAll(all((Container) child));
		}
		return result;
	}

	@Test
	public void rangedWithoutWeaponFailsEvenWithManualSpeed()
	{
		DpsScenario scenario = new DpsScenario(CombatEstimate.Style.RANGED, CombatEstimate.Stance.RAPID,
				CombatEstimate.Prayer.NONE, 107, 107, 1000, 0, 0, 4, 1, 0, false, false, false, false);
		try
		{
			scenario.apply(new int[14], new DpsScenario.Gear());
			fail("Requires a weapon");
		}
		catch (IllegalArgumentException expected)
		{
			assertEquals("Choose a ranged weapon.", expected.getMessage());
		}
	}

	@Test
	public void oversizedBoltPouchIsRejectedAndNullPouchImports()
	{
		JsonObject p = SetupCodec.blank("Pouch");
		SetupCodec.setup(p).add("bp", SetupCodec.empty(5));
		try
		{
			SetupCodec.validate(p, false);
			fail("Fifth slot cannot be silently hidden");
		}
		catch (IllegalArgumentException expected)
		{
			assertEquals("Invalid bp slot count.", expected.getMessage());
		}
		SetupCodec.setup(p).add("bp", JsonNull.INSTANCE);
		JsonObject imported = new SetupCodec(RuneLiteAPI.GSON).importText(p.toString()).get(0);
		BankLayouts.infer(imported);
	}

	@Test
	public void missingStrategiesRefreshDoesNotRequestItTwice() throws Exception
	{
		java.util.concurrent.atomic.AtomicInteger requests = new java.util.concurrent.atomic.AtomicInteger();
		okhttp3.OkHttpClient http = new okhttp3.OkHttpClient.Builder().addInterceptor(chain ->
		{
			requests.incrementAndGet();
			String body = chain.request().url().queryParameter("titles").endsWith("/Strategies")
					? "{\"query\":{\"pages\":[{\"title\":\"Vorkath/Strategies\",\"missing\":true}]}}"
					: PersistentWikiTest.BODY;
			return new okhttp3.Response.Builder().request(chain.request()).protocol(okhttp3.Protocol.HTTP_1_1).code(200)
					.message("OK").body(okhttp3.ResponseBody.create(okhttp3.MediaType.parse("application/json"), body))
					.build();
		}).build();
		WikiClient wiki = new WikiClient(http, RuneLiteAPI.GSON, 0);
		try
		{
			java.util.concurrent.CompletableFuture<WikiClient.Page> future = new java.util.concurrent.CompletableFuture<>();
			wiki.fetchPage(PersistentWikiTest.URL + "/Strategies", true, true, (page, error) ->
			{
				if (error != null)
					future.completeExceptionally(new AssertionError(error));
				else
					future.complete(page);
			});
			assertEquals("Vorkath", future.get(5, java.util.concurrent.TimeUnit.SECONDS).title);
			assertEquals(2, requests.get());
		}
		finally
		{
			wiki.close();
		}
	}

	@Test
	public void customLayoutReplacementKeepsPositionAndUndoSurvivesNavigation() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Editor host = new Editor();
			JsonObject p = SetupCodec.blank("Custom");
			SetupCodec.setup(p).getAsJsonArray("inv").set(0, SetupCodec.item(560, 10));
			JsonArray cells = new JsonArray();
			cells.add(-1);
			cells.add(560);
			cells.add(-1);
			p.add("layout", cells);
			SetupLibrary library = new SetupLibrary();
			SetupLibrary.Entry entry = new SetupLibrary.Entry(p);
			entry.bankLayout = BankLayouts.Mode.CUSTOM;
			library.setups.add(entry);
			host.saved = library.serialize(RuneLiteAPI.GSON);
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			try
			{
				panel.open(entry);
				slot(panel, "inv", 0).doClick();
				host.chosen.accept(561);
				host.amount.accept("10");
				assertEquals(561, host.selectedBankSetup.getAsJsonArray("layout").get(1).getAsInt());
				assertTrue(panel.autoSaveNow());
				panel.replaceLibraryItems(new StudioPanel.ItemInfo(561, "Nature rune", true, -1, null),
						new StudioPanel.ItemInfo(560, "Death rune", true, -1, null), Set.of(entry.id));
				panel.openSaved(entry.id);
				panel.undoUpgrade();
				SetupLibrary undone = SetupLibrary.read(host.saved, RuneLiteAPI.GSON);
				assertEquals(561,
						SetupCodec.id(SetupCodec.setup(undone.find(entry.id).portable).getAsJsonArray("inv").get(0)));
			}
			finally
			{
				panel.dispose();
			}
		});
	}

	@Test
	public void filteredItemLimitPreventsMutation() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Editor host = new Editor();
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			try
			{
				JsonObject p = SetupCodec.blank("Full extras");
				for (int i = 1; i <= 256; i++)
					SetupCodec.setup(p).getAsJsonObject("afi").add("" + i, SetupCodec.item(i, 1));
				SetupCodec.rebuildLayout(p);
				panel.newDraft(p);
				assertFalse(((JButton) RecoveryAndImportPanelTest.find(panel, "Add filtered item")).isEnabled());
				assertTrue(panel.autoSaveNow());
				assertEquals(256,
						SetupCodec.setup(SetupLibrary.read(host.saved, RuneLiteAPI.GSON).setups.get(0).portable)
								.getAsJsonObject("afi").size());
			}
			finally
			{
				panel.dispose();
			}
		});
	}

	@Test
	public void unreadableRecoverySurvivesAnotherDraftAndSave() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			RecoveryAndImportPanelTest.Host host = new RecoveryAndImportPanelTest.Host();
			host.recovery.put(host.recoveryOwner(), "{broken");
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			try
			{
				panel.newDraft(SetupCodec.blank("Another"));
				((JButton) RecoveryAndImportPanelTest.find(panel, "Save")).doClick();
				assertEquals("{broken", host.recovery.get(host.recoveryOwner()));
			}
			finally
			{
				panel.dispose();
			}
		});
	}

	@Test
	public void legacyRecoveryAndNullPouchNormalizeBeforeOpening()
	{
		JsonObject p = SetupCodec.blank("Legacy");
		SetupCodec.setup(p).remove("afi");
		SetupCodec.setup(p).add("bp", JsonNull.INSTANCE);
		String text = DraftRecovery.encode(p, null, null, false, BankLayouts.Mode.PRESET, false, false,
				RuneLiteAPI.GSON);
		JsonObject decoded = DraftRecovery.decode(text, RuneLiteAPI.GSON).getAsJsonObject("portable");
		assertTrue(SetupCodec.setup(decoded).get("afi").isJsonObject());
		assertFalse(SetupCodec.setup(decoded).has("bp"));
		BankLayouts.infer(decoded);
	}

	@Test
	public void fuzzyBankTagRoundtripKeepsOnlyThePlannedPotion()
	{
		SetupCodec codec = new SetupCodec(RuneLiteAPI.GSON);
		JsonObject p = SetupCodec.blank("Potion");
		JsonObject item = SetupCodec.item(143, 1);
		item.addProperty("f", true);
		SetupCodec.setup(p).getAsJsonArray("inv").set(0, item);
		SetupCodec.rebuildLayout(p);
		JsonObject imported = codec.importText(codec.bank(p, false)).get(0);
		assertEquals(1, BankLayouts.items(imported).size());
		assertEquals(143, SetupCodec.id(BankLayouts.items(imported).get(0)));
		assertTrue(BankLayouts.items(imported).get(0).getAsJsonObject().get("f").getAsBoolean());
	}

	@Test
	public void sameNamedSectionsRemainSeparateWhenSharing()
	{
		SetupLibrary incoming = new SetupLibrary();
		for (int i = 0; i < 2; i++)
		{
			SetupLibrary.Section section = new SetupLibrary.Section("Raids");
			incoming.sections.add(section);
			SetupLibrary.Entry entry = new SetupLibrary.Entry(SetupCodec.blank("Raid " + i));
			entry.section = section.id;
			incoming.setups.add(entry);
		}
		SetupLibrary target = new SetupLibrary();
		LibraryTools.merge(target, incoming, RuneLiteAPI.GSON);
		assertEquals(2, target.sections.size());
		assertNotEquals(target.setups.get(0).section, target.setups.get(1).section);
	}

	@Test
	public void badBankIconAndBadInventoryLayoutKeepValidItems()
	{
		ExistingSetupReaderTest.Config config = new ExistingSetupReaderTest.Config();
		config.values.put("banktags.tagtabs", "clues");
		config.values.put("banktags.item_554", "clues");
		config.values.put("banktags.icon_clues", "broken");
		config.values.put("inventorysetups.setupsV3_test", SetupCodec.setup(SetupCodec.blank("Good")).toString());
		config.values.put("banktags.layout__invsetup_test", "broken");
		ExistingSetupReader.Result result = new ExistingSetupReader(RuneLiteAPI.GSON, config).read();
		assertEquals(2, result.entries.size());
		assertEquals(2, result.warnings.size());
	}

	@Test
	public void replacementReservesQuiverAmmoAndShortStackOffersAlternatives()
	{
		JsonObject p = SetupCodec.blank("Ammo");
		JsonObject arrows = SetupCodec.item(892, 100);
		arrows.addProperty("sc", "Less_Than");
		JsonArray choices = new JsonArray();
		choices.add("Amethyst arrow");
		arrows.add("choices", choices);
		SetupCodec.setup(p).getAsJsonArray("inv").set(0, arrows);
		SetupCodec.setup(p).getAsJsonArray("qv").set(0, SetupCodec.item(21326, 90));
		StudioPanel.ItemInfo replacement = new StudioPanel.ItemInfo(21326, "Amethyst arrow", true, 13, null);
		OwnedGear owned = new OwnedGear(Map.of(892, 1, 21326, 100), Map.of(21326, replacement), 1, true);
		List<OwnedGear.Proposal> proposals = owned.alternatives(p, name -> replacement);
		assertFalse(proposals.isEmpty());
		try
		{
			owned.requireReplacementStock(p, Map.of(proposals.get(0), replacement));
			fail("Quiver must reserve stock");
		}
		catch (IllegalStateException expected)
		{
			assertTrue(expected.getMessage().contains("190"));
		}
	}

	static final class Editor extends OwnedGearPanelTest.Host
	{
		Consumer<String> amount;
		Consumer<Integer> chosen;
		@Override
		public void chooseItem(Consumer<Integer> callback, Consumer<String> error)
		{
			chosen = callback;
		}

		@Override
		public void enterQuantity(String initial, Consumer<String> callback, Consumer<String> error)
		{
			amount = callback;
		}

		@Override
		public void describe(int id, Consumer<StudioPanel.ItemInfo> callback)
		{
			callback.accept(new StudioPanel.ItemInfo(id, id == 560 ? "Death rune" : "Nature rune", true, -1, null));
		}
	}

	private static JButton slot(Container root, String key, int index)
	{
		for (Component component : root.getComponents())
		{
			if (component instanceof JButton && key.equals(((JButton) component).getClientProperty("slotContainer"))
					&& Integer.valueOf(index).equals(((JButton) component).getClientProperty("slotIndex")))
				return (JButton) component;
			if (component instanceof Container)
			{
				JButton found = slot((Container) component, key, index);
				if (found != null)
					return found;
			}
		}
		return null;
	}

	private static void menu(JButton source, String label)
	{
		for (Component component : source.getComponentPopupMenu().getComponents())
			if (component instanceof JMenuItem && ((JMenuItem) component).getText().equals(label))
			{
				((JMenuItem) component).doClick();
				return;
			}
		throw new AssertionError(label);
	}

	@Test
	public void slotEditsKeepPreferencesOrderAndRejectStaleDrag() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Editor host = new Editor();
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			try
			{
				JsonObject p = SetupCodec.blank("Editor");
				JsonObject s = SetupCodec.setup(p);
				JsonObject item = SetupCodec.item(560, 10);
				item.addProperty(SlotPreferences.REQUIRED, true);
				item.addProperty(SlotPreferences.PIN, 561);
				JsonArray choices = new JsonArray();
				choices.add("Nature rune");
				item.add("choices", choices);
				s.getAsJsonArray("inv").set(0, item);
				s.getAsJsonArray("inv").set(1, SetupCodec.item(561, 3));
				s.getAsJsonObject("afi").add("560", SetupCodec.item(560, 2));
				s.getAsJsonObject("afi").add("561", SetupCodec.item(561, 2));
				s.add("bp", SetupCodec.empty(4));
				SetupCodec.rebuildLayout(p);
				panel.newDraft(p);
				menu(slot(panel, "inv", 0), "Set quantity");
				host.amount.accept("20");
				JsonObject result = SetupCodec.setup(host.selectedBankSetup).getAsJsonArray("inv").get(0)
						.getAsJsonObject();
				assertTrue(SlotPreferences.required(result));
				assertEquals(561, SlotPreferences.pin(result));
				assertEquals(choices, result.get("choices"));
				menu(slot(panel, "afi", 0), "Set quantity");
				host.amount.accept("20");
				assertEquals(List.of("560", "561"),
						new ArrayList<>(SetupCodec.setup(host.selectedBankSetup).getAsJsonObject("afi").keySet()));
				String pending = panel.dragPayload("inv", 0);
				assertTrue(panel.importItemDrop(panel.dragPayload("inv", 1), "inv", 0));
				assertFalse(panel.importItemDrop(pending, "inv", 2));
				menu(slot(panel, "bp", 0), "Update Slot from Bolt Pouch");
				panel.acceptLiveGear(null);
				assertTrue(slot(panel, "inv", 0).getAccessibleContext().getAccessibleDescription().contains("unknown"));
			}
			finally
			{
				panel.dispose();
			}
		});
	}
}

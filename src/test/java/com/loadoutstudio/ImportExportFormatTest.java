/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.gameval.ItemID;
import net.runelite.http.api.RuneLiteAPI;
import org.junit.Test;

public class ImportExportFormatTest
{
	private final SetupCodec codec = new SetupCodec(RuneLiteAPI.GSON);
	private static final int CAPE = EquipmentInventorySlot.CAPE.getSlotIdx();

	private static JsonObject wornGraceful()
	{
		JsonObject p = SetupCodec.blank("Agility");
		JsonObject s = SetupCodec.setup(p);
		s.getAsJsonArray("eq").set(CAPE, SetupCodec.item(ItemID.GRACEFUL_CAPE_WORN, 1));
		s.getAsJsonArray("inv").set(0, SetupCodec.item(ItemID.DEATHRUNE, 1));
		return p;
	}

	private static JsonArray layout(int... ids)
	{
		JsonArray result = new JsonArray();
		for (int id : ids)
			result.add(id);
		return result;
	}

	@Test
	public void installedInventorySetupKeepsTheCustomPositionOfWornGraceful()
	{
		JsonObject setup = SetupCodec.setup(wornGraceful());
		ExistingSetupReaderTest.Config current = new ExistingSetupReaderTest.Config();
		current.values.put("banktags.layout__invsetup_agility", ItemID.DEATHRUNE + ",-1," + ItemID.GRACEFUL_CAPE);
		ExistingSetupReaderTest.Config legacy = new ExistingSetupReaderTest.Config();
		legacy.values.put("banktaglayouts.inventory_setups_layout_Agility",
				ItemID.DEATHRUNE + ":0," + ItemID.GRACEFUL_CAPE + ":2");
		for (ExistingSetupReaderTest.Config config : List.of(current, legacy))
		{
			config.values.put("inventorysetups.setupsV3_agility", setup.toString());
			ExistingSetupReader.Result result = new ExistingSetupReader(RuneLiteAPI.GSON, config).read();
			assertTrue(result.warnings.toString(), result.warnings.isEmpty());
			assertEquals(layout(ItemID.DEATHRUNE, -1, ItemID.GRACEFUL_CAPE_WORN),
					result.entries.get(0).portable.getAsJsonArray("layout"));
		}
	}

	@Test
	public void pastedInventorySetupKeepsTheCustomPositionOfWornGraceful()
	{
		JsonObject p = wornGraceful();
		p.add("layout", layout(ItemID.DEATHRUNE, -1, ItemID.GRACEFUL_CAPE));
		JsonObject imported = codec.importText(p.toString()).get(0);
		assertEquals(layout(ItemID.DEATHRUNE, -1, ItemID.GRACEFUL_CAPE_WORN), imported.get("layout"));
	}

	@Test
	public void customLayoutAcceptsTheBankCellOfAWornSetupItem()
	{
		JsonObject p = wornGraceful();
		p.add("layout", layout(ItemID.DEATHRUNE, -1, ItemID.GRACEFUL_CAPE));
		assertEquals(layout(ItemID.DEATHRUNE, -1, ItemID.GRACEFUL_CAPE_WORN),
				BankLayouts.generate(p, BankLayouts.Mode.CUSTOM, false));
	}

	@Test
	public void inventorySetupExportWritesBankIdsIntoTheLayout()
	{
		JsonObject p = wornGraceful();
		p.add("layout", layout(ItemID.DEATHRUNE, -1, ItemID.GRACEFUL_CAPE_WORN));
		JsonObject exported = codec.parse(codec.inventory(p)).getAsJsonObject();
		assertEquals(layout(ItemID.DEATHRUNE, -1, ItemID.GRACEFUL_CAPE), exported.get("layout"));
		assertEquals(ItemID.GRACEFUL_CAPE_WORN, SetupCodec.id(SetupCodec.setup(exported).getAsJsonArray("eq").get(CAPE)));
		assertEquals(layout(ItemID.DEATHRUNE, -1, ItemID.GRACEFUL_CAPE_WORN),
				codec.importText(codec.inventory(p)).get(0).get("layout"));
	}

	@Test
	public void missingHighlightMeansOffForInventorySetups()
	{
		JsonObject p = SetupCodec.blank("No highlight");
		SetupCodec.setup(p).remove("hd");
		JsonObject pasted = codec.importText(p.toString()).get(0);
		assertFalse(SetupCodec.setup(pasted).get("hd").getAsBoolean());
		for (String raw : List.of(SetupCodec.setup(p).toString(), p.toString()))
		{
			ExistingSetupReaderTest.Config config = new ExistingSetupReaderTest.Config();
			config.values.put("inventorysetups.setupsV3_plain", raw);
			JsonObject installed = new ExistingSetupReader(RuneLiteAPI.GSON, config).read().entries.get(0).portable;
			assertFalse(SetupCodec.setup(installed).get("hd").getAsBoolean());
		}
		SetupCodec.setup(p).addProperty("hd", true);
		assertTrue(SetupCodec.setup(codec.importText(p.toString()).get(0)).get("hd").getAsBoolean());
	}

	@Test
	public void nativeDataWithoutHighlightKeepsHighlightingOn()
	{
		assertTrue(SetupCodec.setup(SetupCodec.blank("New")).get("hd").getAsBoolean());
		JsonObject p = SetupCodec.blank("Native");
		SetupCodec.setup(p).remove("hd");
		p.addProperty("loadoutStudio", 1);
		assertTrue(SetupCodec.setup(codec.importText(p.toString()).get(0)).get("hd").getAsBoolean());

		p.remove("loadoutStudio");
		SetupLibrary library = new SetupLibrary();
		library.setups.add(new SetupLibrary.Entry(p));
		SetupLibrary read = SetupLibrary.read(library.serialize(RuneLiteAPI.GSON), RuneLiteAPI.GSON);
		assertTrue(SetupCodec.setup(read.setups.get(0).portable).get("hd").getAsBoolean());

		String recovery = DraftRecovery.encode(p, null, null, false, BankLayouts.Mode.PRESET, false, false,
				RuneLiteAPI.GSON);
		JsonObject decoded = DraftRecovery.decode(recovery, RuneLiteAPI.GSON);
		assertTrue(SetupCodec.setup(decoded.getAsJsonObject("portable")).get("hd").getAsBoolean());

		SetupCodec.setup(p).addProperty("hd", false);
		library = new SetupLibrary();
		library.setups.add(new SetupLibrary.Entry(p));
		read = SetupLibrary.read(library.serialize(RuneLiteAPI.GSON), RuneLiteAPI.GSON);
		assertFalse(SetupCodec.setup(read.setups.get(0).portable).get("hd").getAsBoolean());
	}

	@Test
	public void builderShowsHighlightingOffWhenTheFlagIsMissing() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			PanelTest.FakeHost host = new PanelTest.FakeHost();
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			try
			{
				JsonObject p = SetupCodec.blank("Imported");
				SetupCodec.setup(p).remove("hd");
				panel.newDraft(p);
				JButton toggle = (JButton) OwnedGearPanelTest.find(panel, "setupToggle:highlight");
				assertEquals(Boolean.FALSE, toggle.getClientProperty("selected"));
				OwnedGearPanelTest.click(panel, "Save");
				assertFalse(SetupCodec.setup(SetupLibrary.read(host.saved, RuneLiteAPI.GSON).setups.get(0).portable)
						.get("hd").getAsBoolean());
			}
			finally
			{
				panel.dispose();
			}
		});
	}

	@Test
	public void favoriteIsExportedFromTheLibraryEntryAndReadOnImport() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			for (boolean favorite : new boolean[]{false, true})
			{
				PanelTest.FakeHost host = new PanelTest.FakeHost();
				StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
				try
				{
					JsonObject p = SetupCodec.blank("Starred");
					SetupCodec.setup(p).addProperty("fv", !favorite);
					SetupLibrary.Entry entry = new SetupLibrary.Entry(p);
					entry.favorite = favorite;
					panel.open(entry);
					OwnedGearPanelTest.click(panel, "setupExport");
					for (int format : new int[]{0, 3})
					{
						((JComboBox<?>) OwnedGearPanelTest.find(panel, "exportFormat"))
								.setSelectedIndex(format);
						String code = ((JTextArea) OwnedGearPanelTest.find(panel, "exportCode")).getText();
						JsonObject setup = SetupCodec.setup(codec.parse(code).getAsJsonObject());
						assertEquals(favorite, setup.has("fv") && setup.get("fv").getAsBoolean());
						assertEquals(favorite, SetupLibrary.Entry.imported(codec.importText(code).get(0)).favorite);
					}
				}
				finally
				{
					panel.dispose();
				}
			}
		});
	}

	@Test
	public void nativeJsonCarriesUnresolvedSlots()
	{
		JsonObject p = SetupCodec.blank("Recovery");
		SetupCodec.setup(p).getAsJsonArray("inv").set(0, SetupCodec.item(0, 1));
		SetupCodec.setup(p).getAsJsonArray("inv").set(1, SetupCodec.item(560, 100));
		SetupCodec.rebuildLayout(p);
		for (boolean compressed : new boolean[]{false, true})
		{
			JsonObject restored = codec.importText(codec.studio(p, false, compressed)).get(0);
			assertEquals(0, SetupCodec.id(SetupCodec.setup(restored).getAsJsonArray("inv").get(0)));
			assertEquals(100, SetupCodec.quantity(SetupCodec.setup(restored).getAsJsonArray("inv").get(1)));
		}
		JsonObject pending = p.deepCopy();
		SetupCodec.setup(pending).getAsJsonArray("inv").get(1).getAsJsonObject().add("q", JsonNull.INSTANCE);
		rejected(() -> codec.studio(pending, false, false));
		JsonObject broken = p.deepCopy();
		SetupCodec.setup(broken).getAsJsonArray("inv").set(0, SetupCodec.item(-5, 1));
		broken.addProperty("loadoutStudio", 1);
		rejected(() -> codec.importText(broken.toString()));
		JsonObject external = p.deepCopy();
		rejected(() -> codec.importText(external.toString()));
	}

	private static void rejected(Runnable action)
	{
		try
		{
			action.run();
			throw new AssertionError("Invalid input accepted");
		}
		catch (IllegalArgumentException expected)
		{
			assertNotNull(expected.getMessage());
		}
	}

	@Test
	public void longNotesAndManyAdditionalItemsAreCopiedWithWarnings()
	{
		JsonObject p = SetupCodec.blank("Large");
		JsonObject s = SetupCodec.setup(p);
		s.addProperty("notes", "x".repeat(10_050));
		for (int id = 1000; id < 1000 + 260; id++)
			s.getAsJsonObject("afi").add(String.valueOf(id), SetupCodec.item(id, 1));
		List<String> warnings = new ArrayList<>();
		JsonObject pasted = codec.importText(p.toString(), warnings).get(0);
		assertEquals(10_000, SetupCodec.setup(pasted).get("notes").getAsString().length());
		assertEquals(256, SetupCodec.setup(pasted).getAsJsonObject("afi").size());
		assertEquals(warnings.toString(), 2, warnings.size());

		ExistingSetupReaderTest.Config config = new ExistingSetupReaderTest.Config();
		config.values.put("inventorysetups.setupsV3_large", s.toString());
		ExistingSetupReader.Result result = new ExistingSetupReader(RuneLiteAPI.GSON, config).read();
		assertEquals(result.skipped.toString(), 1, result.entries.size());
		JsonObject installed = SetupCodec.setup(result.entries.get(0).portable);
		assertEquals(10_000, installed.get("notes").getAsString().length());
		assertEquals(256, installed.getAsJsonObject("afi").size());
		assertEquals(result.warnings.toString(), 2, result.warnings.size());
	}

	@Test
	public void longBankTagNamesAreReportedAsSkipped()
	{
		String name = "a".repeat(51);
		ExistingSetupReaderTest.Config config = new ExistingSetupReaderTest.Config();
		config.values.put("banktags.tagtabs", name + ",short");
		config.values.put("banktags.item_100", name + ",short");
		ExistingSetupReader.Result result = new ExistingSetupReader(RuneLiteAPI.GSON, config).read();
		assertEquals(1, result.entries.size());
		assertEquals(1, result.skipped.size());
		assertTrue(result.skipped.get(0), result.skipped.get(0).contains(name));
	}

	@Test
	public void rebuiltLayoutPlacesTheBoltPouchLikeThePreset()
	{
		for (boolean fourRunes : new boolean[]{false, true})
		{
			JsonObject p = SetupCodec.blank("Bolts");
			JsonObject s = SetupCodec.setup(p);
			s.getAsJsonArray("inv").set(0, SetupCodec.item(ItemID.SHARK, 1));
			for (int i = 0; i < (fourRunes ? 4 : 2); i++)
				s.getAsJsonArray("rp").set(i, SetupCodec.item(554 + i, 100));
			JsonArray pouch = SetupCodec.empty(4);
			pouch.set(0, SetupCodec.item(9144, 50));
			s.add("bp", pouch);
			s.getAsJsonObject("afi").add("995", SetupCodec.item(995, 1));
			SetupCodec.rebuildLayout(p);
			assertEquals(BankLayouts.Mode.PRESET, BankLayouts.infer(p));
			assertEquals(9144, p.getAsJsonArray("layout").get(fourRunes ? 56 : 48).getAsInt());
		}
	}

	@Test
	public void installedInventorySetupsFollowTheirSavedOrderBeforeTheLimit()
	{
		ExistingSetupReaderTest.Config config = new ExistingSetupReaderTest.Config();
		for (int i = 0; i < 501; i++)
			config.values.put("inventorysetups.setupsV3_h" + String.format("%03d", i),
					SetupCodec.setup(SetupCodec.blank("Setup " + i)).toString());
		config.values.put("inventorysetups.setupsOrderV3_", "[\"h500\",\"h007\",\"missing\"]");
		ExistingSetupReader.Result result = new ExistingSetupReader(RuneLiteAPI.GSON, config).read();
		assertEquals(500, result.entries.size());
		assertEquals("Setup 500", SetupCodec.name(result.entries.get(0).portable));
		assertEquals("Setup 7", SetupCodec.name(result.entries.get(1).portable));
		assertEquals("Setup 0", SetupCodec.name(result.entries.get(2).portable));
		assertTrue(result.warnings.contains("Only the first 500 Inventory Setups are listed."));
	}

	@Test
	public void quotesInsideBankTagFieldsAreLiteral()
	{
		JsonObject imported = codec.importText("banktags,1,5\" bolts,554,554").get(0);
		assertEquals("5\" bolts", SetupCodec.name(imported));
		assertEquals("a,b", SetupCodec.name(codec.importText("banktags,1,\"a,b\",554,554").get(0)));
	}

	@Test
	public void legacyBankTagLayoutNamesWithCommasStayIntact()
	{
		ExistingSetupReaderTest.Config config = new ExistingSetupReaderTest.Config();
		config.values.put("banktaglayouts.layout_Bolts, \"dragon\"", "100:3");
		ExistingSetupReader.Result result = new ExistingSetupReader(RuneLiteAPI.GSON, config).read();
		assertEquals(result.skipped.toString(), 1, result.entries.size());
		assertEquals("Bolts, \"dragon\"", SetupCodec.name(result.entries.get(0).portable));
		assertEquals(100, result.entries.get(0).portable.getAsJsonArray("layout").get(3).getAsInt());
	}

	@Test
	public void compressedCodesSurviveLineBreaksAndSpaces()
	{
		String code = codec.studio(SetupCodec.blank("Wrapped"), false, true);
		StringBuilder wrapped = new StringBuilder(SetupExportText.PREFIX);
		String body = code.substring(SetupExportText.PREFIX.length());
		for (int i = 0; i < body.length(); i += 16)
			wrapped.append(body, i, Math.min(body.length(), i + 16)).append(i % 32 == 0 ? "\r\n" : " ");
		assertEquals("Wrapped", SetupCodec.name(codec.importText(wrapped.toString()).get(0)));
	}

	@Test
	public void reviewShowsTheRowThatWasJustSelected() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			ExistingSetupReader.Result result = new ExistingSetupReader.Result();
			for (String name : new String[]{"Vorkath", "Zulrah", "Hydra"})
				result.entries.add(new ExistingSetupReader.Entry("Inventory Setups", null, SetupCodec.blank(name), false));
			JPanel controls = new JPanel();
			SetupImportSelection.install(controls, result, () -> 10, () -> true, ignored ->
			{
			}, (entries, success) ->
			{
			});
			JList<?> choices = (JList<?>) OptimizationLayoutTest.find(controls, "existingSetups");
			JTextArea review = (JTextArea) OptimizationLayoutTest.find(controls, "existingReview");
			choices.addSelectionInterval(0, 0);
			assertTrue(review.getText(), review.getText().contains("Vorkath"));
			choices.addSelectionInterval(2, 2);
			assertTrue(review.getText(), review.getText().contains("Hydra"));
			choices.addSelectionInterval(1, 1);
			assertTrue(review.getText(), review.getText().contains("Zulrah"));
			choices.removeSelectionInterval(1, 1);
			assertFalse(review.getText(), review.getText().contains("Zulrah"));
		});
	}
}

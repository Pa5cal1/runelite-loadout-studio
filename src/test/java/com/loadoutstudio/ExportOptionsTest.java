/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;
import static org.junit.Assert.*;

import com.google.gson.*;
import java.io.*;
import java.util.*;
import java.util.zip.GZIPOutputStream;
import javax.swing.*;
import net.runelite.http.api.RuneLiteAPI;
import org.junit.Test;
public class ExportOptionsTest
{
	private final SetupCodec codec = new SetupCodec(RuneLiteAPI.GSON);
	private static JsonObject setup()
	{
		JsonObject p = SetupCodec.blank("Boss – test");
		JsonObject item = SetupCodec.item(560, 15000);
		item.addProperty("label", "Death rune");
		JsonArray choices = new JsonArray();
		choices.add("Death rune");
		item.add("choices", choices);
		SetupCodec.setup(p).getAsJsonArray("inv").set(3, item);
		SetupCodec.setup(p).addProperty("notes", "Unicode café 🎣\nKeep this note.");
		SetupCodec.rebuildLayout(p);
		return p;
	}

	private static void rejected(Runnable r)
	{
		try
		{
			r.run();
			fail("Invalid export text accepted");
		}
		catch (IllegalArgumentException expected)
		{
			assertNotNull(expected.getMessage());
		}
	}

	private static String gzip(byte[] data) throws Exception
	{
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try (GZIPOutputStream g = new GZIPOutputStream(out))
		{
			g.write(data);
		}
		return SetupExportText.PREFIX + Base64.getEncoder().encodeToString(out.toByteArray());
	}

	@Test
	public void prettyInventoryChangesOnlyWhitespaceAndKeepsPlainPluginJson()
	{
		JsonObject p = setup();
		String normal = codec.inventory(p), pretty = codec.inventory(p, true);
		assertFalse(normal.contains("\n"));
		assertTrue(pretty.contains("\n"));
		assertEquals(codec.parse(normal), codec.parse(pretty));
		assertFalse(codec.parse(pretty).getAsJsonObject().has("loadoutStudio"));
		assertEquals(1, codec.importText(pretty).size());
		assertEquals(p, setup());
	}

	@Test
	public void compressedNativeRoundTripRetainsLabelsChoicesUnicodeAndLayout()
	{
		JsonObject p = setup();
		String compressed = codec.studio(p, true, true);
		assertTrue(compressed.startsWith(SetupExportText.PREFIX));
		assertFalse(compressed.contains("\n"));
		JsonObject restored = codec.importText(compressed).get(0);
		assertEquals(1, restored.remove("loadoutStudio").getAsInt());
		assertEquals(p, restored);
		assertEquals(codec.studio(p, false, true), compressed);
	}

	@Test
	public void nativePrettyMarkerDoesNotLeakIntoInventoryExports()
	{
		String pretty = codec.studio(setup(), true, false);
		assertTrue(pretty.contains("\n"));
		JsonObject p = codec.importText(pretty).get(0);
		assertEquals(1, p.get("loadoutStudio").getAsInt());
		JsonObject external = codec.parse(codec.inventory(p, true)).getAsJsonObject();
		assertFalse(external.has("loadoutStudio"));
		assertFalse(SetupCodec.setup(external).getAsJsonArray("inv").get(3).getAsJsonObject().has("choices"));
	}

	@Test
	public void brokenBase64GzipTruncationAndVersionsAreRejected()
	{
		rejected(() -> codec.importText("loadoutstudio:gz2:abc"));
		rejected(() -> codec.importText(SetupExportText.PREFIX + "%%%"));
		rejected(() -> codec.importText(SetupExportText.PREFIX + "e30="));
		String text = codec.studio(setup(), false, true);
		rejected(() -> codec.importText(text.substring(0, text.length() - 12)));
		JsonObject future = setup();
		future.addProperty("loadoutStudio", 2);
		rejected(() -> codec.importText(RuneLiteAPI.GSON.toJson(future)));
		future.addProperty("loadoutStudio", "1");
		rejected(() -> codec.importText(RuneLiteAPI.GSON.toJson(future)));
	}

	@Test
	public void compressedInputStillPassesExistingSchemaAndDepthChecks()
	{
		JsonObject bad = setup();
		SetupCodec.setup(bad).addProperty("fb", "true");
		rejected(() -> codec.importText(SetupExportText.compress(RuneLiteAPI.GSON.toJson(bad))));
		rejected(() -> codec.importText(SetupExportText.compress("[".repeat(49) + "]".repeat(49))));
	}

	@Test
	public void expandedLimitAndInvalidUtf8AreRejected() throws Exception
	{
		String bomb = gzip(new byte[SetupCodec.MAX_TEXT + 1]);
		rejected(() -> codec.importText(bomb));
		String invalid = gzip(new byte[]{(byte) 0xC3, 0x28});
		rejected(() -> codec.importText(invalid));
		rejected(() -> SetupExportText.unpack(" ".repeat(SetupCodec.MAX_TEXT + 1)));
	}
	private static class Host extends PanelTest.FakeHost
	{
		String copied;
		@Override
		public void copyText(String text)
		{
			copied = text;
		}
	}

	@Test
	public void mobileTagPreservesLayoutDuplicatesAndUsesBankIds()
	{
		JsonObject data = setup();
		SetupCodec.setup(data).getAsJsonArray("eq").set(1, SetupCodec.item(13342, 1));
		JsonArray layout = new JsonArray();
		for (int id : new int[]{199, 201, 203, 205, -1, 3051, -1, 19662, 3049, 209})
			layout.add(id);
		data.add("layout", layout);
		assertEquals("1,10,199,0,0,201,1,0,203,2,0,205,3,0,3051,5,0,19662,7,0,3049,0,1,209,1,1,13280,2,1,560,3,1",
				codec.mobileBank(data, id -> id == 13342 ? 13280 : id));

		layout.set(4, new JsonPrimitive(199));
		layout.set(6, new JsonPrimitive(13280));
		JsonObject before = data.deepCopy();
		assertEquals("1,11,199,0,0,201,1,0,203,2,0,205,3,0,199,4,0,3051,5,0,13280,6,0,19662,7,0,3049,0,1,209,1,1,560,2,1",
				codec.mobileBank(data, id -> id == 13342 ? 13280 : id));
		assertEquals(before, data);
		rejected(() -> codec.mobileBank(SetupCodec.blank("Empty"), id -> id));
		rejected(() -> codec.mobileBank(data, id -> 0));
	}

	@Test
	public void mobileTagCopiesExactlyThePreviewAfterAQuantityError() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			try
			{
				JsonObject data = setup();
				SetupCodec.setup(data).getAsJsonArray("inv").get(3).getAsJsonObject().add("q", JsonNull.INSTANCE);
				panel.newDraft(data);
				click(panel, "setupExport");
				JButton copy = (JButton) OwnedGearPanelTest.find(panel, "Copy code");
				assertFalse(copy.isEnabled());
				format(panel).setSelectedItem("Bank Tag (OSRS Mobile)");
				assertEquals("1,1,560,7,0", output(panel));
				assertTrue(copy.isEnabled());
				assertFalse(OwnedGearPanelTest.find(panel, "exportFeedback").isVisible());
				assertFalse(check(panel, "exportPrettyPrint").isEnabled());
				click(panel, "Copy code");
				assertEquals(output(panel), host.copied);
			}
			finally
			{
				panel.dispose();
			}
		});
	}
	private static JCheckBox check(StudioPanel p, String name)
	{
		return (JCheckBox) OwnedGearPanelTest.find(p, name);
	}

	@Test
	public void nativeExportKeepsAmmoQuantitiesAndComparisonRules() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			StudioPanel panel = new StudioPanel(new Host()
			{
				@Override
				public LoadoutStudioConfig settings()
				{
					return new LoadoutStudioConfig()
					{
						@Override
						public boolean ignoreAmmoQuantities()
						{
							return true;
						}
					};
				}
			}, RuneLiteAPI.GSON);
			JsonObject data = setup();
			JsonObject arrows = SetupCodec.item(11212, 100);
			arrows.addProperty("sc", "Standard");
			SetupCodec.setup(data).getAsJsonArray("eq").set(13, arrows);
			SetupCodec.rebuildLayout(data);
			panel.newDraft(data);
			click(panel, "setupExport");
			format(panel).setSelectedItem("Loadout Studio JSON");
			JsonObject exported = codec.parse(output(panel)).getAsJsonObject();
			assertEquals(arrows, SetupCodec.setup(exported).getAsJsonArray("eq").get(13));
			panel.dispose();
		});
	}

	@Test
	public void changingCharacterClearsTheMobileExport() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			try
			{
				panel.newDraft(setup());
				click(panel, "setupExport");
				format(panel).setSelectedItem("Bank Tag (OSRS Mobile)");
				JLabel title = (JLabel) OwnedGearPanelTest.find(panel, "exportTitle");
				JButton copy = (JButton) OwnedGearPanelTest.find(panel, "Copy code");
				assertFalse(title.getText().isEmpty());
				assertTrue(copy.isEnabled());

				host.scope = "character-two";
				panel.reloadScope();
				assertEquals("", title.getText());
				assertNull(title.getToolTipText());
				assertEquals("", output(panel));
				assertFalse(copy.isEnabled());
			}
			finally
			{
				panel.dispose();
			}
		});
	}

	private static JComboBox<?> format(StudioPanel p)
	{
		return (JComboBox<?>) OwnedGearPanelTest.find(p, "exportFormat");
	}

	private static String output(StudioPanel p)
	{
		return ((JTextArea) OwnedGearPanelTest.find(p, "exportCode")).getText();
	}

	private static void click(StudioPanel p, String name)
	{
		OwnedGearPanelTest.click(p, name);
	}

	@Test
	public void missingQuantityNamesItsSlotAndDoesNotBlockBankTags() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			JsonObject draft = setup();
			SetupCodec.setup(draft).getAsJsonArray("inv").get(3).getAsJsonObject().add("q", JsonNull.INSTANCE);
			panel.newDraft(draft);
			click(panel, "setupExport");
			JTextArea feedback = (JTextArea) OwnedGearPanelTest.find(panel, "exportFeedback");
			JTextArea status = (JTextArea) OwnedGearPanelTest.find(panel, "studioStatus");
			JButton copy = (JButton) OwnedGearPanelTest.find(panel, "Copy code");
			for (int jsonFormat : new int[]{0, 3})
			{
				format(panel).setSelectedIndex(jsonFormat);
				assertTrue(feedback.getText(), feedback.getText().contains("Inventory slot 4 (Death rune)"));
				assertFalse(copy.isEnabled());
				assertTrue(OwnedGearPanelTest.find(panel, "Review in Builder").isVisible());
				format(panel).setSelectedIndex(jsonFormat == 0 ? 1 : 2);
				assertFalse(feedback.isVisible());
				assertFalse(OwnedGearPanelTest.find(panel, "Review in Builder").isVisible());
				assertEquals("", status.getText());
				assertTrue(output(panel).startsWith(jsonFormat == 0 ? "banktags," : "banktaglayoutsplugin:"));
				assertTrue(copy.isEnabled());
			}
			panel.dispose();
		});
	}

	@Test
	public void inventoryAndNativeCopyUseExactlyTheVisibleSelectedFormatting() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host h = new Host();
			StudioPanel p = new StudioPanel(h, RuneLiteAPI.GSON);
			p.open(new SetupLibrary.Entry(setup()));
			click(p, "setupExport");
			JCheckBox compress = check(p, "exportCompress"), pretty = check(p, "exportPrettyPrint");
			assertFalse(compress.isEnabled());
			assertTrue(pretty.isEnabled());
			pretty.doClick();
			assertTrue(output(p).contains("\n"));
			click(p, "Copy code");
			assertEquals(output(p), h.copied);
			assertFalse(h.copied.startsWith(SetupExportText.PREFIX));
			format(p).setSelectedIndex(3);
			assertTrue(compress.isEnabled());
			compress.doClick();
			assertFalse(pretty.isEnabled());
			assertTrue(output(p).startsWith(SetupExportText.PREFIX));
			click(p, "Copy code");
			assertEquals(output(p), h.copied);
			assertEquals("Boss – test", SetupCodec.name(codec.importText(h.copied).get(0)));
			compress.doClick();
			assertTrue(pretty.isEnabled());
			assertTrue(output(p).contains("\n"));
			p.dispose();
		});
	}

	@Test
	public void bankFormatsIgnoreRememberedJsonOptionsAndCopyNativeTagText() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host h = new Host();
			StudioPanel p = new StudioPanel(h, RuneLiteAPI.GSON);
			JsonObject data = setup();
			p.open(new SetupLibrary.Entry(data));
			click(p, "setupExport");
			format(p).setSelectedIndex(3);
			check(p, "exportCompress").doClick();
			for (int i : new int[]{1, 2})
			{
				format(p).setSelectedIndex(i);
				assertFalse(check(p, "exportCompress").isEnabled());
				assertFalse(check(p, "exportPrettyPrint").isEnabled());
				click(p, "Copy code");
				assertEquals(codec.bank(data, i == 2), h.copied);
				assertEquals(output(p), h.copied);
			}
			format(p).setSelectedIndex(0);
			assertTrue(check(p, "exportPrettyPrint").isEnabled());
			assertFalse(output(p).startsWith(SetupExportText.PREFIX));
			p.dispose();
		});
	}

	@Test
	public void optionsFitNarrowSidebarAndDefaultExternalOutputIsUnchanged() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			for (int width : new int[]{220, 260})
			{
				Host h = new Host();
				StudioPanel p = new StudioPanel(h, RuneLiteAPI.GSON);
				p.open(new SetupLibrary.Entry(setup()));
				p.setSize(width, 900);
				click(p, "setupExport");
				OwnedGearPanelTest.layout(p);
				OwnedGearPanelTest.layout(p);
				assertEquals(codec.inventory(setup()), output(p));
				for (String name : new String[]{"exportCompress", "exportPrettyPrint"})
				{
					JCheckBox b = check(p, name);
					assertTrue(b.getWidth() > 65);
					assertTrue(b.getX() + b.getWidth() <= b.getParent().getWidth());
				}
				p.dispose();
			}
		});
	}
}

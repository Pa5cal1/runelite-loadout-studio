/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import static org.junit.Assert.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import javax.swing.SwingUtilities;
import net.runelite.http.api.RuneLiteAPI;
import org.junit.Test;

public class WikiConversionRegressionTest
{
	private static final class Host extends PanelTest.FakeHost
	{
		final ItemCatalogue catalogue = new ItemCatalogue();
		@Override
		public StudioPanel.ItemInfo defaultItem(String name)
		{
			return catalogue.firstExact(name);
		}
	}

	private static List<JsonObject> parse(String text)
	{
		return new WikiParser().parse(text, "Boss/Strategies", "fixture");
	}

	private static JsonObject setup(JsonObject preset)
	{
		return SetupCodec.setup(preset);
	}

	private static JsonElement slot(JsonObject preset, String container, int index)
	{
		return setup(preset).getAsJsonArray(container).get(index);
	}

	private static String label(JsonObject preset, String container, int index)
	{
		return slot(preset, container, index).getAsJsonObject().get("label").getAsString();
	}

	private static List<String> choices(JsonObject preset, String container, int index)
	{
		List<String> result = new ArrayList<>();
		for (JsonElement choice : slot(preset, container, index).getAsJsonObject().getAsJsonArray("choices"))
			result.add(choice.getAsString());
		return result;
	}

	private static String notes(JsonObject preset)
	{
		return setup(preset).get("notes").getAsString();
	}

	private static boolean nullQuantity(JsonElement item)
	{
		return item.getAsJsonObject().has("q") && item.getAsJsonObject().get("q").isJsonNull();
	}

	private static JsonObject open(Host host, JsonObject preset) throws Exception
	{
		JsonObject[] result = new JsonObject[1];
		SwingUtilities.invokeAndWait(() ->
		{
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			panel.openWikiPreset(preset);
			result[0] = host.selectedBankSetup;
			panel.dispose();
		});
		return result[0];
	}

	@Test
	public void twoHandedWeaponClearsTheShieldWhenTheDraftOpens() throws Exception
	{
		Host host = new Host();
		host.catalogue.add(1, "Scythe of vitur", false, -1, -1, 3, true, true, true);
		host.catalogue.add(2, "Avernic defender", false, -1, -1, 5, true, true, false);
		host.catalogue.add(3, "Torva full helm", false, -1, -1, 0, true, true, false);
		assertTrue(host.catalogue.firstExact("Scythe of vitur").twoHanded);
		assertFalse(host.catalogue.firstExact("Avernic defender").twoHanded);
		JsonObject preset = parse(
				"{{Equipment|head=Torva full helm|weapon=Scythe of vitur|shield=Avernic defender}}{{Inventory|1=Shark}}")
				.get(0);
		JsonObject opened = open(host, preset);
		assertEquals(1, SetupCodec.id(slot(opened, "eq", 3)));
		assertTrue(slot(opened, "eq", 5).isJsonNull());
		assertTrue(notes(opened).contains("Avernic defender"));
	}

	@Test
	public void oneHandedWeaponKeepsTheShield() throws Exception
	{
		Host host = new Host();
		host.catalogue.add(1, "Abyssal whip", false, -1, -1, 3, true, true, false);
		host.catalogue.add(2, "Avernic defender", false, -1, -1, 5, true, true, false);
		JsonObject opened = open(host,
				parse("{{Equipment|weapon=Abyssal whip|shield=Avernic defender}}{{Inventory|1=Shark}}").get(0));
		assertEquals(2, SetupCodec.id(slot(opened, "eq", 5)));
	}

	/** Weapon ranks stay first; 2h ranks follow as further weapon choices. Special weapons become a Notes line. */
	@Test
	public void recommendedTwoHandedAndSpecialParametersAreRead()
	{
		JsonObject preset = parse("{{Recommended equipment|style=Ranged\n|head1 = {{plink|Masori mask (f)}}\n"
				+ "|2h1 = {{plink|Twisted bow}}\n|2h2 = {{plink|Bow of faerdhinen}}\n|weapon1 = {{plink|Toxic blowpipe}}\n"
				+ "|shield1 = {{plink|Twisted buckler}}\n|special1 = {{plink|Zaryte crossbow}}\n"
				+ "|special2 = {{plink|Dragon claws}}\n|ammo1 = {{plink|Dragon arrow}}\n}}").get(0);
		assertEquals(List.of("Toxic blowpipe", "Twisted bow", "Bow of faerdhinen"), choices(preset, "eq", 3));
		assertEquals("Toxic blowpipe", label(preset, "eq", 3));
		assertTrue(notes(preset).contains("Special attack: Zaryte crossbow / Dragon claws"));
		for (JsonElement item : setup(preset).getAsJsonArray("inv"))
			assertTrue(item.isJsonNull());

		JsonObject twoHandedOnly = parse(
				"{{Recommended equipment|style=Melee|2h1={{plink|Scythe of vitur}}|shield1={{plink|Avernic defender}}}}")
				.get(0);
		assertEquals("Scythe of vitur", label(twoHandedOnly, "eq", 3));
	}

	@Test
	public void twoHandedRecommendationClearsShieldWhenOpened() throws Exception
	{
		Host host = new Host();
		host.catalogue.add(1, "Scythe of vitur", false, -1, -1, 3, true, true, true);
		host.catalogue.add(2, "Avernic defender", false, -1, -1, 5, true, true, false);
		JsonObject opened = open(host, parse(
				"{{Recommended equipment|style=Melee|2h1={{plink|Scythe of vitur}}|shield1={{plink|Avernic defender}}}}")
				.get(0));
		assertEquals(1, SetupCodec.id(slot(opened, "eq", 3)));
		assertTrue(slot(opened, "eq", 5).isJsonNull());
	}

	@Test
	public void presetNamesComeFromTheirOwnHeading()
	{
		List<JsonObject> presets = parse("==Melee==\n{{Equipment|head=Torva full helm|weapon=Abyssal whip}}\n"
				+ "{{Inventory|1=Shark}}\n==Ranged==\n{{Equipment|head=Masori mask (f)|weapon=Toxic blowpipe}}\n"
				+ "{{Inventory|1=Anglerfish}}\n==Magic==\n{{Equipment|head=Ancestral hat|weapon=Tumeken's shadow}}\n"
				+ "{{Inventory|1=Manta ray}}\n==References==\n{{reflist}}\n");
		assertEquals(3, presets.size());
		assertEquals("Melee", WikiParser.variant(presets.get(0)));
		assertEquals("Ranged", WikiParser.variant(presets.get(1)));
		assertEquals("Magic", WikiParser.variant(presets.get(2)));
	}

	@Test
	public void commentsReferencesNowikiAndPreAreNotContent()
	{
		List<JsonObject> presets = parse("<!-- Old setup\n{{Equipment|head=Bandos helmet|weapon=Abyssal whip}}\n"
				+ "{{Inventory|1=Lobster}}\n-->\n<nowiki>{{Inventory|1=Lobster}}</nowiki>\n"
				+ "<pre>{{Equipment|head=Bandos helmet}}</pre>\n"
				+ "{{Equipment|head=Torva full helm<ref>Best in slot</ref>|torso=Torva platebody{{efn|Or Bandos}}"
				+ "|legs=Torva platelegs<!-- or bandos -->|ring=[[Ultor ring|Ultor]]|weapon=Scythe of vitur}}\n"
				+ "{{Inventory|1=Shark<ref>{{plink|Manta ray}} also works</ref>|2=Prayer potion(4)<ref name=a/>\\2}}");
		assertEquals(1, presets.size());
		JsonObject preset = presets.get(0);
		assertEquals("Torva full helm", label(preset, "eq", 0));
		assertEquals("Torva platebody", label(preset, "eq", 4));
		assertEquals("Torva platelegs", label(preset, "eq", 7));
		assertEquals("Ultor ring", label(preset, "eq", 12));
		assertEquals("Shark", label(preset, "inv", 0));
		assertEquals("Prayer potion(4)", label(preset, "inv", 1));
		assertEquals(2, SetupCodec.quantity(slot(preset, "inv", 1)));

		List<JsonObject> ranked = parse("{{Recommended equipment|style=Melee\n"
				+ "|weapon1 = {{plink|Abyssal whip}}<ref>{{plink|Dragon scimitar}} if no whip</ref>\n"
				+ "|body1 = {{plink|Bandos chestplate}}<!-- {{plink|Torva platebody}} -->\n"
				+ "|head1 = {{plink|Neitiznot faceguard}}{{refn|{{plink|Serpentine helm}} vs venom}}\n}}\n"
				+ "<!-- {{Recommended equipment|style=Old|head1={{plink|Bandos helmet}}}} -->");
		assertEquals(1, ranked.size());
		assertEquals(List.of("Abyssal whip"), choices(ranked.get(0), "eq", 3));
		assertEquals(List.of("Bandos chestplate"), choices(ranked.get(0), "eq", 4));
		assertEquals(List.of("Neitiznot faceguard"), choices(ranked.get(0), "eq", 0));
		assertEquals("Shark", WikiParser.plain("Shark<ref>{{plink|Manta ray}}</ref>"));
		assertEquals("Shark", WikiParser.itemName("Shark{{efn|Or {{plink|Manta ray}}}}"));
	}

	@Test
	public void nameAndLinkSyntaxKeepsTheInGameName()
	{
		JsonObject preset = parse("{{Equipment|weapon=Dragon dagger(p++);Dragon dagger#Poison++"
				+ "|hands={{plink|Barrows gloves#Normal}}|cape={{plink|Fire cape|txt=Fire}}}}"
				+ "{{Inventory|1=Rune pouch;Rune pouch#Normal|2=Shark; n|3={{plink|Rune pouch#Normal|txt=Pouch}}}}")
				.get(0);
		assertEquals("Dragon dagger(p++)", label(preset, "eq", 3));
		assertEquals("Barrows gloves", label(preset, "eq", 9));
		assertEquals("Fire cape", label(preset, "eq", 1));
		assertEquals("Rune pouch", label(preset, "inv", 0));
		assertEquals("Shark", label(preset, "inv", 1));
		assertEquals("Rune pouch", label(preset, "inv", 2));
	}

	@Test
	public void emptyTrailingTemplateParameterKeepsLaterFields()
	{
		JsonObject preset = parse("{{Equipment|head={{plink|Torva full helm|}}|torso=Torva platebody|legs=Torva platelegs}}\n"
				+ "{{Inventory|1=Shark}}").get(0);
		assertEquals("Torva full helm", label(preset, "eq", 0));
		assertEquals("Torva platebody", label(preset, "eq", 4));
		assertEquals("Torva platelegs", label(preset, "eq", 7));

		List<JsonObject> table = parse("{| class=\"wikitable\"\n! Melee !! Ranged\n|-\n"
				+ "| {{Equipment|head=Torva full helm|}} || {{Equipment|head=Masori mask (f)|}}\n|-\n"
				+ "| {{Inventory|1=Shark}} || {{Inventory|1=Anglerfish}}\n|}");
		assertEquals(2, table.size());
		assertEquals("Melee", WikiParser.variant(table.get(0)));
		assertEquals("Anglerfish", label(table.get(1), "inv", 0));
	}

	@Test
	public void splitOnlyTreatsLineStartTableMarkersAsTables()
	{
		assertEquals(List.of("head={{plink|A|}}", "torso=B"), WikiParser.split("head={{plink|A|}}|torso=B", "|"));
		assertEquals(List.of("x}}", "y"), WikiParser.split("x}}|y", "|"));
		assertEquals(List.of("a\n{|\n|b\n|}", "c"), WikiParser.split("a\n{|\n|b\n|}|c", "|"));
	}

	@Test
	public void stackableItemsWithoutQuantityNeedAQuantity() throws Exception
	{
		JsonObject crossbow = new WikiParser().parse(WikiPageTest.vorkath(), "Vorkath/Strategies", "fixture").get(0);
		Host host = new Host();
		host.catalogue.add(21946, "Diamond dragon bolts (e)", true, -1, -1, 13, true, true, false);
		host.catalogue.add(3144, "Cooked karambwan", false, -1, -1, -1, true, true, false);
		JsonObject opened = open(host, crossbow);
		assertEquals(21946, SetupCodec.id(slot(opened, "inv", 0)));
		assertTrue(nullQuantity(slot(opened, "inv", 0)));
		assertEquals(3144, SetupCodec.id(slot(opened, "inv", 8)));
		assertEquals(1, SetupCodec.quantity(slot(opened, "inv", 8)));
		assertFalse(slot(opened, "inv", 0).getAsJsonObject().has(WikiParser.IMPLICIT_QUANTITY));
		assertFalse(slot(opened, "inv", 8).getAsJsonObject().has(WikiParser.IMPLICIT_QUANTITY));
	}

	@Test
	public void notedAndNonIntegerQuantitiesAreLeftForReview()
	{
		JsonObject preset = parse("{{Equipment|head=Torva full helm}}"
				+ "{{Inventory|1=Divine super combat potion(2);Divine super combat potion#2 dose;n\\20|2=Shark;n\\100"
				+ "|3=Runite ore\\50;n|4=Coins\\1-3|5=Death rune\\1k|6=Shark\\5}}").get(0);
		for (int i = 0; i < 5; i++)
			assertTrue("slot " + i, nullQuantity(slot(preset, "inv", i)));
		assertEquals("Divine super combat potion(2)", label(preset, "inv", 0));
		assertEquals("Runite ore", label(preset, "inv", 2));
		assertEquals(5, SetupCodec.quantity(slot(preset, "inv", 5)));
		assertTrue(notes(preset).contains("Noted on the Wiki: Shark x100"));
		assertTrue(notes(preset).contains("Noted on the Wiki: Runite ore x50"));
	}

	@Test
	public void oneBadQuantityDoesNotAbortThePage()
	{
		JsonObject preset = parse("{{Equipment|head=Torva full helm|ammo=Rune arrow|ammoquantity=0}}\n"
				+ "{{Inventory|1=Death rune\\3,000,000,000|2=Shark\\0|3=Coins\\1,000,000}}").get(0);
		assertTrue(nullQuantity(slot(preset, "eq", 13)));
		assertTrue(nullQuantity(slot(preset, "inv", 0)));
		assertTrue(nullQuantity(slot(preset, "inv", 1)));
		assertEquals(1_000_000, SetupCodec.quantity(slot(preset, "inv", 2)));
	}

	@Test
	public void plusInsideNamesIsNotACombination()
	{
		JsonObject preset = parse("{{Recommended equipment|style=Melee\n"
				+ "|weapon1 = {{plink|Abyssal dagger (p++)}} / {{plink|Dragon dagger (p++)}}\n"
				+ "|weapon2 = Abyssal dagger(p++)\n|cape1 = Dragon dagger(p+)\n"
				+ "|neck1 = {{plink|Amulet of torture}} + {{plink|Amulet of fury}}\n"
				+ "|body1 = Void knight top + Void knight robe\n}}").get(0);
		assertEquals(List.of("Abyssal dagger (p++)", "Dragon dagger (p++)", "Abyssal dagger(p++)"),
				choices(preset, "eq", 3));
		assertEquals(List.of("Dragon dagger(p+)"), choices(preset, "eq", 1));
		assertEquals(List.of("Amulet of torture"), choices(preset, "eq", 2));
		assertEquals(List.of("Void knight top"), choices(preset, "eq", 4));
	}

	@Test
	public void plainLinksUseTheirTargetAndNonItemTemplatesDoNotHideText()
	{
		JsonObject preset = parse("{{Recommended equipment|style=Melee\n"
				+ "|body1 = [[Bandos chestplate|Bandos chest]]\n|body2 = Fighter torso{{efn|Only with Barbarian Assault}}\n"
				+ "|neck1 = [[Amulet of torture]] / [[Amulet of fury#Normal|Fury]]\n}}").get(0);
		assertEquals(List.of("Bandos chestplate", "Fighter torso"), choices(preset, "eq", 4));
		assertEquals(List.of("Amulet of torture", "Amulet of fury"), choices(preset, "eq", 2));
	}

	@Test
	public void wikitableWithRowHeadersKeepsColumnNames()
	{
		List<JsonObject> presets = parse("{| class=\"wikitable\"\n! !! Melee !! Ranged\n|-\n! Equipment\n"
				+ "| {{Equipment|head=Torva full helm}} || {{Equipment|head=Masori mask (f)}}\n|-\n! Inventory\n"
				+ "| {{Inventory|1=Shark}} || {{Inventory|1=Anglerfish}}\n|}");
		assertEquals(2, presets.size());
		assertEquals("Melee", WikiParser.variant(presets.get(0)));
		assertEquals("Torva full helm", label(presets.get(0), "eq", 0));
		assertEquals("Ranged", WikiParser.variant(presets.get(1)));
		assertEquals("Anglerfish", label(presets.get(1), "inv", 0));
	}

	@Test
	public void wikitableColumnWithOnlyEquipmentIsKept()
	{
		List<JsonObject> presets = parse("{| class=\"wikitable\"\n! Melee !! Ranged\n|-\n"
				+ "| {{Equipment|head=Torva full helm}}\n| {{Equipment|head=Masori mask (f)}}\n|-\n"
				+ "| {{Inventory|1=Shark}}\n| \n|}");
		assertEquals(2, presets.size());
		assertEquals("Ranged", WikiParser.variant(presets.get(1)));
		assertEquals("Masori mask (f)", label(presets.get(1), "eq", 0));
	}

	@Test
	public void notApplicableRecommendationLeavesTheSlotEmpty()
	{
		JsonObject preset = parse(
				"{{Recommended equipment|style=Melee|head1={{plink|Torva full helm}}|legs1 = N/A}}").get(0);
		assertTrue(slot(preset, "eq", 7).isJsonNull());
	}

	@Test
	public void secondAmmoGoesToTheBoltPouchWhenThatIsWhereItFits()
	{
		JsonObject pouch = parse("{{Equipment|weapon=Dragon hunter crossbow|ammo=Ruby dragon bolts (e)"
				+ "|ammo2=Diamond dragon bolts (e)}}{{Inventory|1=Bolt pouch|2=Shark}}").get(0);
		assertTrue(slot(pouch, "qv", 0).isJsonNull());
		assertEquals("Diamond dragon bolts (e)", label(pouch, "bp", 0));

		JsonObject boltsNoQuiver = parse("{{Equipment|weapon=Dragon hunter crossbow|ammo=Ruby dragon bolts (e)"
				+ "|ammo2=Diamond dragon bolts (e)}}{{Inventory|1=Shark}}").get(0);
		assertEquals("Diamond dragon bolts (e)", label(boltsNoQuiver, "bp", 0));

		JsonObject quiver = parse("{{Equipment|cape=Dizana's quiver|ammo=Dragon arrow"
				+ "|ammo2=Diamond dragon bolts (e)}}{{Inventory|1=Shark}}").get(0);
		assertEquals("Diamond dragon bolts (e)", label(quiver, "qv", 0));
		assertFalse(setup(quiver).has("bp"));
	}

	@Test
	public void chargedJewelleryDefaultsToTheHighestCharge()
	{
		ItemCatalogue catalogue = new ItemCatalogue();
		for (int charge = 1; charge <= 8; charge++)
			catalogue.add(100 + charge, "Ring of dueling(" + charge + ")", false, -1, -1);
		for (int charge = 1; charge <= 5; charge++)
			catalogue.add(200 + charge, "Burning amulet(" + charge + ")", false, -1, -1);
		catalogue.add(301, "Prayer potion(1)", false, -1, -1);
		catalogue.add(304, "Prayer potion(4)", false, -1, -1);
		assertEquals("Ring of dueling(8)", catalogue.firstExact("Ring of dueling").name);
		assertEquals("Burning amulet(5)", catalogue.firstExact("Burning amulet").name);
		assertEquals("Prayer potion(4)", catalogue.firstExact("Prayer potion").name);
	}

	@Test(timeout = 5000)
	public void largeTabberPagesStopAtThePresetLimitQuickly()
	{
		StringBuilder text = new StringBuilder("<tabber>\n");
		String filler = "x".repeat(600) + "\n";
		for (int i = 0; i < 1800; i++)
			text.append(filler).append("{{Inventory|1=Shark|2=Shark|3=Shark}}\n")
					.append("{{Recommended equipment|style=S|head1={{plink|Torva full helm}}}}\n");
		text.append("|-|\n</tabber>\n");
		try
		{
			parse(text.toString());
			fail("Expected the preset limit");
		}
		catch (IllegalArgumentException expected)
		{
			assertTrue(expected.getMessage().contains("Too many presets"));
		}
	}

	@Test
	public void boltPouchArrayHasFourSlots()
	{
		JsonObject pouch = parse("{{Equipment|ammo=Ruby dragon bolts (e)|ammo2=Diamond dragon bolts (e)}}"
				+ "{{Inventory|1=Bolt pouch}}").get(0);
		JsonArray bp = setup(pouch).getAsJsonArray("bp");
		assertEquals(4, bp.size());
		assertTrue(nullQuantity(bp.get(0)));
	}

	@Test
	public void arrowsAndBoltsWithAWornQuiverStayInTheQuiver()
	{
		JsonObject arrows = parse("{{Equipment|cape=Dizana's quiver|ammo=Ruby dragon bolts (e)"
				+ "|ammo2=Dragon arrow}}{{Inventory|1=Bolt pouch|2=Shark}}").get(0);
		assertEquals("Dragon arrow", label(arrows, "qv", 0));
		JsonObject maxCape = parse("{{Equipment|cape=Dizana's max cape|ammo=Dragon arrow"
				+ "|ammo2=Diamond dragon bolts (e)}}{{Inventory|1=Shark}}").get(0);
		assertEquals("Diamond dragon bolts (e)", label(maxCape, "qv", 0));
	}

	@Test
	public void anchoredAliasesStillResolve()
	{
		assertEquals("Imbued Guthix cape", WikiParser.itemName("{{plink|God capes#Imbuing}}"));
		assertEquals("Imbued Guthix cape", WikiParser.itemName("[[God capes#Imbuing]]"));
		assertEquals("Dragon dagger", WikiParser.itemName("{{plink|Dragon dagger#Poison++}}"));
		assertEquals("Torva full helm", WikiParser.itemName("[[Torva full helm#Repaired|Torva]]"));
	}
}

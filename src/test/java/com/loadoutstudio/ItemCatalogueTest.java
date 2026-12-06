/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import static net.runelite.api.gameval.ItemID.*;
import static org.junit.Assert.*;

import org.junit.Test;

public class ItemCatalogueTest
{
	@Test
	public void wikiAliasesPreserveTheRequestedVariant()
	{
		ItemCatalogue catalogue = new ItemCatalogue();
		catalogue.add(ABYSSAL_DAGGER, "Abyssal dagger", false, -1, -1);
		catalogue.add(ABYSSAL_DAGGER_P__, "Abyssal dagger", false, -1, -1);
		catalogue.add(VIRTUS_TOP_ORNAMENT, "Echo virtus robe top", false, -1, -1);
		catalogue.add(JEWL_RUNERUNNING_BRACELET_5, "Abyssal bracelet", false, -1, -1);
		catalogue.add(_4DOSEDIVINERANGE, "Divine ranging potion(4)", false, -1, -1);
		assertEquals(ABYSSAL_DAGGER_P__, catalogue.firstExact("Abyssal dagger (p++)").id);
		assertNull(catalogue.firstExact("Abyssal dagger (p+)"));
		assertEquals(VIRTUS_TOP_ORNAMENT, catalogue.firstExact("Echo virtus top").id);
		assertEquals(JEWL_RUNERUNNING_BRACELET_5, catalogue.search("Abyssal bracelet(5)").get(0).id);
		assertEquals(_4DOSEDIVINERANGE, catalogue.firstExact("Divine ranging potion (4)").id);
		assertEquals(VIRTUS_TOP, EquipmentVariants.combatBase(VIRTUS_TOP_ORNAMENT));
	}

	@Test
	public void heraldryAndChargeLabelsMatchTheirExactVariants()
	{
		ItemCatalogue catalogue = new ItemCatalogue();
		catalogue.add(POH_HELMET_ARRAV_ADAMANT, "Adamant heraldic helm", false, -1, -1);
		catalogue.add(POH_HELMET_ASGARNIA_ADAMANT, "Adamant heraldic helm", false, -1, -1);
		catalogue.add(POH_SHIELD_ZAMORAK_RUNE, "Rune kiteshield", false, -1, -1);
		catalogue.add(_4DOSEDIVINERANGE, "Divine ranging potion(4)", false, -1, -1);
		assertEquals(POH_HELMET_ASGARNIA_ADAMANT,
				catalogue.firstExact("Adamant heraldic helm (Asgarnia)").id);
		assertNull(catalogue.firstExact("Adamant heraldic helm (Dragon)"));
		assertEquals(POH_SHIELD_ZAMORAK_RUNE, catalogue.search("Rune kiteshield (Zamorak)").get(0).id);
		assertEquals(_4DOSEDIVINERANGE, catalogue.firstExact("Divine ranging potion (4 doses)").id);
	}
	@Test
	public void notedAndPlaceholderCopiesDoNotMakeRealItemAmbiguous()
	{
		ItemCatalogue catalogue = new ItemCatalogue();
		catalogue.add(22978, "Dragon hunter lance", false, -1, -1);
		catalogue.add(22979, "Dragon hunter lance", true, 799, -1);
		catalogue.add(22980, "Dragon hunter lance", false, -1, 14401);
		assertEquals(1, catalogue.size());
		assertEquals(22978, catalogue.exact("dragon hunter lance").id);
		assertEquals(22978, catalogue.search("hunter lance").get(0).id);
	}

	@Test
	public void genuineSameNameVariantsAreNotGuessedAndSearchLimitDoesNotHideAmbiguity()
	{
		ItemCatalogue catalogue = new ItemCatalogue();
		for (int i = 1; i <= 110; i++)
			catalogue.add(i, "Rune pouch", false, -1, -1);
		assertEquals(100, catalogue.search("Rune pouch").size());
		assertNull(catalogue.exact("Rune pouch"));
		assertNull(catalogue.exact("{{Cheap food}}"));
	}

	@Test
	public void sourceMembersNameIsUsableAndInvalidDefinitionsAreExcluded()
	{
		ItemCatalogue catalogue = new ItemCatalogue();
		catalogue.add(26382, "Torva full helm", false, -1, -1);
		catalogue.add(0, "Unsupported zero ID", false, -1, -1);
		catalogue.add(1, "null", false, -1, -1);
		catalogue.add(2, null, false, -1, -1);
		assertEquals(26382, catalogue.exact("Torva full helm").id);
		assertEquals(1, catalogue.size());
	}
}

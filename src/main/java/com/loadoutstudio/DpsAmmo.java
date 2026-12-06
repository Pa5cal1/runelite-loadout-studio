/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import static net.runelite.api.gameval.ItemID.*;

import java.util.function.IntPredicate;
import net.runelite.api.EquipmentInventorySlot;

/** Ammunition the equipped weapon can actually use. */
final class DpsAmmo
{
	private DpsAmmo()
	{
	}

	static boolean appliesToSlot(int[] items, int slot)
	{
		return slot != EquipmentInventorySlot.AMMO.getSlotIdx()
				|| canFire(items[EquipmentInventorySlot.WEAPON.getSlotIdx()], items[slot]);
	}

	enum Applicability
	{
		NOT_REQUIRED, COMPATIBLE, INVALID
	}

	static boolean firesAmmo(int weapon)
	{
		return ammoRule(weapon) != null;
	}

	static boolean canFire(int weapon, int ammo)
	{
		return applicability(weapon, ammo) == Applicability.COMPATIBLE;
	}

	static Applicability applicability(int weapon, int ammo)
	{
		IntPredicate rule = ammoRule(weapon);
		if (rule == null)
			return Applicability.NOT_REQUIRED;
		return ammo > 0 && rule.test(ammo) ? Applicability.COMPATIBLE : Applicability.INVALID;
	}

	private static IntPredicate ammoRule(int weapon)
	{
		switch (EquipmentVariants.combatBase(weapon))
		{
			case CROSSBOW:
			case PHOENIX_CROSSBOW:
			case XBOWS_CROSSBOW_BRONZE:
				return ammo -> within(boltTier(ammo), 1);
			case XBOWS_CROSSBOW_BLURITE:
				return ammo -> within(boltTier(ammo), 2);
			case DTTD_BONE_CROSSBOW:
				return DpsAmmo::boneCrossbowBolt;
			case XBOWS_CROSSBOW_IRON:
				return ammo -> within(boltTier(ammo), 3);
			case XBOWS_CROSSBOW_STEEL:
				return ammo -> within(boltTier(ammo), 4);
			case XBOWS_CROSSBOW_MITHRIL:
				return ammo -> within(boltTier(ammo), 5);
			case XBOWS_CROSSBOW_ADAMANTITE:
				return ammo -> within(boltTier(ammo), 6);
			case XBOWS_CROSSBOW_RUNITE:
			case LEAGUE_3_RUNE_XBOW:
				return ammo -> within(boltTier(ammo), 7);
			case XBOWS_CROSSBOW_DRAGON:
			case BH_XBOWS_CROSSBOW_DRAGON_CORRUPTED:
			case DRAGONHUNTER_XBOW:
			case DRAGONHUNTER_XBOW_KBD:
			case DRAGONHUNTER_XBOW_VORKATH:
			case ACB:
			case ZARYTE_XBOW:
			case KINGS_BARRAGE:
				return ammo -> boltTier(ammo) > 0;
			case SHORTBOW:
			case PAINTED_SHORTBOW:
			case LONGBOW:
			case GOBLINRAID_BOW:
			case RAIN_BOW:
				return ammo -> within(arrowTier(ammo), 1);
			case OAK_SHORTBOW:
			case OAK_LONGBOW:
			case OAK_LONGBOW_SIGNED:
				return ammo -> within(arrowTier(ammo), 2);
			case WILLOW_SHORTBOW:
			case WILLOW_LONGBOW:
			case TRAIL_COMPOSITE_BOW_WILLOW:
				return ammo -> within(arrowTier(ammo), 3);
			case MAPLE_SHORTBOW:
			case MAPLE_LONGBOW:
				return ammo -> within(arrowTier(ammo), 4);
			case YEW_SHORTBOW:
			case YEW_LONGBOW:
			case TRAIL_COMPOSITE_BOW_YEW:
				return ammo -> within(arrowTier(ammo), 5);
			case MAGIC_SHORTBOW:
			case MAGIC_SHORTBOW_I:
			case MAGIC_LONGBOW:
			case TRAIL_COMPOSITE_BOW_MAGIC:
			case DAGANOTH_CAVE_MAGIC_SHORTBOW:
			case RAT_BONE_BOW:
				return ammo -> within(arrowTier(ammo), 6);
			case TWISTED_BOW:
			case DARKBOW:
			case DARKBOW_GREEN:
			case DARKBOW_BLUE:
			case DARKBOW_YELLOW:
			case DARKBOW_WHITE:
			case BH_DARKBOW_IMBUE:
			case DEADMAN_DARKBOW:
			case TRAIL_RANGER_BOW:
			case VENATOR_BOW:
			case VENATOR_BOW_UNCHARGED:
			case SCORCHING_BOW:
			case NATURES_RECURVE:
				return ammo -> arrowTier(ammo) > 0;
			case AIDE_SHORTBOW:
				return ammo -> ammo == AIDE_ARROW;
			case HUNTING_CROSSBOW:
				return ammo -> ammo == HUNTINGBOW_BOLTS || ammo == HUNTINGBOW_BIGBOLTS;
			case HUNTING_CROSSBOW_SUNLIGHT:
				return ammo -> ammo == SUNLIGHT_ANTELOPE_BOLT || ammo == MOONLIGHT_ANTELOPE_BOLT;
			case BARROWS_KARIL_WEAPON:
			case BARROWS_KARIL_WEAPON_100:
			case BARROWS_KARIL_WEAPON_75:
			case BARROWS_KARIL_WEAPON_50:
			case BARROWS_KARIL_WEAPON_25:
				return ammo -> ammo == BARROWS_KARIL_AMMO;
			case LIGHT_BALLISTA:
			case HEAVY_BALLISTA:
			case HEAVY_BALLISTA_ORNAMENT:
				return ammo -> between(ammo, BRONZE_JAVELIN, RUNE_JAVELIN_P)
						|| between(ammo, BRONZE_JAVELIN_P_, RUNE_JAVELIN_P__)
						|| ammo == AMETHYST_JAVELIN || ammo == AMETHYST_JAVELIN_P
						|| ammo == AMETHYST_JAVELIN_P_ || ammo == AMETHYST_JAVELIN_P__
						|| ammo == DRAGON_JAVELIN || ammo == DRAGON_JAVELIN_P
						|| ammo == DRAGON_JAVELIN_P_ || ammo == DRAGON_JAVELIN_P__;
			case MYQ6_BALLISTA:
				return ammo -> ammo == MYQ6_JAVELIN;
			case GREEN_SALAMANDER:
				return ammo -> ammo == SALAMANDER_TAR_GREEN;
			case ORANGE_SALAMANDER:
				return ammo -> ammo == SALAMANDER_TAR_ORANGE;
			case RED_SALAMANDER:
				return ammo -> ammo == SALAMANDER_TAR_RED;
			case BLACK_SALAMANDER:
				return ammo -> ammo == SALAMANDER_TAR_BLACK;
			case MOUNTAIN_SALAMANDER:
				return ammo -> ammo == SALAMANDER_TAR_MOUNTAIN;
			case OGRE_BOW:
				return ammo -> ammo == OGRE_ARROW || between(ammo, ZOGRE_BRUTAL_BRONZE, ZOGRE_BRUTAL_MITHRIL5);
			case ZOGRE_BOW:
				return ammo -> ammo == OGRE_ARROW || between(ammo, ZOGRE_BRUTAL_BRONZE, ZOGRE_BRUTAL_RUNE5);
			case ECLIPSE_ATLATL:
				return ammo -> ammo == ATLATL_DART;
			case ASCENSION_CROSSBOWS:
				return ammo -> ammo == ASCENSION_BOLTS || ammo == ASCENSION_BOLTS_DIAMOND_UNENCHANTED
						|| ammo == ASCENSION_BOLTS_DIAMOND_ENCHANTED || ammo == ASCENSION_BOLTS_ONYX_UNENCHANTED
						|| ammo == ASCENSION_BOLTS_ONYX_ENCHANTED;
			default:
				return null;
		}
	}

	private static int arrowTier(int ammo)
	{
		switch (ammo)
		{
			case BRONZE_ARROW:
			case BRONZE_ARROW_P:
			case BRONZE_ARROW_P_:
			case BRONZE_ARROW_P__:
			case IRON_ARROW:
			case IRON_ARROW_P:
			case IRON_ARROW_P_:
			case IRON_ARROW_P__:
			case UNLITARROW:
			case LITARROW:
			case IRON_UNLITARROW:
			case IRON_LITARROW:
			case SEEKING_BRONZE_ARROW:
			case SEEKING_IRON_ARROW:
				return 1;
			case STEEL_ARROW:
			case STEEL_ARROW_P:
			case STEEL_ARROW_P_:
			case STEEL_ARROW_P__:
			case STEEL_UNLITARROW:
			case STEEL_LITARROW:
			case SEEKING_STEEL_ARROW:
				return 2;
			case MITHRIL_ARROW:
			case MITHRIL_ARROW_P:
			case MITHRIL_ARROW_P_:
			case MITHRIL_ARROW_P__:
			case MITHRIL_UNLITARROW:
			case MITHRIL_LITARROW:
			case SEEKING_MITHRIL_ARROW:
				return 3;
			case ADAMANT_ARROW:
			case ADAMANT_ARROW_P:
			case ADAMANT_ARROW_P_:
			case ADAMANT_ARROW_P__:
			case ADAMANT_UNLITARROW:
			case ADAMANT_LITARROW:
			case SEEKING_ADAMANT_ARROW:
				return 4;
			case RUNE_ARROW:
			case RUNE_ARROW_P:
			case RUNE_ARROW_P_:
			case RUNE_ARROW_P__:
			case RUNE_UNLITARROW:
			case RUNE_LITARROW:
			case SEEKING_RUNE_ARROW:
			case ICE_ARROW:
				return 5;
			case AMETHYST_ARROW:
			case AMETHYST_ARROW_P:
			case AMETHYST_ARROW_P_:
			case AMETHYST_ARROW_P__:
			case AMETHYST_UNLITARROW:
			case AMETHYST_LITARROW:
			case SLAYER_BROAD_ARROWS:
			case SEEKING_AMETHYST_ARROW:
			case SEEKING_SLAYER_BROAD_ARROWS:
				return 6;
			case DRAGON_ARROW:
			case DRAGON_ARROW_P:
			case DRAGON_ARROW_P_:
			case DRAGON_ARROW_P__:
			case DRAGON_UNLITARROW:
			case DRAGON_LITARROW:
			case SEEKING_DRAGON_ARROW:
			case CASTLEWARS_ARROW:
				return 7;
			default:
				return between(ammo, BARBASSAULT_BULLET_ARROW, BARBASSAULT_BARBED_ARROW) ? 1 : 0;
		}
	}

	private static int boltTier(int ammo)
	{
		if (between(ammo, XBOWS_CROSSBOW_BOLTS_BLURITE, XBOWS_CROSSBOW_BOLTS_RUNITE))
			return 2 + ammo - XBOWS_CROSSBOW_BOLTS_BLURITE;
		if (between(ammo, XBOWS_CROSSBOW_BOLTS_BLURITE_POISONED, XBOWS_CROSSBOW_BOLTS_SILVER_POISONED__))
		{
			int tier = (ammo - XBOWS_CROSSBOW_BOLTS_BLURITE_POISONED) % 7;
			return tier == 6 ? 3 : 2 + tier;
		}
		if (ammo == DRAGON_BOLTS || between(ammo, DRAGON_BOLTS_P, DRAGON_BOLTS_P__)
				|| between(ammo, DRAGON_BOLTS_ENCHANTED_OPAL, DRAGON_BOLTS_ENCHANTED_ONYX)
				|| between(ammo, DRAGON_BOLTS_UNENCHANTED_OPAL, DRAGON_BOLTS_UNENCHANTED_ONYX))
			return 8;
		switch (ammo)
		{
			case CASTLEWARS_BOLT:
				return 8;
			case BARBED_BOLT:
			case BOLT:
			case POISON_BOLT:
			case POISON_BOLT_:
			case POISON_BOLT__:
			case OPAL_BOLT:
			case XBOWS_CROSSBOW_BOLTS_BRONZE_TIPPED_OPAL_ENCHANTED:
				return 1;
			case XBOWS_CROSSBOW_BOLTS_BLURITE_TIPPED_JADE:
			case XBOWS_CROSSBOW_BOLTS_BLURITE_TIPPED_JADE_ENCHANTED:
				return 2;
			case XBOWS_CROSSBOW_BOLTS_SILVER:
			case PEARL_BOLT:
			case XBOWS_CROSSBOW_BOLTS_IRON_TIPPED_PEARL_ENCHANTED:
				return 3;
			case XBOWS_CROSSBOW_BOLTS_STEEL_TIPPED_REDTOPAZ:
			case XBOWS_CROSSBOW_BOLTS_STEEL_TIPPED_REDTOPAZ_ENCHANTED:
				return 4;
			case XBOWS_CROSSBOW_BOLTS_MITHRIL_TIPPED_SAPPHIRE:
			case XBOWS_CROSSBOW_BOLTS_MITHRIL_TIPPED_EMERALD:
			case XBOWS_CROSSBOW_BOLTS_MITHRIL_TIPPED_SAPPHIRE_ENCHANTED:
			case XBOWS_CROSSBOW_BOLTS_MITHRIL_TIPPED_EMERALD_ENCHANTED:
				return 5;
			case XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_RUBY:
			case XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_DIAMOND:
			case XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_RUBY_ENCHANTED:
			case XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_DIAMOND_ENCHANTED:
				return 6;
			case SLAYER_BROAD_BOLT:
			case SLAYER_BROAD_BOLT_AMETHYST:
			case XBOWS_CROSSBOW_BOLTS_RUNITE_TIPPED_DRAGONSTONE:
			case XBOWS_CROSSBOW_BOLTS_RUNITE_TIPPED_ONYX:
			case XBOWS_CROSSBOW_BOLTS_RUNITE_TIPPED_DRAGONSTONE_ENCHANTED:
			case XBOWS_CROSSBOW_BOLTS_RUNITE_TIPPED_ONYX_ENCHANTED:
				return 7;
			default:
				return 0;
		}
	}

	private static boolean boneCrossbowBolt(int ammo)
	{
		switch (ammo)
		{
			case DTTD_BONE_CROSSBOW_BOLT:
			case BOLT:
			case POISON_BOLT:
			case POISON_BOLT_:
			case POISON_BOLT__:
			case XBOWS_CROSSBOW_BOLTS_BLURITE:
			case XBOWS_CROSSBOW_BOLTS_IRON:
			case XBOWS_CROSSBOW_BOLTS_BLURITE_POISONED:
			case XBOWS_CROSSBOW_BOLTS_BLURITE_POISONED_:
			case XBOWS_CROSSBOW_BOLTS_BLURITE_POISONED__:
			case XBOWS_CROSSBOW_BOLTS_IRON_POISONED:
			case XBOWS_CROSSBOW_BOLTS_IRON_POISONED_:
			case XBOWS_CROSSBOW_BOLTS_IRON_POISONED__:
				return true;
			default:
				return false;
		}
	}

	private static boolean within(int tier, int maximum)
	{
		return tier > 0 && tier <= maximum;
	}

	private static boolean between(int id, int first, int last)
	{
		return id >= first && id <= last;
	}
}

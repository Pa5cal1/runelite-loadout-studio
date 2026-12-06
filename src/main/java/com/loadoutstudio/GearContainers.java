/*
BSD 2-Clause License

Copyright (c) 2019, dillydill123
All rights reserved.

Redistribution and use in source and binary forms, with or without
modification, are permitted provided that the following conditions are met:

1. Redistributions of source code must retain the above copyright notice, this
   list of conditions and the following disclaimer.

2. Redistributions in binary form must reproduce the above copyright notice,
   this list of conditions and the following disclaimer in the documentation
   and/or other materials provided with the distribution.

THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.

*/
/* SPDX-License-Identifier: BSD-2-Clause */
/* Bolt type mapping from Inventory Setups (dillydill123), BSD-2-Clause.
 * Copyright (c) 2019, dillydill123. Full notice: inventory-setups-LICENSE.txt. */
package com.loadoutstudio;
import com.google.gson.*;
import net.runelite.api.Client;
import net.runelite.api.gameval.DBTableID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
/** Local game-cache metadata only; no dependency on another hub plugin. */
final class GearContainers
{
	static final int[] BOLT_TYPES = {VarbitID.XBOWS_POUCH_SLOT1, VarbitID.XBOWS_POUCH_SLOT2, VarbitID.XBOWS_POUCH_SLOT3,
			VarbitID.XBOWS_POUCH_SLOT4};
	static final int[] BOLT_AMOUNTS = {VarbitID.XBOWS_POUCH_NUM1, VarbitID.XBOWS_POUCH_NUM2, VarbitID.XBOWS_POUCH_NUM3,
			VarbitID.XBOWS_POUCH_NUM4};
	private static final int[] BOLTS = {-1, ItemID.BOLT, ItemID.XBOWS_CROSSBOW_BOLTS_BLURITE,
			ItemID.XBOWS_CROSSBOW_BOLTS_IRON, ItemID.XBOWS_CROSSBOW_BOLTS_STEEL, ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL,
			ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE, ItemID.XBOWS_CROSSBOW_BOLTS_RUNITE,
			ItemID.XBOWS_CROSSBOW_BOLTS_SILVER, ItemID.POISON_BOLT, ItemID.XBOWS_CROSSBOW_BOLTS_BLURITE_POISONED,
			ItemID.XBOWS_CROSSBOW_BOLTS_IRON_POISONED, ItemID.XBOWS_CROSSBOW_BOLTS_STEEL_POISONED,
			ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL_POISONED, ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_POISONED,
			ItemID.XBOWS_CROSSBOW_BOLTS_RUNITE_POISONED, ItemID.XBOWS_CROSSBOW_BOLTS_SILVER_POISONED,
			ItemID.POISON_BOLT_, ItemID.XBOWS_CROSSBOW_BOLTS_BLURITE_POISONED_,
			ItemID.XBOWS_CROSSBOW_BOLTS_IRON_POISONED_, ItemID.XBOWS_CROSSBOW_BOLTS_STEEL_POISONED_,
			ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL_POISONED_, ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_POISONED_,
			ItemID.XBOWS_CROSSBOW_BOLTS_RUNITE_POISONED_, ItemID.XBOWS_CROSSBOW_BOLTS_SILVER_POISONED_,
			ItemID.POISON_BOLT__, ItemID.XBOWS_CROSSBOW_BOLTS_BLURITE_POISONED__,
			ItemID.XBOWS_CROSSBOW_BOLTS_IRON_POISONED__, ItemID.XBOWS_CROSSBOW_BOLTS_STEEL_POISONED__,
			ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL_POISONED__, ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_POISONED__,
			ItemID.XBOWS_CROSSBOW_BOLTS_RUNITE_POISONED__, ItemID.XBOWS_CROSSBOW_BOLTS_SILVER_POISONED__,
			ItemID.OPAL_BOLT, ItemID.XBOWS_CROSSBOW_BOLTS_BLURITE_TIPPED_JADE, ItemID.PEARL_BOLT,
			ItemID.XBOWS_CROSSBOW_BOLTS_STEEL_TIPPED_REDTOPAZ, ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL_TIPPED_SAPPHIRE,
			ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL_TIPPED_EMERALD, ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_RUBY,
			ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_DIAMOND,
			ItemID.XBOWS_CROSSBOW_BOLTS_RUNITE_TIPPED_DRAGONSTONE, ItemID.XBOWS_CROSSBOW_BOLTS_RUNITE_TIPPED_ONYX,
			ItemID.XBOWS_CROSSBOW_BOLTS_BRONZE_TIPPED_OPAL_ENCHANTED,
			ItemID.XBOWS_CROSSBOW_BOLTS_BLURITE_TIPPED_JADE_ENCHANTED,
			ItemID.XBOWS_CROSSBOW_BOLTS_IRON_TIPPED_PEARL_ENCHANTED,
			ItemID.XBOWS_CROSSBOW_BOLTS_STEEL_TIPPED_REDTOPAZ_ENCHANTED,
			ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL_TIPPED_SAPPHIRE_ENCHANTED,
			ItemID.XBOWS_CROSSBOW_BOLTS_MITHRIL_TIPPED_EMERALD_ENCHANTED,
			ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_RUBY_ENCHANTED,
			ItemID.XBOWS_CROSSBOW_BOLTS_ADAMANTITE_TIPPED_DIAMOND_ENCHANTED,
			ItemID.XBOWS_CROSSBOW_BOLTS_RUNITE_TIPPED_DRAGONSTONE_ENCHANTED,
			ItemID.XBOWS_CROSSBOW_BOLTS_RUNITE_TIPPED_ONYX_ENCHANTED, ItemID.XBOWS_GRAPPLE_TIP_BOLT_MITHRIL_ROPE,
			ItemID.BARBED_BOLT, ItemID.DTTD_BONE_CROSSBOW_BOLT, ItemID.SLAYER_BROAD_BOLT,
			ItemID.SLAYER_BROAD_BOLT_AMETHYST, ItemID.DRAGON_BOLTS, ItemID.DRAGON_BOLTS_P, ItemID.DRAGON_BOLTS_P_,
			ItemID.DRAGON_BOLTS_P__, ItemID.DRAGON_BOLTS_UNENCHANTED_OPAL, ItemID.DRAGON_BOLTS_UNENCHANTED_JADE,
			ItemID.DRAGON_BOLTS_UNENCHANTED_PEARL, ItemID.DRAGON_BOLTS_UNENCHANTED_TOPAZ,
			ItemID.DRAGON_BOLTS_UNENCHANTED_SAPPHIRE, ItemID.DRAGON_BOLTS_UNENCHANTED_EMERALD,
			ItemID.DRAGON_BOLTS_UNENCHANTED_RUBY, ItemID.DRAGON_BOLTS_UNENCHANTED_DIAMOND,
			ItemID.DRAGON_BOLTS_UNENCHANTED_DRAGONSTONE, ItemID.DRAGON_BOLTS_UNENCHANTED_ONYX,
			ItemID.DRAGON_BOLTS_ENCHANTED_OPAL, ItemID.DRAGON_BOLTS_ENCHANTED_JADE, ItemID.DRAGON_BOLTS_ENCHANTED_PEARL,
			ItemID.DRAGON_BOLTS_ENCHANTED_TOPAZ, ItemID.DRAGON_BOLTS_ENCHANTED_SAPPHIRE,
			ItemID.DRAGON_BOLTS_ENCHANTED_EMERALD, ItemID.DRAGON_BOLTS_ENCHANTED_RUBY,
			ItemID.DRAGON_BOLTS_ENCHANTED_DIAMOND, ItemID.DRAGON_BOLTS_ENCHANTED_DRAGONSTONE,
			ItemID.DRAGON_BOLTS_ENCHANTED_ONYX, ItemID.BARROWS_KARIL_AMMO};
	static boolean isBoltVarbit(int bit)
	{
		for (int id : BOLT_TYPES)
			if (id == bit)
				return true;
		for (int id : BOLT_AMOUNTS)
			if (id == bit)
				return true;
		return false;
	}

	static int[] trackedVarbits()
	{
		int[] core = {VarbitID.SPELLBOOK, VarbitID.COMBAT_WEAPON_CATEGORY, VarbitID.AUTOCAST_DEFMODE,
				VarbitID.RUNE_POUCH_TYPE_1, VarbitID.RUNE_POUCH_TYPE_2, VarbitID.RUNE_POUCH_TYPE_3,
				VarbitID.RUNE_POUCH_TYPE_4, VarbitID.RUNE_POUCH_QUANTITY_1, VarbitID.RUNE_POUCH_QUANTITY_2,
				VarbitID.RUNE_POUCH_QUANTITY_3, VarbitID.RUNE_POUCH_QUANTITY_4};
		int[] all = java.util.Arrays.copyOf(core, core.length + 8);
		System.arraycopy(BOLT_TYPES, 0, all, core.length, 4);
		System.arraycopy(BOLT_AMOUNTS, 0, all, core.length + 4, 4);
		return all;
	}

	static int boltId(int type)
	{
		return type > 0 && type < BOLTS.length ? BOLTS[type] : -1;
	}

	static void capture(Client client, JsonObject setup)
	{
		boolean pouch = false;
		for (JsonElement e : setup.getAsJsonArray("inv"))
			if (SetupCodec.id(e) == ItemID.XBOWS_BOLT_POUCH)
				pouch = true;
		if (pouch)
		{
			JsonArray contents = SetupCodec.empty(4);
			for (int i = 0; i < 4; i++)
			{
				int id = boltId(client.getVarbitValue(BOLT_TYPES[i])), amount = client.getVarbitValue(BOLT_AMOUNTS[i]);
				if (id > 0 && amount > 0)
					contents.set(i, SetupCodec.item(id, amount));
			}
			setup.add("bp", contents);
		}
		String option = attackOption(client);
		if (!option.isEmpty())
			setup.addProperty("ao", option);
	}

	static boolean isDizanasQuiver(String name)
	{
		String lower = name.toLowerCase(java.util.Locale.ROOT);
		return lower.contains("dizana") && (lower.contains("quiver") || lower.contains("max cape"));
	}

	static String attackOption(Client client)
	{
		int mode = client.getVarpValue(VarPlayerID.COM_MODE);
		if (mode == 4)
			return client.getVarbitValue(VarbitID.AUTOCAST_DEFMODE) == 1 ? "D. Cast" : "Cast";
		return combatModeField(client, mode, 1);
	}

	static DpsAttackMode dpsAttackMode(Client client)
	{
		int mode = client.getVarpValue(VarPlayerID.COM_MODE);
		if (mode == 4)
			return new DpsAttackMode(CombatEstimate.Style.MAGIC, CombatEstimate.Stance.CAST, null);
		return DpsAttackMode.fromTooltip(combatModeField(client, mode, 2));
	}

	private static String combatModeField(Client client, int mode, int field)
	{
		int category = client.getVarbitValue(VarbitID.COMBAT_WEAPON_CATEGORY);
		// This cache table maps weapon categories to their combat-mode buttons.
		try
		{
			for (int row : client.getDBTableRows(DBTableID.CombatInterfaceWeaponCategory.ID))
			{
				Object[] kind = client.getDBTableField(row, DBTableID.CombatInterfaceWeaponCategory.COL_ID, 0);
				if (kind.length == 0 || !kind[0].equals(category))
					continue;
				Object[] modes = client.getDBTableField(row, DBTableID.CombatInterfaceWeaponCategory.COL_BUTTON, 0),
						values = client.getDBTableField(row, DBTableID.CombatInterfaceWeaponCategory.COL_BUTTON, field);
				for (int i = 0; i < Math.min(modes.length, values.length); i++)
					if (modes[i].equals(mode))
						return String.valueOf(values[i]);
			}
		}
		catch (RuntimeException ex)
		{
			return "";
		}
		return "";
	}
}

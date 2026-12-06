/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;
import static org.junit.Assert.*;
import static net.runelite.api.gameval.ItemID.*;

import com.google.gson.*;
import org.junit.Test;
public class ReviewRound4Test
{
	@Test
	public void layoutsAcceptANullBoltPouch()
	{
		JsonObject portable = SetupCodec.blank("Old setup");
		SetupCodec.setup(portable).add("bp", JsonNull.INSTANCE);
		SetupCodec.setup(portable).add("rp", JsonNull.INSTANCE);
		SetupCodec.setup(portable).getAsJsonArray("inv").set(0, SetupCodec.item(SHARK, 1));
		for (BankLayouts.Mode mode : BankLayouts.Mode.values())
			assertNotNull(BankLayouts.generate(portable, mode, false));
		SetupCodec.rebuildLayout(portable);
	}

	@Test
	public void savedAttackOptionsFollowTheWeapon()
	{
		assertEquals(CombatEstimate.Style.RANGED, DpsAttackMode.fromOption("Accurate", BOW_OF_FAERDHINEN).style);
		assertEquals(CombatEstimate.Style.RANGED, DpsAttackMode.fromOption("Longrange", RUNE_DART).style);
		assertNull(DpsAttackMode.fromOption("Slash", XBOWS_CROSSBOW_DRAGON));
		assertNull(DpsAttackMode.fromOption("Rapid", TOTS_CHARGED));
		assertNull(DpsAttackMode.fromOption("Cast", TOTS_CHARGED));
		assertNull(DpsAttackMode.fromOption("Rapid", -1));
		assertEquals(CombatEstimate.Style.MAGIC, DpsAttackMode.fromOption("Accurate", TOTS_CHARGED).style);
		assertEquals(CombatEstimate.Style.SLASH, DpsAttackMode.fromOption("Slash", ABYSSAL_WHIP).style);
	}
}

/* SPDX-License-Identifier: BSD-2-Clause
 * Copyright (c) 2026, Pa5cal1
 */
package com.loadoutstudio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.security.MessageDigest;
import org.junit.Test;

public class AutomaticItemExclusionsTest
{
	@Test
	public void bundledPreferencesPreserveThePreviousCompiledMembership() throws Exception
	{
		MessageDigest digest = MessageDigest.getInstance("SHA-256");
		for (int id = 0; id <= 65535; id++)
			digest.update((byte) ((AutomaticItemExclusions.contains(id) ? 1 : 0)
					| (AutomaticItemExclusions.avoidDefault(id) ? 2 : 0)));
		StringBuilder hash = new StringBuilder();
		for (byte value : digest.digest())
			hash.append(String.format("%02x", value));
		assertEquals("c8b4d5b021964d55c5eaaf1dca66a7a3c5b03dbeddf891b54d709f16f5f69031", hash.toString());
		assertFalse(AutomaticItemExclusions.contains(-1));
		assertFalse(AutomaticItemExclusions.avoidDefault(-1));
		assertFalse(AutomaticItemExclusions.contains(Integer.MAX_VALUE));
		assertFalse(AutomaticItemExclusions.avoidDefault(Integer.MAX_VALUE));
	}
}

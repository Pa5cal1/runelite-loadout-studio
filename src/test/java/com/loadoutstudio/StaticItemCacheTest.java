/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class StaticItemCacheTest
{
	@Test
	public void resolvesEachItemOnceAndEvictsTheLeastRecentlyUsed()
	{
		List<Integer> loads = new ArrayList<>();
		StaticItemCache<String> cache = new StaticItemCache<>(2, id ->
		{
			loads.add(id);
			return "item " + id;
		});
		assertEquals("item 1", cache.get(1));
		assertEquals("item 2", cache.get(2));
		assertEquals("item 1", cache.get(1));
		assertEquals(List.of(1, 2), loads);
		cache.get(3);
		cache.get(1);
		cache.get(2);
		assertEquals(List.of(1, 2, 3, 2), loads);
		cache.clear();
		cache.get(1);
		assertEquals(List.of(1, 2, 3, 2, 1), loads);
	}
}

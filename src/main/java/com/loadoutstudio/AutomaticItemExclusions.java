/* SPDX-License-Identifier: BSD-2-Clause
 * Copyright (c) 2019, dillydill123 <https://github.com/dillydill123>
 * Exclusion data adapted from InventorySetupsChatboxItemSearchFilter at
 * 16f2c0a319672c2e19738276a17de63aea7216fa.
 * Redistribution conditions: bundled inventory-setups-LICENSE.txt.
 */
package com.loadoutstudio;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Automatic preference data, not an item-validity or manual-selection rule. */
final class AutomaticItemExclusions
{
	private static final Set<Integer> IDS = read("automatic-item-exclusions.txt");
	private static final Set<Integer> NONSTANDARD_DEFAULTS = read("nonstandard-default-items.txt");

	private AutomaticItemExclusions()
	{
	}

	private static Set<Integer> read(String resource)
	{
		try (InputStream input = AutomaticItemExclusions.class.getResourceAsStream(resource))
		{
			if (input == null)
				throw new IllegalStateException("Missing item preferences: " + resource);
			Set<Integer> ids = new HashSet<>();
			try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8)))
			{
				String line;
				while ((line = reader.readLine()) != null)
				{
					line = line.trim();
					if (!line.isEmpty() && !line.startsWith("#"))
						ids.add(Integer.parseInt(line));
				}
			}
			return Collections.unmodifiableSet(ids);
		}
		catch (IOException | NumberFormatException ex)
		{
			throw new IllegalStateException("Unable to read item preferences: " + resource, ex);
		}
	}

	static boolean contains(int id)
	{
		return IDS.contains(id);
	}

	static boolean avoidDefault(int id)
	{
		return NONSTANDARD_DEFAULTS.contains(id);
	}
}

/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

final class SlotPreferences
{
	static final String REQUIRED = "lsRequired";
	static final String PIN = "lsPinnedAlternative";
	static final String EXCLUDE = "lsExcludedAlternatives";

	static boolean required(JsonElement item)
	{
		return item.isJsonObject() && item.getAsJsonObject().has(REQUIRED)
				&& item.getAsJsonObject().get(REQUIRED).getAsBoolean();
	}

	static int pin(JsonObject item)
	{
		return item.has(PIN) ? item.get(PIN).getAsInt() : -1;
	}

	static boolean excluded(JsonObject item, int id)
	{
		if (item.has(EXCLUDE))
			for (JsonElement entry : item.getAsJsonArray(EXCLUDE))
				if (entry.getAsInt() == id)
					return true;
		return false;
	}

	static void exclude(JsonObject item, int id)
	{
		if (!item.has(EXCLUDE))
			item.add(EXCLUDE, new JsonArray());
		JsonArray ids = item.getAsJsonArray(EXCLUDE);
		if (ids.size() >= 40)
			throw new IllegalArgumentException("Reset exclusions before adding more alternatives.");
		if (!excluded(item, id))
			ids.add(id);
		if (pin(item) == id)
			item.remove(PIN);
	}

	static void validate(JsonObject item)
	{
		SetupCodec.validateBoolean(item, REQUIRED, false);
		if (item.has(PIN) && SetupCodec.integer(item.get(PIN)) < 1)
			throw new IllegalArgumentException("Invalid pinned alternative.");
		if (item.has(EXCLUDE))
		{
			if (!item.get(EXCLUDE).isJsonArray() || item.getAsJsonArray(EXCLUDE).size() > 40)
				throw new IllegalArgumentException("Invalid excluded alternatives.");
			for (JsonElement id : item.getAsJsonArray(EXCLUDE))
				if (SetupCodec.integer(id) < 1)
					throw new IllegalArgumentException("Invalid excluded alternative.");
		}
	}
}

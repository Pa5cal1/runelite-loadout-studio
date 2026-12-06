/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import java.util.function.BiConsumer;
import java.util.function.Function;

/** Keys are scoped to a RuneLite settings profile within the current character's configuration. */
final class StudioProfileStorage
{
	private static final String CLEARED = "null";
	private static final String DRAFT = "draft-v1";
	private static final String DRAFT_SEEDED = "draft-v1-seeded";
	private final String profile;
	private final String character;
	private final Function<String, String> read;
	private final BiConsumer<String, String> write;

	StudioProfileStorage(String profile, String character, Function<String, String> read,
			BiConsumer<String, String> write)
	{
		this.profile = profile;
		this.character = character;
		this.read = read;
		this.write = write;
	}

	String scope()
	{
		return profile + ":" + (character == null ? "" : character);
	}

	String read(String key)
	{
		String value = read.apply(profileKey(key));
		boolean seed = value == null;
		if (DRAFT.equals(key) && read.apply(DRAFT_SEEDED) == null)
			write.accept(DRAFT_SEEDED, "true");
		else if (DRAFT.equals(key))
			seed = false;
		if (seed)
		{
			// The character-wide store stays readable for older builds; the Library seeds each profile once, a draft only one profile.
			value = read.apply(key);
			if (value != null)
				write(key, value);
		}
		return CLEARED.equals(value) ? null : value;
	}

	void write(String key, String value)
	{
		// A cleared recovery must not fall through to the legacy snapshot on the next login.
		write.accept(profileKey(key), value == null ? CLEARED : value);
	}

	private String profileKey(String key)
	{
		return key + "-profile-" + profile;
	}
}

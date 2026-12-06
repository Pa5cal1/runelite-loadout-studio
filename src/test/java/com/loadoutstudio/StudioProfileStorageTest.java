/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;

import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

public class StudioProfileStorageTest
{
	@Test
	public void legacyLibrarySeedsEachProfileOnceAndClearedDraftsStayCleared()
	{
		Map<String, String> characterData = new HashMap<>(Map.of("library-v1", "legacy library", "draft-v1", "legacy draft"));
		StudioProfileStorage first = new StudioProfileStorage("10", "character", characterData::get, characterData::put);
		StudioProfileStorage second = new StudioProfileStorage("20", "character", characterData::get, characterData::put);
		assertNotEquals(first.scope(), second.scope());
		assertEquals("legacy library", first.read("library-v1"));
		first.write("library-v1", "first profile");
		assertEquals("legacy library", second.read("library-v1"));
		assertEquals("first profile", first.read("library-v1"));
		second.write("library-v1", null);
		characterData.put("library-v1", "changed by an older build");
		assertNull(second.read("library-v1"));
		assertEquals("legacy draft", first.read("draft-v1"));
		first.write("draft-v1", null);
		assertNull(first.read("draft-v1"));
	}

	@Test
	public void discardedLegacyDraftDoesNotReappearInNewProfiles()
	{
		Map<String, String> characterData = new HashMap<>(Map.of("draft-v1", "legacy draft"));
		StudioProfileStorage first = new StudioProfileStorage("10", "character", characterData::get, characterData::put);
		assertEquals("legacy draft", first.read("draft-v1"));
		first.write("draft-v1", null);
		StudioProfileStorage second = new StudioProfileStorage("20", "character", characterData::get, characterData::put);
		assertNull(second.read("draft-v1"));
		assertEquals("legacy draft", characterData.get("draft-v1"));
	}

	@Test
	public void legacyDraftIsNotSeededIntoAnotherProfileOnceAnyProfileReadItsOwnDraft()
	{
		Map<String, String> characterData = new HashMap<>(Map.of("draft-v1", "legacy draft",
				"draft-v1-profile-10", "own draft"));
		StudioProfileStorage first = new StudioProfileStorage("10", "character", characterData::get, characterData::put);
		assertEquals("own draft", first.read("draft-v1"));
		StudioProfileStorage second = new StudioProfileStorage("20", "character", characterData::get, characterData::put);
		assertNull(second.read("draft-v1"));
	}
}

/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonObject;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.http.api.RuneLiteAPI;
import org.junit.Test;

public class ScopeSwitchTest
{
	private static final class Host extends PanelTest.FakeHost
	{
		final Map<String, String> libraries = new HashMap<>();
		int wikiCancels;
		int wikiRequests;

		@Override
		public String read(String scope)
		{
			return libraries.get(scope);
		}

		@Override
		public void save(String scope, String text)
		{
			super.save(scope, text);
			libraries.put(scope, text);
		}

		@Override
		public Runnable openWikiPage(String url, boolean strategies, boolean refresh,
				BiConsumer<WikiClient.Page, String> callback)
		{
			wikiRequests++;
			return () -> wikiCancels++;
		}
	}

	@Test
	public void logoutAndLoginScreenWorldChangesKeepTheCharacterScope()
	{
		assertNull(LoadoutStudioPlugin.characterSwitch("main", new RuneScapeProfileChanged("main", null)));
		assertNull(LoadoutStudioPlugin.characterSwitch("main", new RuneScapeProfileChanged(null, null)));
		assertNull(LoadoutStudioPlugin.characterSwitch("main", new RuneScapeProfileChanged(null, "main")));
		assertEquals("alt", LoadoutStudioPlugin.characterSwitch("main", new RuneScapeProfileChanged(null, "alt")));
		assertEquals("alt", LoadoutStudioPlugin.characterSwitch("main", new RuneScapeProfileChanged("main", "alt")));
		assertEquals("main", LoadoutStudioPlugin.characterSwitch(null, new RuneScapeProfileChanged(null, "main")));
	}

	@Test
	public void accountSwitchSavesTheDirtyDraftToThePreviousCharacter() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			host.scope = "main";
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			try
			{
				JsonObject setup = SetupCodec.blank("Unsaved raid");
				SetupCodec.setup(setup).getAsJsonArray("inv").set(0, SetupCodec.item(560, 1));
				SetupCodec.rebuildLayout(setup);
				panel.newDraft(setup);
				panel.switchScope(() -> host.scope = "alt");
				SetupLibrary main = SetupLibrary.read(host.read("main"), RuneLiteAPI.GSON);
				assertEquals(1, main.setups.size());
				assertEquals("Unsaved raid", SetupCodec.name(main.setups.get(0).portable));
				assertNull(host.read("alt"));
				assertTrue(panel.autoSaveNow());
			}
			finally
			{
				panel.dispose();
			}
		});
	}

	@Test
	public void reloadingTheScopeCancelsAnInFlightWikiPage() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			try
			{
				OwnedGearPanelTest.click(panel, "nav:Wiki");
				JTextField url = (JTextField) OwnedGearPanelTest.find(panel, "wikiSearch");
				url.setText(WikiClient.articleUrl("Vorkath/Strategies"));
				url.postActionEvent();
				assertEquals(1, host.wikiRequests);
				assertEquals(0, host.wikiCancels);
				host.scope = "alt";
				panel.reloadScope();
				assertEquals(1, host.wikiCancels);
				panel.reloadScope();
				assertFalse(host.wikiCancels > 1);
			}
			finally
			{
				panel.dispose();
			}
		});
	}
}

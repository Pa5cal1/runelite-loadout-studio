/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import static org.junit.Assert.*;

import com.google.gson.JsonObject;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import net.runelite.http.api.RuneLiteAPI;
import okhttp3.*;
import org.junit.Test;

public class WikiQueueAndCacheTest
{
	private static String body(String title, String content)
	{
		return "{\"query\":{\"pages\":[{\"title\":\"" + title + "\",\"ns\":0,\"revisions\":[{\"slots\":{\"main\":{\"content\":\""
				+ content + "\"}}}]}]}}";
	}

	private static String missing(String title)
	{
		return "{\"query\":{\"pages\":[{\"title\":\"" + title + "\",\"missing\":true}]}}";
	}

	private static String pageUrl(String title)
	{
		return "https://oldschool.runescape.wiki/api.php?action=query&redirects=1&prop=revisions&rvprop=content&rvslots=main&format=json&formatversion=2&titles="
				+ URLEncoder.encode(title, StandardCharsets.UTF_8) + "&maxlag=5&maxage=3600&smaxage=3600";
	}

	private static Response reply(Interceptor.Chain chain, int code, String text)
	{
		return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(code)
				.message(code == 200 ? "OK" : "Failed")
				.body(ResponseBody.create(MediaType.parse("application/json"), text)).build();
	}

	private static String requestedTitle(Interceptor.Chain chain)
	{
		return chain.request().url().queryParameter("titles");
	}

	private static CompletableFuture<WikiClient.Page> open(WikiClient client, String title, boolean strategies,
			boolean refresh)
	{
		CompletableFuture<WikiClient.Page> future = new CompletableFuture<>();
		client.fetchPage(WikiClient.articleUrl(title), strategies, refresh, (page, error) ->
		{
			if (error != null)
				future.completeExceptionally(new RuntimeException(error));
			else
				future.complete(page);
		});
		return future;
	}

	private static void drain(WikiClient client) throws Exception
	{
		CompletableFuture<Void> done = new CompletableFuture<>();
		client.suggestLocal("", titles -> done.complete(null));
		done.get(3, TimeUnit.SECONDS);
	}

	private static void shutdown(WikiClient client, OkHttpClient http)
	{
		client.close();
		http.dispatcher().executorService().shutdownNow();
		http.connectionPool().evictAll();
	}

	@Test
	public void diskBudgetKeepsTheNewestPages() throws Exception
	{
		String quotes = "\\\"".repeat(375_000);
		AtomicInteger requests = new AtomicInteger();
		OkHttpClient http = new OkHttpClient.Builder().addInterceptor(chain ->
		{
			requests.incrementAndGet();
			String title = requestedTitle(chain);
			return reply(chain, 200, body(title, quotes));
		}).build();
		PersistentWikiTest.Store store = new PersistentWikiTest.Store();
		WikiClient first = new WikiClient(http, RuneLiteAPI.GSON, 0, store);
		WikiClient second = null;
		try
		{
			for (String title : Arrays.asList("Alpha", "Beta", "Gamma"))
				open(first, title, false, false).get(5, TimeUnit.SECONDS);
			assertEquals(3, requests.get());
			assertTrue(store.data.length() <= 4_000_000);
			first.close();
			second = new WikiClient(http, RuneLiteAPI.GSON, 0, store);
			assertTrue(open(second, "Gamma", false, false).get(5, TimeUnit.SECONDS).cached);
			assertTrue(open(second, "Beta", false, false).get(5, TimeUnit.SECONDS).cached);
			assertEquals(3, requests.get());
			assertFalse(open(second, "Alpha", false, false).get(5, TimeUnit.SECONDS).cached);
			assertEquals(4, requests.get());
		}
		finally
		{
			if (second != null)
				second.close();
			shutdown(first, http);
		}
	}

	@Test
	public void failedStrategiesRefreshKeepsExistingChoices() throws Exception
	{
		AtomicReference<String> strategies = new AtomicReference<>("ok");
		OkHttpClient http = new OkHttpClient.Builder().addInterceptor(chain ->
		{
			String title = requestedTitle(chain);
			if (!title.endsWith("/Strategies"))
				return reply(chain, 200, body(title, "{{Inventory|1=Anglerfish}}"));
			if ("fail".equals(strategies.get()))
				return reply(chain, 500, "{}");
			if ("missing".equals(strategies.get()))
				return reply(chain, 200, missing(title));
			return reply(chain, 200, body(title, "{{Inventory|1=Shark}}"));
		}).build();
		WikiClient wiki = new WikiClient(http, RuneLiteAPI.GSON, 0);
		try
		{
			assertEquals("Vorkath/Strategies", open(wiki, "Vorkath", true, false).get(4, TimeUnit.SECONDS).title);
			strategies.set("fail");
			try
			{
				open(wiki, "Vorkath", true, true).get(4, TimeUnit.SECONDS);
				fail("A failed Strategies refresh must not replace the current choices with the main page.");
			}
			catch (ExecutionException expected)
			{
				assertTrue(expected.getCause().getMessage().contains("Strategies could not be refreshed"));
			}
			strategies.set("missing");
			WikiClient.Page fallback = open(wiki, "Vorkath", true, true).get(4, TimeUnit.SECONDS);
			assertEquals("Vorkath", fallback.title);
			assertTrue(fallback.warning.isEmpty());
		}
		finally
		{
			shutdown(wiki, http);
		}
	}

	@Test
	public void supersededPageSelectionsAreDroppedBeforeSending() throws Exception
	{
		CompletableFuture<Void> entered = new CompletableFuture<>(), release = new CompletableFuture<>();
		List<String> sent = Collections.synchronizedList(new ArrayList<>());
		OkHttpClient http = new OkHttpClient.Builder().addInterceptor(chain ->
		{
			String title = requestedTitle(chain);
			sent.add(title);
			if ("First".equals(title))
			{
				entered.complete(null);
				try
				{
					release.get(4, TimeUnit.SECONDS);
				}
				catch (Exception error)
				{
					throw new java.io.IOException(error);
				}
			}
			return reply(chain, 200, body(title, "{{Inventory|1=Shark}}"));
		}).build();
		WikiClient wiki = new WikiClient(http, RuneLiteAPI.GSON, 0);
		try
		{
			CompletableFuture<WikiClient.Page> first = open(wiki, "First", false, false);
			entered.get(3, TimeUnit.SECONDS);
			AtomicInteger supersededCallbacks = new AtomicInteger();
			List<Runnable> cancels = new ArrayList<>();
			for (int i = 1; i <= 10; i++)
				cancels.add(wiki.fetchPage(WikiClient.articleUrl("Page " + i), false, false,
						(page, error) -> supersededCallbacks.incrementAndGet()));
			cancels.add(wiki.fetchPage(WikiClient.articleUrl("Shared"), false, false,
					(page, error) -> supersededCallbacks.incrementAndGet()));
			CompletableFuture<WikiClient.Page> shared = open(wiki, "Shared", false, false);
			drain(wiki);
			for (Runnable cancel : cancels)
				cancel.run();
			drain(wiki);
			CompletableFuture<WikiClient.Page> chosen = open(wiki, "Chosen", false, false);
			drain(wiki);
			release.complete(null);
			assertEquals("First", first.get(4, TimeUnit.SECONDS).title);
			assertEquals("Shared", shared.get(4, TimeUnit.SECONDS).title);
			assertEquals("Chosen", chosen.get(4, TimeUnit.SECONDS).title);
			assertEquals(Arrays.asList("First", "Shared", "Chosen"), sent);
			assertEquals(0, supersededCallbacks.get());
		}
		finally
		{
			release.complete(null);
			shutdown(wiki, http);
		}
	}

	@Test
	public void localSuggestionsFollowLoadedAddedAndEvictedEntries() throws Exception
	{
		long now = System.currentTimeMillis();
		StringBuilder data = new StringBuilder("LOADOUT-WIKI-CACHE-1\n");
		for (int i = 1; i <= 64; i++)
		{
			String title = String.format("Boss%03d", i);
			JsonObject entry = new JsonObject();
			entry.addProperty("url", pageUrl(title));
			entry.addProperty("text", body(title, "{{Inventory|1=Shark}}"));
			entry.addProperty("fetched", now - 1000);
			entry.addProperty("until", now + 3_600_000);
			data.append(RuneLiteAPI.GSON.toJson(entry)).append('\n');
		}
		PersistentWikiTest.Store store = new PersistentWikiTest.Store();
		store.data = data.toString();
		AtomicInteger requests = new AtomicInteger();
		OkHttpClient http = new OkHttpClient.Builder().addInterceptor(chain ->
		{
			requests.incrementAndGet();
			return reply(chain, 200, body(requestedTitle(chain), "{{Inventory|1=Shark}}"));
		}).build();
		WikiClient wiki = new WikiClient(http, RuneLiteAPI.GSON, 0, store);
		try
		{
			assertEquals(Collections.singletonList("Boss001"), suggestions(wiki, "boss001"));
			assertEquals(10, suggestions(wiki, "boss0").size());
			assertEquals("Newcomer", open(wiki, "Newcomer", false, false).get(4, TimeUnit.SECONDS).title);
			assertEquals(Collections.singletonList("Newcomer"), suggestions(wiki, "newcomer"));
			assertTrue(suggestions(wiki, "boss001").isEmpty());
			assertEquals(Collections.singletonList("Boss002"), suggestions(wiki, "boss002"));
			assertEquals(1, requests.get());
		}
		finally
		{
			shutdown(wiki, http);
		}
	}

	private static List<String> suggestions(WikiClient wiki, String query) throws Exception
	{
		CompletableFuture<List<String>> result = new CompletableFuture<>();
		wiki.suggestLocal(query, result::complete);
		return result.get(3, TimeUnit.SECONDS);
	}

	@Test
	public void retryAfterCooldownOutlivesTheClient() throws Exception
	{
		AtomicInteger requests = new AtomicInteger();
		OkHttpClient http = new OkHttpClient.Builder().addInterceptor(chain ->
		{
			requests.incrementAndGet();
			return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(429).message("Busy")
					.header("Retry-After", "120").body(ResponseBody.create(MediaType.parse("text/plain"), "busy"))
					.build();
		}).build();
		WikiClient.Limits limits = new WikiClient.Limits();
		WikiClient first = new WikiClient(http, RuneLiteAPI.GSON, 0, null, () -> 0, limits);
		WikiClient second = null;
		try
		{
			CompletableFuture<String> busy = new CompletableFuture<>(), paused = new CompletableFuture<>();
			first.search("Vorkath", (titles, error) -> busy.complete(error));
			assertNotNull(busy.get(3, TimeUnit.SECONDS));
			first.close();
			second = new WikiClient(http, RuneLiteAPI.GSON, 0, null, () -> 0, limits);
			second.search("Zulrah", (titles, error) -> paused.complete(error));
			assertTrue(paused.get(3, TimeUnit.SECONDS).contains("paused"));
			assertEquals(1, requests.get());
		}
		finally
		{
			if (second != null)
				second.close();
			shutdown(first, http);
		}
	}
}

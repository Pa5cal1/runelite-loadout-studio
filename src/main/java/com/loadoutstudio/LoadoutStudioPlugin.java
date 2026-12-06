/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.inject.Provides;
import java.awt.image.BufferedImage;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntPredicate;
import java.util.stream.Collectors;
import javax.inject.Inject;
import javax.inject.Provider;
import javax.swing.ImageIcon;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.EnumID;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemComposition;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.NPC;
import net.runelite.api.NPCComposition;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.MenuOpened;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.NpcDespawned;
import net.runelite.api.events.ScriptCallbackEvent;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.vars.InputType;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetUtil;
import net.runelite.client.RuneLiteProperties;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.PluginChanged;
import net.runelite.client.events.ProfileChanged;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStats;
import net.runelite.client.game.chatbox.ChatboxInput;
import net.runelite.client.game.chatbox.ChatboxItemSearch;
import net.runelite.client.game.chatbox.ChatboxPanelManager;
import net.runelite.client.game.chatbox.ChatboxTextInput;
import net.runelite.client.input.KeyManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.plugins.bank.BankSearch;
import net.runelite.client.plugins.banktags.BankTagsPlugin;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.tooltip.Tooltip;
import net.runelite.client.ui.overlay.tooltip.TooltipManager;
import net.runelite.client.util.HotkeyListener;
import net.runelite.client.util.LinkBrowser;
import net.runelite.client.util.Text;
import okhttp3.OkHttpClient;

@PluginDescriptor(
		name = "Loadout Studio",
		description = "Create and organise gear loadouts with Wiki presets and owned alternatives",
		tags = {"inventory", "setup", "bank", "loadout", "wiki"},
		internalName = "loadout-studio")

public class LoadoutStudioPlugin extends Plugin implements StudioPanel.Host
{
	@Inject
	private Client client;
	@Inject
	private ClientThread clientThread;
	@Inject
	private ClientToolbar toolbar;
	@Inject
	private ItemManager itemManager;
	@Inject
	private KeyManager keyManager;
	@Inject
	private LoadoutStudioConfig config;
	private HotkeyListener filterHotkey;
	private volatile List<StudioPanel.BankSection> bankSections = Collections.emptyList();
	@Inject
	private Provider<ChatboxItemSearch> chatboxSearch;
	@Inject
	private ChatboxPanelManager chatbox;
	private ChatboxInput ownedChatbox;
	@Inject
	private ConfigManager configManager;
	@Inject
	private Gson gson;
	@Inject
	private OkHttpClient http;
	@Inject
	private PluginManager pluginManager;
	@Inject
	private BankSearch bankSearch;
	private BankBuildRefresh bankBuildRefresh;
	private IndependentBankView independentBank;
	private StudioPotionStorage potionStorage;
	@Inject
	private OverlayManager overlayManager;
	@Inject
	private TooltipManager tooltipManager;
	private BankPlaceholderOverlay placeholderOverlay;
	private volatile DpsOverlay dpsOverlay;
	private NPC measuredNpc;
	private DpsNpc measuredTarget;
	private DpsKillMeasurement killMeasurement;
	private IntPredicate activeBankMatches = id -> false;
	private volatile BiConsumer<Map<Integer, Integer>, Map<Integer, Integer>> bankObserver;

	private volatile StudioBankFilter bankFilter;
	private final String ownedBankTag = "loadoutstudio_" + UUID.randomUUID().toString().replace("-", "");
	private volatile Consumer<JsonArray> layoutObserver;
	private volatile Consumer<JsonObject> gearObserver;
	private volatile boolean gearDirty;
	private volatile JsonObject lastGear;
	private volatile long gearEpoch;
	private final Set<Integer> gearVarps = new HashSet<>();
	private final Map<Integer, Integer> observedBank = new LinkedHashMap<>();
	private long bankObservedAt;
	private final AtomicLong importRevision = new AtomicLong();
	private final AtomicLong bankRevision = new AtomicLong();
	private NavigationButton navigation;
	private volatile StudioPanel panel;
	private volatile String scopeCharacter;
	private volatile String requestedCharacter;
	private final StudioDiagnostics diagnostics = new StudioDiagnostics();
	private WikiClient wiki;
	private final WikiClient.Limits wikiLimits = new WikiClient.Limits();
	private ExecutorService importWorker;
	private volatile boolean active;
	private boolean indexing;
	private final List<DpsNpc> dpsNpcIndex = new ArrayList<>();
	private boolean indexingNpcs;
	private boolean npcsIndexed;
	private volatile int npcIndexRevision;
	private final AtomicLong npcSearch = new AtomicLong();
	private int nextItem;
	private final ItemCatalogue catalogue = new ItemCatalogue();
	private final StaticItemCache<Integer> bankStockIds = new StaticItemCache<>(4096,
			id -> itemManager.getItemComposition(id).getPlaceholderTemplateId() == -1 ? itemManager.canonicalize(id) : -1);
	private final StaticItemCache<StudioPanel.ItemInfo> ownedItemInfo = new StaticItemCache<>(4096, id ->
	{
		ItemComposition item = itemManager.getItemComposition(id);
		ItemStats stats = equipmentStats(id);
		return new StudioPanel.ItemInfo(id, item.getMembersName(), item.isStackable(),
				stats != null && stats.getEquipment() != null ? stats.getEquipment().getSlot() : -1, null);
	});
	@Provides
	LoadoutStudioConfig provideConfig(ConfigManager manager)
	{
		return manager.getConfig(LoadoutStudioConfig.class);
	}

	@Override
	public LoadoutStudioConfig settings()
	{
		return config;
	}

	@Override
	public StudioDiagnostics diagnostics()
	{
		return diagnostics;
	}

	@Override
	public String diagnosticRuneLiteVersion()
	{
		return RuneLiteProperties.getVersion();
	}

	@Override
	public void openIssuePage()
	{
		LinkBrowser.browse(StudioDiagnostics.ISSUE_URL);
	}

	@Override
	public void openItemWiki(String name)
	{
		LinkBrowser.browse("https://oldschool.runescape.wiki/w/Special:Search?search="
				+ URLEncoder.encode(name, StandardCharsets.UTF_8));
	}

	@Override
	public void libraryOrder(LoadoutStudioConfig.LibraryOrder order)
	{
		configManager.setConfiguration(LoadoutStudioConfig.GROUP, "libraryOrder", order);
	}

	@Override
	protected void startUp()
	{
		active = true;
		scopeCharacter = configManager.getRSProfileKey();
		requestedCharacter = scopeCharacter;
		migrateInfoboxMode();
		diagnostics.clear();
		diagnostics.enabled(config.localDiagnostics());
		wiki = new WikiClient(http, gson, 2000, new WikiCacheFile(this::getPluginDirectory), config::wikiFreshDays,
				wikiLimits);
		wiki.diagnostics(diagnostics);
		potionStorage = new StudioPotionStorage(client, itemManager);
		independentBank = new IndependentBankView(client, clientThread, bankSearch::layoutBank,
				id ->
				{
					StudioBankFilter filter = bankFilter;
					return filter == null ? itemManager.canonicalize(id) : filter.layoutItemId(id);
				});
		independentBank.potions(potionStorage);
		independentBank.onChanged(this::localBankLayoutChanged);
		independentBank.onFailure(error ->
		{
			diagnostics.failure(StudioDiagnostics.Operation.BANK_LAYOUT, error, 0);
			StudioBankFilter filter = bankFilter;
			if (filter != null)
			{
				try
				{
					filter.pause();
				}
				catch (RuntimeException | AssertionError pauseError)
				{
					diagnostics.failure(StudioDiagnostics.Operation.BANK_FILTER, pauseError, 0);
				}
			}
			reportBankStatus(
					"Bank layout failed and was paused. If the Bank view did not reset, close and reopen it.");
		});
		placeholderOverlay = new BankPlaceholderOverlay(client, independentBank, itemManager);
		overlayManager.add(placeholderOverlay);
		dpsOverlay = new DpsOverlay(() ->
		{
			if (!active || !config.dpsInfobox() || client.getGameState() != GameState.LOGGED_IN)
				return false;
			Widget bank = client.getWidget(InterfaceID.Bankmain.ITEMS);
			return bank == null || bank.isHidden();
		}, id -> itemManager.getImage(id, 1, false), config, client::getMouseCanvasPosition,
				text -> tooltipManager.add(new Tooltip(text)));
		overlayManager.add(dpsOverlay);
		bankBuildRefresh = new BankBuildRefresh(task -> clientThread.invokeAtTickEnd(task),
				this::refreshAfterBankBuild);
		filterHotkey = new HotkeyListener(config::filterHotkey)
		{
			@Override
			public void hotkeyPressed()
			{
				clientThread.invoke(() ->
				{
					Widget bank = client.getWidget(InterfaceID.Bankmain.ITEMS);
					if (!active || bank == null || bank.isHidden())
						return;
					String owner = recoveryOwner();
					SwingUtilities.invokeLater(() ->
					{
						if (active && panel != null && owner.equals(recoveryOwner()))
							panel.toggleBankFilter();
					});
				});
			}
		};
		keyManager.registerKeyListener(filterHotkey);
		importWorker = Executors.newSingleThreadExecutor(r ->
		{
			Thread t = new Thread(r, "loadout-local-import");
			t.setDaemon(true);
			return t;
		});
		bankFilter = new StudioBankFilter(new StudioBankFilter.Gateway()
		{
			public boolean bankOpen()
			{
				Widget w = client.getWidget(InterfaceID.Bankmain.ITEMS);
				return client.getGameState() == GameState.LOGGED_IN && w != null && !w.isHidden()
						&& w.getChildren() != null && w.getChildren().length > 0;
			}

			public String competingTag()
			{
				BankTagsPlugin tags = coreBankTags();
				return tags == null ? null : tags.getActiveTag();
			}

			public boolean respectOtherFilters()
			{
				return config.respectOtherBankFilters();
			}

			public void pauseOwnedView()
			{
				if (independentBank.active())
					independentBank.clear();
			}

			public int capacity()
			{
				Widget w = client.getWidget(InterfaceID.Bankmain.ITEMS);
				return w == null || w.getChildren() == null ? 0 : w.getChildren().length;
			}

			public String activeTag()
			{
				return independentBank.active()
						? ownedTag()
						: coreBankTags() == null ? null : coreBankTags().getActiveTag();
			}

			public int[] currentLayout()
			{
				return independentBank.showing() ? independentBank.layout() : null;
			}

			public int canonicalize(int id)
			{
				return itemManager.canonicalize(id);
			}

			public int variation(int id)
			{
				return SetupVariationMapping.fuzzy(id);
			}

			public void register(String tag, IntPredicate matches)
			{
				activeBankMatches = matches;
			}

			public void open(String tag, int[] layout)
			{
				BankTagsPlugin tags = coreBankTags();
				if (tags != null && tags.getActiveTag() != null)
					tags.closeBankTag();
				independentBank.select(layout, activeBankMatches);
			}

			public void title(String title)
			{
				Widget widget = client.getWidget(InterfaceID.Bankmain.TITLE);
				if (widget != null && !title.equals(widget.getText()))
					widget.setText(title);
			}

			public void close()
			{
				independentBank.clear();
			}

			public void unregister(String tag)
			{
				activeBankMatches = id -> false;
			}

			public void discardLayout(String tag)
			{
			}
		}, ownedBankTag);
		SwingUtilities.invokeLater(() ->
		{
			if (!active)
				return;
			panel = new StudioPanel(this, gson);
			navigation = NavigationButton.builder().tooltip("Loadout Studio").icon(icon()).panel(panel).priority(7)
					.build();
			toolbar.addNavigation(navigation);
		});
		clientThread.invokeLater(() ->
		{
			indexItems();
			if (client.getGameState() == GameState.LOGGED_IN)
				indexGearVarps();
		});
		gearDirty = true;
	}

	@Override
	protected void shutDown()
	{
		active = false;
		clientThread.invoke(this::clearDpsMeasurement);
		importRevision.incrementAndGet();
		cancelItemInput();
		if (wiki != null)
			wiki.close();
		if (importWorker != null)
			importWorker.shutdownNow();
		if (placeholderOverlay != null)
			overlayManager.remove(placeholderOverlay);
		placeholderOverlay = null;
		if (dpsOverlay != null)
			overlayManager.remove(dpsOverlay);
		dpsOverlay = null;
		if (filterHotkey != null)
			keyManager.unregisterKeyListener(filterHotkey);
		filterHotkey = null;
		bankSections = Collections.emptyList();
		gearObserver = null;
		layoutObserver = null;
		bankObserver = null;
		lastGear = null;
		clearBankObservation();
		bankRevision.incrementAndGet();
		StudioBankFilter previousFilter = bankFilter;
		bankFilter = null;
		clientThread.invoke(() ->
		{
			if (previousFilter != null)
				previousFilter.clear();
		});
		SwingUtilities.invokeLater(() ->
		{
			if (navigation != null)
				toolbar.removeNavigation(navigation);
			if (panel != null)
				panel.dispose();
			panel = null;
			navigation = null;
		});
		int revision = ++npcIndexRevision;
		// Index batches run on the client thread; reset their state there so a running batch cannot refill it.
		clientThread.invoke(() ->
		{
			bankStockIds.clear();
			ownedItemInfo.clear();
			if (revision != npcIndexRevision)
				return;
			catalogue.clear();
			dpsNpcIndex.clear();
			indexingNpcs = false;
			npcsIndexed = false;
			indexing = false;
			nextItem = 0;
		});
	}

	private String ownedTag()
	{
		return ownedBankTag;
	}

	private BankTagsPlugin coreBankTags()
	{
		for (Plugin plugin : pluginManager.getPlugins())
			if (plugin instanceof BankTagsPlugin && pluginManager.isPluginActive(plugin))
				return (BankTagsPlugin) plugin;
		return null;
	}

	@Override
	public void observeBank(BiConsumer<Map<Integer, Integer>, Map<Integer, Integer>> observer)
	{
		bankObserver = observer;
		if (observer != null)
			clientThread.invoke(() ->
			{
				if (bankObserver == observer)
					publishBankObservation();
			});
	}

	private void localBankLayoutChanged()
	{
		StudioBankFilter filter = bankFilter;
		if (filter == null)
			return;
		JsonArray layout = filter.readChangedLayout();
		Consumer<JsonArray> observer = layoutObserver;
		long revision = bankRevision.get();
		if (layout != null && observer != null)
			SwingUtilities.invokeLater(() ->
			{
				if (active && revision == bankRevision.get())
					observer.accept(layout);
			});
	}

	@Subscribe(
			priority = -2)
	public void onScriptCallbackEvent(ScriptCallbackEvent event)
	{
		if (active && independentBank != null)
			independentBank.callback(event);
	}

	@Subscribe
	public void onPluginChanged(PluginChanged event)
	{
		if (event.getPlugin() instanceof BankTagsPlugin)
			clientThread.invokeAtTickEnd(() ->
			{
				if (active && bankFilter != null)
				{
					applyBankFilter(independentBank.active());
					bankBuildRefresh.request(false);
				}
			});
	}

	private static BufferedImage icon()
	{
		return StudioBrandIcon.navigation();
	}

	@Override
	public void bankSections(List<StudioPanel.BankSection> sections)
	{
		bankSections = List.copyOf(sections);
	}

	@Subscribe
	public void onMenuOpened(MenuOpened event)
	{
		StudioPanel current = panel;
		if (!active || current == null)
			return;
		MenuEntry[] entries = client.getMenu().getMenuEntries();
		if (config.dpsNpcMenu() && entries.length < StudioBankMenu.ROOT_MENU_CAPACITY)
		{
			for (int i = entries.length - 1; i >= 0; i--)
			{
				NPC npc = entries[i].getNpc();
				if (npc != null && npc.getName() != null)
				{
					int npcId = npc.getId();
					String npcName = Text.removeTags(npc.getName());
					// Index 1 keeps the entry just above Cancel instead of in the default Attack position.
					client.getMenu().createMenuEntry(1).setOption("DPS").setTarget(npcName)
							.setType(MenuAction.RUNELITE).onClick(e -> openNpcDps(npc, npcId, npcName));
					break;
				}
			}
		}
		if (!config.bankMenu() && !config.bankLayoutMenu())
			return;
		if (Arrays.stream(entries)
				.anyMatch(e -> e.getType() == MenuAction.RUNELITE
						&& (e.getOption().startsWith(StudioBankMenu.SECTION_PREFIX) || e.getOption().equals("Loadout:"))))
			return;
		if (Arrays.stream(entries).noneMatch(e -> e.getParam1() == InterfaceID.Bankmain.WORNITEMS_BUTTON
				&& e.getType() == MenuAction.CC_OP && e.getIdentifier() == 1))
			return;
		String owner = recoveryOwner(), token = current.bankMenuToken();
		StudioBankMenu.add(client.getMenu(), token != null, independentBank.showing(),
				config.bankLayoutMenu(),
				config.bankMenu() ? bankSections : Collections.emptyList(),
				action -> runBankMenu(owner, token, action), id -> SwingUtilities.invokeLater(() ->
				{
					if (active && panel != null && owner.equals(recoveryOwner()))
						panel.openSaved(id);
				}));
	}

	private void openNpcDps(NPC npc, int npcId, String npcName)
	{
		if (!active || client.getGameState() != GameState.LOGGED_IN)
			return;
		NPCComposition composition = npc.getTransformedComposition();
		if (composition == null)
			composition = npc.getComposition();
		DpsNpc selected = composition == null
				? new DpsNpc(npcId, npcName, npc.getCombatLevel(), 1, DpsTarget.forNpc(npcId))
				: DpsNpc.from(composition);
		DpsAttackMode attackMode = GearContainers.dpsAttackMode(client);
		clearDpsMeasurement();
		boolean measuring = config.dpsInfobox();
		if (measuring)
		{
			measuredNpc = npc;
			measuredTarget = selected;
			killMeasurement = new DpsKillMeasurement();
		}
		dpsResult(null);
		String owner = recoveryOwner();
		JsonObject gear = SetupCodec.blank("Currently worn equipment");
		JsonObject setup = SetupCodec.setup(gear);
		setup.add("eq", wornSnapshot());
		int ammo = client.getVarpValue(VarPlayerID.DIZANAS_QUIVER_TEMP_AMMO);
		int amount = client.getVarpValue(VarPlayerID.DIZANAS_QUIVER_TEMP_AMMO_AMOUNT);
		if (ammo > 0 && amount > 0 && carriesDizanasQuiver(setup.getAsJsonArray("eq"),
				snapshot(client.getItemContainer(InventoryID.INV), 28)))
			setup.getAsJsonArray("qv").set(0, SetupCodec.item(ammo, amount));
		int[] levels = {
			client.getRealSkillLevel(Skill.ATTACK),
			client.getRealSkillLevel(Skill.STRENGTH),
			client.getRealSkillLevel(Skill.RANGED),
			client.getRealSkillLevel(Skill.MAGIC)
		};
		SwingUtilities.invokeLater(() ->
		{
			if (active && panel != null && owner.equals(recoveryOwner()))
			{
				if (navigation != null)
					toolbar.openPanel(navigation);
				panel.openNpcDps(selected, gear, levels, attackMode);
				if (!measuring)
					panel.dpsMeasurementEnded();
			}
		});
	}

	private boolean carriesDizanasQuiver(JsonArray... containers)
	{
		for (JsonArray container : containers)
			for (JsonElement item : container)
				if (SetupCodec.id(item) > 0
						&& GearContainers.isDizanasQuiver(itemManager.getItemComposition(SetupCodec.id(item)).getName()))
					return true;
		return false;
	}

	@Override
	public void dpsNpcs(String query, Consumer<List<DpsNpc>> callback)
	{
		int revision = npcIndexRevision;
		long search = npcSearch.incrementAndGet();
		clientThread.invokeLater(() ->
		{
			// Only the newest search waits for the index; earlier keystrokes are superseded.
			if (!active || revision != npcIndexRevision || search != npcSearch.get())
				return true;
			if (!npcsIndexed && !indexingNpcs && client.getIndexConfig() != null)
			{
				// RuneLite's config archive group for NPC definitions.
				int[] ids = client.getIndexConfig().getFileIds(9);
				if (ids != null && ids.length > 0)
				{
					indexingNpcs = true;
					indexDpsNpcs(ids, revision);
				}
			}
			if (indexingNpcs)
				return false;
			List<DpsNpc> matches = dpsNpcIndex.stream().filter(npc -> npc.matches(query))
					.sorted(Comparator.comparing(npc -> !Integer.toString(npc.id).equals(query)))
					.limit(60).collect(Collectors.toList());
			SwingUtilities.invokeLater(() ->
			{
				if (active && revision == npcIndexRevision)
					callback.accept(matches);
			});
			return true;
		});
	}

	private void indexDpsNpcs(int[] ids, int revision)
	{
		int[] next = {0};
		clientThread.invokeLater(() ->
		{
			if (!active || revision != npcIndexRevision)
				return true;
			int limit = Math.min(next[0] + 200, ids.length);
			for (; next[0] < limit; next[0]++)
			{
				NPCComposition npc = client.getNpcDefinition(ids[next[0]]);
				if (npc != null && npc.getName() != null && !npc.getName().isBlank()
						&& !npc.getName().equalsIgnoreCase("null"))
					dpsNpcIndex.add(DpsNpc.from(npc));
			}
			if (next[0] < ids.length)
				return false;
			dpsNpcIndex.sort(Comparator.comparing((DpsNpc npc) -> npc.name, String.CASE_INSENSITIVE_ORDER)
					.thenComparingInt(npc -> npc.id));
			indexingNpcs = false;
			npcsIndexed = true;
			return true;
		});
	}

	private void clearDpsMeasurement()
	{
		measuredNpc = null;
		measuredTarget = null;
		killMeasurement = null;
		StudioPanel current = panel;
		if (current != null)
			SwingUtilities.invokeLater(current::dpsMeasurementEnded);
	}

	@Subscribe
	public void onHitsplatApplied(HitsplatApplied event)
	{
		if (!active || killMeasurement == null || measuredNpc != event.getActor() || !event.getHitsplat().isMine())
			return;
		DpsOverlay overlay = dpsOverlay;
		if (overlay == null)
			return;
		killMeasurement.hit(client.getTickCount(), event.getHitsplat().getAmount());
		killMeasurement.captureBaseline(overlay.result(), measuredTarget);
	}

	@Subscribe
	public void onActorDeath(ActorDeath event)
	{
		if (active && killMeasurement != null && measuredNpc == event.getActor())
			killMeasurement.end(client.getTickCount());
	}

	@Subscribe
	public void onNpcDespawned(NpcDespawned event)
	{
		if (active && killMeasurement != null && measuredNpc == event.getNpc() && !killMeasurement.ending())
		{
			DpsOverlay.Result baseline = killMeasurement.baseline();
			DpsOverlay overlay = dpsOverlay;
			if (baseline != null && overlay != null)
				overlay.clearMeasured(baseline);
			clearDpsMeasurement();
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		DpsOverlay overlay = dpsOverlay;
		if (!active || killMeasurement == null || overlay == null)
			return;
		if (!config.dpsInfobox())
		{
			DpsOverlay.Result baseline = killMeasurement.baseline();
			if (baseline != null)
				overlay.clearMeasured(baseline);
			clearDpsMeasurement();
			return;
		}
		int tick = client.getTickCount();
		killMeasurement.captureBaseline(overlay.result(), measuredTarget);
		DpsOverlay.Result baseline = killMeasurement.baseline();
		Double actual = killMeasurement.dps(tick);
		if (baseline != null && actual != null)
			overlay.showMeasured(baseline, actual);
		if (killMeasurement.finished(tick))
			clearDpsMeasurement();
	}

	private void runBankMenu(String owner, String token, Consumer<StudioPanel> action)
	{
		SwingUtilities.invokeLater(() ->
		{
			StudioPanel current = panel;
			if (active && current != null && owner.equals(recoveryOwner()) && token.equals(current.bankMenuToken()))
			{
				if (navigation != null)
					toolbar.openPanel(navigation);
				action.accept(current);
			}
		});
	}

	@Override
	public void pauseBankFilter()
	{
		clientThread.invoke(() ->
		{
			StudioBankFilter filter = bankFilter;
			if (active && filter != null)
				filter.pause();
		});
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		if (active && independentBank != null)
		{
			try
			{
				independentBank.rewrite(event);
			}
			catch (RuntimeException | AssertionError error)
			{
				event.consume();
				independentBank.failLayout(error);
			}
		}
		StudioBankFilter filter = bankFilter;
		if (!active || filter == null
				|| WidgetUtil.componentToInterface(event.getParam1()) != InterfaceID.BANKMAIN)
			return;
		String option = event.getMenuEntry().getOption();
		if (option.startsWith("View tab") || option.equals("View tag tab") || option.equals("View all items")
				|| event.getParam1() == InterfaceID.Bankmain.POTIONSTORE_BUTTON)
		{
			String status = option.equals("View all items") ? StudioBankFilter.SHOWING_ALL : StudioBankFilter.PAUSED;
			reportBankStatus(filter.pause(status));
		}
	}

	@Subscribe
	public void onWidgetClosed(WidgetClosed event)
	{
		StudioBankFilter filter = bankFilter;
		if (active && filter != null && event.getGroupId() == InterfaceID.BANKMAIN)
			reportBankStatus(filter.bankClosed());
	}

	@Subscribe
	public void onWidgetLoaded(WidgetLoaded event)
	{
		StudioBankFilter filter = bankFilter;
		if (active && filter != null && event.getGroupId() == InterfaceID.BANKMAIN)
		{
			potionStorage.invalidate();
			filter.bankOpened();
			bankBuildRefresh.request(true);
		}
	}

	@Override
	public void observeGear(Consumer<JsonObject> observer)
	{
		gearObserver = observer;
		gearDirty = true;
	}

	@Override
	public void requestGear()
	{
		clientThread.invoke(() ->
		{
			lastGear = null;
			gearDirty = true;
		});
	}

	private void indexGearVarps()
	{
		gearVarps.clear();
		for (int bit : GearContainers.trackedVarbits())
			gearVarps.add(client.getVarbit(bit).getIndex());
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		if (event.getContainerId() == InventoryID.INV || event.getContainerId() == InventoryID.WORN)
			gearDirty = true;
		if (event.getContainerId() == InventoryID.BANK)
			observeBank();
	}

	@Subscribe
	public void onVarbitChanged(VarbitChanged event)
	{
		if (active && potionStorage != null && potionStorage.changed(event.getVarpId()) && bankBuildRefresh != null)
			bankBuildRefresh.request(false);
		if (gearVarps.contains(event.getVarpId()))
			gearDirty = true;
		if (event.getVarpId() == VarPlayerID.COM_MODE || event.getVarpId() == VarPlayerID.DIZANAS_QUIVER_TEMP_AMMO
				|| event.getVarpId() == VarPlayerID.DIZANAS_QUIVER_TEMP_AMMO_AMOUNT)
			gearDirty = true;
		int bit = event.getVarbitId();
		if (bit == VarbitID.SPELLBOOK || bit == VarbitID.COMBAT_WEAPON_CATEGORY || bit == VarbitID.AUTOCAST_DEFMODE
				|| bit == VarbitID.RUNE_POUCH_TYPE_1 || bit == VarbitID.RUNE_POUCH_TYPE_2
				|| bit == VarbitID.RUNE_POUCH_TYPE_3 || bit == VarbitID.RUNE_POUCH_TYPE_4
				|| bit == VarbitID.RUNE_POUCH_QUANTITY_1 || bit == VarbitID.RUNE_POUCH_QUANTITY_2
				|| bit == VarbitID.RUNE_POUCH_QUANTITY_3 || bit == VarbitID.RUNE_POUCH_QUANTITY_4
				|| GearContainers.isBoltVarbit(bit))
			gearDirty = true;
	}

	@Subscribe
	public void onClientTick(ClientTick event)
	{
		StudioBankFilter filter = bankFilter;
		if (active && independentBank != null && independentBank.showing() && filter != null)
			filter.refreshTitle();
		if (!active || !gearDirty || client.getGameState() != GameState.LOGGED_IN)
			return;
		gearDirty = false;
		String owner = recoveryOwner();
		long epoch = gearEpoch;
		capture(snapshot ->
		{
			if (!active || !owner.equals(recoveryOwner()) || epoch != gearEpoch)
				return;
			if (!snapshot.equals(lastGear))
			{
				lastGear = snapshot.deepCopy();
				if (gearObserver != null)
					gearObserver.accept(snapshot);
			}
		}, error ->
		{
		});
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (active && LoadoutStudioConfig.GROUP.equals(event.getGroup())
				&& (event.getKey().startsWith("dpsBarrel") || event.getKey().equals("dpsDefaultMagicBoost")))
			SwingUtilities.invokeLater(() ->
			{
				if (active && panel != null)
					panel.dpsPreferencesChanged(event.getKey().equals("dpsDefaultMagicBoost"));
			});
		if (active && LoadoutStudioConfig.GROUP.equals(event.getGroup())
				&& event.getKey().equals("respectOtherBankFilters"))
			clientThread.invokeAtTickEnd(() ->
			{
				if (active && bankFilter != null)
					applyBankFilter(false);
			});
		if (active && LoadoutStudioConfig.GROUP.equals(event.getGroup())
				&& LoadoutStudioConfig.isPreferenceKey(event.getKey()))
		{
			SwingUtilities.invokeLater(() ->
			{
				if (active && panel != null)
					panel.preferencesChanged();
			});
			return;
		}
	}

	private void clearBankObservation()
	{
		clientThread.invoke(() ->
		{
			observedBank.clear();
			bankObservedAt = 0;
			if (potionStorage != null)
				potionStorage.clear();
			publishBankObservation();
		});
	}

	private void observeBank()
	{
		Widget widget = client.getWidget(InterfaceID.Bankmain.ITEMS);
		ItemContainer bank = client.getItemContainer(InventoryID.BANK);
		if (client.getGameState() != GameState.LOGGED_IN || widget == null || widget.isHidden() || bank == null)
			return;
		boolean firstObservation = bankObservedAt == 0;
		Map<Integer, Integer> before = new LinkedHashMap<>(observedBank);
		observedBank.clear();
		for (Item item : bank.getItems())
		{
			int id = item.getId() > 0 && item.getQuantity() > 0 ? bankStockIds.get(item.getId()) : -1;
			if (id > 0)
				observedBank.merge(id, item.getQuantity(), (a, b) -> (int) Math.min(Integer.MAX_VALUE, (long) a + b));
		}
		bankObservedAt = System.currentTimeMillis();
		if (firstObservation || !before.equals(observedBank))
			publishBankObservation();
	}

	private void publishBankObservation()
	{
		BiConsumer<Map<Integer, Integer>, Map<Integer, Integer>> observer = bankObserver;
		if (observer != null)
		{
			String owner = recoveryOwner();
			Map<Integer, Integer> snapshot = bankObservedAt == 0 ? null : Map.copyOf(observedBank);
			Map<Integer, Integer> doses = potionStorage == null
					? Map.of() : potionStorage.storedDoses();
			SwingUtilities.invokeLater(() ->
			{
				if (active && owner.equals(recoveryOwner()) && bankObserver == observer)
					observer.accept(snapshot, doses);
			});
		}
	}

	@Override
	public void availableGear(JsonObject expected, Consumer<OwnedGear> success, Consumer<String> error)
	{
		String owner = recoveryOwner();
		clientThread.invoke(() ->
		{
			if (!active || !owner.equals(recoveryOwner()))
				return;
			if (client.getGameState() != GameState.LOGGED_IN)
			{
				SwingUtilities
						.invokeLater(() -> error.accept("Log in and open your Bank to check owned alternatives."));
				return;
			}
			observeBank();
			Map<Integer, Integer> amounts = new LinkedHashMap<>(observedBank);
			if (potionStorage != null)
				potionStorage.counts().forEach((id, count) -> amounts.merge(id, count,
						(a, b) -> (int) Math.min(Integer.MAX_VALUE, (long) a + b)));
			Map<Integer, StudioPanel.ItemInfo> details = new LinkedHashMap<>();
			for (int container : new int[]{InventoryID.INV, InventoryID.WORN})
			{
				ItemContainer items = client.getItemContainer(container);
				if (items != null)
					for (Item item : items.getItems())
						if (item.getId() > 0 && item.getQuantity() > 0)
							amounts.merge(itemManager.canonicalize(item.getId()), item.getQuantity(),
									(a, b) -> (int) Math.min(Integer.MAX_VALUE, (long) a + b));
			}
			addStoredContainerStock(amounts);
			Set<Integer> ids = new LinkedHashSet<>(amounts.keySet());
			for (JsonElement e : BankLayouts.items(expected))
				if (SetupCodec.id(e) > 0)
					ids.add(SetupCodec.id(e));
			for (int id : ids)
				details.put(id, ownedItemInfo.get(id));
			Widget widget = client.getWidget(InterfaceID.Bankmain.ITEMS);
			OwnedGear result = new OwnedGear(amounts, details, bankObservedAt, widget != null && !widget.isHidden());
			SwingUtilities.invokeLater(() ->
			{
				if (active && owner.equals(recoveryOwner()))
					success.accept(result);
			});
		});
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGIN_SCREEN || event.getGameState() == GameState.HOPPING)
		{
			DpsOverlay.Result baseline = killMeasurement == null ? null : killMeasurement.baseline();
			clearDpsMeasurement();
			if (event.getGameState() == GameState.LOGIN_SCREEN)
				dpsResult(null);
			else
			{
				DpsOverlay overlay = dpsOverlay;
				if (baseline != null && overlay != null)
					overlay.clearMeasured(baseline);
			}
		}
		if (event.getGameState() == GameState.HOPPING)
			gearEpoch++;
		if (event.getGameState() == GameState.LOGGED_IN)
		{
			indexItems();
			indexGearVarps();
			gearDirty = true;
		}
		else if (event.getGameState() == GameState.LOGIN_SCREEN)
		{
			long revision = bankRevision.incrementAndGet();
			StudioBankFilter filter = bankFilter;
			clientThread.invoke(() ->
			{
				if (filter != null && revision == bankRevision.get())
					filter.suspend();
			});
			gearEpoch++;
			lastGear = null;
			clearBankObservation();
			String owner = recoveryOwner();
			SwingUtilities.invokeLater(() ->
			{
				if (active && owner.equals(recoveryOwner()) && gearObserver != null)
					gearObserver.accept(null);
			});
		}
	}

	@Subscribe(
			priority = -1)
	public void onScriptPreFired(ScriptPreFired event)
	{
		if (independentBank != null
				&& (event.getScriptId() == ScriptID.BANKMAIN_BUILD || event.getScriptId() == ScriptID.BANKMAIN_INIT))
		{
			BankTagsPlugin tags = coreBankTags();
			// Bank Tags also renders Inventory Setups. Let its script finish without our filter.
			independentBank.prepareBuild(tags != null && tags.getActiveTag() != null);
		}
		StudioBankFilter filter = bankFilter;
		if (event.getScriptId() == ScriptID.BANKMAIN_SEARCH_TOGGLE && active && filter != null
				&& independentBank != null && independentBank.showing())
			reportBankStatus(filter.pause(StudioBankFilter.PAUSED));
		if (event.getScriptId() == ScriptID.BANKMAIN_INIT)
		{
			if (potionStorage != null)
				potionStorage.invalidate();
			observeBank();
			if (bankBuildRefresh != null)
				bankBuildRefresh.request(true);
		}
		else if (event.getScriptId() == ScriptID.BANKMAIN_FINISHBUILDING && bankBuildRefresh != null)
			bankBuildRefresh.request(false);
	}

	private void refreshAfterBankBuild(boolean opening)
	{
		StudioBankFilter filter = bankFilter;
		if (!active || filter == null)
			return;
		try
		{
			if (potionStorage != null)
				try
				{
					potionStorage.refresh();
				}
				catch (RuntimeException | AssertionError error)
				{
					potionStorage.unavailable();
					diagnostics.failure(StudioDiagnostics.Operation.BANK_LAYOUT, error, 0);
					reportBankStatus(
							"Potion storage could not be read. Bank items remain available; reopen the Bank to retry.");
				}
			observeBank();
			publishBankObservation();
			BankTagsPlugin tags = coreBankTags();
			if (opening || filter.waiting()
					|| independentBank.active() && tags != null && tags.getActiveTag() != null)
				applyBankFilter(false);
			filter.refreshTitle();
			if (independentBank.showing())
				independentBank.arrange();
		}
		catch (RuntimeException | AssertionError error)
		{
			independentBank.failLayout(error);
		}
	}

	/** Filter problems keep their own message and pause the filter; they are not Bank layout failures. */
	private void applyBankFilter(boolean explicit)
	{
		StudioBankFilter filter = bankFilter;
		if (filter == null)
			return;
		try
		{
			reportBankStatus(filter.apply(explicit));
		}
		catch (RuntimeException ex)
		{
			diagnostics.failure(StudioDiagnostics.Operation.BANK_FILTER, ex, 0);
			String message = ex instanceof IllegalArgumentException && ex.getMessage() != null
					&& !ex.getMessage().isEmpty()
					? ex.getMessage() : "The Bank filter could not be applied and was paused.";
			try
			{
				filter.pause(message);
			}
			catch (RuntimeException pauseError)
			{
				diagnostics.failure(StudioDiagnostics.Operation.BANK_FILTER, pauseError, 0);
			}
			reportBankStatus(message);
		}
	}

	private void reportBankStatus(String message)
	{
		long revision = bankRevision.get();
		SwingUtilities.invokeLater(() ->
		{
			if (active && panel != null && revision == bankRevision.get())
				panel.bankMessage(message);
		});
	}

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
	{
		String next = characterSwitch(requestedCharacter, event);
		if (next == null)
			return;
		requestedCharacter = next;
		resetSession();
		SwingUtilities.invokeLater(() ->
		{
			StudioPanel current = panel;
			if (active && current != null)
				current.switchScope(() -> scopeCharacter = next);
			else
				scopeCharacter = next;
		});
	}

	/**
	 * Logging out or changing world on the login screen clears the RuneScape profile; the character scope
	 * stays until another character logs in.
	 */
	static String characterSwitch(String current, RuneScapeProfileChanged event)
	{
		String next = event.getNewProfile();
		return next == null || next.equals(current) ? null : next;
	}

	@Subscribe
	public void onProfileChanged(ProfileChanged event)
	{
		migrateInfoboxMode();
		reload();
	}

	private void migrateInfoboxMode()
	{
		String group = LoadoutStudioConfig.GROUP;
		String legacyMini = configManager.getConfiguration(group, "dpsInfoboxMini");
		if (legacyMini == null)
			return;
		// Native configuration may already have written the new STANDARD default.
		if (Boolean.parseBoolean(legacyMini))
			configManager.setConfiguration(group, "dpsInfoboxMode", LoadoutStudioConfig.InfoboxMode.MINI);
		configManager.unsetConfiguration(group, "dpsInfoboxMini");
	}

	private void reload()
	{
		resetSession();
		SwingUtilities.invokeLater(() ->
		{
			StudioPanel current = panel;
			if (active && current != null)
				current.reloadScope();
		});
	}

	private void resetSession()
	{
		clientThread.invoke(this::clearDpsMeasurement);
		dpsResult(null);
		importRevision.incrementAndGet();
		clearBankFilter();
		gearEpoch++;
		lastGear = null;
		clearBankObservation();
		gearDirty = true;
	}

	@Override
	public void clearBankFilter()
	{
		long revision = bankRevision.incrementAndGet();
		clientThread.invoke(() ->
		{
			StudioBankFilter filter = bankFilter;
			if (filter != null && revision == bankRevision.get())
				filter.clear();
		});
	}

	@Override
	public void updateBankFilter(JsonObject portable, String scope, Consumer<String> callback)
	{
		updateBankFilter(portable, scope, callback, null);
	}

	@Override
	public void updateBankFilter(JsonObject portable, String scope, Consumer<String> callback,
			Consumer<JsonArray> layoutChanged)
	{
		updateBankFilter(portable, scope, callback, layoutChanged, false);
	}

	@Override
	public void updateBankFilter(JsonObject portable, String scope, Consumer<String> callback,
			Consumer<JsonArray> layoutChanged, boolean explicit)
	{
		long started = System.nanoTime();
		JsonObject snapshot = portable.deepCopy();
		long revision = bankRevision.incrementAndGet();
		clientThread.invoke(() ->
		{
			StudioBankFilter filter = bankFilter;
			if (!active || filter == null || revision != bankRevision.get()
					|| !Objects.equals(scope, scope()))
				return;
			layoutObserver = layoutChanged;
			String result;
			try
			{
				// An explicit loadout choice ends an open native Bank search, which would otherwise be ignored.
				if (explicit && client.getVarcIntValue(VarClientID.MESLAYERMODE)
						== InputType.SEARCH.getType()
						&& BankLayouts.items(snapshot).stream().anyMatch(item -> SetupCodec.id(item) > 0))
					bankSearch.reset(true);
				result = filter.select(snapshot, explicit);
				diagnostics.completed(StudioDiagnostics.Operation.BANK_FILTER,
						result.startsWith(StudioBankFilter.OTHER_FILTER)
								? StudioDiagnostics.Outcome.EXPECTED_STATE
								: StudioDiagnostics.Outcome.SUCCESS,
						started);
			}
			catch (RuntimeException ex)
			{
				diagnostics.failure(StudioDiagnostics.Operation.BANK_FILTER, ex, started);
				filter.clear();
				result = ex.getMessage();
			}
			String message = result;
			SwingUtilities.invokeLater(() ->
			{
				if (active && revision == bankRevision.get())
					callback.accept(message);
			});
		});
	}

	@Override
	public void chooseItem(Consumer<Integer> chosen, Consumer<String> error)
	{
		clientThread.invoke(() ->
		{
			if (!active)
				return;
			if (client.getGameState() != GameState.LOGGED_IN)
			{
				SwingUtilities.invokeLater(() -> error.accept("Log in to use the RuneLite chatbox Item Search."));
				return;
			}
			ChatboxItemSearch input = chatboxSearch.get();
			ownedChatbox = input;
			input.value("");
			// Enter selects on the AWT key thread; canonicalize needs the client thread.
			input.tooltipText("Set slot to").onItemSelected(id -> clientThread.invoke(() ->
			{
				if (!active)
					return;
				int selected = ItemCatalogue.selectionId(itemManager.canonicalize(id));
				SwingUtilities.invokeLater(() ->
				{
					if (active)
						chosen.accept(selected);
				});
			})).build();
			diagnostics.completed(StudioDiagnostics.Operation.ITEM_SEARCH, StudioDiagnostics.Outcome.SUCCESS, 0);
			SwingUtilities.invokeLater(() -> client.getCanvas().requestFocusInWindow());
		});
	}

	@Override
	public void enterQuantity(String initial, Consumer<String> chosen, Consumer<String> error)
	{
		clientThread.invoke(() ->
		{
			if (!active)
				return;
			if (client.getGameState() != GameState.LOGGED_IN)
			{
				SwingUtilities.invokeLater(() -> error.accept("Log in to enter a quantity in the RuneLite chatbox."));
				return;
			}
			ChatboxTextInput input = chatbox
					.openTextInput("Enter amount (16k = 16000; 0 = unlimited)").value(initial)
					.onDone((Consumer<String>) (value -> SwingUtilities.invokeLater(() ->
					{
						if (active)
							chosen.accept(value);
					})));
			ownedChatbox = input;
			input.build();
			SwingUtilities.invokeLater(() -> client.getCanvas().requestFocusInWindow());
		});
	}

	@Override
	public void cancelItemInput()
	{
		clientThread.invoke(() ->
		{
			if (ownedChatbox != null && chatbox.getCurrentInput() == ownedChatbox)
				chatbox.close();
			ownedChatbox = null;
		});
	}

	@Override
	public void openSupportPage()
	{
		LinkBrowser.browse(StudioPanel.COFFEE_URL);
	}

	private StudioProfileStorage profileStorage()
	{
		var profile = configManager.getProfile();
		String profileId = profile == null ? "guest" : Long.toString(profile.getId());
		String character = scopeCharacter;
		String group = LoadoutStudioConfig.GROUP;
		return new StudioProfileStorage(profileId, character,
				key -> configManager.getConfiguration(group, character, key),
				(key, value) -> configManager.setConfiguration(group, character, key, value));
	}

	@Override
	public String scope()
	{
		return profileStorage().scope();
	}

	@Override
	public boolean guestLibrary()
	{
		return scopeCharacter == null;
	}

	@Override
	public String read(String scope)
	{
		StudioProfileStorage storage = profileStorage();
		return storage.scope().equals(scope) ? storage.read("library-v1") : null;
	}

	@Override
	public void save(String scope, String text)
	{
		StudioProfileStorage storage = profileStorage();
		if (!storage.scope().equals(scope))
			throw new IllegalStateException("Profile changed. Reopen the setup before saving.");
		storage.write("library-v1", text);
	}

	@Override
	public void fetchWiki(String url, BiConsumer<String, String> callback)
	{
		long started = System.nanoTime();
		wiki.fetch(url, (text, error) ->
		{
			diagnostics.completed(StudioDiagnostics.Operation.WIKI_PAGE,
					error == null ? StudioDiagnostics.Outcome.SUCCESS : StudioDiagnostics.Outcome.SERVICE_FAILURE,
					started);
			SwingUtilities.invokeLater(() ->
			{
				if (active)
					callback.accept(text, error);
			});
		});
	}

	@Override
	public void fetchWikiPage(String url, boolean preferStrategies,
			BiConsumer<WikiClient.Page, String> callback)
	{
		fetchWikiPage(url, preferStrategies, false, callback);
	}

	@Override
	public String recoveryOwner()
	{
		return scope();
	}

	@Override
	public String readRecovery(String expectedScope, String owner)
	{
		StudioProfileStorage storage = profileStorage();
		return storage.scope().equals(owner) && storage.scope().equals(expectedScope)
				? storage.read("draft-v1") : null;
	}

	@Override
	public void saveRecovery(String expectedScope, String owner, String text)
	{
		StudioProfileStorage storage = profileStorage();
		if (storage.scope().equals(owner) && storage.scope().equals(expectedScope))
			storage.write("draft-v1", text);
	}

	@Override
	public void compareSetup(JsonObject expected, boolean ignoreAmmo, Consumer<Set<String>> success,
			Consumer<String> error)
	{
		capture(actual -> clientThread.invoke(() ->
		{
			if (!active)
				return;
			Set<String> result = SetupComparison.differences(expected, actual, ignoreAmmo,
					id -> SetupVariationMapping.fuzzy(itemManager.canonicalize(id)));
			SwingUtilities.invokeLater(() ->
			{
				if (active)
					success.accept(result);
			});
		}), error);
	}

	@Override
	public void existingSetups(Consumer<ExistingSetupReader.Result> success, Consumer<String> error)
	{
		String owner = recoveryOwner();
		long revision = importRevision.incrementAndGet();
		if (importWorker == null || importWorker.isShutdown())
			return;
		importWorker.execute(() ->
		{
			try
			{
				ExistingSetupReader.Result result = new ExistingSetupReader(gson, new ExistingSetupReader.Source()
				{
					public List<String> keys(String group, String prefix)
					{
						String whole = ConfigManager.getWholeKey(group, null, prefix);
						List<String> keys = new ArrayList<>();
						for (String key : configManager.getConfigurationKeys(whole))
							keys.add(key.substring(whole.length() - prefix.length()));
						return keys;
					}

					public String get(String group, String key)
					{
						return configManager.getConfiguration(group, key);
					}
				}).read();
				SwingUtilities.invokeLater(() ->
				{
					if (active && revision == importRevision.get() && owner.equals(recoveryOwner()))
						success.accept(result);
				});
			}
			catch (RuntimeException ex)
			{
				SwingUtilities.invokeLater(() ->
				{
					if (active && revision == importRevision.get() && owner.equals(recoveryOwner()))
						error.accept(
								"Existing setups could not be read. Their original data was not changed; portable JSON import is still available.");
				});
			}
		});
	}

	@Override
	public void fetchWikiPage(String url, boolean preferStrategies, boolean refresh,
			BiConsumer<WikiClient.Page, String> callback)
	{
		openWikiPage(url, preferStrategies, refresh, callback);
	}

	@Override
	public Runnable openWikiPage(String url, boolean preferStrategies, boolean refresh,
			BiConsumer<WikiClient.Page, String> callback)
	{
		long started = System.nanoTime();
		return wiki.fetchPage(url, preferStrategies, refresh, (page, error) ->
		{
			diagnostics.completed(StudioDiagnostics.Operation.WIKI_PAGE,
					error == null ? StudioDiagnostics.Outcome.SUCCESS : StudioDiagnostics.Outcome.SERVICE_FAILURE,
					started);
			SwingUtilities.invokeLater(() ->
			{
				if (active)
					callback.accept(page, error);
			});
		});
	}

	@Override
	public String wikiCacheWarning()
	{
		return wiki.cacheWarning();
	}

	@Override
	public void localWikiSuggestions(String query, Consumer<List<String>> callback)
	{
		wiki.suggestLocal(query, titles -> SwingUtilities.invokeLater(() ->
		{
			if (active)
				callback.accept(titles);
		}));
	}

	@Override
	public List<StudioPanel.ItemInfo> search(String query)
	{
		return catalogue.search(query);
	}

	@Override
	public int bankItemId(int id)
	{
		return catalogue.bankId(id);
	}

	@Override
	public String itemExportError(JsonObject portable)
	{
		return catalogue.exportError(portable);
	}

	@Override
	public boolean itemMatches(int id, String query)
	{
		return catalogue.matches(id, query);
	}

	@Override
	public StudioPanel.ItemInfo exactItem(String name)
	{
		return catalogue.exact(name);
	}

	@Override
	public StudioPanel.ItemInfo defaultItem(String name)
	{
		return catalogue.firstExact(name);
	}

	@Override
	public void whenItemsReady(Consumer<String> callback)
	{
		clientThread.invokeLater(() ->
		{
			if (!active)
				return true;
			if (client.getItemCount() < 1)
			{
				SwingUtilities.invokeLater(() ->
				{
					if (active)
						callback.accept(
								"Game items are not available yet. Wait for the login screen, then choose the setup again.");
				});
				return true;
			}
			indexItems();
			if (indexing)
				return false;
			SwingUtilities.invokeLater(() ->
			{
				if (active)
					callback.accept(null);
			});
			return true;
		});
	}

	@Override
	public void searchWiki(String query, BiConsumer<List<String>, String> callback)
	{
		long started = System.nanoTime();
		wiki.search(query, (titles, error) ->
		{
			diagnostics.completed(StudioDiagnostics.Operation.WIKI_SEARCH,
					error == null ? StudioDiagnostics.Outcome.SUCCESS : StudioDiagnostics.Outcome.SERVICE_FAILURE,
					started);
			SwingUtilities.invokeLater(() ->
			{
				if (active)
					callback.accept(titles, error);
			});
		});
	}

	@Override
	public String catalogueStatus()
	{
		return catalogue.size() + " cached items"
				+ (indexing ? " · indexing…" : catalogue.isEmpty() ? " · log in to load game items" : "");
	}

	private void indexItems()
	{
		if (!active || indexing || client.getItemCount() < 1 || nextItem >= client.getItemCount())
			return;
		indexing = true;
		int revision = npcIndexRevision;
		clientThread.invokeLater(() ->
		{
			if (revision != npcIndexRevision)
				return true;
			if (!active)
			{
				indexing = false;
				return true;
			}
			int limit = Math.min(client.getItemCount(), nextItem + 150);
			for (; nextItem < limit; nextItem++)
			{
				ItemComposition composition = itemManager.getItemComposition(nextItem);
				ItemStats stats = equipmentStats(nextItem);
				int slot = stats != null && stats.getEquipment() != null ? stats.getEquipment().getSlot() : -1;
				boolean twoHanded = stats != null && stats.getEquipment() != null && stats.getEquipment().isTwoHanded();
				catalogue.add(nextItem, composition.getMembersName(), composition.isStackable(), composition.getNote(),
						composition.getPlaceholderTemplateId(), slot, composition.isGeTradeable(),
						composition.getInventoryActions() != null && Arrays
								.stream(composition.getInventoryActions()).anyMatch(Objects::nonNull),
						twoHanded);
				catalogue.bankId(nextItem, itemManager.canonicalize(nextItem));
			}
			if (nextItem < client.getItemCount())
				return false;
			indexing = false;
			catalogue.indexed();
			return true;
		});
	}

	private ItemStats equipmentStats(int id)
	{
		ItemStats stats = itemManager.getItemStats(id);
		int base = EquipmentVariants.combatBase(id);
		return (stats == null || stats.getEquipment() == null) && base != id ? itemManager.getItemStats(base) : stats;
	}

	@Override
	public void dpsResult(DpsOverlay.Result result)
	{
		DpsOverlay overlay = dpsOverlay;
		if (overlay != null && active)
			overlay.setResult(result);
	}

	@Override
	public void dpsWornGear(Consumer<int[]> callback)
	{
		long epoch = gearEpoch;
		clientThread.invoke(() ->
		{
			ItemContainer worn = client.getItemContainer(InventoryID.WORN);
			if (!active || worn == null || client.getGameState() != GameState.LOGGED_IN)
				return;
			int[] ids = new int[14];
			for (int slot = 0; slot < ids.length; slot++)
			{
				Item item = worn.getItem(slot);
				ids[slot] = item == null ? -1 : item.getId();
			}
			SwingUtilities.invokeLater(() ->
			{
				if (active && epoch == gearEpoch)
					callback.accept(ids);
			});
		});
	}

	@Override
	public void dpsGear(int[] ids, Consumer<DpsScenario.Gear> callback)
	{
		clientThread.invoke(() ->
		{
			DpsScenario.Gear gear = new DpsScenario.Gear();
			if (active)
			{
				for (int slot = 0; slot < ids.length; slot++)
				{
					int id = ids[slot];
					if (id < 1 || !DpsAmmo.appliesToSlot(ids, slot))
						continue;
					ItemStats stats = equipmentStats(id);
					if (stats == null || stats.getEquipment() == null)
					{
						gear.error = "Equipment bonuses unavailable for item " + id + ".";
						break;
					}
					var item = stats.getEquipment();
					if (slot > EquipmentInventorySlot.AMMO.getSlotIdx())
					{
						gear.rangedStrength += item.getRstr();
						continue;
					}
					gear.attack.merge(CombatEstimate.Style.STAB, item.getAstab(), Integer::sum);
					gear.attack.merge(CombatEstimate.Style.SLASH, item.getAslash(), Integer::sum);
					gear.attack.merge(CombatEstimate.Style.CRUSH, item.getAcrush(), Integer::sum);
					gear.attack.merge(CombatEstimate.Style.RANGED, item.getArange(), Integer::sum);
					gear.attack.merge(CombatEstimate.Style.MAGIC, item.getAmagic(), Integer::sum);
					gear.meleeStrength += item.getStr();
					gear.rangedStrength += item.getRstr();
					gear.magicDamage += item.getMdmg();
					if (slot == EquipmentInventorySlot.WEAPON.getSlotIdx())
					{
						gear.ticks = item.getAspeed();
						gear.weaponRangedAttack = item.getArange();
					}
				}
			}
			SwingUtilities.invokeLater(() ->
			{
				if (active)
					callback.accept(gear);
			});
		});
	}

	@Override
	public void describe(int id, Consumer<StudioPanel.ItemInfo> callback)
	{
		clientThread.invoke(() ->
		{
			if (!active)
				return;
			StudioPanel.ItemInfo result;
			try
			{
				if (id < 1 || id >= client.getItemCount())
					throw new IllegalArgumentException();
				ItemComposition composition = itemManager.getItemComposition(id);
				ItemStats stats = equipmentStats(id);
				int slot = stats != null && stats.getEquipment() != null ? stats.getEquipment().getSlot() : -1;
				result = new StudioPanel.ItemInfo(id, composition.getMembersName(), composition.isStackable(), slot,
						new ImageIcon(itemManager.getImage(id)));
			}
			catch (RuntimeException ex)
			{
				result = new StudioPanel.ItemInfo(id, "Item " + id, true, -1, null);
			}
			StudioPanel.ItemInfo item = result;
			SwingUtilities.invokeLater(() ->
			{
				if (active)
					callback.accept(item);
			});
		});
	}

	@Override
	public void capture(Consumer<JsonObject> callback, Consumer<String> error)
	{
		clientThread.invoke(() ->
		{
			if (!active)
				return;
			if (client.getGameState() != GameState.LOGGED_IN)
			{
				SwingUtilities.invokeLater(() -> error.accept("Log in before capturing gear."));
				return;
			}
			JsonObject p = SetupCodec.blank("Current gear"), s = SetupCodec.setup(p);
			s.add("inv", snapshot(client.getItemContainer(InventoryID.INV), 28));
			s.add("eq", wornSnapshot());
			boolean pouch = false, divine = false, quiver = false;
			for (String key : new String[]{"inv", "eq"})
				for (JsonElement e : s.getAsJsonArray(key))
					if (SetupCodec.id(e) > 0)
					{
						String name = itemManager.getItemComposition(SetupCodec.id(e)).getName()
								.toLowerCase(Locale.ROOT);
						pouch |= name.contains("rune pouch");
						divine |= name.contains("divine rune pouch");
						quiver |= GearContainers.isDizanasQuiver(name);
					}
			if (pouch)
			{
				int[] types = {VarbitID.RUNE_POUCH_TYPE_1, VarbitID.RUNE_POUCH_TYPE_2, VarbitID.RUNE_POUCH_TYPE_3,
						VarbitID.RUNE_POUCH_TYPE_4};
				int[] amounts = {VarbitID.RUNE_POUCH_QUANTITY_1, VarbitID.RUNE_POUCH_QUANTITY_2,
						VarbitID.RUNE_POUCH_QUANTITY_3, VarbitID.RUNE_POUCH_QUANTITY_4};
				EnumComposition runes = client.getEnum(EnumID.RUNEPOUCH_RUNE);
				for (int i = 0; i < (divine ? 4 : 3); i++)
				{
					int type = client.getVarbitValue(types[i]), amount = client.getVarbitValue(amounts[i]);
					if (type > 0 && amount > 0)
						s.getAsJsonArray("rp").set(i, SetupCodec.item(runes.getIntValue(type), amount));
				}
			}
			if (quiver)
			{
				int ammo = client.getVarpValue(VarPlayerID.DIZANAS_QUIVER_TEMP_AMMO),
						amount = client.getVarpValue(VarPlayerID.DIZANAS_QUIVER_TEMP_AMMO_AMOUNT);
				if (ammo > 0 && amount > 0)
					s.getAsJsonArray("qv").set(0, SetupCodec.item(ammo, amount));
			}
			s.addProperty("sb", client.getVarbitValue(VarbitID.SPELLBOOK));
			GearContainers.capture(client, s);
			SetupCodec.rebuildLayout(p);
			SwingUtilities.invokeLater(() ->
			{
				if (active)
					callback.accept(p);
			});
		});
	}

	/** Quiver, Rune Pouch and Bolt Pouch contents are owned stock too; planned amounts for them are reserved. */
	private void addStoredContainerStock(Map<Integer, Integer> amounts)
	{
		BiConsumer<Integer, Integer> add = (id, amount) ->
		{
			if (id > 0 && amount > 0)
				amounts.merge(itemManager.canonicalize(id), amount,
						(a, b) -> (int) Math.min(Integer.MAX_VALUE, (long) a + b));
		};
		add.accept(client.getVarpValue(VarPlayerID.DIZANAS_QUIVER_TEMP_AMMO),
				client.getVarpValue(VarPlayerID.DIZANAS_QUIVER_TEMP_AMMO_AMOUNT));
		boolean divine = amounts.entrySet().stream()
				.anyMatch(e -> e.getValue() > 0 && EquipmentVariants.divinePouch(e.getKey()));
		boolean pouch = divine || amounts.entrySet().stream()
				.anyMatch(e -> e.getValue() > 0 && EquipmentVariants.runePouch(e.getKey()));
		EnumComposition runes = pouch ? client.getEnum(EnumID.RUNEPOUCH_RUNE) : null;
		if (runes != null)
		{
			int[] types = {VarbitID.RUNE_POUCH_TYPE_1, VarbitID.RUNE_POUCH_TYPE_2, VarbitID.RUNE_POUCH_TYPE_3,
					VarbitID.RUNE_POUCH_TYPE_4};
			int[] counts = {VarbitID.RUNE_POUCH_QUANTITY_1, VarbitID.RUNE_POUCH_QUANTITY_2,
					VarbitID.RUNE_POUCH_QUANTITY_3, VarbitID.RUNE_POUCH_QUANTITY_4};
			for (int i = 0; i < (divine ? 4 : 3); i++)
			{
				int type = client.getVarbitValue(types[i]);
				if (type > 0)
					add.accept(runes.getIntValue(type), client.getVarbitValue(counts[i]));
			}
		}
		if (amounts.getOrDefault(ItemID.XBOWS_BOLT_POUCH, 0) > 0)
			for (int i = 0; i < 4; i++)
				add.accept(GearContainers.boltId(client.getVarbitValue(GearContainers.BOLT_TYPES[i])),
						client.getVarbitValue(GearContainers.BOLT_AMOUNTS[i]));
	}

	/** Worn-only model IDs (Max cape, Graceful, Boots of lightness) are stored as their Bank item IDs. */
	private JsonArray wornSnapshot()
	{
		JsonArray result = snapshot(client.getItemContainer(InventoryID.WORN), 14);
		for (int i = 0; i < result.size(); i++)
			if (!result.get(i).isJsonNull())
			{
				JsonObject item = result.get(i).getAsJsonObject();
				int id = item.get("id").getAsInt();
				int canonical = itemManager.canonicalize(id);
				if (canonical > 0 && canonical != id)
					item.addProperty("id", canonical);
			}
		return result;
	}

	private static JsonArray snapshot(ItemContainer container, int size)
	{
		JsonArray result = SetupCodec.empty(size);
		if (container == null)
			return result;
		Item[] items = container.getItems();
		for (int i = 0; i < Math.min(size, items.length); i++)
			if (items[i].getId() > 0 && items[i].getQuantity() > 0)
				result.set(i, SetupCodec.item(items[i].getId(), items[i].getQuantity()));
		return result;
	}
}

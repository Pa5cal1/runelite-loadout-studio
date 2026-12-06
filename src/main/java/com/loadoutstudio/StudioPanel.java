/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import static com.loadoutstudio.StudioComponents.applyTheme;
import static com.loadoutstudio.StudioComponents.plainNames;
import static com.loadoutstudio.StudioComponents.themeMenu;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.StringSelection;
import java.awt.datatransfer.Transferable;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.TransferHandler;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.plaf.basic.BasicTabbedPaneUI;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

public final class StudioPanel extends PluginPanel
{
	static final String COFFEE_URL = "https://buymeacoffee.com/pascalvdbe9";
	static final class QuickLink
	{
		final String id, name;
		QuickLink(String id, String name)
		{
			this.id = id;
			this.name = name;
		}
	}

	static final class BankSection
	{
		final String name;
		final List<QuickLink> setups;

		BankSection(String name, List<QuickLink> setups)
		{
			this.name = name;
			this.setups = List.copyOf(setups);
		}
	}
	public interface Host
	{
		default void dpsResult(DpsOverlay.Result result)
		{
		}

		default void dpsWornGear(Consumer<int[]> callback)
		{
			callback.accept(null);
		}

		default void dpsNpcs(String query, Consumer<List<DpsNpc>> callback)
		{
			callback.accept(List.of());
		}

		default void dpsGear(int[] ids, Consumer<DpsScenario.Gear> callback)
		{
			DpsScenario.Gear gear = new DpsScenario.Gear();
			gear.error = "Equipment bonuses are unavailable.";
			callback.accept(gear);
		}

		String scope();

		default LoadoutStudioConfig settings()
		{
			return new LoadoutStudioConfig()
			{
			};
		}

		default void libraryOrder(LoadoutStudioConfig.LibraryOrder order)
		{
		}

		default void bankSections(List<BankSection> sections)
		{
		}

		default void observeGear(Consumer<JsonObject> observer)
		{
		}

		default void requestGear()
		{
		}

		default void observeBank(java.util.function.BiConsumer<Map<Integer, Integer>, Map<Integer, Integer>> observer)
		{
		}

		default boolean itemMatches(int id, String query)
		{
			for (ItemInfo item : search(query))
				if (item.id == id)
					return true;
			return false;
		}

		default void availableGear(JsonObject expected, Consumer<OwnedGear> success, Consumer<String> error)
		{
			success.accept(new OwnedGear(java.util.Collections.emptyMap(), java.util.Collections.emptyMap(), 0, false));
		}

		default void updateBankFilter(JsonObject p, String scope, Consumer<String> status, Consumer<JsonArray> layout)
		{
			updateBankFilter(p, scope, status);
		}

		default String recoveryOwner()
		{
			return String.valueOf(scope());
		}

		default String readRecovery(String scope, String owner)
		{
			return null;
		}

		default void saveRecovery(String scope, String owner, String text)
		{
		}

		default void existingSetups(Consumer<ExistingSetupReader.Result> success, Consumer<String> error)
		{
			success.accept(new ExistingSetupReader.Result());
		}

		default void compareSetup(JsonObject expected, boolean ignoreAmmo, Consumer<Set<String>> success,
				Consumer<String> error)
		{
			capture(actual -> success.accept(SetupComparison.differences(expected, actual, ignoreAmmo, id -> id)),
					error);
		}

		default void fetchWikiPage(String url, boolean strategies, boolean refresh,
				BiConsumer<WikiClient.Page, String> callback)
		{
			fetchWikiPage(url, strategies, callback);
		}

		/** Same as fetchWikiPage; the returned action marks the result as no longer needed. */
		default Runnable openWikiPage(String url, boolean strategies, boolean refresh,
				BiConsumer<WikiClient.Page, String> callback)
		{
			fetchWikiPage(url, strategies, refresh, callback);
			return () ->
			{
			};
		}

		default String wikiCacheWarning()
		{
			return "";
		}

		default void localWikiSuggestions(String query, Consumer<List<String>> callback)
		{
			callback.accept(java.util.Collections.emptyList());
		}

		default void openSupportPage()
		{
		}

		default void chooseItem(Consumer<Integer> chosen, Consumer<String> error)
		{
			error.accept("Use the running RuneLite client for chatbox Item Search.");
		}

		default void enterQuantity(String initial, Consumer<String> chosen, Consumer<String> error)
		{
			error.accept("Use the running RuneLite client for chatbox quantity input.");
		}

		default void cancelItemInput()
		{
		}

		default StudioDiagnostics diagnostics()
		{
			return new StudioDiagnostics();
		}

		default String diagnosticRuneLiteVersion()
		{
			return "unknown";
		}

		default void openIssuePage()
		{
		}

		default void openItemWiki(String name)
		{
		}

		default void updateBankFilter(JsonObject p, String scope, Consumer<String> status, Consumer<JsonArray> layout,
				boolean explicit)
		{
			updateBankFilter(p, scope, status, layout);
		}

		default void copyText(String value)
		{
			java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(value), null);
		}

		default boolean guestLibrary()
		{
			return scope() == null;
		}

		String read(String scope);

		void save(String scope, String text);

		void capture(Consumer<JsonObject> success, Consumer<String> error);

		void describe(int id, Consumer<ItemInfo> callback);

		List<ItemInfo> search(String query);

		default ItemInfo exactItem(String name)
		{
			ItemInfo match = null;
			for (ItemInfo item : search(name))
				if (item.name.equalsIgnoreCase(name.trim()))
				{
					if (match != null)
						return null;
					match = item;
				}
			return match;
		}

		default ItemInfo defaultItem(String name)
		{
			ItemInfo exact = exactItem(name);
			if (exact != null)
				return exact;
			ItemInfo first = null;
			for (ItemInfo item : search(name))
				if (item.name.equalsIgnoreCase(name.trim()) && (first == null || item.id < first.id))
					first = item;
			return first;
		}

		default void whenItemsReady(Consumer<String> callback)
		{
			callback.accept(null);
		}

		default int bankItemId(int id)
		{
			return id;
		}

		default String itemExportError(JsonObject portable)
		{
			return null;
		}

		String catalogueStatus();

		void fetchWiki(String url, BiConsumer<String, String> callback);

		default void fetchWikiPage(String url, boolean preferStrategies, BiConsumer<WikiClient.Page, String> callback)
		{
			fetchWiki(url, (text, error) -> callback
					.accept(error == null ? new WikiClient.Page(WikiClient.title(url), text) : null, error));
		}

		void searchWiki(String query, BiConsumer<List<String>, String> callback);

		void updateBankFilter(JsonObject portable, String scope, Consumer<String> callback);

		void clearBankFilter();

		default void pauseBankFilter()
		{
			clearBankFilter();
		}
	}
	public static final class ItemInfo
	{
		public final int id;
		public final String name;
		public final boolean stackable;
		public final int slot;
		public final Icon icon;
		public final boolean twoHanded;
		public ItemInfo(int id, String name, boolean stackable, int slot, Icon icon)
		{
			this(id, name, stackable, slot, icon, false);
		}

		public ItemInfo(int id, String name, boolean stackable, int slot, Icon icon, boolean twoHanded)
		{
			this.id = id;
			this.name = name == null ? "Item " + id : name;
			this.stackable = stackable;
			this.slot = slot;
			this.icon = icon;
			this.twoHanded = twoHanded;
		}

		@Override
		public String toString()
		{
			return name + "  [" + id + "]";
		}
	}
	private static final Color GOLD = StudioTheme.ACCENT, BG = StudioTheme.BACKGROUND, CONTROL = StudioTheme.CONTROL,
			OUTLINE = StudioTheme.BORDER, TEXT = StudioTheme.TEXT, MUTED = StudioTheme.MUTED,
			SLOT = StudioTheme.CONTROL, RED = StudioTheme.ERROR;
	private static final Font BODY_FONT = StudioTheme.BODY, ACTION_FONT = StudioTheme.ACTION;
	private JTextField wikiQuery;
	private final List<JButton> navigation = new ArrayList<>();
	private final Host host;
	private final StudioDiagnostics diagnostics;
	private volatile String bankMenuToken;
	private final Gson gson;
	private final SetupCodec codec;
	private final JTabbedPane tabs = new JTabbedPane();
	private final JPanel libraryRows = vertical();
	private final JPanel builder = vertical();
	private final JPanel builderTools = vertical();
	private final Set<String> expandedPanels = new HashSet<>();
	private final JButton dpsSummary = new JButton("DPS");
	private final List<JLabel> dpsComparisonLabels = new ArrayList<>();
	private final DpsPanel dpsPanel;
	private final JTextField search = new JTextField(), setupName = new JTextField()
	{
		@Override
		public javax.swing.JToolTip createToolTip()
		{
			javax.swing.JToolTip tip = super.createToolTip();
			tip.putClientProperty("html.disable", true);
			return StudioTheme.tooltip(tip);
		}
	};
	private final JCheckBox favorites = new JCheckBox("Favorites"), archived = new JCheckBox("Archived"),
			favorite = new JCheckBox("Favorite"), ignoreAmmo = new JCheckBox("Ignore Ammo quantities");
	private final JComboBox<String> spellbook = new JComboBox<>(
			SetupCodec.SPELLBOOKS.toArray(new String[0]));
	private final JCheckBox filterBank = new JCheckBox("Filter Bank"),
			bottomToTop = new JCheckBox("Zigzag: bottom row first");
	private final JComboBox<BankLayouts.Mode> bankLayout = new JComboBox<>(BankLayouts.Mode.values());
	private final JTextArea bankStatus = new CompactStatusArea("Bank filter off.");
	private final JButton returnToLoadout = button("Return to loadout", this::activateFromBankMenu);
	private BankLayouts.Mode editorLayout = BankLayouts.Mode.PRESET;
	private boolean editorBottom;
	private final JComboBox<Choice<String>> section = new JComboBox<>();
	private final JComboBox<String> format = new JComboBox<>(
			new String[]{"Inventory Setup JSON", "Bank Tag (RuneLite)", "Bank Tag Layouts", "Loadout Studio JSON",
				"Bank Tag (OSRS Mobile)"});
	private static final int EXPORT_MOBILE = 4;
	private final JTextArea notes = new GrowingNotesArea(), code = new JTextArea(9, 18), status = new JTextArea(3, 18);
	private JButton exportCopy;
	private JButton exportReview;
	private SetupCodec.MissingQuantity exportQuantityIssue;
	private String exportSetupId;
	private final JLabel exportTitle = text("");
	private final JLabel scopeLabel = text(""), draftLabel = text("No setup open");
	private final JLabel gearReadiness = new JLabel("Worn gear: not checked")
	{
		@Override
		public javax.swing.JToolTip createToolTip()
		{
			return StudioTheme.tooltip(super.createToolTip());
		}
	};
	private JsonObject liveActual, alternativeUndo;
	private final JPanel alternativeRows = vertical();
	private Map<Integer, Integer> observedBank;
	private Map<Integer, Integer> observedPotionDoses = Map.of();
	private final Map<Integer, Long> observedBankFuzzy = new LinkedHashMap<>();
	private final Map<Integer, Long> observedBankExact = new LinkedHashMap<>();
	private JPanel alternativesContent;
	private int alternativeGroups;
	private static final String ALTERNATIVES = "My gear alternatives";
	private String autoShownAlternativeSession;
	private final javax.swing.Timer autoSaveTimer = new javax.swing.Timer(400, e -> autoSaveNow());
	private long alternativeRequestVersion;
	private Boolean appliedAutoExpand;
	private LoadoutStudioConfig.LibraryOrder libraryOrder = LoadoutStudioConfig.LibraryOrder.ALPHABETICAL;
	private String upgradeBefore, upgradeAfter;
	private long alternativeUndoRevision;
	private final Map<Integer, ItemInfo> itemCache = new HashMap<>();
	private final JTextField catalogueQuery = new JTextField();
	private final DefaultListModel<ItemInfo> catalogueModel = new DefaultListModel<>();
	private final JList<ItemInfo> catalogueList = new JList<>(catalogueModel);
	private final Timer alternativeTimer = new Timer(200, e -> refreshAutomaticAlternatives());
	private final Timer catalogueTimer = new Timer(180, e -> refreshCatalogue());
	private final JLabel catalogueCount = text("Search English item names or IDs");
	private String renderedSession;

	private final Set<String> collapsed = new HashSet<>(), differences = new HashSet<>();
	private SetupLibrary library = new SetupLibrary();
	private JsonObject draft;
	private String recoveryOwner;
	private JsonObject recovery;
	private boolean recoveryUnreadable;
	private final JPanel recoveryControls = vertical(), existingControls = vertical(), comparisonPicker = vertical();
	private final JPanel builderComparisonPicker = vertical();
	private final JTextArea conversionNotice = info("", 3);
	private final JCheckBox exportCompress = new JCheckBox("Compress"), exportPretty = new JCheckBox("Pretty Print");
	private final JTextArea exportOptionHint = new CompactStatusArea("");
	private JPanel exportOptions;
	private String editingId;
	private String scope;
	private String session = UUID.randomUUID().toString();
	private String editorSection;
	private boolean editorFavorite;
	private boolean dirty, rendering, disposed, storageError;
	private long draftRevision;
	private Timer wikiSuggestTimer, wikiPageTimer;
	private long wikiSearchRevision, wikiPageRevision, wikiChoiceRevision;
	private Runnable cancelWikiPage = () ->
	{
	};
	private final JPanel wikiPresetRows = vertical();
	private final JTextArea wikiPageStatus = new CompactStatusArea("Choose a Wiki page to see its setups.");
	private final JTextArea libraryFeedback = new CompactStatusArea(""), builderFeedback = new CompactStatusArea(""),
			exportFeedback = new CompactStatusArea("");

	public StudioPanel(Host host, Gson gson)
	{
		super(false);
		this.host = host;
		this.gson = gson;
		this.diagnostics = host.diagnostics();
		this.diagnostics.enabled(host.settings().localDiagnostics());
		codec = new SetupCodec(gson);
		alternativeTimer.setRepeats(false);
		builderFeedback.setVisible(false);
		setLayout(new BorderLayout(0, 6));
		setBackground(BG);
		setBorder(BorderFactory.createEmptyBorder(8, 6, 8, 6));
		setPreferredSize(new Dimension(240, 900));
		tabs.setFocusable(false);
		tabs.setUI(new BasicTabbedPaneUI()
		{
			@Override
			protected int calculateTabAreaHeight(int placement, int runs, int height)
			{
				return 0;
			}

			@Override
			protected void paintTabArea(java.awt.Graphics g, int placement, int selected)
			{
			}

			@Override
			protected void paintContentBorder(java.awt.Graphics g, int placement, int selected)
			{
			}

			@Override
			protected Insets getContentBorderInsets(int placement)
			{
				return new Insets(0, 0, 0, 0);
			}
		});
		tabs.addTab("Library", libraryTab());
		tabs.addTab("Builder", builderTab());
		tabs.addTab("Wiki", scroll(wikiTab()));
		tabs.addTab("Export", exportTab());
		dpsPanel = new DpsPanel(host, this::updateDpsSummary);
		dpsSummary.setName("builderDpsSummary");
		dpsPanel.addGearPicker(this::selectDpsSource, this::suggestOwnedGear);
		themeForm(dpsPanel);
		tabs.addTab("DPS", scroll(dpsPanel));
		dpsSummary.addActionListener(e -> tabs.setSelectedComponent(tabs.getComponentAt(4)));
		add(tabs, BorderLayout.CENTER);
		JPanel heading = vertical();
		JLabel title = text("LOADOUT");
		title.setName("studioTitle");
		title.setToolTipText("Loadout Studio 0.9.1-rc.12 - character-specific setup library");
		JButton coffee = button("Buy a coffee", () -> attempt(host::openSupportPage));
		coffee.setIcon(new SidebarIcon(SidebarIcon.Kind.COFFEE));
		coffee.setName("supportCoffee");
		coffee.setToolTipText("Buy a coffee");
		coffee.getAccessibleContext().setAccessibleName("Buy a coffee");
		coffee.getAccessibleContext().setAccessibleDescription(COFFEE_URL);
		coffee.setPreferredSize(new Dimension(94, 28));
		JButton gitHub = button("", () -> attempt(host::openIssuePage));
		gitHub.setName("studioGitHub");
		java.net.URL githubIcon = StudioPanel.class.getResource("github.png");
		if (githubIcon == null)
			gitHub.setText("GH");
		else
		{
			ImageIcon githubMark = new ImageIcon(githubIcon);
			gitHub.setIcon(new ImageIcon(githubMark.getImage().getScaledInstance(15, 15, Image.SCALE_SMOOTH)));
		}
		gitHub.setMargin(new Insets(0, 0, 0, 0));
		gitHub.setPreferredSize(new Dimension(28, 28));
		gitHub.setToolTipText("Report an issue on GitHub");
		gitHub.getAccessibleContext().setAccessibleName(gitHub.getToolTipText());
		JPanel support = new JPanel(new BorderLayout(3, 0));
		support.add(coffee, BorderLayout.CENTER);
		support.add(gitHub, BorderLayout.EAST);
		JPanel wordmark = new JPanel(new GridLayout(2, 1, 0, 0));
		wordmark.setName("studioWordmark");
		wordmark.add(title);
		JLabel subtitle = text("STUDIO");
		subtitle.setName("studioSubtitle");
		wordmark.add(subtitle);
		JPanel identity = new JPanel(new BorderLayout(6, 0));
		JLabel mark = new JLabel(
				new ImageIcon(StudioBrandIcon.create().getScaledInstance(24, 24, Image.SCALE_REPLICATE)));
		mark.setName("studioMark");
		mark.setForeground(GOLD);
		mark.setPreferredSize(new Dimension(24, 32));
		identity.add(mark, BorderLayout.WEST);
		identity.add(wordmark, BorderLayout.CENTER);
		JPanel titleBar = new JPanel(new BorderLayout(4, 0));
		titleBar.setBorder(BorderFactory.createEmptyBorder(1, 2, 8, 0));
		titleBar.add(identity, BorderLayout.CENTER);
		titleBar.add(support, BorderLayout.EAST);
		heading.add(titleBar);
		JPanel menu = new JPanel(new GridLayout(0, 2, 4, 4));
		for (int i = 0; i < tabs.getTabCount(); i++)
		{
			if (i == 3)
				continue;
			final int index = i;
			JButton route = button(tabs.getTitleAt(i), () -> tabs.setSelectedIndex(index));
			route.setName("nav:" + tabs.getTitleAt(i));
			route.setIcon(StudioTheme.route(i));
			route.setIconTextGap(6);
			route.setPreferredSize(new Dimension(100, 36));
			navigation.add(route);
			menu.add(route);
		}
		heading.add(menu);
		add(heading, BorderLayout.NORTH);
		tabs.addChangeListener(e ->
		{
			updateNavigation();
			if (tabs.getSelectedIndex() == 0)
				search.requestFocusInWindow();
			if (tabs.getSelectedIndex() == 2 && wikiQuery != null)
				wikiQuery.requestFocusInWindow();
			if (tabs.getSelectedIndex() == 3)
				refreshCode();
		});
		status.setName("studioStatus");
		status.setRows(2);
		status.setEditable(false);
		status.setLineWrap(true);
		status.setWrapStyleWord(true);
		status.setBorder(BorderFactory.createEmptyBorder(6, 2, 2, 2));
		add(status, BorderLayout.SOUTH);
		applyTheme(this);
		updateNavigation();
		catalogueTimer.setRepeats(false);
		catalogueQuery.setName("catalogueSearch");
		catalogueQuery.setToolTipText("Search English item names or Item IDs");
		watch(catalogueQuery, () -> catalogueTimer.restart());
		catalogueQuery.addActionListener(e -> refreshCatalogue());
		catalogueList.setName("catalogueItems");
		catalogueList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		catalogueList.registerKeyboardAction(e -> addSelectedItem(), javax.swing.KeyStroke.getKeyStroke("ENTER"),
				JComponent.WHEN_FOCUSED);
		catalogueList.setVisibleRowCount(4);
		catalogueList.addListSelectionListener(e ->
		{
			ItemInfo item = catalogueList.getSelectedValue();
			if (!e.getValueIsAdjusting() && item != null)
				host.describe(item.id, info ->
				{
					if (!disposed)
						itemCache.put(info.id, info);
				});
		});
		catalogueList.setTransferHandler(new TransferHandler()
		{
			@Override
			public int getSourceActions(javax.swing.JComponent c)
			{
				return COPY;
			}

			@Override
			protected void exportDone(javax.swing.JComponent source, Transferable data, int action)
			{
				ItemDragImage.finish(this);
			}

			@Override
			protected Transferable createTransferable(javax.swing.JComponent c)
			{
				String value = catalogueDragPayload();
				ItemInfo selected = catalogueList.getSelectedValue();
				ItemInfo info = selected == null ? null : itemCache.get(selected.id);
				ItemDragImage.prepare(this, catalogueList, info == null ? null : info.icon);
				return value == null ? null : new StringSelection(value);
			}
		});
		if (!java.awt.GraphicsEnvironment.isHeadless())
			catalogueList.setDragEnabled(true);
		catalogueList.addMouseListener(new java.awt.event.MouseAdapter()
		{
			@Override
			public void mouseClicked(MouseEvent e)
			{
				if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e))
					addSelectedItem();
			}
		});
		getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(javax.swing.KeyStroke.getKeyStroke("control S"),
				"saveSetup");
		getActionMap().put("saveSetup", new javax.swing.AbstractAction()
		{
			public void actionPerformed(java.awt.event.ActionEvent e)
			{
				saveDraft(false);
			}
		});
		getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(javax.swing.KeyStroke.getKeyStroke("control F"),
				"findItems");
		getActionMap().put("findItems", new javax.swing.AbstractAction()
		{
			public void actionPerformed(java.awt.event.ActionEvent e)
			{
				if (tabs.getSelectedIndex() == 0)
					search.requestFocusInWindow();
				else if (tabs.getSelectedIndex() == 2)
					wikiQuery.requestFocusInWindow();
				else if (draft != null)
				{
					tabs.setSelectedIndex(1);
					expandedPanels.add("Find items");
					renderBuilder();
					catalogueQuery.requestFocusInWindow();
				}
			}
		});
		limitLength(setupName, 50);
		limitLength(notes, 10_000);
		watch(setupName, () ->
		{
			if (!rendering)
			{
				fieldsToDraft();
				markDirty();
			}
		});
		reloadScope();
		tabs.setSelectedIndex(0);
		filterBank.addActionListener(e ->
		{
			if (!rendering)
				setBankFiltering(filterBank.isSelected());
		});
		bankLayout.addActionListener(e ->
		{
			if (!rendering && draft != null)
			{
				editorLayout = (BankLayouts.Mode) bankLayout.getSelectedItem();
				rebuildDraftLayout();
				markDirty();
				renderBuilder();
			}
		});
		bottomToTop.addActionListener(e ->
		{
			if (!rendering && draft != null)
			{
				editorBottom = bottomToTop.isSelected();
				if (editorLayout == BankLayouts.Mode.ZIGZAG)
					rebuildDraftLayout();
				markDirty();
			}
		});
		bankStatus.setName("bankFilterStatus");
		returnToLoadout.setName("returnToLoadout");
		returnToLoadout.setVisible(false);
		host.observeBank(this::acceptObservedBank);
		host.observeGear(this::acceptLiveGear);
		preferencesChanged();
	}

	public void dispose()
	{
		if (editingId != null)
			autoSaveNow();
		autoSaveTimer.stop();
		disposed = true;
		dpsPanel.dispose();
		bankMenuToken = null;
		host.observeBank(null);
		host.observeGear(null);
		host.cancelItemInput();
		catalogueTimer.stop();
		alternativeTimer.stop();
		if (wikiSuggestTimer != null)
			wikiSuggestTimer.stop();
		if (wikiPageTimer != null)
			wikiPageTimer.stop();
		wikiSearchRevision++;
		wikiPageRevision++;
	}

	public void bankMessage(String value)
	{
		if (disposed)
			return;
		String detail = value == null ? "Bank filtering failed." : value;
		String message = detail;
		if (detail.startsWith(StudioBankFilter.OTHER_FILTER))
			message = StudioBankFilter.OTHER_FILTER;
		else if (detail.startsWith(StudioBankFilter.SHOWING_ALL))
			message = StudioBankFilter.SHOWING_ALL;
		else if (detail.startsWith("Bank filtered:"))
			message = "Bank filter active";
		bankStatus.setText(message);
		bankStatus.setVisible(!message.isEmpty());
		bankStatus.setToolTipText(detail);
		updateBankReturnVisibility();
		builderTools.revalidate();
		builderTools.repaint();
	}

	private void updateBankReturnVisibility()
	{
		String status = bankStatus.getText();
		returnToLoadout.setVisible(filterBank.isSelected()
				&& (status.equals(StudioBankFilter.OTHER_FILTER) || status.equals(StudioBankFilter.SHOWING_ALL)
						|| status.equals(StudioBankFilter.PAUSED)));
	}

	private void syncBankFilter()
	{
		syncBankFilter(false);
	}

	private void syncBankFilter(boolean explicit)
	{
		if (disposed || draft == null)
			return;
		String token = session;
		fieldsToDraft();
		host.updateBankFilter(draft, scope, value ->
		{
			if (token.equals(session))
				bankMessage(value);
		}, layout ->
		{
			if (!disposed && token.equals(session) && draft != null && !layout.equals(draft.get("layout")))
			{
				draft.add("layout", layout.deepCopy());
				editorLayout = BankLayouts.Mode.CUSTOM;
				markDirty();
				renderBuilder();
				message("Custom Bank layout updated and autosave scheduled.");
			}
		}, explicit);
	}

	public String bankMenuToken()
	{
		return bankMenuToken;
	}

	public void showBankFromMenu()
	{
		host.pauseBankFilter();
		bankMessage(StudioBankFilter.SHOWING_ALL);
	}

	public void activateFromBankMenu()
	{
		attempt(StudioDiagnostics.Operation.BANK_FILTER, () ->
		{
			if (draft == null)
				throw new IllegalStateException("Open a setup in Builder first.");
			if (!filterBank.isSelected())
			{
				filterBank.setSelected(true);
				markDirty();
				renderBuilder();
			}
			syncBankFilter(true);
		});
	}

	public void clearFromBankMenu()
	{
		attempt(StudioDiagnostics.Operation.BANK_FILTER, () -> setBankFiltering(false));
	}

	public void layoutFromBankMenu(BankLayouts.Mode mode, boolean bottom)
	{
		attempt(StudioDiagnostics.Operation.BANK_LAYOUT, () ->
		{
			if (draft == null)
				throw new IllegalStateException("Open a setup in Builder first.");
			if (mode == BankLayouts.Mode.CUSTOM)
				throw new IllegalArgumentException("Choose Preset or Zigzag.");
			fieldsToDraft();
			editorLayout = mode;
			editorBottom = bottom;
			filterBank.setSelected(true);
			draft.add("layout", BankLayouts.generate(draft, mode, bottom));
			markDirty();
			renderBuilder();
			syncBankFilter(true);
			message("Loadout Studio layout changed to " + mode + ". Changes are saved automatically.");
		});
	}

	private void setBankFiltering(boolean enabled)
	{
		if (draft == null)
			return;
		filterBank.setSelected(enabled);
		fieldsToDraft();
		markDirty();
		syncBankFilter(enabled);
		renderBuilder();
	}

	private void rebuildDraftLayout()
	{
		draft.add("layout", BankLayouts.generate(draft, editorLayout, editorBottom));
		syncBankFilter();
	}
	private static final class Column extends JPanel implements javax.swing.Scrollable
	{
		Column()
		{
			setMinimumSize(new Dimension(0, 0));
			setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
			setAlignmentX(Component.LEFT_ALIGNMENT);
			setBackground(BG);
		}

		@Override
		protected void addImpl(Component child, Object constraints, int index)
		{
			if (child instanceof javax.swing.JComponent)
				((javax.swing.JComponent) child).setAlignmentX(Component.LEFT_ALIGNMENT);
			if (child instanceof JTextField || child instanceof JComboBox)
			{
				child.setPreferredSize(new Dimension(210, 30));
				child.setMaximumSize(new Dimension(500, 30));
			}
			if (child instanceof javax.swing.AbstractButton || child instanceof JLabel)
				child.setMaximumSize(new Dimension(500, Math.max(26, child.getPreferredSize().height)));
			if (child instanceof JPanel && !(child instanceof Column))
				child.setMaximumSize(new Dimension(500, child.getPreferredSize().height));
			if (getComponentCount() > 0)
				super.addImpl(javax.swing.Box.createVerticalStrut(5), null, -1);
			super.addImpl(child, constraints, index);
		}

		@Override
		public Dimension getPreferredScrollableViewportSize()
		{
			return new Dimension(220, 600);
		}

		@Override
		public boolean getScrollableTracksViewportWidth()
		{
			return true;
		}

		@Override
		public boolean getScrollableTracksViewportHeight()
		{
			return false;
		}

		@Override
		public int getScrollableUnitIncrement(java.awt.Rectangle r, int orientation, int direction)
		{
			return 18;
		}

		@Override
		public int getScrollableBlockIncrement(java.awt.Rectangle r, int orientation, int direction)
		{
			return Math.max(18, r.height - 18);
		}
	}
	@Override
	public Dimension getMinimumSize()
	{
		return new Dimension(0, 0);
	}

	private static JPanel vertical()
	{
		return new Column();
	}

	private static JLabel text(String text)
	{
		JLabel label = new JLabel(text);
		label.putClientProperty("html.disable", true);
		label.setAlignmentX(Component.LEFT_ALIGNMENT);
		label.setFont(BODY_FONT);
		label.setForeground(TEXT);
		return label;
	}

	private static void themeForm(Component component)
	{
		applyTheme(component);
	}

	static JTextArea info(String value, int rows)
	{
		JTextArea area = new JTextArea(value, rows, 18);
		area.setEditable(false);
		area.setLineWrap(true);
		area.setWrapStyleWord(true);
		area.setMaximumSize(new Dimension(500, rows * 18 + 8));
		return area;
	}

	private static JPanel card(String title, Component... children)
	{
		JPanel p = vertical();
		p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(OUTLINE),
				BorderFactory.createEmptyBorder(7, 7, 7, 7)));
		JLabel label = text(title);
		label.setName("sectionTitle");
		label.setForeground(GOLD);
		p.add(label);
		for (Component child : children)
			p.add(child);
		return p;
	}

	private JPanel disclosure(String title, Component content)
	{
		JPanel p = vertical();
		content.setVisible(expandedPanels.contains(title));
		JButton toggle = button((content.isVisible() ? "- " : "+ ") + disclosureTitle(title));
		toggle.setName("disclosure:" + title);
		toggle.setHorizontalAlignment(JButton.LEFT);
		toggle.putClientProperty("disclosure", true);
		toggle.addActionListener(e ->
		{
			boolean open = !content.isVisible();
			content.setVisible(open);
			if (open)
				expandedPanels.add(title);
			else
				expandedPanels.remove(title);
			toggle.setText((open ? "- " : "+ ") + disclosureTitle(title));
			for (Container ancestor = p; ancestor != null; ancestor = ancestor.getParent())
			{
				ancestor.invalidate();
				if (ancestor == this)
					break;
			}
			p.revalidate();
		});
		p.add(toggle);
		p.add(content);
		return p;
	}

	private String disclosureTitle(String title)
	{
		return ALTERNATIVES.equals(title) && alternativeGroups > 1
				? "Review alternatives (" + alternativeGroups + ")" : title;
	}

	private void updateNavigation()
	{
		for (int i = 0; i < navigation.size(); i++)
		{
			JButton b = navigation.get(i);
			boolean active = b.getText().equals(tabs.getTitleAt(tabs.getSelectedIndex()));
			b.setForeground(active ? GOLD : TEXT);
			b.setBackground(active ? StudioTheme.SELECTED : CONTROL);
			b.setBorder(BorderFactory.createCompoundBorder(
					BorderFactory.createMatteBorder(0, 0, 2, 0, active ? GOLD : OUTLINE),
					BorderFactory.createEmptyBorder(5, 6, 5, 6)));
		}
	}

	static JButton button(String label, Runnable action)
	{
		JButton button = button(label);
		button.addActionListener(e -> action.run());
		return button;
	}

	static JButton button(String label)
	{
		JButton button = new JButton(label);
		button.putClientProperty("html.disable", true);
		button.setFont(ACTION_FONT);
		button.setForeground(TEXT);
		button.setBackground(CONTROL);
		button.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(OUTLINE),
				BorderFactory.createEmptyBorder(5, 6, 5, 6)));
		button.setFocusPainted(true);
		button.setMargin(new Insets(5, 6, 5, 6));
		return button;
	}

	static JPanel row(Component... children)
	{
		JPanel p = new JPanel(new GridLayout(0, Math.max(1, Math.min(2, children.length)), 3, 3));
		p.setAlignmentX(Component.LEFT_ALIGNMENT);
		for (Component c : children)
			p.add(c);
		p.setMaximumSize(new Dimension(500, p.getPreferredSize().height));
		return p;
	}

	static JScrollPane scroll(Component c)
	{
		JScrollPane pane = new JScrollPane(c);
		pane.setMinimumSize(new Dimension(0, 0));
		pane.setBorder(null);
		pane.getVerticalScrollBar().setUnitIncrement(18);
		pane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		return pane;
	}

	private static void limitLength(javax.swing.text.JTextComponent field, int max)
	{
		((javax.swing.text.AbstractDocument) field.getDocument()).setDocumentFilter(new javax.swing.text.DocumentFilter()
		{
			@Override
			public void insertString(FilterBypass bypass, int offset, String text, javax.swing.text.AttributeSet attributes)
					throws javax.swing.text.BadLocationException
			{
				replace(bypass, offset, 0, text, attributes);
			}

			@Override
			public void replace(FilterBypass bypass, int offset, int length, String text,
					javax.swing.text.AttributeSet attributes) throws javax.swing.text.BadLocationException
			{
				String value = text == null ? "" : text;
				int room = Math.max(0, max - (bypass.getDocument().getLength() - length));
				if (value.length() > room)
				{
					if (room > 0 && Character.isHighSurrogate(value.charAt(room - 1)))
						room--;
					value = value.substring(0, room);
				}
				bypass.replace(offset, length, value, attributes);
			}
		});
	}

	static void watch(JTextField field, Runnable action)
	{
		field.getDocument().addDocumentListener(new DocumentListener()
		{
			public void insertUpdate(DocumentEvent e)
			{
				action.run();
			}

			public void removeUpdate(DocumentEvent e)
			{
				action.run();
			}

			public void changedUpdate(DocumentEvent e)
			{
				action.run();
			}
		});
	}

	private void message(String value)
	{
		if (!disposed)
		{
			for (JTextArea feedback : new JTextArea[]{libraryFeedback, builderFeedback, exportFeedback})
			{
				feedback.setVisible(false);
				feedback.setText("");
			}
			status.setText(value == null ? "Could not complete this action." : value);
			status.setToolTipText(status.getText());
		}
	}

	private void failure(String value)
	{
		message(value);
		if (disposed)
			return;
		JTextArea feedback = tabs.getSelectedIndex() == 0
				? libraryFeedback
				: tabs.getSelectedIndex() == 1 ? builderFeedback : tabs.getSelectedIndex() == 3 ? exportFeedback : null;
		if (feedback != null)
		{
			feedback.setText(status.getText());
			feedback.setToolTipText(status.getText());
			themeForm(feedback);
			feedback.setForeground(RED);
			feedback.setVisible(true);
			revalidate();
			repaint();
		}
	}

	private static String failureMessage(RuntimeException error)
	{
		String detail = error.getMessage();
		return detail == null || detail.trim().isEmpty()
				? "Could not complete this action (" + error.getClass().getSimpleName() + ")."
				: detail;
	}

	private void attempt(Runnable action)
	{
		attempt(StudioDiagnostics.Operation.UI_ACTION, action);
	}

	private void attempt(StudioDiagnostics.Operation operation, Runnable action)
	{
		long started = System.nanoTime();
		try
		{
			action.run();
			diagnostics.completed(operation, StudioDiagnostics.Outcome.SUCCESS, started);
		}
		catch (RuntimeException error)
		{
			diagnostics.failure(operation, error, started);
			failure(failureMessage(error));
		}
	}

	/** Saves pending edits under the current scope before {@code change} moves the host to another one. */
	public void switchScope(Runnable change)
	{
		autoSaveNow();
		change.run();
		reloadScope();
	}

	public void reloadScope()
	{
		dpsPanel.clearScenario();
		autoSaveTimer.stop();
		alternativeTimer.stop();
		alternativeRequestVersion++;
		diagnostics.enabled(host.settings().localDiagnostics());
		appliedAutoExpand = host.settings().autoShowAlternatives();
		autoShownAlternativeSession = null;
		if (!appliedAutoExpand)
			expandedPanels.remove("My gear alternatives");
		libraryOrder = host.settings().libraryOrder();
		ignoreAmmo.setSelected(host.settings().ignoreAmmoQuantities());
		liveActual = null;
		observedBank = null;
		observedPotionDoses = Map.of();
		observedBankFuzzy.clear();
		observedBankExact.clear();
		alternativeUndo = null;
		upgradeBefore = null;
		upgradeAfter = null;
		alternativeRows.removeAll();
		host.cancelItemInput();
		host.clearBankFilter();
		bankMessage("Bank filter off.");
		if (disposed)
			return;
		boolean recoveryFailed = false;
		recoveryUnreadable = false;
		if (wikiSuggestTimer != null)
			wikiSuggestTimer.stop();
		if (wikiPageTimer != null)
			wikiPageTimer.stop();
		wikiSearchRevision++;
		wikiPageRevision++;
		supersedeWikiPage();
		wikiPresetRows.removeAll();
		wikiPageStatus.setText("Choose a Wiki page to see its setups.");
		scope = host.scope();
		recoveryOwner = host.recoveryOwner();
		recovery = null;
		existingControls.removeAll();
		closeComparisonPicker();
		draft = null;
		editingId = null;
		dirty = false;
		differences.clear();
		session = UUID.randomUUID().toString();
		exportSetupId = null;
		clearExportPreview();
		exportFeedback.setVisible(false);
		exportFeedback.setText("");
		storageError = false;
		try
		{
			library = SetupLibrary.read(host.read(scope), gson);
		}
		catch (RuntimeException e)
		{
			library = new SetupLibrary();
			storageError = true;
			failure("Library could not be read. Existing data was not overwritten. Restore a backup before saving.");
		}
		try
		{
			recovery = DraftRecovery.decode(host.readRecovery(scope, recoveryOwner), gson);
		}
		catch (RuntimeException ex)
		{
			recoveryFailed = true;
			recoveryUnreadable = true;
			failure("Recovery data could not be read. It was not overwritten.");
		}
		renderRecovery();
		scopeLabel.setText(host.guestLibrary() ? "Local guest library" : "Character-specific library");
		renderLibrary();
		renderBuilder();
		if (!storageError && !recoveryFailed)
			message("Ready. Choose a saved setup, capture gear or search Wiki.");
	}

	private static Component named(Container root, String name)
	{
		for (Component child : root.getComponents())
		{
			if (name.equals(child.getName()))
				return child;
			if (child instanceof Container)
			{
				Component found = named((Container) child, name);
				if (found != null)
					return found;
			}
		}
		return null;
	}

	private static String pageAge(WikiClient.Page page)
	{
		if (page.fetchedAt < 1)
			return "";
		String date = java.time.Instant.ofEpochMilli(page.fetchedAt).atZone(java.time.ZoneId.systemDefault())
				.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
		return (page.stale ? "Stale cached source · " : page.cached ? "Cached source · " : "Fetched from Wiki · ")
				+ date;
	}

	private void persistRecovery()
	{
		if (disposed || rendering || !dirty || draft == null || recovery != null || recoveryUnreadable)
			return;
		try
		{
			host.saveRecovery(scope, recoveryOwner, DraftRecovery.encode(draft, editingId, editorSection,
					editorFavorite, editorLayout, editorBottom, ignoreAmmo.isSelected(), gson));
		}
		catch (IllegalArgumentException ex)
		{
			message(failureMessage(ex));
		}
		catch (RuntimeException ex)
		{
			message("Draft recovery could not be saved. Use Save or export a backup.");
		}
	}

	private void clearRecovery()
	{
		if (recoveryUnreadable)
			return;
		host.saveRecovery(scope, recoveryOwner, null);
		recovery = null;
		renderRecovery();
	}

	private void renderRecovery()
	{
		recoveryControls.removeAll();
		if (recoveryUnreadable)
		{
			recoveryControls.add(info("Recovery data could not be read. It is protected; save other drafts manually.", 3));
			recoveryControls.add(button("Discard unreadable recovery", () ->
			{
				String capturedScope = scope, owner = recoveryOwner;
				if (JOptionPane.showConfirmDialog(this, "Discard the unreadable recovery data?",
						"Discard recovery", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION
						&& sameLibrary(capturedScope, owner) && recoveryUnreadable)
				{
					host.saveRecovery(scope, recoveryOwner, null);
					recoveryUnreadable = false;
					renderRecovery();
				}
			}));
		}
		if (recovery != null)
		{
			recoveryControls.add(info("An unsaved draft is available for this character/profile. " +
					"Save other drafts manually until you restore or discard it.", 3));
			JButton restore = button("Restore draft", this::restoreRecovery);
			restore.setName("restoreDraft");
			recoveryControls.add(row(restore, button("Discard recovery", () ->
			{
				String capturedScope = scope, owner = recoveryOwner;
				discardRecovery(capturedScope, owner, JOptionPane.showConfirmDialog(this,
						"Discard this unsaved recovery? Saved setups stay intact.", "Discard recovery",
						JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION);
			})));
		}
		themeForm(recoveryControls);
		recoveryControls.revalidate();
		recoveryControls.repaint();
	}

	boolean discardRecovery(String capturedScope, String owner, boolean confirmed)
	{
		if (!confirmed || recovery == null || !sameLibrary(capturedScope, owner))
			return false;
		clearRecovery();
		return true;
	}

	private void restoreRecovery()
	{
		if (recovery == null)
			return;
		JsonObject value = recovery.deepCopy();
		if (!autoSaveNow())
			return;
		host.cancelItemInput();
		draft = value.getAsJsonObject("portable").deepCopy();
		editingId = DraftRecovery.optional(value, "editingId");
		if (editingId != null && library.find(editingId) == null)
			editingId = null;
		editorSection = DraftRecovery.optional(value, "section");
		editorFavorite = value.get("favorite").getAsBoolean();
		editorLayout = BankLayouts.Mode.valueOf(value.get("layout").getAsString());
		editorBottom = value.get("bottom").getAsBoolean();
		ignoreAmmo.setSelected(value.get("ignoreAmmo").getAsBoolean());
		dirty = true;
		session = UUID.randomUUID().toString();
		discardAlternativeUndo();
		differences.clear();
		recovery = null;
		renderRecovery();
		renderBuilder();
		persistRecovery();
		syncBankFilter();
		tabs.setSelectedIndex(1);
		message("Unsaved draft restored. Review it, then Save.");
	}

	private void showImportOptions()
	{
		existingControls.removeAll();
		existingControls.add(button("From installed plugins", this::showExisting));
		existingControls.add(button("Paste JSON / Bank Tag", this::importDialog));
		existingControls.add(button("From a file…", this::importFile));
		themeForm(existingControls);
		existingControls.revalidate();
	}

	private void showExisting()
	{
		String owner = recoveryOwner;
		existingControls.removeAll();
		existingControls.add(info("Reading setups from this RuneLite profile…", 2));
		existingControls.revalidate();
		host.existingSetups(result ->
		{
			if (disposed || !Objects.equals(owner, recoveryOwner))
				return;
			existingControls.removeAll();
			existingControls.add(info("Copy from installed plugins. Originals stay unchanged.", 2));
			if (!result.skipped.isEmpty())
			{
				JTextArea skipped = info(String.join("\n\n", result.skipped), 6);
				skipped.setName("skippedSetupDetails");
				JScrollPane details = scroll(skipped);
				details.setPreferredSize(new Dimension(176, 96));
				details.setMaximumSize(new Dimension(500, 96));
				existingControls.add(disclosure("Skipped setups (" + result.skipped.size() + ")", details));
			}
			SetupImportSelection.install(existingControls, result, () -> SetupLibrary.MAX_SETUPS - library.setups.size(),
					() -> !storageError, entry ->
					{
						if (!disposed && Objects.equals(owner, recoveryOwner))
							newDraft(entry.portable);
					}, (selected, copied) -> attempt(() ->
					{
						if (selected.isEmpty() || disposed || !Objects.equals(owner, recoveryOwner))
							return;
						int count = importCopies(selected);
						copied.run();
						message("Copied " + count + " setup(s); duplicate names were numbered.");
					}));
			existingControls.add(button("Close import list", () ->
			{
				existingControls.removeAll();
				existingControls.revalidate();
			}));
			if (!result.warnings.isEmpty())
			{
				Map<String, Integer> warningCounts = new LinkedHashMap<>();
				for (String warning : result.warnings)
					warningCounts.merge(warning, 1, Integer::sum);
				List<String> warnings = new ArrayList<>();
				warningCounts.forEach((warning, count) -> warnings.add(count > 1 ? count + " × " + warning : warning));
				existingControls.add(info(String.join("\n", warnings), 3));
			}
			themeForm(existingControls);
			existingControls.revalidate();
			existingControls.repaint();
		}, error ->
		{
			if (Objects.equals(owner, recoveryOwner))
			{
				existingControls.removeAll();
				existingControls.add(info(error, 3));
				themeForm(existingControls);
				existingControls.revalidate();
			}
		});
	}

	int importCopies(List<ExistingSetupReader.Entry> selected)
	{
		if (selected.size() > 100)
			throw new IllegalArgumentException("Copy at most 100 setups at once.");
		if (selected.size() > SetupLibrary.MAX_SETUPS - library.setups.size())
			throw new IllegalArgumentException("The selected copies exceed the remaining Library spaces.");
		int[] count = {0};
		commit(next ->
		{
			for (ExistingSetupReader.Entry candidate : selected)
			{

				SetupLibrary.Entry copy = new SetupLibrary.Entry(candidate.portable);
				SetupCodec.setup(copy.portable).addProperty("name", next.uniqueName(SetupCodec.name(copy.portable)));
				copy.favorite = candidate.favorite;
				if (candidate.section != null)
				{
					SetupLibrary.Section target = next.sections.stream()
							.filter(group -> group.name.equals(candidate.section)).findFirst().orElse(null);
					if (target == null)
					{
						target = new SetupLibrary.Section(candidate.section);
						next.sections.add(target);
					}
					copy.section = target.id;
				}
				copy.bankLayout = BankLayouts.infer(copy.portable);
				copy.zigzagBottomToTop = BankLayouts.inferBottom(copy.portable);
				next.setups.add(copy);
				count[0]++;
			}
		});
		return count[0];
	}

	private void commit(Consumer<SetupLibrary> change)
	{
		if (storageError)
			throw new IllegalStateException("Restore a valid library backup before saving.");
		SetupLibrary next = SetupLibrary.read(library.serialize(gson), gson);
		change.accept(next);
		String json = next.serialize(gson);
		host.save(scope, json);
		library = next;
		renderLibrary();
	}

	private JPanel libraryTab()
	{
		JPanel p = new JPanel(new BorderLayout(0, 8)), controls = vertical();
		JPanel toolbar = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.LEFT, 3, 0));
		toolbar.setName("libraryToolbar");
		toolbar.add(libraryTool("New setup", SidebarIcon.Kind.NEW,
				() -> createLocalDraft(SetupCodec.blank("New loadout"))));
		toolbar.add(libraryTool("Capture gear", SidebarIcon.Kind.CAPTURE, this::capture));
		JButton importSetup = libraryTool("Import setup", SidebarIcon.Kind.IMPORT, this::showImportOptions);
		importSetup.setText("Import…");
		importSetup.setPreferredSize(new Dimension(83, 28));
		toolbar.add(importSetup);
		toolbar.add(libraryTool("Sections", SidebarIcon.Kind.SECTIONS, this::manageSections));
		controls.add(toolbar);
		libraryFeedback.setName("libraryFeedback");
		libraryFeedback.setVisible(false);
		controls.add(libraryFeedback);
		JPanel searchBar = new JPanel(new BorderLayout(3, 0));
		searchBar.setName("librarySearchBar");
		JLabel searchIcon = text("");
		searchIcon.setIcon(new SidebarIcon(SidebarIcon.Kind.SEARCH));
		searchBar.add(searchIcon, BorderLayout.WEST);
		search.setName("librarySearch");
		search.setToolTipText("Search saved setups");
		search.getAccessibleContext().setAccessibleName("Search saved setups");
		searchBar.add(search, BorderLayout.CENTER);
		searchBar.add(libraryTool("Clear search", SidebarIcon.Kind.CLEAR, () -> search.setText("")), BorderLayout.EAST);
		controls.add(searchBar);
		controls.add(row(favorites, archived));
		favorites.setToolTipText("Show favorite setups only");
		archived.setToolTipText("Show archived setups");
		watch(search, this::renderLibrary);
		favorites.addActionListener(e -> renderLibrary());
		archived.addActionListener(e -> renderLibrary());
		controls.add(recoveryControls);
		controls.add(comparisonPicker);

		p.add(controls, BorderLayout.NORTH);
		JPanel libraryContent = vertical();
		libraryContent.add(existingControls);
		libraryContent.add(libraryRows);
		p.add(scroll(libraryContent), BorderLayout.CENTER);
		JPanel tools = vertical();
		tools.add(button("Diagnostics / report problem", this::showDiagnostics));
		tools.add(button("Copy library backup", this::backup));
		tools.add(button("Share setups / section", this::shareSetups));
		tools.add(button("Upgrade item in setups", this::upgradeItems));
		tools.add(button("Undo last upgrade", () -> attempt(this::undoUpgrade)));
		p.add(disclosure("Library tools", tools), BorderLayout.SOUTH);
		return p;
	}

	private static JButton libraryTool(String label, SidebarIcon.Kind icon, Runnable action)
	{
		JButton tool = button("", action);
		tool.setIcon(new SidebarIcon(icon));
		tool.setName("libraryTool:" + label);
		tool.setPreferredSize(new Dimension(28, 28));
		tool.setToolTipText(label);
		tool.getAccessibleContext().setAccessibleName(label);
		return tool;
	}

	private JPanel builderTab()
	{
		JPanel p = new JPanel(new BorderLayout(0, 8));
		p.add(builderTools, BorderLayout.NORTH);
		p.add(scroll(builder), BorderLayout.CENTER);
		return p;
	}

	private void sortLibraryEntries(List<SetupLibrary.Entry> entries)
	{
		if (libraryOrder == LoadoutStudioConfig.LibraryOrder.ALPHABETICAL)
			entries.sort(Comparator.comparing(e -> SetupCodec.name(e.portable), String.CASE_INSENSITIVE_ORDER));
		if (libraryOrder == LoadoutStudioConfig.LibraryOrder.RECENT)
			entries.sort(Comparator.comparingLong((SetupLibrary.Entry e) -> e.lastOpened).reversed());
		if (libraryOrder == LoadoutStudioConfig.LibraryOrder.FAVORITES)
			entries.sort(Comparator.comparing((SetupLibrary.Entry e) -> !e.favorite)
					.thenComparing(e -> SetupCodec.name(e.portable), String.CASE_INSENSITIVE_ORDER));
	}

	private void renderLibrary()
	{
		host.bankSections(bankSections(library));
		Component focused = focusOwnerIn(libraryRows);
		libraryRows.removeAll();
		String query = search.getText().trim().toLowerCase(java.util.Locale.ROOT);
		int matching = 0;
		List<SetupLibrary.Section> groups = new ArrayList<>();
		groups.add(new SetupLibrary.Section("Unfiled"));
		groups.get(0).id = null;
		groups.addAll(library.sections);
		for (SetupLibrary.Section group : groups)
		{
			List<SetupLibrary.Entry> records = new ArrayList<>();
			for (SetupLibrary.Entry entry : library.setups)
				if (Objects.equals(entry.section, group.id) && entry.archived == archived.isSelected()
						&& (!favorites.isSelected() || entry.favorite)
						&& LibraryTools.matches(entry, query, host::itemMatches))
					records.add(entry);
			sortLibraryEntries(records);
			matching += records.size();
			if (records.isEmpty() && (!query.isEmpty() || favorites.isSelected() || archived.isSelected()))
				continue;
			String groupId = group.id == null ? "" : group.id;
			boolean filtering = !query.isEmpty() || favorites.isSelected();
			boolean folded = collapsed.contains(groupId) && !filtering;
			JButton heading = button((folded ? "+ " : "- ") + group.name + " (" + records.size() + ")", () ->
			{
				if (!collapsed.add(groupId))
					collapsed.remove(groupId);
				renderLibrary();
			});
			heading.setName("libraryGroup:" + groupId);
			heading.setForeground(GOLD);
			heading.setAlignmentX(LEFT_ALIGNMENT);
			heading.setEnabled(!filtering);
			if (filtering)
				heading.setToolTipText("Matching sections stay expanded while filtering.");
			installLibraryTarget(heading, group.id);
			libraryRows.add(heading);
			if (folded)
				continue;
			for (SetupLibrary.Entry entry : records)
			{
				LibrarySetupRow setupRow = new LibrarySetupRow(entry.id, SetupCodec.name(entry.portable),
						entry.favorite, entry.archived, () -> open(entry),
						() -> attempt(() -> setLibraryFavorite(entry.id, !entry.favorite)),
						() -> attempt(() -> commit(l -> l.find(entry.id).archived = !entry.archived)),
						() -> confirmDeleteArchived(entry.id));
				installLibrarySource((JButton) setupRow.getComponent(0), entry.id, group.id);
				installLibraryTarget(setupRow, group.id);
				String rowOwner = recoveryOwner;
				javax.swing.JPopupMenu ordering = new javax.swing.JPopupMenu();
				javax.swing.JMenuItem copy = new javax.swing.JMenuItem("Copy as Inventory Setups JSON");
				copy.addActionListener(e -> attempt(StudioDiagnostics.Operation.EXPORT_COPY, () ->
				{
					if (disposed || !Objects.equals(rowOwner, recoveryOwner)
							|| Objects.equals(editingId, entry.id) && !autoSaveNow())
						return;
					SetupLibrary.Entry current = library.find(entry.id);
					if (current != null)
					{
						JsonObject portable = current.portable.deepCopy();
						SetupCodec.exportFavorite(portable, current.favorite);
						applyExportAmmoOption(portable, host.settings().ignoreAmmoQuantities());
						validateExportItems(portable);
						host.copyText(codec.inventory(portable, exportPretty.isSelected()));
						message("Copied Inventory Setup JSON. " + ConversionReview.inventory(portable));
					}
				}));
				ordering.add(copy);
				javax.swing.JMenuItem export = new javax.swing.JMenuItem("Export…");
				export.addActionListener(e ->
				{
					if (!disposed && Objects.equals(rowOwner, recoveryOwner))
						openExport(entry.id);
				});
				ordering.add(export);
				javax.swing.JMenuItem compare = new javax.swing.JMenuItem("Compare setups…");
				compare.addActionListener(e -> compareSavedSetups(entry.id, rowOwner));
				ordering.add(compare);
				for (int direction : new int[]{-1, 1})
				{
					javax.swing.JMenuItem move = new javax.swing.JMenuItem(direction < 0 ? "Move up" : "Move down");
					move.addActionListener(e ->
					{
						if (rowOwner.equals(recoveryOwner))
							attempt(() -> moveSetup(entry.id, direction));
					});
					ordering.add(move);
				}
				themeMenu(ordering);
				JButton setupButton = (JButton) setupRow.getComponent(0);
				setupButton.setComponentPopupMenu(ordering);
				setupButton.getInputMap(JComponent.WHEN_FOCUSED).put(
						javax.swing.KeyStroke.getKeyStroke("shift F10"), "setupActions");
				setupButton.getActionMap().put("setupActions", new javax.swing.AbstractAction()
				{
					@Override
					public void actionPerformed(java.awt.event.ActionEvent event)
					{
						showSidebarPopup(ordering, setupButton);
					}
				});
				libraryRows.add(setupRow);
			}
		}
		if (matching == 0)
		{
			boolean filtered = !query.isEmpty() || favorites.isSelected() || archived.isSelected();
			if (storageError)
				libraryRows.add(info("Your saved library could not be read. Import a library backup to restore it.", 3));
			else if (filtered)
			{
				libraryRows.add(info(!query.isEmpty() || favorites.isSelected()
						? "No setups match these filters."
						: "No archived setups.", 2));
				libraryRows.add(button("Clear filters", () ->
				{
					favorites.setSelected(false);
					archived.setSelected(false);
					search.setText("");
					renderLibrary();
				}));
			}
			else if (library.setups.isEmpty())
				libraryRows.add(card("Start a loadout", info(
						"Choose a Wiki setup, capture gear or start blank. Review items, Save, then open your Bank.",
						4), button("Find Wiki content", () -> tabs.setSelectedIndex(2)),
						button("Capture gear", this::capture),
						button("New setup", () -> createLocalDraft(SetupCodec.blank("New loadout")))));
			else
			{
				libraryRows.add(info("All saved setups are archived.", 2));
				libraryRows.add(button("Show archived", () ->
				{
					archived.setSelected(true);
					renderLibrary();
				}));
			}
		}
		themeForm(libraryRows);
		libraryRows.revalidate();
		libraryRows.repaint();
		restoreFocus(focused, libraryRows);
	}

	private static Component focusOwnerIn(Container... roots)
	{
		Component owner = java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
		if (owner != null)
			for (Container root : roots)
				if (SwingUtilities.isDescendingFrom(owner, root))
					return owner;
		return null;
	}

	private static void restoreFocus(Component focused, Container... roots)
	{
		if (focused == null || focused.isFocusOwner())
			return;
		for (Container root : roots)
			if (SwingUtilities.isDescendingFrom(focused, root))
			{
				focused.requestFocusInWindow();
				return;
			}
		if (focused.getName() == null)
			return;
		for (Container root : roots)
		{
			Component target = sameControl(root, focused);
			if (target != null)
			{
				target.requestFocusInWindow();
				return;
			}
		}
	}

	/** Finds the rebuilt control with the same name and, for item slots, the same container and index. */
	private static Component sameControl(Container root, Component focused)
	{
		for (Component child : root.getComponents())
		{
			if (focused.getName().equals(child.getName()) && sameSlot(child, focused))
				return child;
			if (child instanceof Container)
			{
				Component found = sameControl((Container) child, focused);
				if (found != null)
					return found;
			}
		}
		return null;
	}

	private static boolean sameSlot(Component a, Component b)
	{
		if (!(a instanceof javax.swing.JComponent) || !(b instanceof javax.swing.JComponent))
			return true;
		javax.swing.JComponent first = (javax.swing.JComponent) a, second = (javax.swing.JComponent) b;
		return Objects.equals(first.getClientProperty("slotContainer"), second.getClientProperty("slotContainer"))
				&& Objects.equals(first.getClientProperty("slotIndex"), second.getClientProperty("slotIndex"));
	}

	static List<BankSection> bankSections(SetupLibrary library)
	{
		Map<String, List<QuickLink>> links = new LinkedHashMap<>();
		for (SetupLibrary.Entry entry : library.setups)
			if (!entry.archived)
				links.computeIfAbsent(entry.section, id -> new ArrayList<>())
						.add(new QuickLink(entry.id, SetupCodec.name(entry.portable)));
		List<BankSection> sections = new ArrayList<>();
		for (SetupLibrary.Section section : library.sections)
			if (links.containsKey(section.id))
				sections.add(new BankSection(section.name, links.get(section.id)));
		if (links.containsKey(null))
			sections.add(new BankSection("Unfiled", links.get(null)));
		return sections;
	}

	private void confirmDeleteArchived(String id)
	{
		SetupLibrary.Entry entry = library.find(id);
		if (entry == null || !entry.archived)
			return;
		String capturedScope = scope, owner = recoveryOwner;
		String warning = "Permanently delete \"" + SetupCodec.name(entry.portable)
				+ "\" from your saved library?\nThis cannot be undone.";
		if (id.equals(editingId))
			warning += "\nThe open Builder draft and its unsaved changes will also be discarded.";
		Object[] options = {"Cancel", "Delete permanently"};
		int chosen = JOptionPane.showOptionDialog(this, warning, "Delete archived setup", JOptionPane.DEFAULT_OPTION,
				JOptionPane.WARNING_MESSAGE, null, options, options[0]);
		if (Objects.equals(capturedScope, scope) && Objects.equals(owner, recoveryOwner))
			attempt(() -> deleteArchived(id, chosen == 1));
	}

	boolean deleteArchived(String id, boolean confirmed)
	{
		SetupLibrary.Entry entry = library.find(id);
		if (!confirmed || entry == null || !entry.archived)
			return false;
		commit(l ->
		{
			if (!l.removeArchived(id))
				throw new IllegalStateException("Only archived setups can be deleted.");
		});
		if (id.equals(editingId))
		{
			host.cancelItemInput();
			session = UUID.randomUUID().toString();
			draft = null;
			editingId = null;
			dirty = false;
			discardAlternativeUndo();
			differences.clear();
			setupName.setText("");
			notes.setText("");
			code.setText("");
			if (recovery == null || id.equals(DraftRecovery.optional(recovery, "editingId")))
				clearRecovery();
			host.clearBankFilter();
			renderBuilder();
			tabs.setSelectedIndex(0);
		}
		else if (recovery != null && id.equals(DraftRecovery.optional(recovery, "editingId")))
			clearRecovery();
		message("Archived setup permanently deleted.");
		return true;
	}

	boolean autoSaveNow()
	{
		autoSaveTimer.stop();
		if (disposed || draft == null || !dirty)
			return true;
		if (!Objects.equals(scope, host.scope()) || !Objects.equals(recoveryOwner, host.recoveryOwner()))
			return false;
		saveDraft(false);
		return !dirty;
	}

	void open(SetupLibrary.Entry entry)
	{
		open(entry, false);
	}

	private void open(SetupLibrary.Entry entry, boolean fromBank)
	{
		if (!autoSaveNow())
			return;
		final SetupLibrary.Entry source = library.find(entry.id) == null ? entry : library.find(entry.id);
		host.cancelItemInput();
		ignoreAmmo.setSelected(host.settings().ignoreAmmoQuantities());
		draft = source.portable.deepCopy();
		editorLayout = source.bankLayout == null ? BankLayouts.infer(draft) : source.bankLayout;
		editorBottom = source.bankLayout == null ? BankLayouts.inferBottom(draft) : source.zigzagBottomToTop;
		editingId = source.id;
		editorSection = source.section;
		editorFavorite = source.favorite;
		dirty = false;
		differences.clear();
		session = UUID.randomUUID().toString();
		renderBuilder();
		syncBankFilter(fromBank);
		tabs.setSelectedIndex(1);
		String compactNotes = WikiParser.compactGeneratedNotes(notes.getText());
		if (!compactNotes.equals(notes.getText()))
			notes.setText(compactNotes);
		message("Opened saved setup. Changes are saved automatically.");
		alternativeRows.removeAll();
		alternativeUndo = null;
		if (library.find(source.id) != null)
			attempt(() -> commit(l -> l.find(source.id).lastOpened = System.currentTimeMillis()));
		host.requestGear();
		scheduleAlternatives();
		resolveDraftDefaults();
	}

	private void setLibraryFavorite(String id, boolean selected)
	{
		commit(next ->
		{
			SetupLibrary.Entry entry = next.find(id);
			if (entry == null)
				throw new IllegalStateException("Setup no longer exists.");
			entry.favorite = selected;
		});
		if (id.equals(editingId))
		{
			editorFavorite = selected;
			favorite.setSelected(selected);
			Component toggle = named(builderTools, "setupToggle:favorite");
			if (toggle instanceof JButton)
			{
				((JButton) toggle).putClientProperty("selected", selected);
				themeForm(toggle);
				toggle.repaint();
			}
			if (dirty)
				persistRecovery();
		}
		if (recovery != null && id.equals(DraftRecovery.optional(recovery, "editingId")))
		{
			JsonObject updated = recovery.deepCopy();
			updated.addProperty("favorite", selected);
			host.saveRecovery(scope, recoveryOwner, gson.toJson(updated));
			recovery = updated;
		}
	}

	void openSaved(String id)
	{
		SetupLibrary.Entry entry = library.find(id);
		if (entry != null && !entry.archived)
			open(entry, true);
	}

	void toggleBankFilter()
	{
		if (!disposed && draft != null)
			setBankFiltering(!filterBank.isSelected());
	}

	void newDraft(JsonObject p)
	{
		newDraft(p, false);
	}

	private void createLocalDraft(JsonObject source)
	{
		LoadoutStudioConfig settings = host.settings();
		String previous = session;
		newDraft(LoadoutDefaults.captured(source, settings));
		if (!previous.equals(session))
		{
			editorLayout = settings.defaultLayout() == LoadoutStudioConfig.DefaultLayout.ZIGZAG
					? BankLayouts.Mode.ZIGZAG
					: BankLayouts.Mode.PRESET;
			editorBottom = settings.defaultZigzagBottom();
			persistRecovery();
			renderBuilder();
		}
	}

	void preferencesChanged()
	{
		if (disposed)
			return;
		LoadoutStudioConfig settings = host.settings();
		int dot = notes.getCaret().getDot(), mark = notes.getCaret().getMark();
		if (draft != null)
			fieldsToDraft();
		diagnostics.enabled(settings.localDiagnostics());
		libraryOrder = settings.libraryOrder();
		ignoreAmmo.setSelected(settings.ignoreAmmoQuantities());
		alternativeTimer.stop();
		alternativeRequestVersion++;
		if (Boolean.TRUE.equals(appliedAutoExpand) && !settings.autoShowAlternatives())
			expandedPanels.remove("My gear alternatives");
		if (!Boolean.valueOf(settings.autoShowAlternatives()).equals(appliedAutoExpand))
			autoShownAlternativeSession = null;
		appliedAutoExpand = settings.autoShowAlternatives();
		if (alternativeUndo == null)
			alternativeRows.removeAll();
		renderLibrary();
		renderBuilder();
		notes.getCaret().setDot(Math.min(mark, notes.getDocument().getLength()));
		notes.getCaret().moveDot(Math.min(dot, notes.getDocument().getLength()));
		updateExportPreview();
		if (alternativeUndo == null && settings.autoAlternatives())
			scheduleAlternatives();
		revalidate();
		repaint();
	}

	private void newDraft(JsonObject p, boolean defaultsResolved)
	{
		SetupCodec.validate(p, false);
		if (!autoSaveNow())
			return;
		host.cancelItemInput();
		alternativeRows.removeAll();
		alternativeUndo = null;
		ignoreAmmo.setSelected(host.settings().ignoreAmmoQuantities());
		draft = p.deepCopy();
		SetupCodec.defaultHighlight(draft, false);
		editorLayout = BankLayouts.infer(draft);
		editorBottom = BankLayouts.inferBottom(draft);
		editingId = null;
		editorSection = null;
		editorFavorite = false;
		dirty = true;
		differences.clear();
		session = UUID.randomUUID().toString();
		renderBuilder();
		syncBankFilter();
		tabs.setSelectedIndex(1);
		persistRecovery();
		message("New draft. Review it, then Save to your library.");
		host.requestGear();
		scheduleAlternatives();
		if (!defaultsResolved)
			resolveDraftDefaults();
	}

	private boolean needsDefault(JsonElement item)
	{
		if (SetupCodec.id(item) == 0)
			return true;
		if (item == null || !item.isJsonObject() || !item.getAsJsonObject().has("label"))
			return false;
		JsonObject value = item.getAsJsonObject();
		int id = SetupCodec.id(item);
		return ItemCatalogue.legacyRingId(id, value.get("label").getAsString()) != id
				|| value.has("choices") && AutomaticItemExclusions.avoidDefault(id);
	}

	private void resolveDraftDefaults()
	{
		boolean needed = false;
		for (String key : new String[]{"eq", "inv", "rp", "qv", "bp"})
			for (JsonElement e : SetupCodec.setup(draft).has(key) && SetupCodec.setup(draft).get(key).isJsonArray()
					? SetupCodec.setup(draft).getAsJsonArray(key)
					: new JsonArray())
				if (needsDefault(e))
					needed = true;
		if (!needed)
			return;
		String token = session;
		JsonObject current = draft;
		host.whenItemsReady(error ->
		{
			if (disposed || error != null || !token.equals(session) || current != draft)
				return;
			int resolved = 0, unresolved = 0;
			for (String key : new String[]{"eq", "inv", "rp", "qv", "bp"})
				for (JsonElement entry : SetupCodec.setup(draft).has(key)
						&& SetupCodec.setup(draft).get(key).isJsonArray()
								? SetupCodec.setup(draft).getAsJsonArray(key)
								: new JsonArray())
					if (needsDefault(entry))
					{
						JsonObject item = entry.getAsJsonObject();
						int oldId = SetupCodec.id(item);
						ItemInfo first = host.defaultItem(WikiParser.defaultName(item));
						if (first != null)
						{
							if (oldId > 0)
								for (int i = 0; i < draft.getAsJsonArray("layout").size(); i++)
									if (draft.getAsJsonArray("layout").get(i).getAsInt() == oldId)
										draft.getAsJsonArray("layout").set(i,
												new com.google.gson.JsonPrimitive(first.id));
							item.addProperty("id", first.id);
							item.addProperty("label", first.name);
							itemCache.put(first.id, first);
							WikiParser.resolvedQuantity(item, first.stackable);
							resolved++;
						}
						else if (oldId > 0)
						{
							for (int i = 0; i < draft.getAsJsonArray("layout").size(); i++)
								if (draft.getAsJsonArray("layout").get(i).getAsInt() == oldId)
									draft.getAsJsonArray("layout").set(i, new com.google.gson.JsonPrimitive(-1));
							item.addProperty("id", 0);
							unresolved++;
						}
					}
			if (resolved > 0 || unresolved > 0)
			{
				rebuildDraftLayout();
				markDirty();
				renderBuilder();
				syncBankFilter();
				scheduleAlternatives();
				message("Applied first choices to " + resolved + " slot(s). " + unresolved
						+ " temporary item(s) need manual selection. Autosave is scheduled. Review the selected items.");
			}
		});
	}

	private void capture()
	{
		if (!autoSaveNow())
			return;
		String capturedScope = scope, token = session, owner = recoveryOwner;
		long revision = draftRevision;
		host.capture(p ->
		{
			if (disposed || !Objects.equals(scope, capturedScope) || !Objects.equals(owner, recoveryOwner)
					|| !token.equals(session))
				return;
			if (revision != draftRevision)
			{
				message("Capture cancelled because the Builder changed. Your edits were kept.");
				return;
			}
			dirty = false;
			createLocalDraft(p);
		}, this::failure);
	}

	private static final class Choice<T>
	{
		final T value;
		final String label;

		Choice(T value, String label)
		{
			this.value = value;
			this.label = label;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	private void manageSections()
	{
		String capturedScope = scope, owner = recoveryOwner;
		List<Choice<SetupLibrary.Section>> options = new ArrayList<>();
		options.add(new Choice<>(null, "+ New section"));
		for (int i = 0; i < library.sections.size(); i++)
		{
			SetupLibrary.Section section = library.sections.get(i);
			options.add(new Choice<>(section, (i + 1) + ". " + section.name));
		}
		@SuppressWarnings("unchecked")
		Choice<SetupLibrary.Section> choice = (Choice<SetupLibrary.Section>) JOptionPane.showInputDialog(this,
				"Choose a section", "Sections", JOptionPane.PLAIN_MESSAGE, null, options.toArray(), options.get(0));
		if (choice == null || !sameLibrary(capturedScope, owner))
			return;
		if (choice.value == null)
		{
			String name = JOptionPane.showInputDialog(this, "Section name (1–60 characters)");
			if (name != null)
				attempt(() -> addSection(name, capturedScope, owner));
		}
		else
		{
			SetupLibrary.Section chosen = choice.value;
			int action = JOptionPane.showOptionDialog(this, "Rename this section or move its setups to Unfiled.",
					chosen.name, JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null,
					new String[]{"Rename", "Remove section", "Cancel"}, "Rename");
			if (!sameLibrary(capturedScope, owner))
				return;
			if (action == 0)
			{
				String name = JOptionPane.showInputDialog(this, "Section name", chosen.name);
				if (name != null)
					attempt(() -> renameSection(chosen.id, name, capturedScope, owner));
			}
			else if (action == 1 && library.sections.stream().anyMatch(s -> s.id.equals(chosen.id)))
			{
				Object[] answers = {"Cancel", "Remove section"};
				int confirmed = JOptionPane.showOptionDialog(this, removeSectionPrompt(chosen.id), "Remove section",
						JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, answers, answers[0]);
				attempt(() -> removeSection(chosen.id, capturedScope, owner, confirmed == 1));
			}
		}
	}

	private boolean sameLibrary(String capturedScope, String owner)
	{
		return !disposed && Objects.equals(capturedScope, scope) && Objects.equals(owner, recoveryOwner)
				&& Objects.equals(scope, host.scope()) && Objects.equals(recoveryOwner, host.recoveryOwner());
	}

	boolean addSection(String name, String capturedScope, String owner)
	{
		if (!sameLibrary(capturedScope, owner))
			return false;
		commit(l -> l.sections.add(new SetupLibrary.Section(name.trim())));
		renderBuilder();
		return true;
	}

	boolean renameSection(String id, String name, String capturedScope, String owner)
	{
		if (!sameLibrary(capturedScope, owner))
			return false;
		commit(l -> l.sections.stream().filter(s -> s.id.equals(id)).findFirst()
				.orElseThrow(() -> new IllegalStateException("Section no longer exists.")).name = name.trim());
		renderBuilder();
		return true;
	}

	String removeSectionPrompt(String id)
	{
		SetupLibrary.Section chosen = library.sections.stream().filter(s -> s.id.equals(id)).findFirst().orElse(null);
		long moved = library.setups.stream().filter(e -> id.equals(e.section)).count();
		return "Remove section \"" + (chosen == null ? "" : chosen.name) + "\"?\n"
				+ (moved == 1 ? "1 setup moves" : moved + " setups move") + " to Unfiled.";
	}

	boolean removeSection(String id, String capturedScope, String owner, boolean confirmed)
	{
		if (!confirmed || !sameLibrary(capturedScope, owner))
			return false;
		commit(l -> l.removeSection(id));
		renderBuilder();
		return true;
	}

	private void markDirty()
	{
		if (rendering || draft == null)
			return;
		draftRevision++;
		dirty = true;
		draftLabel.setText("Saving changes...");
		setupName.setToolTipText(setupName.getText() + " - Autosave pending (Ctrl+S to save now)");
		fieldsToDraft();
		updateExportPreview();
		persistRecovery();
		autoSaveTimer.setRepeats(false);
		autoSaveTimer.restart();
		refreshGearComparison();
	}

	private void fieldsToDraft()
	{
		if (draft == null)
			return;
		JsonObject s = SetupCodec.setup(draft);
		s.addProperty("name", setupName.getText().trim());
		s.addProperty("sb", spellbook.getSelectedIndex());
		s.addProperty("notes", notes.getText());
		s.addProperty("fb", filterBank.isSelected());
	}

	private void renderBuilder()
	{
		if (disposed)
			return;
		bankMenuToken = draft == null ? null : session;
		dpsPanel.useSetup(draft, !Objects.equals(session, renderedSession));
		javax.swing.JViewport viewport = builder.getParent() instanceof javax.swing.JViewport
				? (javax.swing.JViewport) builder.getParent()
				: null;
		java.awt.Point viewportPosition = viewport != null && session.equals(renderedSession)
				? viewport.getViewPosition()
				: new java.awt.Point();
		String renderToken = session;
		if (!Objects.equals(session, renderedSession))
		{
			alternativeGroups = 0;
			closeComparisonPicker();
			bankMessage("");
		}
		renderedSession = session;
		Component focused = focusOwnerIn(builderTools, builder);
		rendering = true;
		try
		{
			builder.removeAll();
			builderTools.removeAll();
			if (draft == null)
			{
				builder.add(card("Build a loadout",
						info("Capture your gear, create a blank setup or choose a Wiki preset.", 3),
						button("Capture gear", this::capture),
						button("New setup", () -> createLocalDraft(SetupCodec.blank("New loadout"))),
						button("Find Wiki content", () -> tabs.setSelectedIndex(2))));
				builder.revalidate();
				builder.repaint();
				return;
			}
			JsonObject setup = SetupCodec.setup(draft);
			populateBuilderFields(setup);
			renderBuilderTools(setup);
			renderAlternativesPanel();
			renderLoadoutSlots(setup);
			renderLoadoutOptions(setup);
			renderBankOptions();
			renderSetupDetails();

		}
		finally
		{
			rendering = false;
			refreshGearComparison();
			themeForm(builderTools);
			themeForm(builder);
			builderTools.revalidate();
			builderTools.repaint();
			builder.revalidate();
			builder.repaint();
			restoreFocus(focused, builderTools, builder);
			if (viewport != null)
				SwingUtilities.invokeLater(() ->
				{
					if (!disposed && renderToken.equals(session))
						viewport.setViewPosition(new java.awt.Point(0, Math.min(viewportPosition.y,
								Math.max(0, builder.getPreferredSize().height - viewport.getExtentSize().height))));
				});
		}
	}

	private static void setTextKeepingCaret(javax.swing.text.JTextComponent field, String value)
	{
		if (field.getText().equals(value))
			return;
		int dot = field.getCaret().getDot(), mark = field.getCaret().getMark();
		field.setText(value);
		int length = field.getDocument().getLength();
		field.getCaret().setDot(Math.min(mark, length));
		field.getCaret().moveDot(Math.min(dot, length));
	}

	private void populateBuilderFields(JsonObject setup)
	{
		setTextKeepingCaret(setupName, SetupCodec.name(draft));
		setupName.setMaximumSize(new Dimension(500, 28));
		spellbook.setSelectedIndex(setup.has("sb") ? setup.get("sb").getAsInt() : 4);
		setTextKeepingCaret(notes,
				setup.has("notes") && !setup.get("notes").isJsonNull() ? setup.get("notes").getAsString() : "");
		notes.setLineWrap(true);
		notes.setWrapStyleWord(true);
		section.setRenderer(plainNames());
		section.removeAllItems();
		section.addItem(new Choice<>(null, "Unfiled"));
		int selectedSection = 0;
		for (SetupLibrary.Section group : library.sections)
		{
			section.addItem(new Choice<>(group.id, group.name));
			if (Objects.equals(group.id, editorSection))
				selectedSection = section.getItemCount() - 1;
		}
		section.setSelectedIndex(selectedSection);
		favorite.setSelected(editorFavorite);
	}

	private void renderBuilderTools(JsonObject setup)
	{
		setupName.setName("setupName");
		setupName.getAccessibleContext().setAccessibleName("Setup name");
		setupName.setToolTipText("Setup name");
		JPanel titleBar = new JPanel(new BorderLayout(4, 0));
		titleBar.add(setupName, BorderLayout.CENTER);
		titleBar.add(button("Save", () -> saveDraft(false)), BorderLayout.EAST);
		builderTools.add(titleBar);
		JPanel dpsRow = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 0, 0));
		dpsRow.add(dpsSummary);
		JButton export = button("Export…", () -> openExport(null));
		export.setName("setupExport");
		dpsRow.add(export);
		builderTools.add(dpsRow);
		addResolutionGuide();
		JPanel itemSearch = vertical();
		itemSearch.add(catalogueQuery);
		JScrollPane results = scroll(catalogueList);
		results.setPreferredSize(new Dimension(176, 96));
		results.setMaximumSize(new Dimension(500, 100));
		itemSearch.add(results);
		itemSearch.add(catalogueCount);
		itemSearch.add(button("Add to Inventory", this::addSelectedItem));
		builderTools.add(disclosure("Find items", itemSearch));

		draftLabel.setText(dirty ? "Saving changes..." : "Saved setup");
		setupName.setToolTipText(SetupCodec.name(draft) + " - " + draftLabel.getText());
		filterBank.setSelected(setup.has("fb") && setup.get("fb").getAsBoolean());
		bankLayout.setSelectedItem(editorLayout);
		bottomToTop.setSelected(editorBottom);
		bottomToTop.setEnabled(editorLayout == BankLayouts.Mode.ZIGZAG);
		JPanel setupActions = new JPanel(new GridLayout(1, 5, 3, 0));
		setupActions.setName("setupActions");
		setupActions.add(setupToggle("filter", 0, "Enable bank filtering", filterBank.isSelected(),
				() -> setBankFiltering(!filterBank.isSelected())));
		setupActions.add(setupToggle("unordered", 1, "Only highlight items missing from Inventory; ignore order",
				setup.has("uh") && setup.get("uh").getAsBoolean(), () ->
				{
					setup.addProperty("uh", !setup.has("uh") || !setup.get("uh").getAsBoolean());
					markDirty();
					renderBuilder();
				}));
		setupActions.add(setupToggle("highlight", 2, "Enable highlighting", highlighting(), () ->
		{
			setup.addProperty("hd", !highlighting());
			markDirty();
			renderBuilder();
		}));
		setupActions.add(setupToggle("color", 3, "Edit highlight color", true, () ->
		{
			Color color = javax.swing.JColorChooser.showDialog(this, "Highlight color", highlightColor());
			if (color != null)
			{
				setup.addProperty("hc", String.format("#FF%06X", color.getRGB() & 0xFFFFFF));
				markDirty();
				renderBuilder();
			}
		}));
		setupActions.add(setupToggle("favorite", 4, "Favorite this setup", favorite.isSelected(), () ->
		{
			favorite.doClick();
			renderBuilder();
		}));
		builderTools.add(setupActions);
		builderTools.add(bankStatus);
		builderTools.add(returnToLoadout);
		updateBankReturnVisibility();
		if (host.settings().showAttackOption())
			builderTools.add(text("Attack option: "
					+ (setup.has("ao") && !setup.get("ao").isJsonNull() && !setup.get("ao").getAsString().isEmpty()
							? setup.get("ao").getAsString()
							: "not specified")));
		JButton quickCompare = button("Check worn gear", this::compareGear);
		JButton compareSetups = button("Compare setups…", this::compareBuilderSetup);
		compareSetups.setName("compareBuilderSetup");
		quickCompare.setName("quickCompareGear");
		builderTools.add(compareSetups);
		builderTools.add(quickCompare);
		builderTools.add(builderComparisonPicker);
		builderFeedback.setName("builderFeedback");
		builderTools.add(builderFeedback);
		gearReadiness.setName("gearReadiness");
		builderTools.add(gearReadiness);
	}

	void openNpcDps(DpsNpc npc, JsonObject gear, int[] levels, DpsAttackMode attackMode)
	{
		if (disposed)
			return;
		dpsPanel.openNpc(npc, gear, levels, attackMode);
		tabs.setSelectedIndex(4);
	}

	void dpsMeasurementEnded()
	{
		if (!disposed)
			dpsPanel.measurementEnded();
	}

	void dpsPreferencesChanged(boolean defaultMagicBoost)
	{
		if (!disposed)
		{
			if (defaultMagicBoost)
				dpsPanel.defaultMagicBoostChanged();
			else
				dpsPanel.presetChanged();
		}
	}

	private void updateDpsSummary(String value, String target)
	{
		dpsSummary.setText(dpsPanel.usesBuilder() ? value : "DPS");
		dpsSummary.setToolTipText(dpsPanel.usesBuilder() ? target : "Open the DPS calculator");
		for (JLabel label : dpsComparisonLabels)
			label.setText("");
	}

	private void selectWornDpsGear()
	{
		String owner = recoveryOwner;
		dpsPanel.selectWornGear(success -> host.capture(success, this::message), () ->
				!disposed && Objects.equals(owner, recoveryOwner));
	}

	private void selectDpsSource(JButton anchor)
	{
		List<SetupLibrary.Entry> available = new ArrayList<>();
		DefaultListModel<String> names = new DefaultListModel<>();
		names.addElement("Worn equipment");
		names.addElement("Current Builder setup");
		for (SetupLibrary.Entry entry : library.setups)
			if (!entry.archived)
			{
				available.add(entry);
				names.addElement(SetupCodec.name(entry.portable));
			}
		String owner = recoveryOwner;
		JList<String> choices = new JList<>(names);
		choices.setName("dpsSavedSetups");
		javax.swing.DefaultListCellRenderer renderer = new javax.swing.DefaultListCellRenderer();
		renderer.putClientProperty("html.disable", true);
		choices.setCellRenderer(renderer);
		choices.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		choices.setVisibleRowCount(Math.min(8, names.size()));
		javax.swing.JPopupMenu popup = new javax.swing.JPopupMenu();
		Runnable choose = () ->
		{
			if (choices.isSelectionEmpty() || disposed || !Objects.equals(owner, recoveryOwner))
				return;
			popup.setVisible(false);
			int index = choices.getSelectedIndex();
			if (index == 0)
				selectWornDpsGear();
			else if (index == 1)
				dpsPanel.useBuilder(draft);
			else
			{
				SetupLibrary.Entry entry = library.find(available.get(index - 2).id);
				if (entry != null && !entry.archived)
					dpsPanel.useSavedGear(entry.portable, SetupCodec.name(entry.portable));
			}
		};
		choices.registerKeyboardAction(e -> choose.run(), javax.swing.KeyStroke.getKeyStroke("ENTER"),
				JComponent.WHEN_FOCUSED);
		choices.addMouseListener(new java.awt.event.MouseAdapter()
		{
			@Override
			public void mouseClicked(MouseEvent e)
			{
				int index = choices.locationToIndex(e.getPoint());
				if (SwingUtilities.isLeftMouseButton(e) && index >= 0
						&& choices.getCellBounds(index, index).contains(e.getPoint()))
				{
					choices.setSelectedIndex(index);
					choose.run();
				}
			}
		});
		JScrollPane results = scroll(choices);
		Dimension size = results.getPreferredSize();
		results.setPreferredSize(new Dimension(Math.min(200, Math.max(anchor.getWidth(), size.width)), size.height));
		popup.add(results);
		themeForm(results);
		StudioComponents.themeMenu(popup);
		showSidebarPopup(popup, anchor);
		choices.requestFocusInWindow();
	}

	private void showSidebarPopup(javax.swing.JPopupMenu popup, JComponent anchor)
	{
		java.awt.Point origin = SwingUtilities.convertPoint(anchor, 0, 0, this);
		Dimension size = popup.getPreferredSize();
		int x = Math.max(0, Math.min(origin.x, getWidth() - size.width));
		int y = origin.y + anchor.getHeight();
		if (y + size.height > getHeight() && origin.y >= size.height)
			y = origin.y - size.height;
		popup.show(anchor, x - origin.x, y - origin.y);
	}

	private void compareSavedSetups(String id, String owner)
	{
		SetupLibrary.Entry first = library.find(id);
		if (disposed || first == null || !Objects.equals(owner, recoveryOwner))
			return;
		openComparisonPicker(comparisonPicker, id, owner, first.portable, () ->
		{
			SetupLibrary.Entry current = library.find(id);
			return current == null ? null : current.portable;
		});
	}

	private void compareBuilderSetup()
	{
		if (draft == null)
			return;
		fieldsToDraft();
		String token = session;
		openComparisonPicker(builderComparisonPicker, editingId, recoveryOwner, draft, () ->
		{
			if (!token.equals(session) || draft == null)
				return null;
			fieldsToDraft();
			return draft;
		});
	}

	private void openComparisonPicker(JPanel picker, String excludedId, String owner, JsonObject first,
			java.util.function.Supplier<JsonObject> currentSetup)
	{
		List<SetupLibrary.Entry> choices = new ArrayList<>();
		for (SetupLibrary.Entry entry : library.setups)
			if (!entry.archived && !entry.id.equals(excludedId))
				choices.add(entry);
		if (choices.isEmpty())
		{
			message("Save another setup before comparing.");
			return;
		}
		JComboBox<Choice<String>> targets = new JComboBox<>();
		for (SetupLibrary.Entry entry : choices)
			targets.addItem(new Choice<>(entry.id, SetupCodec.name(entry.portable)));
		targets.setName("comparisonTarget");
		targets.setPrototypeDisplayValue(new Choice<>(null, "Choose a saved setup"));
		targets.setMinimumSize(new Dimension(0, 28));
		targets.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
		targets.setSelectedIndex(-1);
		JPanel form = vertical();
		form.setName("comparisonPicker");
		form.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(OUTLINE),
				BorderFactory.createEmptyBorder(6, 8, 6, 8)));
		form.add(text("Compare saved setups"));
		CompactStatusArea reference = new CompactStatusArea("From: " + SetupCodec.name(first));
		reference.setToolTipText(reference.getText());
		form.add(reference);
		JLabel label = text("Compare with");
		label.setLabelFor(targets);
		form.add(label);
		form.add(targets);
		JButton confirm = button("Compare", () ->
		{
			int selectedIndex = targets.getSelectedIndex();
			if (selectedIndex < 0 || disposed || !Objects.equals(owner, host.recoveryOwner()))
				return;
			JsonObject current = currentSetup.get();
			SetupLibrary.Entry selected = library.find(choices.get(selectedIndex).id);
			closeComparisonPicker();
			if (current == null || selected == null || selected.archived)
				message("That setup is no longer available. Choose another setup.");
			else
				showSavedComparison(current, selected.portable);
		});
		confirm.setName("runSetupComparison");
		confirm.setEnabled(false);
		targets.addActionListener(e ->
		{
			int selected = targets.getSelectedIndex();
			confirm.setEnabled(selected >= 0);
			targets.setToolTipText(selected >= 0 ? targets.getItemAt(selected).label : null);
		});
		JButton cancel = button("Cancel", () ->
		{
			closeComparisonPicker();
			if (picker == builderComparisonPicker)
				setupName.requestFocusInWindow();
			else
				search.requestFocusInWindow();
		});
		form.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(
				javax.swing.KeyStroke.getKeyStroke("ESCAPE"), "cancelComparison");
		form.getActionMap().put("cancelComparison", new javax.swing.AbstractAction()
		{
			@Override
			public void actionPerformed(java.awt.event.ActionEvent event)
			{
				cancel.doClick();
			}
		});
		form.add(row(confirm, cancel));
		themeForm(form);
		closeComparisonPicker();
		picker.add(form);
		picker.setVisible(true);
		picker.revalidate();
		picker.repaint();
		targets.requestFocusInWindow();
	}

	private void closeComparisonPicker()
	{
		for (JPanel picker : new JPanel[]{comparisonPicker, builderComparisonPicker})
		{
			picker.removeAll();
			picker.setVisible(false);
			picker.revalidate();
			picker.repaint();
		}
	}

	void showSavedComparison(JsonObject first, JsonObject second)
	{
		tabs.setSelectedIndex(4);
		dpsPanel.compareAfterCalculation(() -> updateSavedComparison(first, second));
		JScrollPane view = (JScrollPane) tabs.getSelectedComponent();
		view.getViewport().setViewPosition(new java.awt.Point());
	}

	private void updateSavedComparison(JsonObject first, JsonObject second)
	{
		long request = dpsPanel.comparisonVersion();
		String setups = SetupCodec.name(first) + " → " + SetupCodec.name(second);
		String changes = savedSetupChanges(first, second);
		dpsPanel.showComparison(request, setups, "", "", changes);
		java.util.function.Consumer<String> unavailable = reason ->
				dpsPanel.showComparison(request, setups, reason, "", changes);
		dpsPanel.evaluateRelatedGear(first, before ->
				dpsPanel.evaluateRelatedGear(second, after -> dpsPanel.showComparison(request, setups,
						dpsPanel.comparisonScope(), String.format(java.util.Locale.ROOT,
								"%.2f → %.2f DPS (%+.2f)", before, after, after - before), changes), unavailable),
				unavailable);
	}

	String savedSetupChanges(JsonObject first, JsonObject second)
	{
		StringBuilder text = new StringBuilder();
		JsonObject left = SetupCodec.setup(first), right = SetupCodec.setup(second);
		boolean changed = false;
		for (String key : new String[]{"eq", "inv", "rp", "qv", "bp"})
		{
			JsonArray a = left.has(key) ? left.getAsJsonArray(key) : new JsonArray();
			JsonArray b = right.has(key) ? right.getAsJsonArray(key) : new JsonArray();
			for (int i = 0; i < Math.max(a.size(), b.size()); i++)
			{
				JsonElement from = i < a.size() ? a.get(i) : JsonNull.INSTANCE;
				JsonElement to = i < b.size() ? b.get(i) : JsonNull.INSTANCE;
				if (SetupCodec.id(from) == SetupCodec.id(to) && SetupCodec.quantity(from) == SetupCodec.quantity(to))
					continue;
				String slot = key.equals("eq") ? EQUIPMENT[i] : key.equals("inv") ? "Inventory " + (i + 1)
						: key.equals("rp") ? "Rune Pouch " + (i + 1) : key.equals("qv") ? "Quiver" : "Bolt Pouch " + (i + 1);
				if (changed)
					text.append('\n');
				text.append(slot).append(": ").append(comparisonItem(from))
						.append(" → ").append(comparisonItem(to));
				changed = true;
			}
		}
		for (String key : new String[]{"afi", "sb", "ao"})
			if (!Objects.equals(left.get(key), right.get(key)))
			{
				if (changed)
					text.append('\n');
				text.append(key.equals("afi") ? "Additional filtered items differ."
						: key.equals("sb") ? "Spellbook differs." : "Attack option differs.");
				changed = true;
			}
		if (!changed)
			text.append("Items and quantities match.");
		return text.toString();
	}

	private String comparisonItem(JsonElement item)
	{
		int id = SetupCodec.id(item);
		if (id < 0)
			return "Empty";
		JsonObject object = item.getAsJsonObject();
		String name = object.has("label") ? object.get("label").getAsString()
				: itemCache.containsKey(id) ? itemCache.get(id).name : "Item " + id;
		return SetupCodec.quantity(item) > 1 ? name + " ×" + SetupCodec.quantity(item) : name;
	}

	private void suggestOwnedGear()
	{
		if (draft == null || !dpsPanel.usesBuilder() || !dpsPanel.ready())
		{
			message("Open gear in Builder and calculate DPS before asking for owned suggestions.");
			return;
		}
		String token = session;
		long revision = draftRevision, calculation = dpsPanel.revision();
		JsonObject source = draft.deepCopy();
		message("Checking compatible owned replacements…");
		host.availableGear(source, stock ->
		{
			if (!suggestionCurrent(token, revision, calculation))
				return;
			if (stock.observedAt == 0)
			{
				message("Open your Bank to check owned gear.");
				return;
			}
			List<OwnedGear.Proposal> proposals = stock.alternatives(source, host::defaultItem);
			dpsPanel.evaluateRelatedGear(source, original -> rankOwnedProposals(stock, source, proposals, 0,
					new LinkedHashMap<>(), original, token, revision, calculation), this::failure);
		}, this::failure);
	}

	private boolean suggestionCurrent(String token, long revision, long calculation)
	{
		return !disposed && token.equals(session) && revision == draftRevision && calculation == dpsPanel.revision();
	}

	private void rankOwnedProposals(OwnedGear stock, JsonObject source, List<OwnedGear.Proposal> proposals, int index,
			Map<OwnedGear.Proposal, ItemInfo> selected, double dps, String token, long revision, long calculation)
	{
		if (!suggestionCurrent(token, revision, calculation))
			return;
		if (index == proposals.size())
		{
			if (selected.isEmpty())
			{
				message("No comparable owned replacements found for this setup.");
				return;
			}
			JsonObject result = suggestedDraft(source, selected);
			JsonObject setup = SetupCodec.setup(result);
			String name = SetupCodec.name(source);
			setup.addProperty("name", name.substring(0, Math.min(42, name.length())) + " (owned)");
			setup.addProperty("fb", false);
			result.add("layout", BankLayouts.generate(result, editorLayout, editorBottom));
			newDraft(result);
			message(String.format(java.util.Locale.ROOT, "Review %d owned replacements · %.2f estimated DPS.",
					selected.size(), dps));
			return;
		}
		OwnedGear.Proposal proposal = proposals.get(index);
		List<ItemInfo> available = new ArrayList<>();
		for (ItemInfo candidate : proposal.choices)
		{
			if (!candidate.stackable && SetupCodec.quantity(proposal.before) > 1)
				continue;
			selected.put(proposal, candidate);
			try
			{
				stock.requireReplacementStock(source, selected);
				available.add(candidate);
			}
			catch (IllegalStateException ignored)
			{
				// Other slots already require this stock.
			}
		}
		selected.remove(proposal);
		if (proposal.container.equals("inv") && !available.isEmpty())
			selected.put(proposal, available.get(0));
		if (proposal.container.equals("eq") && !available.isEmpty())
			rankOwnedSlot(stock, source, proposals, index, selected, available, 0, null, dps,
					token, revision, calculation);
		else
			rankOwnedProposals(stock, source, proposals, index + 1, selected, dps, token, revision, calculation);
	}

	private void rankOwnedSlot(OwnedGear stock, JsonObject source, List<OwnedGear.Proposal> proposals, int index,
			Map<OwnedGear.Proposal, ItemInfo> selected, List<ItemInfo> choices, int next, ItemInfo best, double dps,
			String token, long revision, long calculation)
	{
		if (!suggestionCurrent(token, revision, calculation))
			return;
		OwnedGear.Proposal proposal = proposals.get(index);
		if (next == choices.size())
		{
			if (best == null)
				selected.remove(proposal);
			else
				selected.put(proposal, best);
			rankOwnedProposals(stock, source, proposals, index + 1, selected, dps, token, revision, calculation);
			return;
		}
		ItemInfo candidate = choices.get(next);
		selected.put(proposal, candidate);
		dpsPanel.evaluateRelatedGear(suggestedDraft(source, selected), score ->
				rankOwnedSlot(stock, source, proposals, index, selected, choices, next + 1,
						best == null || score > dps ? candidate : best, best == null || score > dps ? score : dps,
						token, revision, calculation), reason ->
				rankOwnedSlot(stock, source, proposals, index, selected, choices, next + 1, best, dps,
						token, revision, calculation));
	}

	private static JsonObject suggestedDraft(JsonObject source, Map<OwnedGear.Proposal, ItemInfo> selected)
	{
		JsonObject draft = source.deepCopy();
		for (Map.Entry<OwnedGear.Proposal, ItemInfo> entry : selected.entrySet())
		{
			OwnedGear.Proposal slot = entry.getKey();
			JsonObject item = slot.before.getAsJsonObject().deepCopy();
			item.addProperty("id", entry.getValue().id);
			item.addProperty("label", entry.getValue().name);
			SetupCodec.setup(draft).getAsJsonArray(slot.container).set(slot.index, item);
		}
		return draft;
	}

	private void renderAlternativesPanel()
	{
		JPanel alternatives = vertical();
		alternativesContent = alternatives;
		if (!host.settings().autoAlternatives())
			alternatives.add(button("Refresh alternatives", this::refreshAlternatives));
		alternatives.add(alternativeRows);
		builder.add(disclosure(ALTERNATIVES, alternatives));
	}

	private void renderLoadoutSlots(JsonObject setup)
	{
		JPanel inventory = itemGrid(7, 4);
		inventory.setName("inventoryGrid");
		for (int i = 0; i < 28; i++)
			inventory.add(slot("inv", i));
		builder.add(loadoutSection("Inventory", inventory));
		JPanel runes = itemGrid(1, 4);
		for (int i = 0; i < 4; i++)
			runes.add(slot("rp", i));
		builder.add(loadoutSection("Rune Pouch", runes));
		if (setup.has("bp") && setup.get("bp").isJsonArray())
		{
			JPanel bolts = itemGrid(1, 4);
			for (int i = 0; i < 4; i++)
				bolts.add(slot("bp", i));
			builder.add(loadoutSection("Bolt Pouch", bolts));
		}

		JPanel equipment = new JPanel(new GridBagLayout());
		equipment.setName("equipmentGrid");
		int[][] positions = {{0, 1, 0}, {1, 0, 1}, {2, 1, 1}, {13, 2, 1}, {3, 0, 2}, {4, 1, 2}, {5, 2, 2}, {7, 1, 3},
				{9, 0, 4}, {10, 1, 4}, {12, 2, 4}};
		for (int[] position : positions)
		{
			GridBagConstraints c = new GridBagConstraints();
			c.gridx = position[1];
			c.gridy = position[2];
			c.insets = new Insets(0, 0, 0, 0);
			equipment.add(slot("eq", position[0]), c);
		}
		equipment.setPreferredSize(new Dimension(132, 220));
		builder.add(loadoutSection("Equipment", equipment));
		spellbook.setBorder(highlighting() && differences.contains("spellbook")
				? BorderFactory.createLineBorder(highlightColor(), 2)
				: javax.swing.UIManager.getBorder("ComboBox.border"));
		spellbook.setPreferredSize(new Dimension(132, 28));
		builder.add(loadoutSection("Spellbook", spellbook));
		JPanel quiver = itemGrid(1, 1);
		quiver.add(slot("qv", 0));
		builder.add(loadoutSection("Quiver", quiver));

		int extraCount = Math.max(4, ((setup.getAsJsonObject("afi").size() + 3) / 4) * 4);
		JPanel extras = itemGrid(extraCount / 4, 4);
		for (int i = 0; i < extraCount; i++)
			extras.add(slot("afi", i));
		builder.add(loadoutSection("Additional filtered items", extras));
		notes.setName("loadoutNotes");
		notes.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
		builder.add(loadoutSection("Notes", notes));
	}

	private void renderLoadoutOptions(JsonObject setup)
	{
		JPanel loadoutOptions = vertical();
		loadoutOptions.add(button("Max pouch runes (16k)", () ->
		{
			for (JsonElement e : setup.getAsJsonArray("rp"))
				if (!e.isJsonNull())
					e.getAsJsonObject().addProperty("q", 16000);
			markDirty();
			renderBuilder();
		}));
		loadoutOptions.add(button("Add Bolt Pouch slots", () ->
		{
			if (!setup.has("bp") || !setup.get("bp").isJsonArray())
				setup.add("bp", SetupCodec.empty(4));
			markDirty();
			renderBuilder();
		}));
		loadoutOptions.add(button("Capture attack option", () ->
		{
			String token = session;
			host.capture(actual ->
			{
				if (!disposed && token.equals(session))
				{
					JsonObject current = SetupCodec.setup(actual);
					setup.addProperty("ao", current.has("ao") ? current.get("ao").getAsString() : "");
					markDirty();
					renderBuilder();
				}
			}, this::failure);
		}));
		loadoutOptions.add(button("Ignore attack option", () ->
		{
			setup.remove("ao");
			markDirty();
			renderBuilder();
		}));
		if (setup.has("ao") && !setup.get("ao").isJsonNull() && !setup.get("ao").getAsString().isEmpty())
			loadoutOptions.add(info("Attack option: " + setup.get("ao").getAsString(), 1));
		JButton addFiltered = button("Add filtered item",
				() -> editSlot("afi", SetupCodec.setup(draft).getAsJsonObject("afi").size()));
		addFiltered.setEnabled(setup.getAsJsonObject("afi").size() < 256);
		loadoutOptions.add(addFiltered);
		builder.add(disclosure("Loadout options", loadoutOptions));
	}

	private void renderBankOptions()
	{
		JPanel bankOptions = vertical();
		bankOptions.add(bankLayout);
		bankOptions.add(bottomToTop);
		bankOptions.add(button("Move bank item", () -> attempt(this::moveBankItem)));
		builder.add(disclosure("Bank filtering and layout", bankOptions));
	}

	private void moveBankItem()
	{
		String token = session;
		JsonArray layout = draft.getAsJsonArray("layout");
		JComboBox<String> source = new JComboBox<>();
		List<Integer> positions = new ArrayList<>();
		for (int i = 0; i < layout.size(); i++)
		{
			int id = layout.get(i).getAsInt();
			if (id > 0)
			{
				positions.add(i);
				ItemInfo info = itemCache.get(id);
				source.addItem((i + 1) + ": " + (info == null ? "Item " + id : info.name));
			}
		}
		if (positions.isEmpty())
			throw new IllegalStateException("Add an item to the Bank layout first.");
		javax.swing.JSpinner destination = new javax.swing.JSpinner(
				new javax.swing.SpinnerNumberModel(1, 1, 8192, 1));
		JPanel form = vertical();
		form.add(text("Item to move"));
		form.add(source);
		form.add(text("Destination slot (8 slots per row)"));
		form.add(destination);
		if (!StudioComponents.confirm(this, form, "Move bank item", "Move item") || disposed || !token.equals(session)
				|| layout != draft.getAsJsonArray("layout"))
			return;
		try
		{
			destination.commitEdit();
		}
		catch (java.text.ParseException ex)
		{
			throw new IllegalArgumentException("Enter a destination slot from 1 to 8192.");
		}
		int from = positions.get(source.getSelectedIndex()), to = (Integer) destination.getValue() - 1;
		if (from == to)
			return;
		while (layout.size() <= to)
			layout.add(-1);
		JsonElement item = layout.get(from);
		layout.set(from, layout.get(to));
		layout.set(to, item);
		editorLayout = BankLayouts.Mode.CUSTOM;
		markDirty();
		renderBuilder();
		syncBankFilter();
		message("Bank layout updated. Changes are saved automatically.");
	}

	private void renderSetupDetails()
	{
		JPanel details = vertical();
		details.add(text("Section"));
		details.add(section);
		JTextField newSection = new JTextField();
		newSection.setName("builderNewSection");
		newSection.setToolTipText("New section name (1–60 characters)");
		details.add(newSection);
		Runnable addSection = () -> attempt(() -> createBuilderSection(newSection.getText()));
		newSection.addActionListener(e -> addSection.run());
		details.add(button("+ Create section", addSection));
		details.add(button("Save copy", () -> saveDraft(true)));
		builder.add(disclosure("Setup details", details));
	}

	void createBuilderSection(String input)
	{
		String name = input == null ? "" : input.trim();
		if (name.isEmpty() || name.length() > 60)
			throw new IllegalArgumentException("Section name must be 1–60 characters.");
		fieldsToDraft();
		SetupLibrary.Section chosen = library.sections.stream().filter(s -> s.name.equalsIgnoreCase(name)).findFirst()
				.orElse(null);
		if (chosen == null)
		{
			chosen = new SetupLibrary.Section(name);
			SetupLibrary.Section created = chosen;
			commit(l -> l.sections.add(created));
		}
		editorSection = chosen.id;
		markDirty();
		renderBuilder();
		message("Section selected. Autosave is scheduled.");
	}

	private void addResolutionGuide()
	{
		int remaining = 0;
		String targetKey = null;
		int targetIndex = 0;
		JsonObject target = null;
		for (String key : new String[]{"eq", "inv", "rp", "qv", "bp"})
		{
			JsonArray items = SetupCodec.setup(draft).has(key) && SetupCodec.setup(draft).get(key).isJsonArray()
					? SetupCodec.setup(draft).getAsJsonArray(key)
					: new JsonArray();
			for (int i = 0; i < items.size(); i++)
				if (!items.get(i).isJsonNull())
				{
					JsonObject item = items.get(i).getAsJsonObject();
					if (SetupCodec.id(item) == 0 || item.has("q") && item.get("q").isJsonNull())
					{
						remaining++;
						if (target == null)
						{
							target = item;
							targetKey = key;
							targetIndex = i;
						}
					}
				}
		}
		if (target == null)
			return;
		JTextArea guide = new CompactStatusArea(
				remaining + " slots need review. Click ? to search; right-click a slot to set its quantity.");
		guide.setName("resolutionGuide");
		builderTools.add(guide);
	}

	private JButton setupToggle(String name, int icon, String tooltip, boolean selected, Runnable action)
	{
		JButton button = button("", action);
		button.setName("setupToggle:" + name);
		button.putClientProperty("selected", selected);
		button.setIcon(new SetupActionIcon(icon, highlightColor()));
		button.setToolTipText(tooltip);
		button.getAccessibleContext().setAccessibleName(tooltip);
		button.setPreferredSize(new Dimension(30, 26));
		return button;
	}

	private boolean highlighting()
	{
		return draft != null && SetupCodec.setup(draft).has("hd") && SetupCodec.setup(draft).get("hd").getAsBoolean();
	}

	private Color highlightColor()
	{
		try
		{
			return new Color((int) Long.parseLong(SetupCodec.setup(draft).get("hc").getAsString().replace("#", ""), 16),
					true);
		}
		catch (RuntimeException ex)
		{
			return RED;
		}
	}

	private static JPanel itemGrid(int rows, int columns)
	{
		JPanel grid = new JPanel(new GridLayout(rows, columns, 0, 0));
		grid.setPreferredSize(new Dimension(columns * 44, rows * 44));
		return grid;
	}

	private static JPanel loadoutSection(String title, Component content)
	{
		JPanel section = new JPanel(new BorderLayout(0, 6))
		{
			@Override
			public Dimension getMaximumSize()
			{
				return new Dimension(500, getPreferredSize().height);
			}
		};
		section.setName("loadoutSection:" + title);
		section.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, OUTLINE),
				BorderFactory.createEmptyBorder(10, 4, 8, 4)));
		JLabel label = text(title.toUpperCase(java.util.Locale.ROOT));
		label.setName("loadoutSectionTitle");
		label.setFont(StudioTheme.SECTION);
		label.setHorizontalAlignment(JLabel.LEFT);
		label.setForeground(GOLD);
		section.add(label, BorderLayout.NORTH);
		JPanel centered = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 0, 0));
		centered.add(content);
		section.add(centered, BorderLayout.CENTER);
		return section;
	}

	private int firstEmpty()
	{
		JsonArray inv = SetupCodec.setup(draft).getAsJsonArray("inv");
		for (int i = 0; i < 28; i++)
			if (inv.get(i).isJsonNull())
				return i;
		return -1;
	}

	private JsonElement get(String key, int index)
	{
		JsonObject s = SetupCodec.setup(draft);
		if (key.equals("afi"))
		{
			List<JsonElement> entries = new ArrayList<>();
			for (Map.Entry<String, JsonElement> e : s.getAsJsonObject(key).entrySet())
				entries.add(e.getValue());
			return index < entries.size() ? entries.get(index) : JsonNull.INSTANCE;
		}
		JsonArray a = s.has(key) && s.get(key).isJsonArray() ? s.getAsJsonArray(key) : new JsonArray();
		return index < a.size() ? a.get(index) : JsonNull.INSTANCE;
	}

	private void put(String key, int index, JsonElement value)
	{
		JsonObject s = SetupCodec.setup(draft);
		if (key.equals("afi"))
		{
			JsonObject extras = s.getAsJsonObject(key);
			List<String> keys = new ArrayList<>(extras.keySet());
			if (index >= keys.size() && extras.size() >= 256 && value != null && !value.isJsonNull())
				throw new IllegalArgumentException("Additional filtered items are limited to 256.");
			JsonObject updated = new JsonObject();
			for (int i = 0; i < keys.size(); i++)
				if (i != index)
					updated.add(keys.get(i), extras.get(keys.get(i)));
				else if (value != null && !value.isJsonNull())
					updated.add(String.valueOf(SetupCodec.id(value)), value);
			if (index >= keys.size() && value != null && !value.isJsonNull())
				updated.add(String.valueOf(SetupCodec.id(value)), value);
			s.add(key, updated);
		}
		else
		{
			JsonArray a = s.getAsJsonArray(key);
			while (a.size() <= index)
				a.add(JsonNull.INSTANCE);
			a.set(index, value == null ? JsonNull.INSTANCE : value);
		}
	}
	private static final String[] EQUIPMENT = {"Head", "Cape", "Neck", "Weapon", "Body", "Shield", "", "Legs", "",
			"Hands", "Feet", "", "Ring", "Ammo"};
	private JButton slot(String key, int index)
	{
		JsonElement entry = get(key, index);
		int id = SetupCodec.id(entry);
		String empty = "";
		String container = key.equals("eq")
				? EQUIPMENT[index]
				: key.equals("inv")
						? "Inventory"
						: key.equals("rp")
								? "Rune Pouch"
								: key.equals("bp")
										? "Bolt Pouch"
										: key.equals("qv") ? "Quiver" : "Additional filtered items";
		LoadoutSlotButton button = new LoadoutSlotButton(id > 0 ? String.valueOf(id) : id == 0 ? "?" : empty);
		button.addActionListener(e ->
		{
			if (id > 0 && (key.equals("eq") || key.equals("inv")) && differences.contains(key + ":" + index)
					&& !SlotPreferences.required(entry))
				openSlotAlternatives(button, key, index);
			else
				editSlot(key, index);
		});
		button.setName("itemSlot");
		button.putClientProperty("slotContainer", key);
		button.putClientProperty("slotIndex", index);
		button.setPreferredSize(new Dimension(44, 44));
		button.setMinimumSize(new Dimension(44, 44));
		button.setBackground(SLOT);
		button.setFont(FontManager.getRunescapeSmallFont());
		button.setMargin(new Insets(1, 1, 1, 1));
		button.setForeground(GOLD);
		button.setBorder(BorderFactory.createLineBorder(slotDifferent(key + ":" + index) ? highlightColor() : BG,
				slotDifferent(key + ":" + index) ? 2 : 1));
		button.fuzzy(!entry.isJsonNull() && entry.getAsJsonObject().has("f")
				&& entry.getAsJsonObject().get("f").getAsBoolean());
		button.setRolloverEnabled(true);
		button.setContentAreaFilled(true);
		button.getModel().addChangeListener(e -> button.setBorder(BorderFactory.createLineBorder(
				slotDifferent(key + ":" + index) ? highlightColor() : button.getModel().isRollover() ? OUTLINE : BG)));
		button.getAccessibleContext()
				.setAccessibleName((container + " slot " + (index + 1)) + (id < 0 ? " - empty" : " - edit item"));
		if (id < 0)
			button.setToolTipText("Empty " + container + " slot - click to add an item");
		if (id == 0)
			button.setToolTipText((entry.getAsJsonObject().has("label")
					? entry.getAsJsonObject().get("label").getAsString()
					: "Unresolved item") + " · choose an exact Item ID");
		if (id > 0)
			host.describe(id, info ->
			{
				if (disposed)
					return;
				itemCache.put(id, info);
				button.itemIcon(info.icon);
				button.setText(info.icon == null ? "!" : "");
				button.amount(SetupCodec.unlimited(entry)
						? "∞"
						: key.equals("rp") && SetupCodec.quantity(entry) == 0
								? "?"
								: SetupCodec.quantity(entry) > 1 || key.equals("rp")
										? compact(SetupCodec.quantity(entry))
										: "");
				button.setToolTipText(info.name + " · " + id + " · quantity "
						+ (SetupCodec.unlimited(entry)
								? "unlimited (quantity ignored)"
								: SetupCodec.quantity(entry) == 0 ? "unknown" : SetupCodec.quantity(entry)));
				if (key.equals("rp") && SetupCodec.quantity(entry) > 16000)
					button.setToolTipText(button.getToolTipText() + " - effective pouch target 16000 (capacity)");
				if (SlotPreferences.required(entry))
					button.setToolTipText("Required · " + button.getToolTipText());
				button.putClientProperty("baseTooltip", button.getToolTipText());
				int amount = SetupCodec.quantity(entry);
				button.getAccessibleContext().setAccessibleName(info.name
						+ (SetupCodec.unlimited(entry) ? ", any quantity" : amount > 1 ? ", " + amount : "")
						+ ", " + container + " slot " + (index + 1) + " - edit item");
				updateDifferenceBorders(builder);
			});
		button.setTransferHandler(new TransferHandler()
		{
			@Override
			public int getSourceActions(javax.swing.JComponent c)
			{
				return MOVE;
			}

			@Override
			protected Transferable createTransferable(javax.swing.JComponent c)
			{
				String value = dragPayload(key, index);
				ItemDragImage.prepare(this, button, button.getIcon());
				return value == null ? null : new StringSelection(value);
			}

			@Override
			protected void exportDone(javax.swing.JComponent source, Transferable data, int action)
			{
				ItemDragImage.finish(this);
			}

			@Override
			public boolean canImport(TransferSupport support)
			{
				try
				{
					if (!support.isDataFlavorSupported(DataFlavor.stringFlavor))
						return false;
					return canDrop((String) support.getTransferable().getTransferData(DataFlavor.stringFlavor), key,
							index);
				}
				catch (Exception ex)
				{
					return false;
				}
			}

			@Override
			public boolean importData(TransferSupport support)
			{
				try
				{
					return support.isDataFlavorSupported(DataFlavor.stringFlavor) && importItemDrop(
							(String) support.getTransferable().getTransferData(DataFlavor.stringFlavor), key, index);
				}
				catch (Exception ex)
				{
					message("Could not read the dragged item.");
					return false;
				}
			}
		});
		java.awt.event.MouseAdapter drag = new java.awt.event.MouseAdapter()
		{
			private java.awt.Point start;
			private boolean started;
			@Override
			public void mousePressed(MouseEvent e)
			{
				start = e.getPoint();
				started = false;
			}

			@Override
			public void mouseDragged(MouseEvent e)
			{
				if (!started && start != null && (e.getModifiersEx() & MouseEvent.BUTTON1_DOWN_MASK) != 0
						&& start.distance(e.getPoint()) >= 5)
				{
					started = true;
					button.getModel().setArmed(false);
					button.getTransferHandler().exportAsDrag(button, e, TransferHandler.MOVE);
				}
			}
		};
		button.addMouseListener(drag);
		button.addMouseMotionListener(drag);
		button.menuFactory = shift -> slotMenu(key, index, shift);
		button.setComponentPopupMenu(slotMenu(key, index));
		return button;
	}

	private void openSlotAlternatives(JButton anchor, String key, int index)
	{
		String token = session;
		long revision = draftRevision;
		host.availableGear(draft.deepCopy(), stock ->
		{
			if (disposed || !token.equals(session) || revision != draftRevision)
				return;
			javax.swing.JPopupMenu menu = new javax.swing.JPopupMenu();
			OwnedGear.Proposal proposal = stock.alternatives(draft, host::defaultItem).stream()
					.filter(candidate -> key.equals(candidate.container) && index == candidate.index)
					.findFirst().orElse(null);
			if (proposal == null)
			{
				javax.swing.JMenuItem status = new javax.swing.JMenuItem(
						stock.observedAt == 0 ? "Open your Bank to check alternatives" : "No owned alternatives for this slot");
				status.setEnabled(false);
				menu.add(status);
			}
			else
				for (ItemInfo item : proposal.choices)
				{
					JsonObject current = proposal.before.getAsJsonObject();
					javax.swing.JMenu candidate = new javax.swing.JMenu(item.name
							+ (SlotPreferences.pin(current) == item.id ? " (pinned)" : ""));
					candidate.putClientProperty("html.disable", true);
					addSlotAlternativeAction(candidate, "Use alternative", () -> attempt(() ->
							applyOwnedSelection(java.util.Collections.singletonMap(proposal, item), token)));
					addSlotAlternativeAction(candidate, "Pin alternative", () -> attempt(() ->
					{
						if (!token.equals(session) || revision != draftRevision)
							return;
						get(key, index).getAsJsonObject().addProperty(SlotPreferences.PIN, item.id);
						changedSlot();
					}));
					addSlotAlternativeAction(candidate, "Exclude alternative", () -> attempt(() ->
					{
						if (!token.equals(session) || revision != draftRevision)
							return;
						SlotPreferences.exclude(get(key, index).getAsJsonObject(), item.id);
						changedSlot();
					}));
					menu.add(candidate);
				}
			addSlotAlternativeAction(menu, "Search for an item", () -> editSlot(key, index));
			themeMenu(menu);
			if (anchor.isShowing())
				menu.show(anchor, 0, anchor.getHeight());
		}, this::failure);
	}

	private static void addSlotAlternativeAction(JComponent menu, String label, Runnable action)
	{
		javax.swing.JMenuItem option = new javax.swing.JMenuItem(label);
		option.addActionListener(e -> action.run());
		menu.add(option);
	}

	private void refreshCatalogue()
	{
		if (disposed)
			return;
		catalogueModel.clear();
		String query = catalogueQuery.getText().trim();
		if (!query.isEmpty())
			for (ItemInfo info : host.search(query))
				catalogueModel.addElement(info);
		catalogueCount
				.setText(query.isEmpty() ? "Search English item names or IDs" : catalogueModel.size() + " matches");
		catalogueCount.setToolTipText(host.catalogueStatus());
		if (!catalogueModel.isEmpty())
			catalogueList.setSelectedIndex(0);
	}

	private void addSelectedItem()
	{
		if (draft == null)
			return;
		ItemInfo item = catalogueList.getSelectedValue();
		if (item == null)
		{
			message("Choose an item in Find items first.");
			return;
		}
		int index = firstEmpty();
		if (index < 0)
		{
			message("Inventory is full. Drag an item onto a slot to replace it.");
			return;
		}
		addCatalogueItem(item.id, "inv", index);
	}

	private void addCatalogueItem(int id, String key, int index)
	{
		if (id < 1)
		{
			message("Choose a valid Item ID first.");
			return;
		}
		String token = session;
		JsonElement before = get(key, index).deepCopy();
		host.describe(id, info ->
		{
			if (disposed || !token.equals(session))
				return;
			if (!before.equals(get(key, index)))
			{
				message("This slot changed. Choose the destination again.");
				return;
			}
			attempt(() ->
			{
				itemCache.put(id, info);
				JsonObject item = SetupCodec.item(id, 1);
				slotRules(item, before);
				validateSlot(key, index, item);
				checkExtraDuplicate(key, index, item);
				fieldsToDraft();
				preserveBankPosition(before, item);
				put(key, index, item);
				rebuildDraftLayout();
				markDirty();
				renderBuilder();
				message("Added " + info.name + ". Review its quantity if needed.");
			});
		});
	}

	private void slotRules(JsonObject item, JsonElement before)
	{
		if (before.isJsonNull())
			LoadoutDefaults.newItem(item, host.settings());
		else
			for (String field : new String[]{"f", "sc"})
				if (before.getAsJsonObject().has(field))
					item.add(field, before.getAsJsonObject().get(field).deepCopy());
	}

	private boolean validSlot(String key, int index)
	{
		if (draft == null || index < 0)
			return false;
		if (key.equals("afi"))
			return index < Math.max(4, ((SetupCodec.setup(draft).getAsJsonObject("afi").size() + 3) / 4) * 4);
		int length = key.equals("eq")
				? 14
				: key.equals("inv") ? 28 : (key.equals("rp") || key.equals("bp")) ? 4 : key.equals("qv") ? 1 : 0;
		return index < length && !(key.equals("eq") && (index == 6 || index == 8 || index == 11));
	}

	String catalogueDragPayload()
	{
		ItemInfo item = catalogueList.getSelectedValue();
		return item == null ? null : "loadout-item:" + session + ":" + item.id;
	}

	String dragPayload(String key, int index)
	{
		return validSlot(key, index) && !get(key, index).isJsonNull()
				? "loadout-slot:" + session + ":" + key + ":" + index + ":" + draftRevision
				: null;
	}

	private JsonElement dropItem(String key, JsonElement item)
	{
		return item.deepCopy();
	}

	private boolean canDrop(String value, String key, int index)
	{
		if (disposed || !validSlot(key, index) || value == null)
			return false;
		String[] parts = value.split(":");
		if (parts.length < 3 || !parts[1].equals(session))
			return false;
		if (parts[0].equals("loadout-item") && parts.length == 3)
		{
			int id = Integer.parseInt(parts[2]);
			for (int i = 0; i < catalogueModel.size(); i++)
				if (catalogueModel.get(i).id == id)
					return true;
			return false;
		}
		if (!parts[0].equals("loadout-slot") || parts.length != 5 || Long.parseLong(parts[4]) != draftRevision
				|| !validSlot(parts[2], Integer.parseInt(parts[3])))
			return false;
		JsonElement item = get(parts[2], Integer.parseInt(parts[3]));
		if (item.isJsonNull())
			return false;
		validateSlot(key, index, dropItem(key, item));
		validateSlot(parts[2], Integer.parseInt(parts[3]), get(key, index));
		return true;
	}

	private void checkExtraDuplicate(String key, int index, JsonElement item)
	{
		if (key.equals("afi") && !item.isJsonNull() && SetupCodec.id(item) != SetupCodec.id(get(key, index))
				&& SetupCodec.setup(draft).getAsJsonObject("afi").has(String.valueOf(SetupCodec.id(item))))
			throw new IllegalArgumentException("This item is already in Additional filtered items.");
	}

	boolean importItemDrop(String value, String key, int index)
	{
		try
		{
			if (!canDrop(value, key, index))
				return false;
			String[] parts = value.split(":");
			if (parts[0].equals("loadout-item"))
			{
				addCatalogueItem(Integer.parseInt(parts[2]), key, index);
				return true;
			}
			String from = parts[2];
			int old = Integer.parseInt(parts[3]);
			if (from.equals(key) && old == index)
				return false;
			JsonElement a = dropItem(key, get(from, old)), b = get(key, index).deepCopy();
			// Setup planning: preserve the planned amount without creating
			// a remainder slot. A different displaced rune still swaps back.
			if (from.equals("inv") && key.equals("rp") && SetupCodec.quantity(get(from, old)) > 16000
					&& SetupCodec.id(b) == SetupCodec.id(a))
				b = JsonNull.INSTANCE;
			if (from.equals("afi") && key.equals("afi"))
			{
				List<JsonElement> items = new ArrayList<>();
				for (Map.Entry<String, JsonElement> entry : SetupCodec.setup(draft).getAsJsonObject("afi").entrySet())
					items.add(entry.getValue());
				while (items.size() <= Math.max(old, index))
					items.add(JsonNull.INSTANCE);
				items.set(old, b);
				items.set(index, a);
				JsonObject extras = new JsonObject();
				for (JsonElement item : items)
					if (!item.isJsonNull())
						extras.add(String.valueOf(SetupCodec.id(item)), item);
				SetupCodec.setup(draft).add("afi", extras);
			}
			else
			{
				checkExtraDuplicate(key, index, a);
				checkExtraDuplicate(from, old, b);
				fieldsToDraft();
				put(from, old, b);
				put(key, index, a);
			}
			rebuildDraftLayout();
			markDirty();
			renderBuilder();
			scheduleAlternatives();
			diagnostics.completed(StudioDiagnostics.Operation.ITEM_EDIT, StudioDiagnostics.Outcome.SUCCESS, 0);
			message("Moved item. Changes are saved automatically.");
			return true;
		}
		catch (RuntimeException ex)
		{
			diagnostics.failure(StudioDiagnostics.Operation.ITEM_EDIT, ex, 0);
			failure(failureMessage(ex));
			return false;
		}
	}

	private static String compact(int q)
	{
		return q >= 1000 && q % 1000 == 0 ? q / 1000 + "k" : String.valueOf(q);
	}

	private void validateSlot(String key, int index, JsonElement e)
	{
		if (e == null || e.isJsonNull())
			return;
		ItemInfo info = itemCache.get(SetupCodec.id(e));
		if (!key.equals("inv") && info == null)
			throw new IllegalArgumentException("Item details are still loading. Choose an exact Item ID or try again.");
		if (key.equals("rp"))
		{
			if (info != null && !info.name.toLowerCase(java.util.Locale.ROOT).endsWith(" rune"))
				throw new IllegalArgumentException("Rune pouch accepts runes only.");
		}
		if (key.equals("bp") && info != null && !info.name.toLowerCase(java.util.Locale.ROOT).contains("bolt")
				&& !info.name.equalsIgnoreCase("Bolt rack"))
			throw new IllegalArgumentException("Bolt pouch accepts bolts only.");
		if (key.equals("qv") && info != null
				&& !info.name.toLowerCase(java.util.Locale.ROOT).matches(".*(arrow|bolt)s?(?: ?\\(.*\\))?$"))
			throw new IllegalArgumentException("Quiver accepts arrows or bolts.");
		if (key.equals("eq") && info != null && info.slot != index)
			throw new IllegalArgumentException("This item belongs in a different Equipment slot.");
	}

	private javax.swing.JPopupMenu slotMenu(String key, int index)
	{
		return slotMenu(key, index, false);
	}

	private javax.swing.JPopupMenu slotMenu(String key, int index, boolean shift)
	{
		javax.swing.JPopupMenu menu = new javax.swing.JPopupMenu();
		JsonElement current = get(key, index);
		javax.swing.JMenuItem search = new javax.swing.JMenuItem("Update Slot from Search");
		search.addActionListener(e -> editSlot(key, index));
		menu.add(search);
		if (SetupCodec.id(current) > 0)
		{
			int id = SetupCodec.id(current);
			javax.swing.JMenuItem sources = new javax.swing.JMenuItem("Item sources on OSRS Wiki");
			sources.addActionListener(e -> host.describe(id, item ->
			{
				if (!disposed)
					attempt(() -> host.openItemWiki(item.name));
			}));
			menu.add(sources);
		}
		if (!current.isJsonNull() && !key.equals("afi"))
		{
			javax.swing.JMenuItem required = new javax.swing.JMenuItem(
					SlotPreferences.required(current) ? "Unmark required" : "Mark required");
			required.addActionListener(e -> attempt(() ->
			{
				JsonObject item = get(key, index).getAsJsonObject();
				if (SlotPreferences.required(item))
					item.remove(SlotPreferences.REQUIRED);
				else
					item.addProperty(SlotPreferences.REQUIRED, true);
				changedSlot();
			}));
			menu.add(required);
			if (current.getAsJsonObject().has(SlotPreferences.PIN) || current.getAsJsonObject().has(SlotPreferences.EXCLUDE))
			{
				javax.swing.JMenuItem reset = new javax.swing.JMenuItem("Reset alternative preferences");
				reset.addActionListener(e -> attempt(() ->
				{
					JsonObject item = get(key, index).getAsJsonObject();
					item.remove(SlotPreferences.PIN);
					item.remove(SlotPreferences.EXCLUDE);
					changedSlot();
				}));
				menu.add(reset);
			}
		}
		if (!key.equals("afi"))
		{
			javax.swing.JMenuItem capture = new javax.swing.JMenuItem("Update Slot from " + (key.equals("eq")
					? "Equipment"
					: key.equals("inv")
							? "Inventory"
							: key.equals("rp") ? "Rune Pouch" : key.equals("bp") ? "Bolt Pouch" : "Quiver"));
			capture.addActionListener(e -> updateSlotFromContainer(key, index));
			menu.add(capture);
		}
		javax.swing.JMenuItem quantity = new javax.swing.JMenuItem("Set quantity");
		quantity.setEnabled(!current.isJsonNull() && SetupCodec.id(current) > 0);
		quantity.addActionListener(e -> editQuantity(key, index));
		menu.add(quantity);
		javax.swing.JMenuItem fuzzy = new javax.swing.JMenuItem("Toggle Fuzzy");
		fuzzy.setEnabled(!current.isJsonNull());
		fuzzy.addActionListener(e -> attempt(() ->
		{
			JsonObject item = get(key, index).getAsJsonObject();
			item.addProperty("f", !item.has("f") || !item.get("f").getAsBoolean());
			changedSlot();
		}));
		menu.add(fuzzy);
		javax.swing.JMenu stack = new javax.swing.JMenu("Stack comparison");
		stack.setEnabled(!current.isJsonNull() && !SetupCodec.unlimited(current));
		for (LoadoutStudioConfig.StackRule rule : LoadoutStudioConfig.StackRule.values())
		{
			String value = rule.code;
			javax.swing.JMenuItem option = new javax.swing.JMenuItem(rule.label);
			option.addActionListener(e -> attempt(() ->
			{
				get(key, index).getAsJsonObject().addProperty("sc", value);
				changedSlot();
			}));
			stack.add(option);
		}
		menu.add(stack);
		javax.swing.JMenuItem remove = new javax.swing.JMenuItem("Remove Item from Slot");
		remove.setEnabled(!current.isJsonNull());
		remove.addActionListener(e ->
		{
			put(key, index, JsonNull.INSTANCE);
			changedSlot();
		});
		menu.add(remove);
		if (shift && SetupCodec.id(current) > 0)
		{
			menu.addSeparator();
			javax.swing.JMenuItem allCurrent = new javax.swing.JMenuItem(
					"Update ALL slots from " + (key.equals("eq") ? "Equipment" : "Inventory"));
			allCurrent.addActionListener(e -> attempt(() -> bulkFromContainer(key, index)));
			menu.add(allCurrent);
			javax.swing.JMenuItem allSearch = new javax.swing.JMenuItem("Update ALL slots from Search");
			allSearch.addActionListener(e -> attempt(() -> bulkFromSearch(key, index)));
			menu.add(allSearch);
		}
		themeMenu(menu);
		return menu;
	}

	private void bulkFromSearch(String key, int index)
	{
		if (dirty)
			throw new IllegalStateException("Save this setup before updating all saved setups.");
		int old = SetupCodec.id(get(key, index));
		String token = session;
		host.chooseItem(id ->
		{
			if (!disposed && token.equals(session))
				host.describe(id, replacement -> host.describe(old, original ->
				{
					if (!disposed && token.equals(session))
						attempt(() -> confirmBulkUpdate(original, replacement));
				}));
		}, this::failure);
	}

	private void bulkFromContainer(String key, int index)
	{
		if (dirty)
			throw new IllegalStateException("Save this setup before updating all saved setups.");
		int old = SetupCodec.id(get(key, index));
		String token = session;
		host.capture(actual ->
		{
			if (disposed || !token.equals(session))
				return;
			String source = key.equals("eq") ? "eq" : "inv";
			JsonArray slots = SetupCodec.setup(actual).getAsJsonArray(source);
			int id = index < slots.size() ? SetupCodec.id(slots.get(index)) : -1;
			if (id < 1)
			{
				failure("That live slot is empty. Choose Update ALL slots from Search instead.");
				return;
			}
			host.describe(id, replacement -> host.describe(old, original ->
			{
				if (!disposed && token.equals(session))
					attempt(() -> confirmBulkUpdate(original, replacement));
			}));
		}, this::failure);
	}

	Set<String> bulkTargets(int id)
	{
		Set<String> targets = new HashSet<>();
		for (SetupLibrary.Entry entry : library.setups)
			if (BankLayouts.items(entry.portable).stream().anyMatch(item -> SetupCodec.id(item) == id))
				targets.add(entry.id);
		return targets;
	}

	private void confirmBulkUpdate(ItemInfo original, ItemInfo replacement)
	{
		Set<String> targets = bulkTargets(original.id);
		if (targets.isEmpty())
			return;
		String owner = recoveryOwner, token = session;
		if (JOptionPane.showConfirmDialog(this, "Replace " + original.name + " with " + replacement.name + " in ALL "
				+ targets.size()
				+ " matching saved setups, including archived setups? Amounts and matching rules are retained. Undo is in Library tools.",
				"Update all matching slots", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION)
			return;
		if (owner.equals(recoveryOwner) && token.equals(session))
			replaceLibraryItems(original, replacement, targets);
	}

	private void preserveBankPosition(JsonElement before, JsonElement after)
	{
		if (editorLayout != BankLayouts.Mode.CUSTOM || SetupCodec.id(before) < 1
				|| SetupCodec.id(after) < 1 || SetupCodec.id(before) == SetupCodec.id(after))
			return;
		JsonArray cells = draft.getAsJsonArray("layout");
		for (int i = 0; i < cells.size(); i++)
			if (cells.get(i).getAsInt() == SetupCodec.id(before))
			{
				cells.set(i, new com.google.gson.JsonPrimitive(SetupCodec.id(after)));
				break;
			}
	}

	private void changedSlot()
	{
		fieldsToDraft();
		rebuildDraftLayout();
		markDirty();
		renderBuilder();
		scheduleAlternatives();
	}

	private void editSlot(String key, int index)
	{
		if (draft == null)
			return;
		fieldsToDraft();
		String token = session;
		JsonElement before = get(key, index).deepCopy();
		message("Choose an item in the RuneLite chatbox.");
		host.chooseItem(id ->
		{
			if (disposed || !token.equals(session) || id < 1 || !before.equals(get(key, index)))
				return;
			host.describe(id, info ->
			{
				if (disposed || !token.equals(session) || !before.equals(get(key, index)))
					return;
				itemCache.put(id, info);
				if (info.stackable || key.equals("rp") || key.equals("qv"))
					host.enterQuantity(host.settings().emptyQuantityInput() ? "" : amountText(before), value ->
					{
						if (token.equals(session) && before.equals(get(key, index)))
							applySlotItem(key, index, id, value, true);
					}, this::failure);
				else
					applySlotItem(key, index, id, "1", false);
			});
		}, this::failure);
	}

	private static String amountText(JsonElement item)
	{
		return item.isJsonNull()
				? "1"
				: item.getAsJsonObject().has("q") && item.getAsJsonObject().get("q").isJsonNull()
						? ""
						: String.valueOf(SetupCodec.quantity(item));
	}

	private void editQuantity(String key, int index)
	{
		JsonElement before = get(key, index).deepCopy();
		String token = session;
		if (before.isJsonNull())
			return;
		host.enterQuantity(host.settings().emptyQuantityInput() ? "" : amountText(before), value ->
		{
			if (!disposed && token.equals(session) && before.equals(get(key, index)))
				applySlotItem(key, index, SetupCodec.id(before), value, true);
		}, this::failure);
	}

	private void applySlotItem(String key, int index, int id, String amount, boolean amountEntered)
	{
		attempt(() ->
		{
			int quantity = amount.trim().equals("0") ? 0 : SetupCodec.parseQuantity(amount);
			ItemInfo info = itemCache.get(id);
			if (info == null)
				throw new IllegalArgumentException("Item details are still loading.");
			if (!info.stackable && quantity > 1)
				throw new IllegalArgumentException("Non-stackable items need separate slots.");
			JsonElement previous = get(key, index);
			JsonObject item = SetupCodec.id(previous) == id ? previous.getAsJsonObject().deepCopy()
					: SetupCodec.item(id, quantity);
			item.addProperty("q", quantity);
			slotRules(item, previous);
			if (quantity == 0)
				item.addProperty("sc", "None");
			else if (amountEntered && (!item.has("sc") || item.get("sc").getAsString().equals("None")))
				item.addProperty("sc", "Standard");
			validateSlot(key, index, item);
			checkExtraDuplicate(key, index, item);
			preserveBankPosition(previous, item);
			put(key, index, item);
			changedSlot();
			message(quantity == 0 ? "Unlimited: quantity matching is disabled for this slot." : "Slot updated.");
		});
	}

	private void updateSlotFromContainer(String key, int index)
	{
		String token = session;
		JsonElement before = get(key, index).deepCopy();
		host.capture(actual ->
		{
			if (disposed || !token.equals(session) || !before.equals(get(key, index)))
				return;
			JsonObject captured = SetupCodec.setup(actual);
			JsonArray slots = captured.has(key) && captured.get(key).isJsonArray()
					? captured.getAsJsonArray(key) : new JsonArray();
			JsonElement item = index < slots.size() ? slots.get(index).deepCopy() : JsonNull.INSTANCE;
			if (item.isJsonNull())
			{
				put(key, index, JsonNull.INSTANCE);
				changedSlot();
				return;
			}
			host.describe(SetupCodec.id(item), info ->
			{
				if (disposed || !token.equals(session) || !before.equals(get(key, index)))
					return;
				itemCache.put(info.id, info);
				attempt(() ->
				{
					slotRules(item.getAsJsonObject(), before);
					validateSlot(key, index, item);
					preserveBankPosition(before, item);
					put(key, index, item);
					changedSlot();
				});
			});
		}, this::failure);
	}

	private void saveDraft(boolean copy)
	{
		autoSaveTimer.stop();
		if (draft == null)
			return;
		if (copy && dirty && editingId != null && !autoSaveNow())
			return;
		attempt(StudioDiagnostics.Operation.SAVE, () ->
		{
			fieldsToDraft();
			SetupCodec.validate(draft, false);
			int sectionIndex = section.getSelectedIndex();
			String chosenSection = sectionIndex < 0 ? null : section.getItemAt(sectionIndex).value;
			boolean chosenFavorite = favorite.isSelected();
			String id = copy || editingId == null ? UUID.randomUUID().toString() : editingId;
			commit(l ->
			{
				SetupLibrary.Entry record = l.find(id);
				if (record == null)
				{
					record = new SetupLibrary.Entry(draft);
					record.id = id;
				}
				record.portable = draft.deepCopy();
				if (copy || editingId == null)
					SetupCodec.setup(record.portable).addProperty("name", l.uniqueName(SetupCodec.name(draft)));
				record.section = chosenSection;
				record.favorite = chosenFavorite;
				record.bankLayout = editorLayout;
				record.zigzagBottomToTop = editorBottom;
				record.lastOpened = System.currentTimeMillis();
				if (l.find(id) == null)
					l.setups.add(record);
			});
			String storedName = SetupCodec.name(library.find(id).portable);
			SetupCodec.setup(draft).addProperty("name", storedName);
			if (!setupName.getText().trim().equals(storedName))
			{
				boolean beforeRendering = rendering;
				rendering = true;
				setTextKeepingCaret(setupName, storedName);
				rendering = beforeRendering;
			}
			editingId = id;
			dirty = false;
			if (recovery == null)
				clearRecovery();
			draftLabel.setText("Saved setup");
			setupName.setToolTipText(setupName.getText() + " - Saved setup");
			message("Saved to this character/profile library.");
		});
	}

	private void compareGear()
	{
		if (draft == null)
			return;
		fieldsToDraft();
		gearReadiness.setText("Worn gear: checking…");
		message("Checking your worn gear and inventory…");
		host.requestGear();
		String token = session;
		long revision = draftRevision;
		host.compareSetup(draft.deepCopy(), ignoreAmmo.isSelected(), result ->
		{
			if (disposed || !token.equals(session) || revision != draftRevision)
				return;
			differences.clear();
			differences.addAll(result);
			updateDifferenceBorders(builder);
			updateGearReadiness(result);
			message(result.isEmpty() ? "Your worn gear and inventory match this setup."
					: result.size() + " differences with your worn gear and inventory.");
		}, error ->
		{
			if (disposed || !token.equals(session) || revision != draftRevision)
				return;
			refreshGearComparison();
			failure(error);
		});
	}

	void acceptLiveGear(JsonObject actual)
	{
		if (disposed)
			return;
		liveActual = actual == null ? null : actual.deepCopy();
		refreshGearComparison();
		scheduleAlternatives();
	}

	private void refreshGearComparison()
	{
		if (draft == null || liveActual == null)
		{
			gearReadiness.setText("Worn gear: log in to check");
			gearReadiness.setToolTipText("Current gear is unknown until logged in.");
			if (liveActual == null)
			{
				differences.clear();
				updateDifferenceBorders(builder);
			}
			return;
		}
		Set<String> next = SetupComparison.differences(draft, liveActual, ignoreAmmo.isSelected(),
				SetupVariationMapping::fuzzy);
		differences.clear();
		differences.addAll(next);
		updateGearReadiness(next);
		updateDifferenceBorders(builder);
		spellbook.setBorder(highlighting() && next.contains("spellbook")
				? BorderFactory.createLineBorder(highlightColor(), 2)
				: javax.swing.UIManager.getBorder("ComboBox.border"));
	}

	private void updateGearReadiness(Set<String> result)
	{
		gearReadiness.setText(result.isEmpty() ? "Worn gear: matches setup"
				: "Worn gear: " + result.size() + (result.size() == 1 ? " difference" : " differences"));
		if (result.isEmpty())
		{
			gearReadiness.setToolTipText("Compared with your current local gear.");
			return;
		}
		Map<String, Integer> counts = new java.util.LinkedHashMap<>();
		for (String key : result)
		{
			String group = key.startsWith("eq:")
					? "Equipment"
					: key.startsWith("inv:")
							? "Inventory"
							: key.startsWith("rp:")
									? "Rune Pouch"
									: key.startsWith("qv:")
											? "Quiver"
											: key.startsWith("bp:")
													? "Bolt Pouch"
													: key.equals("spellbook")
															? "Spellbook"
															: key.equals("attackOption") ? "Attack option" : "Other";
			counts.merge(group, 1, Integer::sum);
		}
		StringBuilder tip = new StringBuilder("<html><body style='width:180px'><b>Gear differences</b><br>");
		counts.forEach((name, count) -> tip.append(name).append(": ").append(count).append("<br>"));
		tip.append("<br>Hover a highlighted slot for its details.</body></html>");
		gearReadiness.setToolTipText(tip.toString());
	}

	private void updateDifferenceBorders(Container root)
	{
		for (Component child : root.getComponents())
		{
			if (child instanceof JButton && "itemSlot".equals(child.getName()))
			{
				JButton slot = (JButton) child;
				String container = (String) slot.getClientProperty("slotContainer");
				int index = (int) slot.getClientProperty("slotIndex");
				String key = container + ":" + index;
				slot.setBorder(BorderFactory.createLineBorder(slotDifferent(key) ? highlightColor() : BG,
						slotDifferent(key) ? 2 : 1));
				String status = liveActual == null ? "Current gear unknown: log in to check"
						: differences.contains(key) ? differenceReason(key) : "";
				if (draft != null && differences.contains(key))
				{
					String locations = itemLocations(get(container, index));
					if (!locations.isEmpty())
						status = status.isEmpty() ? locations : status + "\n" + locations;
				}
				slot.getAccessibleContext().setAccessibleDescription(status.isEmpty() ? "Matches current gear" : status);
				String base = (String) slot.getClientProperty("baseTooltip");
				if (base != null)
					slot.setToolTipText(base + (status.isEmpty() ? "" : "\n" + status));
			}
			if (child instanceof Container)
				updateDifferenceBorders((Container) child);
		}
	}

	void acceptObservedBank(Map<Integer, Integer> stock)
	{
		acceptObservedBank(stock, Map.of());
	}

	void acceptObservedBank(Map<Integer, Integer> stock, Map<Integer, Integer> potionDoses)
	{
		if (disposed || Objects.equals(observedBank, stock) && observedPotionDoses.equals(potionDoses))
			return;
		observedBank = stock;
		observedPotionDoses = potionDoses;
		observedBankFuzzy.clear();
		observedBankExact.clear();
		if (stock != null)
			stock.forEach((id, quantity) -> observedBankExact.merge(EquipmentVariants.base(id),
					(long) quantity, Long::sum));
		updateDifferenceBorders(builder);
		scheduleAlternatives();
	}

	private String bankItemStatus(JsonElement item, boolean inPotionStorage)
	{
		int id = SetupCodec.id(item);
		if (id < 1)
			return "";
		if (observedBank == null)
			return inPotionStorage ? "" : "Open your Bank to check stock";
		JsonObject expected = item.getAsJsonObject();
		int bankId = host.bankItemId(id);
		long quantity = expected.has("f") && expected.get("f").getAsBoolean()
				? observedBankFuzzy.computeIfAbsent(bankId, this::fuzzyBankQuantity)
				: observedBankExact.getOrDefault(EquipmentVariants.base(bankId), 0L);
		return quantity > 0 ? "Bank (last seen): " + quantity : inPotionStorage ? "" : "Not seen in Bank";
	}

	private long fuzzyBankQuantity(int bankId)
	{
		int variation = SetupVariationMapping.fuzzy(bankId);
		long quantity = 0;
		for (Map.Entry<Integer, Integer> stock : observedBank.entrySet())
		{
			int id = stock.getKey();
			if (EquipmentVariants.same(bankId, id) || SetupVariationMapping.fuzzy(id) == variation)
				quantity += stock.getValue();
		}
		return quantity;
	}

	private String itemLocations(JsonElement item)
	{
		if (SetupCodec.id(item) < 1)
			return "";
		StringBuilder text = new StringBuilder("Item locations");
		if (liveActual != null)
		{
			JsonObject equipped = SetupCodec.setup(liveActual);
			appendItemLocation(text, item, equipped, "inv", "Inventory");
			appendItemLocation(text, item, equipped, "eq", "Equipment");
			appendItemLocation(text, item, equipped, "rp", "Rune Pouch");
			appendItemLocation(text, item, equipped, "qv", "Quiver");
			appendItemLocation(text, item, equipped, "bp", "Bolt Pouch");
		}
		int doses = observedPotionDoses.getOrDefault(SetupCodec.id(item), 0);
		if (doses > 0)
			text.append("\nPotion Storage (last seen): ").append(doses).append(doses == 1 ? " dose" : " doses");
		String bank = bankItemStatus(item, doses > 0);
		if (!bank.isEmpty())
			text.append('\n').append(bank);
		return text.toString();
	}

	private static void appendItemLocation(StringBuilder text, JsonElement expected, JsonObject actual, String key,
			String label)
	{
		if (!actual.has(key) || !actual.get(key).isJsonArray())
			return;
		long quantity = 0;
		for (JsonElement present : actual.getAsJsonArray(key))
			if (SetupComparison.matches(expected, present, true, SetupVariationMapping::fuzzy))
				quantity += Math.max(1, SetupCodec.quantity(present));
		if (quantity > 0)
			text.append('\n').append(label).append(": ").append(quantity);
	}

	private boolean slotDifferent(String key)
	{
		return highlighting()
				&& (differences.contains(key) || key.equals("eq:3") && differences.contains("attackOption"));
	}

	private static String containerLabel(String key)
	{
		switch (key)
		{
			case "inv":
				return "Inventory";
			case "rp":
				return "Rune Pouch";
			case "qv":
				return "Quiver";
			case "bp":
				return "Bolt Pouch";
			default:
				return "Additional filtered items";
		}
	}

	private String differenceReason(String key)
	{
		if (key.equals("eq:3") && !differences.contains(key) && differences.contains("attackOption"))
			return "Wrong attack option";
		if (key.equals("spellbook"))
			return "Wrong Spellbook";
		if (key.equals("attackOption"))
			return "Wrong attack option";
		String[] parts = key.split(":");
		if (parts.length != 2 || draft == null || liveActual == null)
			return key;
		String container = parts[0];
		int index = Integer.parseInt(parts[1]);
		JsonElement expected = get(container, index);
		JsonObject actual = SetupCodec.setup(liveActual);
		JsonArray items = actual.has(container) && actual.get(container).isJsonArray()
				? actual.getAsJsonArray(container)
				: new JsonArray();
		JsonElement present = index < items.size() ? items.get(index) : JsonNull.INSTANCE;
		String name = container.equals("eq") ? EQUIPMENT[index] : containerLabel(container) + " " + (index + 1);
		if (SetupCodec.id(expected) == 0)
			return name + ": unresolved item";
		if (expected.isJsonObject() && expected.getAsJsonObject().has("q")
				&& expected.getAsJsonObject().get("q").isJsonNull())
			return name + ": quantity unknown";
		if (container.equals("inv") && SetupCodec.setup(draft).has("uh")
				&& SetupCodec.setup(draft).get("uh").getAsBoolean())
			return name + ": required item or amount missing";
		if (SetupCodec.id(present) < 1)
			return name + ": missing item";
		if (SetupCodec.id(expected) < 1)
			return name + ": extra item";
		if (SetupCodec.id(expected) != SetupCodec.id(present) && !(expected.getAsJsonObject().has("f")
				&& expected.getAsJsonObject().get("f").getAsBoolean() && SetupVariationMapping
						.fuzzy(SetupCodec.id(expected)) == SetupVariationMapping.fuzzy(SetupCodec.id(present))))
			return name + ": different item or slot";
		return name + ": quantity differs";
	}

	private void scheduleAlternatives()
	{
		if (alternativeUndo != null && draftRevision != alternativeUndoRevision)
			alternativeUndo = null;
		if (!disposed && draft != null && host.settings().autoAlternatives() && alternativeUndo == null)
			alternativeTimer.restart();
	}

	private void refreshAutomaticAlternatives()
	{
		if (!disposed && host.settings().autoAlternatives())
			refreshAlternatives();
	}

	private void refreshAlternativeRows()
	{
		themeForm(alternativeRows);
		for (Container parent = alternativeRows; parent != null; parent = parent.getParent())
		{
			parent.invalidate();
			if (parent == this)
				break;
		}
		builder.revalidate();
		builder.repaint();
	}

	private void showAlternativesOnce(int groups)
	{
		alternativeGroups = groups;
		if (groups == 0)
		{
			autoShownAlternativeSession = null;
			expandedPanels.remove(ALTERNATIVES);
		}
		else if (!session.equals(autoShownAlternativeSession) && host.settings().autoShowAlternatives())
		{
			autoShownAlternativeSession = session;
			expandedPanels.add(ALTERNATIVES);
		}
		if (alternativesContent != null && alternativesContent.getParent() != null)
		{
			boolean open = expandedPanels.contains(ALTERNATIVES);
			alternativesContent.setVisible(open);
			for (Component child : alternativesContent.getParent().getComponents())
				if (child instanceof JButton && ("disclosure:" + ALTERNATIVES).equals(child.getName()))
					((JButton) child).setText((open ? "- " : "+ ") + disclosureTitle(ALTERNATIVES));
		}
	}

	void refreshAlternatives()
	{
		dpsComparisonLabels.clear();
		if (draft == null)
			return;
		long alternativesStarted = System.nanoTime();
		fieldsToDraft();
		String token = session;
		long revision = draftRevision, request = ++alternativeRequestVersion;
		alternativeRows.removeAll();
		if (BankLayouts.items(draft).isEmpty())
			return;
		alternativeRows.add(info("Checking local gear...", 1));
		host.availableGear(draft.deepCopy(), owned ->
		{
			if (disposed || !token.equals(session) || revision != draftRevision || request != alternativeRequestVersion)
				return;
			diagnostics.completed(StudioDiagnostics.Operation.ALTERNATIVES,
					owned.observedAt == 0
							? StudioDiagnostics.Outcome.EXPECTED_STATE
							: StudioDiagnostics.Outcome.SUCCESS,
					alternativesStarted);
			alternativeRows.removeAll();
			if (owned.observedAt == 0)
			{
				alternativeRows.add(info("Open your Bank to see owned alternatives.", 2));
				refreshAlternativeRows();
				return;
			}
			if (preferDivinePouch(owned))
			{
				refreshAlternatives();
				return;
			}
			String date = java.time.Instant.ofEpochMilli(owned.observedAt).atZone(java.time.ZoneId.systemDefault())
					.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss"));
			alternativeRows.add(info((owned.bankOpen
					? "Bank observed now; available potion storage included"
					: "Last Bank observation " + date)
					+ ". Other storage is not included. Review requirements before replacing.", 4));
			List<OwnedGear.Proposal> proposals = owned.alternatives(draft, host::defaultItem);
			Map<OwnedGear.Proposal, JComboBox<ItemInfo>> choices = new java.util.LinkedHashMap<>();
			for (List<OwnedGear.Proposal> group : OwnedGear.grouped(proposals))
			{
				OwnedGear.Proposal proposal = group.get(0);
				int id = SetupCodec.id(proposal.before);
				ItemInfo original = owned.items.get(id);
				String missingName = proposal.before.getAsJsonObject().has("label")
						? proposal.before.getAsJsonObject().get("label").getAsString()
						: original == null
								? itemCache.containsKey(id) ? itemCache.get(id).name : "Item " + id
								: original.name;
				JLabel missing = text((proposal.container.equals("eq")
						? EQUIPMENT[proposal.index]
						: "Inventory " + (proposal.index + 1)) + ": " + missingName);
				missing.setMinimumSize(new Dimension(0, 18));
				missing.setToolTipText(missing.getText() + " · " + proposal.reason);
				alternativeRows.add(missing);
				if (group.size() > 1)
				{
					missing.setText("Inventory ×" + group.size() + ": " + missingName);
					missing.setToolTipText(
							"Replaces all " + group.size() + " matching Inventory slots · " + proposal.reason);
				}
				JComboBox<ItemInfo> select = new JComboBox<>();
				select.setName("ownedChoice:" + proposal.container + ":" + proposal.index);
				select.addItem(new ItemInfo(-1, "Keep original", false, -1, null));
				for (ItemInfo item : proposal.choices.subList(0,
						Math.min(Math.max(1, Math.min(5, host.settings().maxAlternatives())), proposal.choices.size())))
				{
					select.addItem(item);
					itemCache.put(item.id, item);
				}
				select.setRenderer(new javax.swing.DefaultListCellRenderer()
				{
					@Override
					public Component getListCellRendererComponent(JList<?> list, Object value, int index,
							boolean selected, boolean focused)
					{
						JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, selected,
								focused);
						label.putClientProperty("html.disable", true);
						label.setFont(BODY_FONT);
						label.setBackground(selected ? StudioTheme.SELECTED : CONTROL);
						label.setForeground(selected ? GOLD : TEXT);
						label.setText(value == null || ((ItemInfo) value).id < 1
								? "Keep original"
								: ((ItemInfo) value).name + " (" + owned.count(((ItemInfo) value).id) + " seen)");
						return label;
					}
				});
				select.putClientProperty("preserveRenderer", true);
				select.setToolTipText(proposal.reason);
				alternativeRows.add(select);
				if (proposal.container.equals("eq"))
				{
					JLabel delta = text("");
					dpsComparisonLabels.add(delta);
					alternativeRows.add(delta);
					select.addActionListener(e ->
					{
						ItemInfo item = (ItemInfo) select.getSelectedItem();
						delta.setText("");
						if (item != null && item.id > 0 && dpsPanel.usesBuilder() && dpsPanel.ready())
							dpsPanel.alternative(proposal.index, item.id, value ->
							{
								if (!disposed && request == alternativeRequestVersion
										&& revision == draftRevision && select.getSelectedItem() == item)
									delta.setText(value);
							});
					});
				}
				for (OwnedGear.Proposal member : group)
					choices.put(member, select);
			}
			if (proposals.isEmpty())
				alternativeRows.add(
						info("No supported owned alternatives found. Missing gear is not automatically replaced.", 3));
			else
			{
				JButton apply = button("Apply alternatives", () -> attempt(() ->
				{
					if (!token.equals(session))
						throw new IllegalStateException("Another setup is open. Check its Bank alternatives.");
					Map<OwnedGear.Proposal, ItemInfo> selected = new java.util.LinkedHashMap<>();
					choices.forEach((proposal, select) ->
					{
						ItemInfo item = (ItemInfo) select.getSelectedItem();
						if (item != null && item.id > 0)
							selected.put(proposal, item);
					});
					applyOwnedSelection(selected, token);
				}));
				apply.setName("Use selected alternatives");
				Set<JComboBox<ItemInfo>> selectors = new java.util.LinkedHashSet<>(choices.values());
				Runnable updateSelection = () ->
				{
					long selected = choices.values().stream().filter(box -> box.getSelectedIndex() > 0).count();
					apply.setText(selected == 0 ? "Apply alternatives"
							: selected == 1 ? "Apply 1 replacement" : "Apply " + selected + " replacements");
					apply.setEnabled(selected > 0);
				};
				selectors.forEach(box -> box.addActionListener(e -> updateSelection.run()));
				updateSelection.run();
				alternativeRows.add(apply);
			}
			showAlternativesOnce(new java.util.HashSet<>(choices.values()).size());
			refreshAlternativeRows();
		}, error ->
		{
			if (!disposed && token.equals(session) && request == alternativeRequestVersion)
			{
				alternativeRows.removeAll();
				alternativeRows.add(info(error, 2));
				refreshAlternativeRows();
			}
		});
	}

	private void applyOwnedSelection(Map<OwnedGear.Proposal, ItemInfo> selected, String token)
	{
		if (disposed || !token.equals(session))
			return;
		if (selected.isEmpty())
		{
			message("Choose at least one alternative.");
			return;
		}
		host.availableGear(draft.deepCopy(), fresh ->
		{
			if (disposed || !token.equals(session))
				return;
			attempt(() ->
			{
				for (ItemInfo item : selected.values())
					if (fresh.count(item.id) < 1)
						throw new IllegalStateException("An alternative is no longer observed. Check your Bank again.");
				if (host.settings().checkAlternativeStock())
					fresh.requireReplacementStock(draft, selected);
				applyAlternatives(selected);
			});
		}, this::failure);
	}

	private boolean preferDivinePouch(OwnedGear owned)
	{
		int divine = owned.amounts.keySet().stream()
				.filter(id -> EquipmentVariants.divinePouch(id) && owned.count(id) > 0).sorted().findFirst().orElse(-1);
		if (divine < 1)
			return false;
		JsonArray inventory = SetupCodec.setup(draft).getAsJsonArray("inv");
		for (JsonElement item : inventory)
			if (EquipmentVariants.divinePouch(SetupCodec.id(item)))
				return false;
		for (int i = 0; i < inventory.size(); i++)
			if (EquipmentVariants.runePouch(SetupCodec.id(inventory.get(i))))
			{
				JsonObject pouch = inventory.get(i).getAsJsonObject();
				if (SlotPreferences.required(pouch) || SlotPreferences.excluded(pouch, divine)
						|| SlotPreferences.pin(pouch) > 0 && SlotPreferences.pin(pouch) != divine)
					continue;
				int normal = SetupCodec.id(inventory.get(i));
				JsonObject replacement = inventory.get(i).getAsJsonObject().deepCopy();
				replacement.addProperty("id", divine);
				replacement.addProperty("label",
						owned.items.containsKey(divine) ? owned.items.get(divine).name : "Divine rune pouch");
				inventory.set(i, replacement);
				if (owned.items.containsKey(divine))
					itemCache.put(divine, owned.items.get(divine));
				if (editorLayout == BankLayouts.Mode.CUSTOM
						&& BankLayouts.items(draft).stream().noneMatch(item -> SetupCodec.id(item) == normal))
					for (int pos = 0; pos < draft.getAsJsonArray("layout").size(); pos++)
						if (draft.getAsJsonArray("layout").get(pos).getAsInt() == normal)
							draft.getAsJsonArray("layout").set(pos, new com.google.gson.JsonPrimitive(divine));
				rebuildDraftLayout();
				markDirty();
				renderBuilder();
				syncBankFilter();
				message("Using your owned Divine rune pouch. Rune contents are retained; the fourth slot is available.");
				return true;
			}
		return false;
	}

	void applyAlternatives(Map<OwnedGear.Proposal, ItemInfo> selected)
	{
		if (draft == null || selected.isEmpty())
		{
			message("Choose at least one alternative.");
			return;
		}
		JsonObject next = draft.deepCopy();
		for (Map.Entry<OwnedGear.Proposal, ItemInfo> e : selected.entrySet())
		{
			OwnedGear.Proposal proposal = e.getKey();
			ItemInfo item = e.getValue();
			if (!proposal.before.equals(get(proposal.container, proposal.index))
					|| SlotPreferences.required(proposal.before)
					|| proposal.choices.stream().noneMatch(choice -> choice.id == item.id))
				throw new IllegalStateException("Alternative no longer matches this slot. Check again.");
			itemCache.put(item.id, item);
			JsonObject replacement = proposal.before.getAsJsonObject().deepCopy();
			replacement.addProperty("id", item.id);
			replacement.addProperty("label", item.name);
			validateSlot(proposal.container, proposal.index, replacement);
			SetupCodec.setup(next).getAsJsonArray(proposal.container).set(proposal.index, replacement);
			if (!item.stackable && SetupCodec.quantity(replacement) > 1)
				throw new IllegalArgumentException("Adjust the quantity before choosing a non-stackable replacement.");
		}
		if (editorLayout == BankLayouts.Mode.CUSTOM)
			for (Map.Entry<OwnedGear.Proposal, ItemInfo> e : selected.entrySet())
			{
				int oldId = SetupCodec.id(e.getKey().before), newId = e.getValue().id;
				if (BankLayouts.items(next).stream().noneMatch(item -> SetupCodec.id(item) == oldId))
					for (int i = 0; i < next.getAsJsonArray("layout").size(); i++)
						if (next.getAsJsonArray("layout").get(i).getAsInt() == oldId)
							next.getAsJsonArray("layout").set(i, new com.google.gson.JsonPrimitive(newId));
			}
		next.add("layout", BankLayouts.generate(next, editorLayout, editorBottom));
		SetupCodec.validate(next, false);
		alternativeUndo = draft.deepCopy();
		draft = next;
		markDirty();
		alternativeUndoRevision = draftRevision;
		alternativeRows.removeAll();
		alternativeRows.add(
				info("Alternatives applied to this draft. Changes are saved automatically. Undo is available.", 3));
		alternativeRows.add(button("Undo alternatives", () -> attempt(this::undoAlternatives)));
		syncBankFilter();
		renderBuilder();
	}

	private void discardAlternativeUndo()
	{
		alternativeUndo = null;
		alternativeRows.removeAll();
		draftRevision++;
	}

	void undoAlternatives()
	{
		if (alternativeUndo == null || draftRevision != alternativeUndoRevision)
			throw new IllegalStateException("The draft changed after replacement. Undo is no longer available.");
		draft = alternativeUndo;
		alternativeUndo = null;
		alternativeRows.removeAll();
		markDirty();
		syncBankFilter();
		renderBuilder();
	}

	String libraryDragPayload(String id)
	{
		if (library.find(id) == null)
			return null;
		JsonObject data = new JsonObject();
		data.addProperty("owner", recoveryOwner);
		data.addProperty("id", id);
		return "studio-library:" + gson.toJson(data);
	}

	private String libraryDraggedId(String payload, String target)
	{
		if (disposed || payload == null || !payload.startsWith("studio-library:")
				|| !Objects.equals(recoveryOwner, host.recoveryOwner()))
			return null;
		if (target != null && library.sections.stream().noneMatch(group -> group.id.equals(target)))
			return null;
		try
		{
			JsonObject data = gson.fromJson(payload.substring(15), JsonObject.class);
			if (!Objects.equals(recoveryOwner, data.get("owner").getAsString()))
				return null;
			String id = data.get("id").getAsString();
			return library.find(id) == null ? null : id;
		}
		catch (RuntimeException error)
		{
			return null;
		}
	}

	boolean moveLibraryDrop(String payload, String target)
	{
		String id = libraryDraggedId(payload, target);
		if (id == null)
			return false;
		if (!autoSaveNow())
			return false;
		commit(next -> next.find(id).section = target);
		if (id.equals(editingId))
		{
			editorSection = target;
			renderBuilder();
		}
		message("Setup moved to section. Changes are saved automatically.");
		return true;
	}

	private class LibraryDropHandler extends TransferHandler
	{
		private final String target;

		LibraryDropHandler(String target)
		{
			this.target = target;
		}

		@Override
		public boolean canImport(TransferSupport support)
		{
			try
			{
				return support.isDataFlavorSupported(DataFlavor.stringFlavor)
						&& libraryDraggedId((String) support.getTransferable().getTransferData(DataFlavor.stringFlavor),
								target) != null;
			}
			catch (Exception error)
			{
				return false;
			}
		}

		@Override
		public boolean importData(TransferSupport support)
		{
			try
			{
				return canImport(support) && moveLibraryDrop(
						(String) support.getTransferable().getTransferData(DataFlavor.stringFlavor), target);
			}
			catch (Exception error)
			{
				failure("Could not move setup to section.");
				return false;
			}
		}
	}

	private void installLibraryTarget(javax.swing.JComponent component, String target)
	{
		component.setTransferHandler(new LibraryDropHandler(target));
	}

	private void installLibrarySource(JButton button, String id, String target)
	{
		button.setTransferHandler(new LibraryDropHandler(target)
		{
			@Override
			public int getSourceActions(javax.swing.JComponent source)
			{
				return MOVE;
			}

			@Override
			protected Transferable createTransferable(javax.swing.JComponent source)
			{
				String payload = libraryDragPayload(id);
				return payload == null ? null : new StringSelection(payload);
			}
		});
		java.awt.event.MouseAdapter drag = new java.awt.event.MouseAdapter()
		{
			private java.awt.Point start;
			private boolean started;
			@Override
			public void mousePressed(MouseEvent event)
			{
				start = event.getPoint();
				started = false;
			}

			@Override
			public void mouseDragged(MouseEvent event)
			{
				if (!started && start != null && (event.getModifiersEx() & MouseEvent.BUTTON1_DOWN_MASK) != 0
						&& start.distance(event.getPoint()) >= 5)
				{
					started = true;
					button.getModel().setArmed(false);
					button.getModel().setPressed(false);
					button.getTransferHandler().exportAsDrag(button, event, TransferHandler.MOVE);
				}
			}
		};
		button.addMouseListener(drag);
		button.addMouseMotionListener(drag);
	}

	void moveSetup(String id, int direction)
	{
		SetupLibrary.Entry entry = library.find(id);
		if (entry == null)
			return;
		String query = search.getText().trim().toLowerCase(java.util.Locale.ROOT);
		List<SetupLibrary.Entry> visible = new ArrayList<>();
		for (SetupLibrary.Entry candidate : library.setups)
			if (Objects.equals(candidate.section, entry.section) && candidate.archived == entry.archived
					&& (!favorites.isSelected() || candidate.favorite)
					&& LibraryTools.matches(candidate, query, host::itemMatches))
				visible.add(candidate);
		sortLibraryEntries(visible);
		int to = visible.indexOf(entry) + direction;
		if (!visible.contains(entry) || to < 0 || to >= visible.size())
			return;
		String other = visible.get(to).id;
		commit(next ->
		{
			sortLibraryEntries(next.setups);
			java.util.Collections.swap(next.setups, next.setups.indexOf(next.find(id)),
					next.setups.indexOf(next.find(other)));
		});
		libraryOrder = LoadoutStudioConfig.LibraryOrder.MANUAL;
		host.libraryOrder(libraryOrder);
		renderLibrary();
	}

	private void shareSetups()
	{
		String owner = recoveryOwner;
		List<SetupLibrary.Entry> entries = new ArrayList<>(library.setups);
		if (entries.isEmpty())
		{
			message("Save a setup before sharing.");
			return;
		}
		JList<String> list = new JList<>(entries.stream().map(e -> SetupCodec.name(e.portable)).toArray(String[]::new));
		list.putClientProperty("html.disable", true);
		list.setCellRenderer(plainNames());
		list.setVisibleRowCount(8);
		JComboBox<Choice<String>> groups = new JComboBox<>();
		groups.addItem(new Choice<>(null, "Choose setups individually"));
		for (SetupLibrary.Section section : library.sections)
			groups.addItem(new Choice<>(section.id, section.name));
		groups.setRenderer(plainNames());
		groups.addActionListener(e ->
		{
			list.clearSelection();
			int group = groups.getSelectedIndex();
			String id = group < 0 ? null : groups.getItemAt(group).value;
			if (id != null)
				for (int i = 0; i < entries.size(); i++)
					if (Objects.equals(entries.get(i).section, id))
						list.addSelectionInterval(i, i);
		});
		JPanel panel = vertical();
		panel.add(info(
				"Select setups or a section. Only this selection is shared, including its Notes. Import adds independent copies.",
				4));
		panel.add(groups);
		panel.add(new JScrollPane(list));
		themeForm(panel);
		if (!StudioComponents.confirm(this, panel, "Share selected setups", "Copy selected"))
			return;
		if (!owner.equals(recoveryOwner))
			return;
		Set<String> ids = new HashSet<>();
		for (int i : list.getSelectedIndices())
			ids.add(entries.get(i).id);
		attempt(() ->
		{
			String json = gson.toJson(LibraryTools.bundle(library, ids, gson));
			getToolkit().getSystemClipboard().setContents(new StringSelection(json), null);
			message("Selected setup bundle copied.");
		});
	}

	private void upgradeItems()
	{
		if (dirty)
		{
			message("Save your current draft before upgrading saved setups.");
			return;
		}
		String owner = recoveryOwner, token = session;
		message("Choose the old item in the chatbox, then choose its replacement.");
		host.chooseItem(oldId ->
		{
			if (disposed || !owner.equals(recoveryOwner) || !token.equals(session))
				return;
			host.describe(oldId, old ->
			{
				if (disposed || !owner.equals(recoveryOwner) || !token.equals(session))
					return;
				host.chooseItem(newId -> host.describe(newId, replacement ->
				{
					if (disposed || !owner.equals(recoveryOwner) || !token.equals(session))
						return;
					List<SetupLibrary.Entry> entries = new ArrayList<>();
					for (SetupLibrary.Entry entry : library.setups)
						if (!entry.archived && BankLayouts.items(entry.portable).stream()
								.anyMatch(item -> SetupCodec.id(item) == oldId))
							entries.add(entry);
					if (entries.isEmpty())
					{
						message("No active saved setups contain that exact item.");
						return;
					}
					JList<String> list = new JList<>(
							entries.stream().map(e -> SetupCodec.name(e.portable)).toArray(String[]::new));
					list.putClientProperty("html.disable", true);
					list.setCellRenderer(plainNames());
					list.setVisibleRowCount(8);
					JPanel preview = vertical();
					preview.add(info("Replace " + old.name + " with " + replacement.name
							+ " in selected setups only. Review combat style and requirements. Exact Item IDs only.",
							5));
					preview.add(new JScrollPane(list));
					themeForm(preview);
					if (JOptionPane.showConfirmDialog(this, preview, "Review item upgrade",
							JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION)
						return;
					if (!owner.equals(recoveryOwner) || !token.equals(session))
						return;
					Set<String> ids = new HashSet<>();
					for (int i : list.getSelectedIndices())
						ids.add(entries.get(i).id);
					attempt(() -> replaceLibraryItems(old, replacement, ids));
				}), this::failure);
			});
		}, this::failure);
	}

	void replaceLibraryItems(ItemInfo old, ItemInfo replacement, Set<String> ids)
	{
		if (dirty)
			throw new IllegalStateException("Save your draft first.");
		if (ids.isEmpty())
			throw new IllegalArgumentException("Select at least one setup.");
		if (old.slot != replacement.slot)
			throw new IllegalArgumentException("Replacement must fit the same Equipment slot or item category.");
		String before = library.serialize(gson);
		commit(next ->
		{
			for (String id : ids)
			{
				SetupLibrary.Entry entry = next.find(id);
				if (entry == null)
					throw new IllegalArgumentException("Choose saved setups.");
				if (!replacement.stackable)
					for (JsonElement item : BankLayouts.items(entry.portable))
						if (SetupCodec.id(item) == old.id && SetupCodec.quantity(item) > 1)
							throw new IllegalArgumentException(
									"A selected stack cannot be replaced by a non-stackable item.");
				for (String key : new String[]{"eq", "inv", "rp", "qv", "bp"})
					if (SetupCodec.setup(entry.portable).has(key))
						for (JsonElement item : SetupCodec.setup(entry.portable).getAsJsonArray(key))
							if (SetupCodec.id(item) == old.id)
							{
								if (key.equals("rp")
										&& !replacement.name.toLowerCase(java.util.Locale.ROOT).endsWith(" rune"))
									throw new IllegalArgumentException("Rune Pouch replacements must be runes.");
								if (key.equals("qv") && replacement.slot != 13)
									throw new IllegalArgumentException("Quiver replacements must be arrows or bolts.");
								if (key.equals("bp")
										&& !replacement.name.toLowerCase(java.util.Locale.ROOT).contains("bolt")
										&& !replacement.name.equalsIgnoreCase("Bolt rack"))
									throw new IllegalArgumentException("Bolt Pouch replacements must be bolts.");
							}
				LibraryTools.replace(entry.portable, old.id, replacement.id, replacement.name);
			}
		});
		if (editingId != null && ids.contains(editingId))
			open(library.find(editingId));
		upgradeBefore = before;
		upgradeAfter = upgradeState(library);
		message("Updated " + ids.size() + " saved setup(s). Undo last upgrade is available in Library tools.");
	}

	private String upgradeState(SetupLibrary value)
	{
		SetupLibrary copy = SetupLibrary.read(value.serialize(gson), gson);
		for (SetupLibrary.Entry entry : copy.setups)
			entry.lastOpened = 0;
		return copy.serialize(gson);
	}

	void undoUpgrade()
	{
		if (dirty || upgradeBefore == null || !upgradeState(library).equals(upgradeAfter))
			throw new IllegalStateException("Library or draft changed. This upgrade can no longer be undone safely.");
		SetupLibrary previous = SetupLibrary.read(upgradeBefore, gson);
		for (SetupLibrary.Entry entry : previous.setups)
			if (library.find(entry.id) != null)
				entry.lastOpened = library.find(entry.id).lastOpened;
		host.save(scope, previous.serialize(gson));
		library = previous;
		String id = editingId;
		upgradeBefore = null;
		upgradeAfter = null;
		if (id != null && library.find(id) != null)
			open(library.find(id));
		renderLibrary();
		message("Last item upgrade undone.");
	}

	private void openExport(String id)
	{
		exportSetupId = id;
		if (tabs.getSelectedIndex() == 3)
			refreshCode();
		else
			tabs.setSelectedIndex(3);
	}

	private JPanel exportTab()
	{
		JPanel p = new JPanel(new BorderLayout(0, 8)), controls = vertical();
		exportTitle.setName("exportTitle");
		controls.add(exportTitle);
		controls.add(format);
		conversionNotice.setName("conversionNotice");
		controls.add(conversionNotice);
		format.setName("exportFormat");
		exportCompress.setName("exportCompress");
		exportPretty.setName("exportPrettyPrint");
		exportOptions = row(exportPretty, exportCompress);
		controls.add(exportOptions);
		exportOptionHint.setName("exportOptionHint");
		controls.add(exportOptionHint);
		updateExportOptions();
		exportCopy = button("Copy code", () -> attempt(StudioDiagnostics.Operation.EXPORT_COPY, () ->
		{
			refreshCodeOrThrow();
			host.copyText(code.getText());
			message("Copied " + format.getSelectedItem() + ".");
		}));
		exportCopy.setEnabled(false);
		exportReview = button("Review in Builder", this::reviewExportSetup);
		exportReview.setVisible(false);
		controls.add(row(button("Close", () -> tabs.setSelectedIndex(exportSetupId == null ? 1 : 0)), exportCopy));
		exportFeedback.setName("exportFeedback");
		exportFeedback.setVisible(false);
		controls.add(exportFeedback);
		controls.add(exportReview);
		code.setName("exportCode");
		code.setEditable(false);
		code.setLineWrap(false);
		p.add(controls, BorderLayout.NORTH);
		p.add(new JScrollPane(code), BorderLayout.CENTER);
		format.addActionListener(e ->
		{
			updateExportOptions();
			code.setText("");
			if (tabs.getSelectedIndex() == 3)
				refreshCode();
		});
		exportCompress.addActionListener(e ->
		{
			updateExportOptions();
			code.setText("");
			if (tabs.getSelectedIndex() == 3)
				refreshCode();
		});
		exportPretty.addActionListener(e ->
		{
			code.setText("");
			if (tabs.getSelectedIndex() == 3)
				refreshCode();
		});
		spellbook.addActionListener(e ->
		{
			if (!rendering)
			{
				fieldsToDraft();
				markDirty();
			}
		});
		ignoreAmmo.addActionListener(e -> markDirty());
		favorite.addActionListener(e ->
		{
			if (!rendering)
			{
				editorFavorite = favorite.isSelected();
				markDirty();
			}
		});
		section.addActionListener(e ->
		{
			if (!rendering && section.getSelectedIndex() >= 0)
			{
				editorSection = section.getItemAt(section.getSelectedIndex()).value;
				markDirty();
			}
		});
		notes.getDocument().addDocumentListener(new DocumentListener()
		{
			private void update()
			{
				if (!rendering)
				{
					fieldsToDraft();
					markDirty();
					for (Container ancestor = notes.getParent(); ancestor != null; ancestor = ancestor.getParent())
					{
						ancestor.invalidate();
						if (ancestor == StudioPanel.this)
							break;
					}
					builder.revalidate();
				}
			}

			public void insertUpdate(DocumentEvent e)
			{
				update();
			}

			public void removeUpdate(DocumentEvent e)
			{
				update();
			}

			public void changedUpdate(DocumentEvent e)
			{
			}
		});
		return p;
	}

	private void updateExportOptions()
	{
		int selected = format.getSelectedIndex();
		boolean studio = selected == 3, json = selected == 0 || studio;
		exportOptions.setVisible(json);
		exportCompress.setVisible(studio);
		exportCompress.setEnabled(studio);
		exportPretty.setEnabled(json && !(studio && exportCompress.isSelected()));
		exportCompress.setToolTipText("Compressed code is importable by Loadout Studio only");
		exportPretty.setToolTipText("Indent JSON for easier reading");
		exportOptionHint.setText(studio
				? "Import via Library > Import."
				: selected == EXPORT_MOBILE ? "On mobile, open a Bank Tag's menu and choose Import."
						: selected == 0 ? "In Inventory Setups, use Import setup." : "In Bank Tags, use Import tag.");
	}

	private void refreshCode()
	{
		exportCopy.setEnabled(false);
		attempt(StudioDiagnostics.Operation.EXPORT_PREVIEW, this::refreshCodeOrThrow);
	}

	private void reviewExportSetup()
	{
		SetupCodec.MissingQuantity issue = exportQuantityIssue;
		if (exportSetupId == null || Objects.equals(exportSetupId, editingId))
			tabs.setSelectedIndex(1);
		else
		{
			SetupLibrary.Entry entry = library.find(exportSetupId);
			if (entry != null)
				open(entry);
		}
		if (issue != null && tabs.getSelectedIndex() == 1
				&& (exportSetupId == null || Objects.equals(exportSetupId, editingId)))
		{
			String token = session;
			SwingUtilities.invokeLater(() ->
			{
				if (!disposed && token.equals(session) && tabs.getSelectedIndex() == 1)
					focusExportSlot(builder, issue);
			});
		}
	}

	private boolean focusExportSlot(Container root, SetupCodec.MissingQuantity issue)
	{
		for (Component child : root.getComponents())
		{
			if (child instanceof LoadoutSlotButton)
			{
				LoadoutSlotButton slot = (LoadoutSlotButton) child;
				if (issue.container.equals(slot.getClientProperty("slotContainer"))
						&& Integer.valueOf(issue.index).equals(slot.getClientProperty("slotIndex")))
				{
					slot.scrollRectToVisible(new java.awt.Rectangle(slot.getSize()));
					slot.requestFocusInWindow();
					return true;
				}
			}
			else if (child instanceof Container && focusExportSlot((Container) child, issue))
				return true;
		}
		return false;
	}

	private void updateExportPreview()
	{
		if (tabs.getSelectedIndex() == 3)
			refreshCode();
		else
			clearExportPreview();
	}

	private void clearExportPreview()
	{
		code.setText("");
		exportCopy.setEnabled(false);
		exportReview.setVisible(false);
		exportQuantityIssue = null;
		exportTitle.setText("");
		exportTitle.setToolTipText(null);
		conversionNotice.setText("");
		conversionNotice.setToolTipText(null);
	}

	private void refreshCodeOrThrow()
	{
		clearExportPreview();
		if (exportFeedback.isVisible() && exportFeedback.getText().equals(status.getText()))
			message("");
		exportFeedback.setVisible(false);
		exportFeedback.setText("");
		SetupLibrary.Entry entry = exportSetupId == null ? null : library.find(exportSetupId);
		boolean fromBuilder = exportSetupId == null || Objects.equals(exportSetupId, editingId);
		if ((fromBuilder && draft == null) || (!fromBuilder && entry == null))
			throw new IllegalStateException("Choose a setup to export.");
		if (fromBuilder)
			fieldsToDraft();
		JsonObject p = (fromBuilder ? draft : entry.portable).deepCopy();
		SetupCodec.exportFavorite(p, fromBuilder ? editorFavorite : entry.favorite);
		String title = "Export " + SetupCodec.name(p);
		exportTitle.setText(title);
		exportTitle.setToolTipText(title);
		exportTitle.setMinimumSize(new Dimension(0, exportTitle.getPreferredSize().height));
		int selected = format.getSelectedIndex();
		conversionNotice.setText(selected == 3
				? "Loadout Studio: slots, quantities, item choices, Notes and layout are retained. Use Library > Import to open this code."
				: selected == EXPORT_MOBILE
						? "Official OSRS Bank Tag: item IDs and positions only. Set the tag name and icon in-game. Potions must be in the Bank."
						: selected == 0 ? ConversionReview.inventory(p) : ConversionReview.bank(p));
		conversionNotice.setRows(selected == 1 || selected == 2 ? 8 : 4);
		conversionNotice.setMaximumSize(new Dimension(500, conversionNotice.getRows() * 18 + 8));
		conversionNotice.setToolTipText(conversionNotice.getText());
		if (selected != 3 && selected != EXPORT_MOBILE)
			applyExportAmmoOption(p, fromBuilder ? ignoreAmmo.isSelected() : host.settings().ignoreAmmoQuantities());
		try
		{
			if (selected != 3)
				validateExportItems(p);
			if (selected == EXPORT_MOBILE)
				code.setText(codec.mobileBank(p, host::bankItemId));
			else
				code.setText(selected == 3
						? codec.studio(p, exportPretty.isSelected(), exportCompress.isSelected())
						: selected == 0
								? codec.inventory(p, exportPretty.isSelected())
								: codec.bank(p, selected == 2, host::bankItemId));
		}
		catch (IllegalArgumentException error)
		{
			if (error instanceof SetupCodec.MissingQuantity)
				exportQuantityIssue = (SetupCodec.MissingQuantity) error;
			exportReview.setVisible(true);
			throw error;
		}
		code.setCaretPosition(0);
		exportCopy.setEnabled(true);
	}

	private static void applyExportAmmoOption(JsonObject p, boolean ignore)
	{
		if (ignore)
			for (String key : new String[]{"eq", "qv"})
			{
				JsonArray items = SetupCodec.setup(p).getAsJsonArray(key);
				if (items == null)
					continue;
				int start = key.equals("eq") ? 13 : 0;
				for (int i = start; i < items.size(); i++)
					if (!items.get(i).isJsonNull())
					{
						items.get(i).getAsJsonObject().remove("q");
						items.get(i).getAsJsonObject().remove("sc");
					}
			}
	}

	private void validateExportItems(JsonObject portable)
	{
		String invalid = host.itemExportError(portable);
		if (invalid != null)
			throw new IllegalArgumentException(invalid);
	}

	private void importDialog()
	{
		JTextArea input = new JTextArea(12, 34);
		input.setLineWrap(true);
		input.setWrapStyleWord(true);
		JPanel form = vertical();
		JLabel label = text("Setup code");
		label.setLabelFor(input);
		form.add(label);
		form.add(new CompactStatusArea("Paste a setup JSON or Bank Tag code. You can review it before importing."));
		form.add(scroll(input));
		themeForm(form);
		if (!StudioComponents.confirm(this, form, "Import setup", "Review import"))
			return;
		importCode(input.getText());
	}

	private void importFile()
	{
		attempt(StudioDiagnostics.Operation.IMPORT, () ->
		{
			List<net.runelite.client.util.Filepath> files = new net.runelite.client.util.Filepath.Chooser()
					.setIsOpen().setAcceptsFiles().setDialogTitle("Import setup file")
					.addExtensionFilter("Setup files", "json", "txt", "csv")
					.showDialog(this);
			if (files.isEmpty())
				return;
			try (java.io.InputStream input = files.get(0).openInputStream())
			{
				byte[] bytes = input.readNBytes(4 * 1024 * 1024 + 1);
				if (bytes.length > 4 * 1024 * 1024)
					throw new IllegalArgumentException("Select a setup file smaller than 4 MiB.");
				importCode(new String(bytes, java.nio.charset.StandardCharsets.UTF_8).replaceFirst("^\uFEFF", ""));
			}
			catch (java.io.IOException error)
			{
				throw new IllegalArgumentException("Could not read the selected setup file.", error);
			}
		});
	}

	private void importCode(String input)
	{
		String owner = recoveryOwner;
		attempt(StudioDiagnostics.Operation.IMPORT, () ->
		{
			String text = SetupExportText.unpack(input);
			JsonElement parsed = text.startsWith("{") ? codec.parse(text) : null;
			if (parsed != null && parsed.isJsonObject() && parsed.getAsJsonObject().has("sections")
					&& parsed.getAsJsonObject().has("setups"))
			{
				if (parsed.getAsJsonObject().has("libraryBundle"))
				{
					SetupLibrary incoming = SetupLibrary.read(text, gson);
					JPanel choices = vertical();
					List<javax.swing.JCheckBox> selections = new ArrayList<>();
					for (SetupLibrary.Entry entry : incoming.setups)
					{
						javax.swing.JCheckBox check = new javax.swing.JCheckBox(SetupCodec.name(entry.portable),
								incoming.setups.size() == 1);
						check.putClientProperty("html.disable", true);
						selections.add(check);
						choices.add(check);
					}
					JScrollPane list = scroll(choices);
					list.setPreferredSize(new Dimension(285, Math.min(180, 32 * selections.size())));
					if (!StudioComponents.confirm(this, list, "Choose shared setups", "Import selected")
							|| disposed || !Objects.equals(owner, host.recoveryOwner()))
						return;
					Set<String> selectedIds = new HashSet<>();
					for (int i = 0; i < selections.size(); i++)
						if (selections.get(i).isSelected())
							selectedIds.add(incoming.setups.get(i).id);
					if (selectedIds.isEmpty())
						return;
					SetupLibrary selectedLibrary = SetupLibrary.read(
							gson.toJson(LibraryTools.bundle(incoming, selectedIds, gson)), gson);
					commit(next -> LibraryTools.merge(next, selectedLibrary, gson));
					message("Shared setups added as independent copies.");
					return;
				}
				SetupLibrary restored = SetupLibrary.read(text, gson);
				if (storageError && restored.setups.isEmpty())
					throw new IllegalArgumentException(
							"This backup is empty. It was not restored over the library that could not be read.");
				if (JOptionPane.showConfirmDialog(this,
						"Replace this plugin's current library with " + restored.setups.size()
								+ " saved setups? Export a backup first if needed.",
						"Restore library backup", JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION
						|| disposed || !Objects.equals(owner, host.recoveryOwner()))
					return;
				restoreLibraryBackup(restored);
				return;
			}
			List<String> importWarnings = new ArrayList<>();
			List<JsonObject> imported = codec.importText(text, importWarnings);
			boolean bankImport = !(text.startsWith("{") || text.startsWith("["))
					|| parsed != null && parsed.isJsonObject() && parsed.getAsJsonObject().has("bankTag");
			JPanel confirmation = vertical();
			JTextArea review = info("Choose which setups to import. "
					+ ConversionReview.imported(imported.get(0), bankImport
							? "Bank Tag"
							: parsed != null && parsed.isJsonObject() && parsed.getAsJsonObject().has("loadoutStudio")
									? "Loadout Studio"
									: "Inventory Setup"), 5);
			confirmation.add(review);
			if (!importWarnings.isEmpty())
			{
				JTextArea warningText = info(importWarnings.size() + " import "
						+ (importWarnings.size() == 1 ? "warning" : "warnings") + ":\n"
						+ String.join("\n", importWarnings), 4);
				JScrollPane warningScroll = new JScrollPane(warningText);
				warningScroll.setPreferredSize(new Dimension(285, Math.min(120, 24 + 16 * importWarnings.size())));
				confirmation.add(warningScroll);
			}
			JPanel setupChoices = vertical();
			List<javax.swing.JCheckBox> checkboxes = new ArrayList<>();
			for (JsonObject item : imported)
			{
				javax.swing.JCheckBox check = new javax.swing.JCheckBox(SetupCodec.name(item), imported.size() == 1);
				check.putClientProperty("html.disable", true);
				checkboxes.add(check);
				setupChoices.add(check);
			}
			JScrollPane selection = scroll(setupChoices);
			selection.setPreferredSize(new Dimension(285, Math.min(180, 32 * imported.size())));
			confirmation.add(selection);
			themeForm(confirmation);
			if (!StudioComponents.confirm(this, confirmation, "Review import", "Import selected")
					|| disposed || !Objects.equals(owner, host.recoveryOwner()))
				return;
			List<JsonObject> selected = new ArrayList<>();
			for (int i = 0; i < imported.size(); i++)
				if (checkboxes.get(i).isSelected())
					selected.add(imported.get(i));
			if (selected.isEmpty())
			{
				message("No setups selected.");
				return;
			}
			commit(l ->
			{
				LibraryTools.requireCapacity(l, selected.size(), 0);
				for (JsonObject p : selected)
				{
					JsonObject copy = p.deepCopy();
					SetupCodec.setup(copy).addProperty("name", l.uniqueName(SetupCodec.name(copy)));
					l.setups.add(SetupLibrary.Entry.imported(copy));
				}
			});
			message("Imported " + selected.size() + " setup(s). Open them from Library.");
			renderLibrary();
		});
	}

	void restoreLibraryBackup(SetupLibrary restored)
	{
		host.save(scope, restored.serialize(gson));
		reloadScope();
		host.requestGear();
		host.observeBank(this::acceptObservedBank);
		message("Library backup restored.");
	}

	String diagnosticReport()
	{
		return diagnostics.report(host.diagnosticRuneLiteVersion());
	}

	JPanel diagnosticControls()
	{
		JPanel root = new JPanel(new BorderLayout(0, 8));
		root.add(info(
				"Session-only technical diagnostics. Review before sharing. No automatic upload. Opening GitHub does not send this report.",
				3), BorderLayout.NORTH);
		JTextArea report = new JTextArea(diagnosticReport(), 18, 58);
		report.setName("diagnosticReport");
		report.setEditable(false);
		report.setLineWrap(true);
		report.setWrapStyleWord(true);
		report.setCaretPosition(0);
		root.add(new JScrollPane(report), BorderLayout.CENTER);
		JPanel actions = vertical();
		actions.add(row(button("Copy report", () -> attempt(() -> host.copyText(report.getText()))),
				button("Open GitHub issue", () -> attempt(host::openIssuePage))));
		actions.add(row(button("Refresh report", () ->
		{
			report.setText(diagnosticReport());
			report.setCaretPosition(0);
		}), button("Reset diagnostics", () ->
		{
			diagnostics.clear();
			report.setText(diagnosticReport());
			report.setCaretPosition(0);
		})));
		root.add(actions, BorderLayout.SOUTH);
		themeForm(root);
		return root;
	}

	private void showDiagnostics()
	{
		JOptionPane pane = new JOptionPane(diagnosticControls(), JOptionPane.PLAIN_MESSAGE, JOptionPane.DEFAULT_OPTION,
				null, new Object[]{"Close"}, "Close");
		javax.swing.JDialog dialog = pane.createDialog(this, "Loadout Studio diagnostics");
		dialog.setResizable(true);
		dialog.setVisible(true);
		dialog.dispose();
	}

	private void backup()
	{
		attempt(() ->
		{
			if (storageError)
			{
				String stored = host.read(scope);
				if (stored == null || stored.isEmpty())
					throw new IllegalStateException("No stored library data is available to copy.");
				getToolkit().getSystemClipboard().setContents(new StringSelection(stored), null);
				message("The library could not be read, so its unchanged stored data was copied. Keep it as an emergency backup.");
				return;
			}
			String text = library.serialize(gson);
			getToolkit().getSystemClipboard().setContents(new StringSelection(text), null);
			message("Complete library backup copied. Save this JSON to a file; restore with Import.");
		});
	}

	private JPanel wikiTab()
	{
		JPanel p = vertical();
		JTextField url = new JTextField(), title = new JTextField();
		url.setName("wikiPageUrl");
		url.setMaximumSize(new Dimension(500, 28));
		title.setMaximumSize(new Dimension(500, 28));
		JTextArea raw = new JTextArea(10, 18);
		raw.setLineWrap(true);

		JTextField query = new JTextField();
		wikiQuery = query;
		query.setName("wikiSearch");
		query.getAccessibleContext().setAccessibleName("Search Wiki content");
		DefaultListModel<String> matches = new DefaultListModel<>();
		JList<String> pages = new JList<>(matches);
		JScrollPane pageList = scroll(pages);
		pageList.setPreferredSize(new Dimension(210, 96));
		pageList.setMaximumSize(new Dimension(500, 110));
		pageList.setVisible(false);
		pages.setName("wikiSuggestions");
		pages.putClientProperty("html.disable", true);
		pages.setVisibleRowCount(4);
		pages.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		p.add(text("Search or paste a Wiki link"));
		p.add(query);
		JTextArea searchHint = new CompactStatusArea(
				"Press Enter or Search Wiki to search. Typing uses cached suggestions.");
		p.add(searchHint);
		final boolean[] refreshRequested = {false};
		Runnable fetchPage = () ->
		{
			boolean force = refreshRequested[0];
			refreshRequested[0] = false;
			wikiPageTimer.stop();
			supersedeWikiPage();
			long revision = ++wikiPageRevision;
			if (!force)
			{
				wikiPresetRows.removeAll();
				wikiPresetRows.revalidate();
				wikiPresetRows.repaint();
			}
			String requested = url.getText().trim(), capturedScope = scope;
			if (disposed)
				return;
			final String page;
			try
			{
				page = WikiClient.title(requested);
			}
			catch (RuntimeException error)
			{
				wikiPageStatus.setText(failureMessage(error));
				return;
			}
			wikiPageStatus.setText("Loading setups from " + page + "...");
			try
			{
				cancelWikiPage = host.openWikiPage(requested, true, force, (loaded, error) ->
				{
					if (disposed || revision != wikiPageRevision || !Objects.equals(scope, capturedScope)
							|| !url.getText().trim().equals(requested))
						return;
					if (error != null)
					{
						wikiPageStatus
								.setText((force ? "Refresh failed; existing choices are retained. " : "") + error);
						message(error);
						return;
					}
					try
					{
						title.setText(loaded.title.split("(?i)/Strategies", 2)[0]);
						url.setToolTipText(loaded.url());
						generateWiki(loaded.text, loaded.title, loaded.url());
						wikiPageStatus.setText(wikiPageStatus.getText() + "\n" + pageAge(loaded)
								+ (loaded.warning.isEmpty() ? "" : "\n" + loaded.warning)
								+ (host.wikiCacheWarning().isEmpty() ? "" : "\n" + host.wikiCacheWarning()));
						wikiPageStatus.setToolTipText(wikiPageStatus.getText());
					}
					catch (RuntimeException failure)
					{
						wikiPageStatus.setText(failureMessage(failure));
						message(failureMessage(failure));
					}
				});
			}
			catch (RuntimeException failure)
			{
				wikiPageStatus.setText(failureMessage(failure));
				message(failureMessage(failure));
			}
		};
		Runnable searchPages = () -> attempt(() ->
		{
			wikiSuggestTimer.stop();
			String requested = query.getText().trim(), capturedScope = scope;
			long revision = ++wikiSearchRevision;
			if (disposed)
				return;
			if (isWikiLink(requested))
			{
				searchHint.setText("");
				url.setText(requested.contains("://") ? requested : "https://" + requested);
				fetchPage.run();
				return;
			}
			if (requested.length() < 2 || requested.length() > 120)
			{
				searchHint.setText("Enter 2–120 characters to search.");
				return;
			}
			searchHint.setText("Searching OSRS Wiki...");
			host.searchWiki(requested, (titles, error) ->
			{
				if (disposed || revision != wikiSearchRevision || !Objects.equals(scope, capturedScope)
						|| !query.getText().trim().equals(requested))
					return;
				matches.clear();
				pageList.setVisible(false);
				if (error != null)
				{
					searchHint.setText(error);
					searchHint.setToolTipText(error);
					message(error);
				}
				else
				{
					for (String name : WikiClient.activityTitles(titles))
						matches.addElement(name);
					pageList.setVisible(!matches.isEmpty());
					searchHint.setText(matches.isEmpty()
							? "No activity pages found. Try another name."
							: "Select a page to load its setups.");
				}
			});
		});
		wikiSuggestTimer = new Timer(250, e ->
		{
			String term = query.getText().trim(), owner = recoveryOwner;
			long revision = wikiSearchRevision;
			host.localWikiSuggestions(term, titles ->
			{
				if (disposed || revision != wikiSearchRevision || !Objects.equals(owner, recoveryOwner))
					return;
				matches.clear();
				pageList.setVisible(false);
				for (String name : WikiClient.activityTitles(titles))
					matches.addElement(name);
				pageList.setVisible(!matches.isEmpty());
				searchHint.setText(matches.isEmpty()
						? "Press Enter or Search Wiki to load suggestions."
						: "Cached suggestions · Search Wiki finds more.");
			});
		});
		wikiSuggestTimer.setRepeats(false);
		JButton find = button("Search Wiki", searchPages);
		find.setToolTipText("Search OSRS Wiki once; repeated requests reuse cached results");
		watch(query, () ->
		{
			wikiSearchRevision++;
			wikiPageRevision++;
			wikiSuggestTimer.stop();
			if (wikiPageTimer != null)
				wikiPageTimer.stop();
			supersedeWikiPage();
			matches.clear();
			pageList.setVisible(false);
			wikiPresetRows.removeAll();
			wikiPageStatus.setText("Choose a Wiki page to see its setups.");
			String input = query.getText().trim();
			find.setText(isWikiLink(input) ? "Open Wiki page" : "Search Wiki");
			int length = input.length();
			if (isWikiLink(input))
				searchHint.setText("Press Enter or Open Wiki page to load the article.");
			else if (length < 2 || length > 120)
				searchHint.setText("Enter 2–120 characters to search.");
			else
			{
				searchHint.setText("Checking cached suggestions…");
				wikiSuggestTimer.restart();
			}
		});
		tabs.addChangeListener(e ->
		{
			if (tabs.getSelectedIndex() != 2)
			{
				wikiSuggestTimer.stop();
				if (wikiPageTimer != null)
					wikiPageTimer.stop();
				wikiSearchRevision++;
				wikiPageRevision++;
			}
		});
		query.addActionListener(e -> find.doClick());
		p.add(find);
		p.add(new CompactStatusArea(
				"Search text, page titles and your IP address go to OSRS Wiki. No gear, saved setups or account credentials are uploaded."));

		p.add(pageList);
		wikiPageStatus.setName("wikiPageStatus");
		wikiPageStatus.setEditable(false);
		wikiPageStatus.setLineWrap(true);
		wikiPageStatus.setWrapStyleWord(true);
		wikiPresetRows.setName("wikiPresetChoices");
		p.add(text("Available setups"));
		p.add(wikiPageStatus);
		p.add(wikiPresetRows);
		wikiPageTimer = new Timer(300, e -> fetchPage.run());
		wikiPageTimer.setRepeats(false);
		watch(url, () ->
		{
			wikiPageRevision++;
			wikiPageTimer.stop();
			supersedeWikiPage();
			wikiPresetRows.removeAll();
			wikiPresetRows.revalidate();
			wikiPresetRows.repaint();
			try
			{
				WikiClient.title(url.getText().trim());
				wikiPageStatus.setText("Loading page choices...");
				wikiPageTimer.restart();
			}
			catch (RuntimeException ignored)
			{
				wikiPageStatus.setText("Choose a page or enter a valid Wiki URL.");
			}
		});
		Runnable selectPage = () ->
		{
			String selected = pages.getSelectedValue();
			if (selected != null)
			{
				title.setText(selected.split("(?i)/Strategies", 2)[0]);
				url.setText(WikiClient.articleUrl(selected));
			}
		};
		pages.addListSelectionListener(e ->
		{
			if (!e.getValueIsAdjusting())
				selectPage.run();
		});
		pages.registerKeyboardAction(e ->
		{
			if (pages.getSelectedValue() != null && wikiPageTimer.isRunning())
				fetchPage.run();
		}, javax.swing.KeyStroke.getKeyStroke("ENTER"), JComponent.WHEN_FOCUSED);

		p.add(row(button("Refresh Wiki", () ->
		{
			if (JOptionPane.showConfirmDialog(this,
					"Fetch a fresh copy from OSRS Wiki? Cached pages already work without a new request.",
					"Refresh Wiki source", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION)
			{
				refreshRequested[0] = true;
				fetchPage.run();
			}
		})));
		JPanel advanced = vertical();
		advanced.setVisible(false);
		p.add(disclosure("Paste wikitext", advanced));
		advanced.add(text("Page name (pasted text)"));
		advanced.add(title);
		advanced.add(text("Wikitext (optional)"));
		advanced.add(new JScrollPane(raw));
		advanced.add(button("Generate from pasted text", () -> attempt(() ->
		{
			wikiSearchRevision++;
			wikiSuggestTimer.stop();
			wikiPageRevision++;
			wikiPageTimer.stop();
			url.setText("");
			generateWiki(raw.getText(), title.getText().trim(), "Pasted wikitext");
		})));

		return p;
	}

	private void supersedeWikiPage()
	{
		Runnable cancel = cancelWikiPage;
		cancelWikiPage = () ->
		{
		};
		cancel.run();
	}

	private static boolean isWikiLink(String input)
	{
		return input.contains("://") || input.startsWith("oldschool.runescape.wiki/");
	}

	private void generateWiki(String text, String title, String source)
	{
		List<JsonObject> presets = new WikiParser().parse(text, title, source);
		wikiPresetRows.removeAll();
		for (JsonObject preset : presets)
		{
			String variant = WikiParser.variant(preset);
			JButton choose = button(variant, () -> attempt(() -> openWikiPreset(preset)));
			choose.setName("wikiPreset:" + variant);
			choose.setMaximumSize(new Dimension(500, 44));
			choose.setToolTipText("Open " + variant
					+ ". First Wiki choices are a starting point; review gear, quantities and Spellbook before Save.");
			wikiPresetRows.add(choose);
		}
		wikiPageStatus.setText(presets.size() + " setups. Review first choices before Save.");
		themeForm(wikiPresetRows);
		wikiPresetRows.invalidate();
		if (wikiPresetRows.getParent() != null)
			wikiPresetRows.getParent().invalidate();
		wikiPresetRows.revalidate();
		wikiPresetRows.repaint();
	}

	void openWikiPreset(JsonObject original)
	{
		long choice = ++wikiChoiceRevision, page = wikiPageRevision, revision = draftRevision;
		String token = session;
		message("Loading game items for this Wiki setup...");
		host.whenItemsReady(error ->
		{
			if (disposed || choice != wikiChoiceRevision || page != wikiPageRevision || revision != draftRevision
					|| !token.equals(session))
				return;
			if (error != null)
			{
				message(error);
				return;
			}
			JsonObject preset = original.deepCopy(), setup = SetupCodec.setup(preset);
			int unresolved = 0;
			ItemInfo weapon = null;
			for (String key : new String[]{"eq", "inv", "rp", "qv", "bp"})
			{
				if (!setup.has(key) || !setup.get(key).isJsonArray())
					continue;
				JsonArray slots = setup.getAsJsonArray(key);
				for (int i = 0; i < slots.size(); i++)
				{
					JsonElement entry = slots.get(i);
					if (entry == null || entry.isJsonNull())
						continue;
					JsonObject item = entry.getAsJsonObject();
					String label = WikiParser.defaultName(item);
					ItemInfo exact = host.defaultItem(label);
					if (exact != null)
					{
						item.addProperty("id", exact.id);
						item.addProperty("label", exact.name);
						itemCache.put(exact.id, exact);
						WikiParser.resolvedQuantity(item, exact.stackable);
						if (key.equals("eq") && i == net.runelite.api.EquipmentInventorySlot.WEAPON.getSlotIdx())
							weapon = exact;
					}
					else
					{
						WikiParser.resolvedQuantity(item, false);
						unresolved++;
					}
				}
			}
			if (weapon != null && weapon.twoHanded)
				WikiParser.clearShield(setup, weapon.name);
			preset = LoadoutDefaults.created(preset, host.settings());
			String previousSession = session;
			newDraft(preset, true);
			if (!previousSession.equals(session))
			{
				editorLayout = host.settings().defaultLayout() == LoadoutStudioConfig.DefaultLayout.ZIGZAG
						? BankLayouts.Mode.ZIGZAG
						: BankLayouts.Mode.PRESET;
				editorBottom = host.settings().defaultZigzagBottom();
				persistRecovery();
				renderBuilder();
			}
			if (!previousSession.equals(session))
				message("Wiki draft loaded. " + unresolved
						+ " unresolved slot(s): click '?' to choose an item. Review quantities and Spellbook before export.");
		});
	}
}

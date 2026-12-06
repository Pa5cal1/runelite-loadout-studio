/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import static com.loadoutstudio.DpsScenario.isFang;
import static com.loadoutstudio.DpsScenario.isRubyBolt;
import static com.loadoutstudio.DpsScenario.isScythe;
import static com.loadoutstudio.DpsScenario.isToxicBlowpipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.net.URL;
import java.util.EnumMap;
import java.util.Arrays;
import java.util.Locale;
import java.util.List;
import java.util.Objects;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.DefaultComboBoxModel;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Scrollable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.gameval.ItemID;

final class DpsPanel extends JPanel implements Scrollable
{
	private final javax.swing.Timer recalculate = new javax.swing.Timer(200, e -> calculateIfReady());
	private final StudioPanel.Host host;
	private final BiConsumer<String, String> summary;
	private final JLabel result = new JLabel("Open a setup to calculate DPS.");
	private final JLabel details = new JLabel();
	private final JLabel performance = new JLabel();
	private final JLabel killTime = new JLabel();
	private final CompactStatusArea resultNotice = new CompactStatusArea("");
	private final JLabel rolls = new JLabel(" ");
	private final JLabel targetIcon = new JLabel();
	private final JButton gearSource = new JButton("Builder setup");
	private final CompactStatusArea gearNotice = new CompactStatusArea("");
	private String gearSourceName = "Builder setup";
	private final javax.swing.JCheckBox prePot = new javax.swing.JCheckBox("Use my pre-pot preset");
	private final javax.swing.JCheckBox superCombat = new javax.swing.JCheckBox("Super combat potion");
	private final javax.swing.JCheckBox rangingPotion = new javax.swing.JCheckBox("Ranging potion");
	private final JComboBox<LoadoutStudioConfig.MagicBoost> magicBoost =
			new JComboBox<>(LoadoutStudioConfig.MagicBoost.values());
	private final JPanel magicBoostField = field(new JLabel("Magic boost"), magicBoost);
	private final javax.swing.JCheckBox manualTarget = new javax.swing.JCheckBox("Manual target stats", true);
	private final JPanel manualTargetFields;
	private final JPanel advanced;
	private final JButton advancedToggle = new JButton("+ Advanced options");
	private final JTextField target = new JTextField();
	private final JTextField attack = new JTextField();
	private final JTextField strength = new JTextField();
	private final JTextField defence = new JTextField();
	private final JTextField bonus = new JTextField();
	private final JTextField speed = new JTextField();
	private final JTextField targetHp = new JTextField();
	private final JTextField targetSearch = new JTextField();
	private static final int PRESET_MATCHES = 100;
	private static List<DpsTarget> featured;

	/** With an empty search, list the NPCs that have a bundled portrait (mostly bosses). */
	private static synchronized List<DpsTarget> featuredTargets()
	{
		if (featured == null)
			featured = DpsTarget.PRESETS.stream().filter(target -> target.portrait() != null)
					.collect(java.util.stream.Collectors.toUnmodifiableList());
		return featured;
	}
	private static final String WORN_EQUIPMENT = "Worn equipment";
	private final JComboBox<DpsNpc> targets = new JComboBox<>();
	private final JComboBox<DpsTarget.RangedDefence> rangedDefence = new JComboBox<>(DpsTarget.RangedDefence.values());
	private final JPanel rangedDefenceField = field(new JLabel("Ranged defence type"), rangedDefence);
	private final javax.swing.JCheckBox quiver = new javax.swing.JCheckBox("Use saved quiver ammo");
	private final javax.swing.JCheckBox tombs = new javax.swing.JCheckBox("Fang in Tombs of Amascut");
	private final javax.swing.JCheckBox kandarin = new javax.swing.JCheckBox("Hard Kandarin diary");
	private final javax.swing.JCheckBox slayerTask = new javax.swing.JCheckBox("On Slayer task");
	private final JTextField targetSize = new JTextField("1");
	private final JPanel targetSizeField = field(new JLabel("Target size (tiles wide)"), targetSize);
	private final JComboBox<Dart> darts = new JComboBox<>(Dart.values());
	private final JTextField rubyTargetHp = new JTextField();
	private final JPanel rubyField = field(new JLabel("Current target HP (ruby bolts)"), rubyTargetHp);
	private final JPanel dartsField = field(new JLabel("Blowpipe darts"), darts);
	private final JLabel strengthLabel = new JLabel();
	private final JLabel attackLabel = new JLabel();
	private final JPanel attackField = field(attackLabel, attack);
	private final JComboBox<CombatEstimate.Style> style = new JComboBox<>(CombatEstimate.Style.values());
	private final JComboBox<CombatEstimate.Stance> stance = new JComboBox<>();
	private final JComboBox<CombatEstimate.Prayer> prayer = new JComboBox<>();
	private final JButton calculate = new JButton("Calculate");
	private JsonArray equipment;
	private int quiverAmmo = -1;
	private DpsTarget preset;
	private DpsNpc clientTarget;
	private DpsNpc trackedNpc;
	private boolean wornSource;
	private String clientDefence = "";
	private CombatEstimate.Style bonusStyle = CombatEstimate.Style.STAB;
	private DpsTarget.RangedDefence bonusRangedDefence = DpsTarget.RangedDefence.STANDARD;
	private boolean syncingTargetSelection;
	private long targetSearchRevision;
	private boolean builderSource = true;
	private boolean attempted;
	private boolean manualEdited;
	private boolean quietInput;
	private Category levelCategory;
	private DpsScenario scenario;
	private CombatEstimate baseline;
	private long revision;
	private final JPanel resultBlock = new JPanel();
	private final JPanel comparisonCard = new JPanel();
	private final CompactStatusArea comparisonNames = new CompactStatusArea("");
	private final CompactStatusArea comparisonContext = new CompactStatusArea("");
	private final JLabel comparisonDps = label("");
	private final JButton comparisonDetails = new JButton();
	private final CompactStatusArea comparisonReport = new CompactStatusArea("");
	private final JButton closeComparison = new JButton("Close comparison");
	private Runnable savedComparison;
	private long comparisonVersion;

	DpsPanel(StudioPanel.Host host, BiConsumer<String, String> summary)
	{
		this.host = host;
		this.summary = summary;
		setName("dpsCalculator");
		target.setName("dpsTarget");
		attack.setName("dpsAttack");
		strength.setName("dpsStrength");
		defence.setName("dpsDefence");
		bonus.setName("dpsDefenceBonus");
		style.setName("dpsStyle");
		calculate.setName("dpsCalculate");
		result.setName("dpsHeadline");
		details.setName("dpsAccuracy");
		performance.setName("dpsPerformance");
		killTime.setName("dpsKillTime");
		targetSearch.setName("dpsTargetSearch");
		targetHp.setName("dpsTargetHp");
		rubyTargetHp.setName("dpsRubyTargetHp");
		speed.setName("dpsAttackTicks");
		quiver.setName("dpsUseSavedQuiver");
		stance.setName("dpsStance");
		rangedDefence.setName("dpsRangedDefence");
		targets.setName("dpsTargetPresets");
		resultNotice.setName("dpsResultNotice");
		darts.setName("dpsDarts");
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		result.setFont(result.getFont().deriveFont(Font.BOLD, 21f));
		result.setAlignmentX(Component.LEFT_ALIGNMENT);
		for (JLabel line : new JLabel[]{details, performance, killTime})
		{
			line.setAlignmentX(Component.LEFT_ALIGNMENT);
			line.setMaximumSize(new Dimension(Integer.MAX_VALUE, 19));
			line.setVisible(false);
		}
		resultNotice.setAlignmentX(Component.LEFT_ALIGNMENT);
		resultNotice.setVisible(false);
		rolls.setAlignmentX(Component.LEFT_ALIGNMENT);
		rolls.setPreferredSize(new Dimension(185, 16));
		rolls.setMaximumSize(new Dimension(Integer.MAX_VALUE, 16));
		targetIcon.setHorizontalAlignment(JLabel.CENTER);
		targetIcon.setName("dpsTargetPortrait");
		targetIcon.setHorizontalTextPosition(JLabel.CENTER);
		targetIcon.setVerticalTextPosition(JLabel.BOTTOM);
		calculate.setAlignmentX(Component.LEFT_ALIGNMENT);
		calculate.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
		resultBlock.setLayout(new BoxLayout(resultBlock, BoxLayout.Y_AXIS));
		resultBlock.setAlignmentX(Component.LEFT_ALIGNMENT);
		resultBlock.setBorder(javax.swing.BorderFactory.createEmptyBorder(6, 8, 6, 8));
		resultBlock.add(result);
		resultBlock.add(details);
		resultBlock.add(performance);
		resultBlock.add(killTime);
		resultBlock.add(resultNotice);
		add(resultBlock);
		comparisonCard.setLayout(new BoxLayout(comparisonCard, BoxLayout.Y_AXIS));
		comparisonCard.setAlignmentX(Component.LEFT_ALIGNMENT);
		comparisonCard.setBorder(javax.swing.BorderFactory.createCompoundBorder(
				javax.swing.BorderFactory.createLineBorder(StudioTheme.BORDER),
				javax.swing.BorderFactory.createEmptyBorder(8, 8, 8, 8)));
		JLabel heading = label("Setup comparison");
		heading.setName("comparisonHeading");
		JPanel comparisonHeader = new JPanel(new BorderLayout(6, 0));
		comparisonHeader.setAlignmentX(Component.LEFT_ALIGNMENT);
		comparisonHeader.add(heading, BorderLayout.CENTER);
		closeComparison.setText("Close");
		closeComparison.setName("closeSetupComparison");
		closeComparison.getAccessibleContext().setAccessibleName("Close comparison");
		closeComparison.addActionListener(e -> clearSavedComparison());
		comparisonHeader.add(closeComparison, BorderLayout.EAST);
		comparisonCard.add(comparisonHeader);
		comparisonNames.setName("comparisonNames");
		comparisonContext.setName("comparisonContext");
		comparisonDps.setName("comparisonDps");
		comparisonReport.setName("savedComparison");
		for (JComponent line : new JComponent[]{comparisonNames, comparisonContext, comparisonDps, comparisonDetails, comparisonReport})
		{
			line.setAlignmentX(Component.LEFT_ALIGNMENT);
			comparisonCard.add(javax.swing.Box.createVerticalStrut(5));
			comparisonCard.add(line);
		}
		comparisonDetails.setName("toggleComparisonDetails");
		comparisonDetails.addActionListener(e -> setComparisonDetails(!comparisonReport.isVisible()));
		comparisonCard.setVisible(false);
		add(comparisonCard);
		add(calculate);
		targets.setAlignmentX(Component.LEFT_ALIGNMENT);
		targets.setMinimumSize(new Dimension(0, 26));
		targets.setPreferredSize(new Dimension(180, 26));
		targets.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
		targets.setSelectedIndex(-1);
		targets.addActionListener(e ->
		{
			if (syncingTargetSelection)
				return;
			DpsNpc choice = (DpsNpc) targets.getSelectedItem();
			if (choice != null)
			{
				selectNpc(choice);
				if (choice.profile != null)
					calculateIfReady();
			}
		});
		manualTargetFields = group("Override target",
				field(new JLabel("Target name"), target),
				pair(field(new JLabel("Effective defence"), defence),
						field(new JLabel("Defence bonus"), bonus)));
		manualTarget.setAlignmentX(Component.LEFT_ALIGNMENT);
		manualTarget.addActionListener(e ->
		{
			manualTargetFields.setVisible(manualTarget.isSelected());
			if (!manualTarget.isSelected() && manualEdited)
			{
				manualEdited = false;
				applyPreset();
				optionChanged();
			}
		});
		JPanel portraitRow = new JPanel(new BorderLayout());
		portraitRow.setAlignmentX(Component.LEFT_ALIGNMENT);
		portraitRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 78));
		portraitRow.add(targetIcon, BorderLayout.CENTER);
		portraitRow.setVisible(false);
		slayerTask.setName("dpsSlayerTask");
		slayerTask.setToolTipText("Apply Slayer headgear bonuses for the selected target.");
		add(group("Target", portraitRow, field(new JLabel("Find NPC"), targetSearch), targets, slayerTask));
		gearSource.setName("dpsGearSource");
		gearSource.putClientProperty("html.disable", true);
		gearSource.setMinimumSize(new Dimension(0, 28));
		gearSource.setAlignmentX(Component.LEFT_ALIGNMENT);
		gearSource.getAccessibleContext().setAccessibleName("Gear source");
		gearNotice.setName("dpsGearNotice");
		gearNotice.setAlignmentX(Component.LEFT_ALIGNMENT);
		gearNotice.setVisible(false);
		add(group("Equipment", label("Gear source"), gearSource, gearNotice,
				pair(field(new JLabel("Attack style"), style), field(new JLabel("Stance"), stance)), dartsField));
		add(group("Levels and boosts", pair(attackField, field(strengthLabel, strength)),
				field(new JLabel("Prayer"), prayer), prePot, superCombat, rangingPotion, magicBoostField));
		advanced = group("Calculation details", rolls, label("Estimate · some effects omitted"),
				manualTarget, manualTargetFields, rangedDefenceField, targetSizeField, rubyField,
				field(new JLabel("Target HP (optional)"), targetHp),
				field(new JLabel("Attack ticks (blank: weapon)"), speed), quiver, tombs, kandarin);
		darts.addActionListener(e -> optionChanged());
		advancedToggle.setAlignmentX(Component.LEFT_ALIGNMENT);
		advancedToggle.setName("dpsAdvanced");
		advancedToggle.getAccessibleContext().setAccessibleDescription("Show target overrides, attack rolls and weapon options");
		advancedToggle.addActionListener(e -> showAdvanced(!advanced.isVisible()));
		add(advancedToggle);
		add(advanced);
		showAdvanced(false);
		magicBoost.setSelectedItem(host.settings().dpsDefaultMagicBoost());
		magicBoost.addActionListener(e -> optionChanged());
		for (javax.swing.JCheckBox potion : new javax.swing.JCheckBox[]{prePot, superCombat, rangingPotion})
			potion.addActionListener(e -> optionChanged());
		calculate.setEnabled(false);
		calculate.addActionListener(e -> calculate());
		style.addActionListener(e ->
		{
			updateStyle();
			clearBonusForChangedStyle();
			applyPreset();
			optionChanged();
		});
		updateStyle();
		stance.addActionListener(e -> optionChanged());
		prayer.addActionListener(e -> optionChanged());
		rangedDefence.setSelectedItem(DpsTarget.RangedDefence.STANDARD);
		rangedDefence.addActionListener(e ->
		{
			clearBonusForChangedStyle();
			applyPreset();
			optionChanged();
		});
		quiver.addActionListener(e -> optionChanged());
		tombs.addActionListener(e -> optionChanged());
		kandarin.addActionListener(e -> optionChanged());
		slayerTask.addActionListener(e ->
		{
			invalidateResult();
			calculateIfReady();
		});
		for (JTextField input : new JTextField[]{target, attack, strength, defence, bonus, speed, targetSize,
				targetSearch, rubyTargetHp, targetHp})
			input.getDocument().addDocumentListener(new DocumentListener()
			{
				@Override
				public void insertUpdate(DocumentEvent event)
				{
					inputChanged(input);
				}

				@Override
				public void removeUpdate(DocumentEvent event)
				{
					inputChanged(input);
				}

				@Override
				public void changedUpdate(DocumentEvent event)
				{
					inputChanged(input);
				}
			});
		inputChanged(targetSearch);
		setToolTipText("Enter base levels to simulate potions. Enter attack ticks for spells. "
				+ "Estimates exclude special gear and encounter effects.");
	}

	private void showAdvanced(boolean visible)
	{
		advanced.setVisible(visible);
		advancedToggle.setText(visible ? "− Advanced options" : "+ Advanced options");
		revalidate();
	}

	@Override
	public Dimension getPreferredScrollableViewportSize()
	{
		return getPreferredSize();
	}

	@Override
	public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction)
	{
		return 18;
	}

	@Override
	public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction)
	{
		return Math.max(18, visible.height - 18);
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

	private void selectTarget(DpsTarget choice, String name)
	{
		rubyTargetHp.setText("");
		clientTarget = null;
		trackedNpc = null;
		clientDefence = "";
		manualEdited = false;
		String displayName = choice == null ? name : choice.name;
		if (!target.getText().equals(displayName))
		{
			slayerTask.setSelected(false);
			target.setText(displayName);
		}
		preset = choice;
		targetHp.setText(choice == null || choice.hitpoints <= 0 ? "" : Integer.toString(choice.hitpoints));
		targetIcon.getParent().setVisible(true);
		targetIcon.setIcon(null);
		targetIcon.setText(displayName);
		manualTarget.setSelected(choice == null);
		manualTargetFields.setVisible(choice == null);
		if (choice == null)
		{
			setQuietly(defence, "");
			setQuietly(bonus, "");
			targetSize.setText("1");
			showAdvanced(true);
			return;
		}
		targetSize.setText(Integer.toString(choice.size));
		applyPreset();
		URL portrait = choice.portrait();
		if (portrait != null)
		{
			ImageIcon image = new ImageIcon(portrait);
			if (image.getIconWidth() > 0 && image.getIconHeight() > 0)
				targetIcon.setIcon(image);
		}
		// Most NPCs have no bundled portrait; the target name is already shown in the search field.
		targetIcon.getParent().setVisible(targetIcon.getIcon() != null);
	}

	private void selectNpc(DpsNpc npc)
	{
		clearSavedComparison();
		selectTarget(npc.profile, npc.name);
		if (npc.profile != null)
			return;
		clientTarget = npc;
		targetSize.setText(Integer.toString(npc.size));
		if (npc.hitpoints > 0)
			targetHp.setText(Integer.toString(npc.hitpoints));
		applyPreset();
		result.setText(clientDefence.isEmpty() ? "Enter target stats" : "Enter defence bonus");
	}

	private void previewGear(JsonObject gear, String name)
	{
		clearSavedComparison();
		builderSource = false;
		gearSourceName = name;
		gearSource.setToolTipText(name);
		setGear(gear);
		invalidateResult();
	}

	void useSavedGear(JsonObject gear, String name)
	{
		useGear(gear, name, false);
	}

	private void useGear(JsonObject gear, String name, boolean worn)
	{
		wornSource = worn;
		previewGear(gear, name);
		applyAttackOption(gear);
		calculateIfReady();
	}

	void useBuilder(JsonObject gear)
	{
		wornSource = false;
		clearSavedComparison();
		builderSource = true;
		gearSourceName = "Builder setup";
		gearSource.setToolTipText("Current Builder setup");
		setGear(gear);
		invalidateResult();
		applyAttackOption(gear);
		calculateIfReady();
	}

	private void applyAttackOption(JsonObject draft)
	{
		if (draft == null || equipment == null)
			return;
		JsonObject setup = SetupCodec.setup(draft);
		if (!setup.has("ao") || !setup.get("ao").isJsonPrimitive())
			return;
		DpsAttackMode mode = DpsAttackMode.fromOption(setup.get("ao").getAsString(),
				SetupCodec.id(equipment.get(EquipmentInventorySlot.WEAPON.getSlotIdx())));
		if (mode == null)
			return;
		if (style.getSelectedItem() != mode.style)
			style.setSelectedItem(mode.style);
		if (mode.stance != null)
			stance.setSelectedItem(mode.stance);
	}

	void measurementEnded()
	{
		trackedNpc = null;
	}

	void addGearPicker(java.util.function.Consumer<JButton> sourcePicker, Runnable findOwned)
	{
		gearSource.addActionListener(e -> sourcePicker.accept(gearSource));
		JButton proposal = new JButton("Suggest owned gear");
		proposal.setName("dpsSuggestOwnedGear");
		proposal.setAlignmentX(Component.LEFT_ALIGNMENT);
		proposal.addActionListener(e -> findOwned.run());
		gearSource.getParent().add(proposal, 4);
	}

	void selectWornGear(java.util.function.Consumer<java.util.function.Consumer<JsonObject>> capture,
			java.util.function.BooleanSupplier currentOwner)
	{
		long request = ++revision;
		capture.accept(gear ->
		{
			if (request == revision && currentOwner.getAsBoolean())
				useGear(gear, WORN_EQUIPMENT, true);
		});
	}

	boolean usesBuilder()
	{
		return builderSource;
	}

	void openNpc(DpsNpc npc, JsonObject gear, int[] levels, DpsAttackMode attackMode)
	{
		speed.setText("");
		quiver.setSelected(false);
		wornSource = true;
		previewGear(gear, WORN_EQUIPMENT);
		if (attackMode != null && attackMode.style == CombatEstimate.Style.RANGED && equipment != null)
		{
			int weapon = SetupCodec.id(equipment.get(EquipmentInventorySlot.WEAPON.getSlotIdx()));
			int ammo = SetupCodec.id(equipment.get(EquipmentInventorySlot.AMMO.getSlotIdx()));
			quiver.setSelected(!DpsAmmo.canFire(weapon, ammo) && DpsAmmo.canFire(weapon, quiverAmmo));
		}
		syncingTargetSelection = true;
		try
		{
			targetSearch.setText("");
			targets.setSelectedItem(null);
			for (int i = 0; i < targets.getItemCount(); i++)
				if (npc.profile != null && targets.getItemAt(i).profile == npc.profile)
				{
					targets.setSelectedIndex(i);
					break;
				}
			if (npc.profile != null && targets.getSelectedItem() == null)
			{
				setTargetMatches(java.util.Collections.singletonList(new DpsNpc(npc.profile)));
				targets.setSelectedIndex(0);
			}
		}
		finally
		{
			syncingTargetSelection = false;
		}
		style.setSelectedItem(attackMode == null ? null : attackMode.style);
		if (attackMode != null)
		{
			stance.setSelectedItem(attackMode.stance);
			if (attackMode.rangedDefence != null)
				rangedDefence.setSelectedItem(attackMode.rangedDefence);
		}
		selectNpc(npc);
		trackedNpc = npc;
		playerLevels = levels.clone();
		fillLevels();
		if (attackMode == null)
			result.setText("Choose attack style");
		else if (npc.profile != null)
			calculate();
		else
			result.setText(clientDefence.isEmpty() ? "Enter target stats" : "Enter defence bonus");
	}

	void presetChanged()
	{
		if (prePot.isSelected())
			invalidateResult();
	}

	void defaultMagicBoostChanged()
	{
		magicBoost.setSelectedItem(host.settings().dpsDefaultMagicBoost());
	}

	private void inputChanged(JTextField input)
	{
		if (input == targetSearch)
		{
			String query = input.getText().trim().toLowerCase(Locale.ROOT);
			long search = ++targetSearchRevision;
			boolean numeric = !query.isEmpty() && query.chars().allMatch(Character::isDigit);
			java.util.stream.Stream<DpsTarget> candidates = query.isEmpty() ? featuredTargets().stream()
					: DpsTarget.PRESETS.stream()
							.filter(npc -> numeric
									? java.util.Arrays.stream(npc.ids()).anyMatch(id -> Integer.toString(id).equals(query))
									: npc.matches(query))
							.sorted(java.util.Comparator.comparingInt(npc -> npc.searchRank(query)));
			List<DpsNpc> presets = candidates.limit(PRESET_MATCHES)
					.map(DpsNpc::new).collect(java.util.stream.Collectors.toList());
			setTargetMatches(presets);
			if (!query.isEmpty())
				host.dpsNpcs(query, found ->
				{
					if (search != targetSearchRevision || found.isEmpty())
						return;
					List<DpsNpc> matches = new java.util.ArrayList<>(presets);
					java.util.Set<DpsTarget> shown = new java.util.HashSet<>();
					presets.forEach(npc -> shown.add(npc.profile));
					// A game NPC with bundled statistics is already listed as its statistics version.
					found.stream().filter(npc -> npc.profile == null || !shown.contains(npc.profile))
							.forEach(matches::add);
					setTargetMatches(matches);
				});
		}
		else
		{
			if ((input == defence || input == bonus) && !quietInput && manualTarget.isSelected())
				manualEdited = true;
			if (input == target)
			{
				clearSavedComparison();
				rubyTargetHp.setText("");
			}
			if (input == target && trackedNpc != null && !trackedNpc.name.equals(target.getText())
					&& (trackedNpc.profile == null || !trackedNpc.profile.name.equals(target.getText())))
				trackedNpc = null;
			if (input == target && clientTarget != null && !clientTarget.name.equals(target.getText()))
			{
				clientTarget = null;
				clientDefence = "";
				targetHp.setText("");
			}
			if (input == target && preset != null && !preset.name.equals(target.getText()))
			{
				preset = null;
				targetHp.setText("");
				slayerTask.setSelected(false);
				targetIcon.getParent().setVisible(false);
			}
			invalidateResult();
		}
	}

	private void clearBonusForChangedStyle()
	{
		CombatEstimate.Style currentStyle = (CombatEstimate.Style) style.getSelectedItem();
		DpsTarget.RangedDefence currentRangedDefence = (DpsTarget.RangedDefence) rangedDefence.getSelectedItem();
		if ((preset == null || manualTarget.isSelected()) && (bonusStyle != currentStyle
				|| currentStyle == CombatEstimate.Style.RANGED && bonusRangedDefence != currentRangedDefence))
			setQuietly(bonus, "");
		bonusStyle = currentStyle;
		bonusRangedDefence = currentRangedDefence;
	}

	private void setTargetMatches(List<DpsNpc> choices)
	{
		Object selection = targets.getSelectedItem();
		DefaultComboBoxModel<DpsNpc> matches = new DefaultComboBoxModel<>(choices.toArray(new DpsNpc[0]));
		matches.setSelectedItem(choices.stream().filter(npc -> selection != null
				&& npc.toString().equals(selection.toString())).findFirst().orElse(null));
		boolean wasSyncing = syncingTargetSelection;
		syncingTargetSelection = true;
		try
		{
			targets.setModel(matches);
		}
		finally
		{
			syncingTargetSelection = wasSyncing;
		}
	}

	private void applyPreset()
	{
		CombatEstimate.Style selected = (CombatEstimate.Style) style.getSelectedItem();
		if (selected == null)
			return;
		if (clientTarget != null && defence.getText().equals(clientDefence))
		{
			String effective = clientTarget.effectiveDefence(selected);
			if (!effective.equals(clientDefence))
			{
				clientDefence = effective;
				defence.setText(effective);
			}
		}
		if (preset == null || !preset.name.equals(target.getText()) || manualTarget.isSelected() && manualEdited)
			return;
		setQuietly(defence, Integer.toString(preset.effectiveDefence(selected)));
		setQuietly(bonus, Integer.toString(preset.bonus(selected,
				(DpsTarget.RangedDefence) rangedDefence.getSelectedItem())));
	}

	private void setQuietly(JTextField input, String text)
	{
		quietInput = true;
		try
		{
			input.setText(text);
		}
		finally
		{
			quietInput = false;
		}
	}

	private enum Category
	{
		MELEE, RANGED, MAGIC
	}

	private static Category category(Object selected)
	{
		return selected == null ? null : selected == CombatEstimate.Style.MAGIC ? Category.MAGIC
				: selected == CombatEstimate.Style.RANGED ? Category.RANGED : Category.MELEE;
	}

	private static JPanel group(String title, Component... fields)
	{
		JPanel panel = new JPanel();
		panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
		panel.setAlignmentX(Component.LEFT_ALIGNMENT);
		panel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createLineBorder(StudioTheme.BORDER),
				title, 0, 0, StudioTheme.SECTION, StudioTheme.ACCENT));
		for (Component field : fields)
			panel.add(field);
		return panel;
	}

	private static JPanel field(JLabel label, JComponent input)
	{
		JPanel row = new JPanel(new GridLayout(2, 1));
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		row.setMinimumSize(new Dimension(0, 44));
		row.setPreferredSize(new Dimension(180, 44));
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
		label.setLabelFor(input);
		row.add(label);
		row.add(input);
		return row;
	}

	private static JPanel pair(JPanel first, JPanel second)
	{
		JPanel row = new JPanel();
		row.setLayout(new BoxLayout(row, BoxLayout.X_AXIS));
		row.setAlignmentX(Component.LEFT_ALIGNMENT);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
		row.add(first);
		row.add(second);
		return row;
	}

	private static JLabel label(String text)
	{
		JLabel label = new JLabel(text);
		label.setAlignmentX(Component.LEFT_ALIGNMENT);
		return label;
	}

	private void updateStyle()
	{
		CombatEstimate.Style selected = (CombatEstimate.Style) style.getSelectedItem();
		boolean magic = selected == CombatEstimate.Style.MAGIC;
		boolean ranged = selected == CombatEstimate.Style.RANGED;
		rangingPotion.setVisible(ranged);
		magicBoostField.setVisible(magic);
		rubyField.setVisible(ranged);
		rangedDefenceField.setVisible(ranged);
		quiver.setVisible(ranged);
		kandarin.setVisible(ranged);
		strengthLabel.setText(magic ? "Base spell hit" : ranged ? "Base Ranged" : "Base Strength");
		strength.setToolTipText(magic ? "Leave blank for a supported powered staff." : "Level before potion boosts");
		CombatEstimate.Stance[] stances = magic
				? new CombatEstimate.Stance[]{CombatEstimate.Stance.CAST, CombatEstimate.Stance.POWERED_ACCURATE,
					CombatEstimate.Stance.POWERED_LONGRANGE}
				: ranged
						? new CombatEstimate.Stance[]{CombatEstimate.Stance.RANGED_ACCURATE, CombatEstimate.Stance.RAPID,
							CombatEstimate.Stance.LONGRANGE}
						: new CombatEstimate.Stance[]{CombatEstimate.Stance.ACCURATE, CombatEstimate.Stance.AGGRESSIVE,
							CombatEstimate.Stance.CONTROLLED, CombatEstimate.Stance.DEFENSIVE};
		CombatEstimate.Prayer[] prayers = magic
				? new CombatEstimate.Prayer[]{CombatEstimate.Prayer.NONE, CombatEstimate.Prayer.MYSTIC_MIGHT,
					CombatEstimate.Prayer.AUGURY}
				: ranged
						? new CombatEstimate.Prayer[]{CombatEstimate.Prayer.NONE, CombatEstimate.Prayer.EAGLE_EYE,
							CombatEstimate.Prayer.RIGOUR}
						: new CombatEstimate.Prayer[]{CombatEstimate.Prayer.NONE, CombatEstimate.Prayer.CHIVALRY,
							CombatEstimate.Prayer.PIETY};
		stance.setModel(new DefaultComboBoxModel<>(stances));
		prayer.setModel(new DefaultComboBoxModel<>(prayers));
		updateWeaponFields();
		Category category = category(selected);
		if (category == levelCategory)
			return;
		boolean magicChanged = (levelCategory == Category.MAGIC) != magic;
		levelCategory = category;
		if (playerLevels != null)
			fillLevels();
		else
		{
			attack.setText("");
			strength.setText("");
		}
		if (magicChanged && clientTarget == null && (preset == null || manualTarget.isSelected() && manualEdited))
			setQuietly(defence, "");
	}

	private int[] playerLevels;

	private void fillLevels()
	{
		if (playerLevels == null)
			return;
		Object selected = style.getSelectedItem();
		attack.setText(Integer.toString(playerLevels[selected == CombatEstimate.Style.MAGIC ? 3
				: selected == CombatEstimate.Style.RANGED ? 1 : 0]));
		strength.setText(selected == CombatEstimate.Style.MAGIC ? ""
				: Integer.toString(playerLevels[selected == CombatEstimate.Style.RANGED ? 2 : 1]));
	}

	void useSetup(JsonObject draft, boolean changedSetup)
	{
		if (builderSource)
		{
			if (changedSetup)
				clearSavedComparison();
			setGear(draft);
		}
	}

	private void setGear(JsonObject draft)
	{
		JsonArray incoming = draft == null ? null : SetupCodec.setup(draft).getAsJsonArray("eq");
		JsonArray pouch = draft == null || !SetupCodec.setup(draft).has("qv")
				|| !SetupCodec.setup(draft).get("qv").isJsonArray()
				? null : SetupCodec.setup(draft).getAsJsonArray("qv");
		int ammo = pouch == null || pouch.size() == 0 ? -1 : SetupCodec.id(pouch.get(0));
		if (Objects.equals(incoming, equipment) && ammo == quiverAmmo)
			return;
		equipment = incoming == null ? null : incoming.deepCopy();
		quiverAmmo = ammo;
		if (equipment == null)
			quiver.setSelected(false);
		else
		{
			int weapon = SetupCodec.id(equipment.get(EquipmentInventorySlot.WEAPON.getSlotIdx()));
			int wornAmmo = SetupCodec.id(equipment.get(EquipmentInventorySlot.AMMO.getSlotIdx()));
			quiver.setSelected(DpsAmmo.canFire(weapon, quiverAmmo)
					&& (quiver.isSelected() || !DpsAmmo.canFire(weapon, wornAmmo)));
		}
		updateWeaponFields();
		invalidateResult();
	}

	private void updateWeaponFields()
	{
		int weapon = equipment == null ? -1 : SetupCodec.id(equipment.get(EquipmentInventorySlot.WEAPON.getSlotIdx()));
		CombatEstimate.Style selected = (CombatEstimate.Style) style.getSelectedItem();
		boolean magic = selected == CombatEstimate.Style.MAGIC;
		boolean ranged = selected == CombatEstimate.Style.RANGED;
		boolean melee = !ranged && !magic;
		boolean atlatl = ranged && weapon == ItemID.ECLIPSE_ATLATL;
		attackField.setVisible(!ranged || atlatl);
		attackLabel.setText(magic ? "Base Magic" : atlatl ? "Base Strength" : "Base Attack");
		superCombat.setVisible(melee || atlatl);
		dartsField.setVisible(ranged && isToxicBlowpipe(weapon));
		targetSizeField.setVisible(melee && isScythe(weapon));
		tombs.setVisible(melee && isFang(weapon));
	}

	void clearScenario()
	{
		recalculate.stop();
		attempted = false;
		manualEdited = false;
		clearSavedComparison();
		builderSource = true;
		wornSource = false;
		playerLevels = null;
		gearSourceName = "Builder setup";
		gearSource.setToolTipText("Current Builder setup");
		equipment = null;
		preset = null;
		targetIcon.setIcon(null);
		targetIcon.setText("");
		targetIcon.getParent().setVisible(false);
		manualTarget.setSelected(true);
		manualTargetFields.setVisible(true);
		showAdvanced(false);
		for (javax.swing.JCheckBox potion : new javax.swing.JCheckBox[]{prePot, superCombat, rangingPotion})
			potion.setSelected(false);
		defaultMagicBoostChanged();
		quiverAmmo = -1;
		quiver.setSelected(false);
		tombs.setSelected(false);
		kandarin.setSelected(false);
		slayerTask.setSelected(false);
		darts.setSelectedItem(Dart.CHOOSE);
		rubyTargetHp.setText("");
		targetSearch.setText("");
		targets.setSelectedIndex(-1);
		rangedDefence.setSelectedItem(DpsTarget.RangedDefence.STANDARD);
		targetSize.setText("1");
		style.setSelectedIndex(0);
		updateStyle();
		for (JTextField input : new JTextField[]{target, attack, strength, defence, bonus, speed, targetHp})
			input.setText("");
		invalidateResult();
	}

	void dispose()
	{
		recalculate.stop();
		revision++;
	}

	private void optionChanged()
	{
		boolean hadResult = attempted || baseline != null || recalculate.isRunning();
		invalidateResult();
		if (hadResult)
		{
			recalculate.setRepeats(false);
			recalculate.restart();
		}
	}

	private void invalidateResult()
	{
		recalculate.stop();
		revision++;
		comparisonVersion++;
		baseline = null;
		scenario = null;
		hideComparison();
		calculate.setEnabled(equipment != null);
		result.setText(equipment == null ? "Choose gear" : "Ready to calculate");
		summary.accept("DPS", "Open the DPS calculator");
		result.setToolTipText(null);
		details.setVisible(false);
		performance.setVisible(false);
		killTime.setVisible(false);
		setResultNotice("");
		setGearNotice("");
		if (trackedNpc == null || wornSource)
			host.dpsResult(null);
		rolls.setText(" ");
	}

	private void hideComparison()
	{
		comparisonCard.setVisible(false);
		resultBlock.setVisible(true);
	}

	void compareAfterCalculation(Runnable compare)
	{
		savedComparison = compare;
		comparisonVersion++;
		compare.run();
	}

	private void clearSavedComparison()
	{
		savedComparison = null;
		comparisonVersion++;
		hideComparison();
	}

	long comparisonVersion()
	{
		return comparisonVersion;
	}

	void showComparison(long request, String setups, String context, String dps, String changes)
	{
		if (request != comparisonVersion)
			return;
		boolean showDetails = comparisonCard.isVisible() && comparisonReport.isVisible()
				&& comparisonNames.getText().equals(setups) && comparisonReport.getText().equals(changes);
		comparisonNames.setText(setups);
		comparisonContext.setText(context);
		comparisonContext.setVisible(!context.isEmpty());
		comparisonDps.setText(dps);
		comparisonDps.setVisible(!dps.isEmpty());
		comparisonReport.setText(changes);
		int count = changes.equals("Items and quantities match.") ? 0 : changes.split("\n", -1).length;
		comparisonDetails.setVisible(count > 4);
		comparisonDetails.putClientProperty("differenceCount", count);
		setComparisonDetails(showDetails || count <= 4);
		resultBlock.setVisible(false);
		comparisonCard.setVisible(true);
		comparisonCard.revalidate();
	}

	private void setComparisonDetails(boolean show)
	{
		comparisonReport.setVisible(show);
		comparisonDetails.setText((show ? "Hide " : "Show ")
				+ comparisonDetails.getClientProperty("differenceCount") + " slot changes");
	}

	long revision()
	{
		return revision;
	}

	boolean ready()
	{
		return scenario != null;
	}

	String comparisonScope()
	{
		return target.getText() + " · " + style.getSelectedItem();
	}

	void evaluateRelatedGear(JsonObject portable, Consumer<Double> success, Consumer<String> failure)
	{
		if (!ready())
		{
			failure.accept("Calculate DPS for the target and weapon first.");
			return;
		}
		DpsScenario calculation = scenario;
		long request = revision;
		try
		{
			int[] reference = equipmentIds();
			JsonObject setup = SetupCodec.setup(portable);
			boolean ranged = style.getSelectedItem() == CombatEstimate.Style.RANGED;
			int[] candidate = equipmentIds(setup.getAsJsonArray("eq"),
					setup.has("qv") && setup.getAsJsonArray("qv").size() > 0
							? SetupCodec.id(setup.getAsJsonArray("qv").get(0)) : -1, "compared");
			if (candidate[EquipmentInventorySlot.WEAPON.getSlotIdx()] != reference[EquipmentInventorySlot.WEAPON.getSlotIdx()]
					|| ranged && (candidate[EquipmentInventorySlot.AMMO.getSlotIdx()] != reference[EquipmentInventorySlot.AMMO.getSlotIdx()]
					|| candidate[EquipmentInventorySlot.CAPE.getSlotIdx()] != reference[EquipmentInventorySlot.CAPE.getSlotIdx()]))
				throw new IllegalArgumentException("Use matching weapons and, for ranged, matching ammo and capes for a DPS comparison.");
			int dart = ranged ? ((Dart) darts.getSelectedItem()).id : -1;
			host.dpsGear(withLoadedDart(candidate, dart, ranged), gear ->
			{
				if (request != revision)
					return;
				try
				{
					success.accept(calculation.apply(candidate, gear).dps);
				}
				catch (IllegalArgumentException error)
				{
					failure.accept(error.getMessage());
				}
			});
		}
		catch (IllegalArgumentException error)
		{
			failure.accept(error.getMessage());
		}
	}

	private void setGearNotice(String message)
	{
		boolean failed = !message.isEmpty();
		gearNotice.setText(message);
		gearNotice.setVisible(failed);
		gearSource.setText(failed ? "Change gear source…" : gearSourceName);
		gearSource.getAccessibleContext().setAccessibleName(failed ? "Change gear source" : "Gear source");
	}

	private void setResultNotice(String message)
	{
		resultNotice.setText(message);
		resultNotice.setVisible(!message.isEmpty());
	}

	private void calculateIfReady()
	{
		if (equipment != null && style.getSelectedItem() != null && !target.getText().isBlank() && !defence.getText().isBlank()
				&& !bonus.getText().isBlank()
				&& (!attack.getText().isBlank() || !attackField.isVisible())
				&& (!strength.getText().isBlank() || style.getSelectedItem() == CombatEstimate.Style.MAGIC))
			calculate();
	}

	private void calculate()
	{
		recalculate.stop();
		if (equipment == null)
			return;
		attempted = true;
		invalidateResult();
		try
		{
			CombatEstimate.Style selected = (CombatEstimate.Style) style.getSelectedItem();
			if (selected == null)
				throw new IllegalArgumentException("Choose an attack style for the equipped weapon.");
			String targetName = target.getText().trim();
			if (targetName.isEmpty() || defence.getText().isBlank() || bonus.getText().isBlank())
			{
				showAdvanced(true);
				manualTarget.setSelected(true);
				manualTargetFields.setVisible(true);
				throw new IllegalArgumentException("Choose an NPC or fill in manual target stats.");
			}
			CombatEstimate.Stance selectedStance = (CombatEstimate.Stance) stance.getSelectedItem();
			CombatEstimate.Prayer selectedPrayer = (CombatEstimate.Prayer) prayer.getSelectedItem();
			boolean ranged = selected == CombatEstimate.Style.RANGED;
			boolean magic = selected == CombatEstimate.Style.MAGIC;
			boolean onTask = slayerTask.isSelected();
			boolean undead = preset != null && preset.name.equals(targetName) && preset.undead();
			boolean useQuiver = quiver.isSelected();
			int hitpoints = targetHp.getText().isBlank() ? 0 : number(targetHp, "Target HP", 1, 10000);
			int[] ids = equipmentIds();
			int equippedWeapon = ids[EquipmentInventorySlot.WEAPON.getSlotIdx()];
			int equippedAmmo = ids[EquipmentInventorySlot.AMMO.getSlotIdx()];
			if (!ranged && !magic && DpsAmmo.firesAmmo(equippedWeapon) && !CombatEstimate.isSalamander(equippedWeapon))
				throw new AttackStyleException("This weapon fires ammunition. Choose Ranged as the attack style.");
			boolean rubyBolts = ranged && DpsAmmo.canFire(equippedWeapon, equippedAmmo) && isRubyBolt(equippedAmmo);
			int size = !magic && !ranged && isScythe(equippedWeapon) ? number(targetSize, "Target size", 1, 20) : 1;
			int loadedDart = ranged ? ((Dart) darts.getSelectedItem()).id : -1;
			boolean inTombs = tombs.isSelected();
			boolean diary = kandarin.isSelected();
			int requestedRubyHp = rubyBolts && !rubyTargetHp.getText().isBlank()
					? number(rubyTargetHp, "Current target HP", 1, 10000) : 0;
			int rubyHp = hitpoints > 0 ? Math.min(requestedRubyHp, hitpoints) : requestedRubyHp;
			if (rubyHp != requestedRubyHp)
				rubyTargetHp.setText(Integer.toString(rubyHp));
			if (ranged && isToxicBlowpipe(equippedWeapon) && !isDart(loadedDart))
				throw new IllegalArgumentException("Choose the darts loaded in the blowpipe.");
			LoadoutStudioConfig config = host.settings();
			boolean applyCombat = superCombat.isSelected() || prePot.isSelected() && config.dpsBarrelCombat();
			boolean applyRanging = rangingPotion.isSelected() || prePot.isSelected() && config.dpsBarrelRanging();
			int magicLevel = magic ? boostedMagicLevel(number(attack, "Base Magic", 1, 1000), config) : 0;
			boolean builtInSpell = magic && (selectedStance != CombatEstimate.Stance.CAST
					|| CombatEstimate.isSalamander(equippedWeapon));
			int tridentHit = builtInSpell ? CombatEstimate.poweredBaseHit(equippedWeapon, magicLevel) : 0;
			if (magic && tridentHit == 0 && strength.getText().isBlank())
				throw new IllegalArgumentException(selectedStance == CombatEstimate.Stance.CAST
						? "Enter the base spell hit of the autocast spell."
						: "Enter the base hit of the weapon's built-in spell.");
			int damage = tridentHit > 0 && strength.getText().isBlank() ? tridentHit
					: number(strength, magic ? "Base spell hit" : ranged ? "Base Ranged" : "Base Strength", 1, 1000);
			if (!magic)
				damage = ranged ? DpsBoost.RANGING.level(damage, applyRanging) : DpsBoost.SUPER_COMBAT.level(damage, applyCombat);
			int baseHit = damage;
			int attackLevel = magic ? magicLevel : ranged ? damage
					: DpsBoost.SUPER_COMBAT.level(number(attack, "Base Attack", 1, 1000), applyCombat);
			if (ranged && equippedWeapon == ItemID.ECLIPSE_ATLATL)
				damage = DpsBoost.SUPER_COMBAT.level(number(attack, "Base Strength", 1, 1000), applyCombat);
			int effectiveAttack = CombatEstimate.effectiveLevel(attackLevel, selectedPrayer.attackPercent,
					selectedStance.attackBonus);
			int effectiveDamage = CombatEstimate.effectiveLevel(damage, selectedPrayer.damagePercent,
					selectedStance.damageBonus);
			long defenceRoll = CombatEstimate.roll(number(defence, "Effective defence", 1, 10000),
					number(bonus, "Defence bonus", -10000, 10000));
			int override = speed.getText().isBlank() ? 0 : number(speed, "Attack ticks", 1, 30);
			if (magic && override == 0 && tridentHit == 0)
			{
				showAdvanced(true);
				throw new IllegalArgumentException("Enter attack ticks for magic.");
			}
			DpsScenario calculation = new DpsScenario(selected, selectedStance, selectedPrayer, effectiveAttack,
					effectiveDamage, defenceRoll, baseHit, tridentHit, override, size, rubyHp, onTask, undead, inTombs, diary);
			long request = ++revision;
			result.setText("Reading gear…");
			host.dpsGear(withLoadedDart(ids, loadedDart, ranged), gear ->
			{
				if (request != revision)
					return;
				try
				{
					if (ranged && gear.error == null && equippedWeapon > 0 && !DpsAmmo.firesAmmo(equippedWeapon)
							&& !isToxicBlowpipe(equippedWeapon) && gear.weaponRangedAttack <= 0)
						throw new AttackStyleException("Ranged needs a ranged weapon. Choose a melee or magic attack style.");
					CombatEstimate estimate = calculation.apply(ids, gear);
					baseline = estimate;
					scenario = calculation;
					String label = String.format(Locale.ROOT, "%.2f DPS · Max %d", estimate.dps, estimate.maxHit);
					EnumMap<DpsOverlay.Metric, String> metrics = resultMetrics(estimate, hitpoints);
					showResult(estimate, metrics);
					setResultNotice(rubyBolts && rubyHp == 0
							? "Ruby bolt effect omitted. Enter its current target HP under Advanced options." : "");
					result.setToolTipText(targetName);
					rolls.setText(String.format(Locale.ROOT, "Base atk %,d · Def %,d",
							CombatEstimate.roll(effectiveAttack, gear.attack.getOrDefault(selected, 0)), defenceRoll));
					summary.accept(label, targetName);
					int pet = preset != null && preset.name.equals(targetName) ? preset.petItemId() : -1;
					publishInfobox(request, targetName, pet, estimate, metrics, ids, ranged, useQuiver, calculation);
					if (savedComparison != null)
						savedComparison.run();
				}
				catch (DpsScenario.AmmunitionException ex)
				{
					result.setText("Check gear");
					setGearNotice(ex.getMessage());
				}
				catch (AttackStyleException ex)
				{
					result.setText("Check attack style");
					setResultNotice(ex.getMessage());
				}
				catch (IllegalArgumentException ex)
				{
					result.setText("Check inputs");
					result.setToolTipText(ex.getMessage());
					setResultNotice(ex.getMessage());
				}
			});
		}
		catch (AttackStyleException ex)
		{
			result.setText("Check attack style");
			setResultNotice(ex.getMessage());
		}
		catch (IllegalArgumentException ex)
		{
			result.setText("Check inputs");
			result.setToolTipText(ex.getMessage());
			setResultNotice(ex.getMessage());
		}
	}

	static EnumMap<DpsOverlay.Metric, String> resultMetrics(CombatEstimate estimate, int hitpoints)
	{
		EnumMap<DpsOverlay.Metric, String> metrics = new EnumMap<>(DpsOverlay.Metric.class);
		metrics.put(DpsOverlay.Metric.MAX_HIT, Integer.toString(estimate.maxHit));
		metrics.put(DpsOverlay.Metric.ACCURACY, String.format(Locale.ROOT, "%.1f%%", estimate.accuracy * 100));
		metrics.put(DpsOverlay.Metric.SPEED, String.format(Locale.ROOT, "%.1fs", estimate.ticks * 0.6));
		if (hitpoints > 0 && estimate.dps > 0)
		{
			double seconds = hitpoints / estimate.dps;
			long rounded = Math.round(seconds);
			metrics.put(DpsOverlay.Metric.TTK, String.format(Locale.ROOT, "%d:%02d", rounded / 60, rounded % 60));
			metrics.put(DpsOverlay.Metric.KPH, String.format(Locale.ROOT, "%.1f", 3600 / seconds));
		}
		return metrics;
	}

	private void showResult(CombatEstimate estimate, EnumMap<DpsOverlay.Metric, String> metrics)
	{
		result.setText(String.format(Locale.ROOT, "%.2f DPS", estimate.dps));
		details.setText("Max hit " + metrics.get(DpsOverlay.Metric.MAX_HIT)
				+ "  ·  Accuracy " + metrics.get(DpsOverlay.Metric.ACCURACY));
		performance.setText(String.format(Locale.ROOT, "Avg / attack %.1f  ·  Speed %s", estimate.averageDamage,
				metrics.get(DpsOverlay.Metric.SPEED)));
		details.setVisible(true);
		performance.setVisible(true);
		performance.setToolTipText("Expected damage per attack, including misses.");
		if (metrics.containsKey(DpsOverlay.Metric.TTK))
		{
			killTime.setText("Est. TTK " + metrics.get(DpsOverlay.Metric.TTK) + "  ·  KPH " + metrics.get(DpsOverlay.Metric.KPH));
			killTime.setToolTipText("Combat time only. HP divided by DPS. Travel, downtime and boss phases are excluded.");
			killTime.setVisible(true);
		}
	}

	private void publishInfobox(long request, String name, int pet, CombatEstimate estimate,
			EnumMap<DpsOverlay.Metric, String> metrics, int[] planned, boolean ranged,
			boolean useQuiver, DpsScenario calculation)
	{
		DpsNpc npc = trackedNpc;
		// During an Actual DPS measurement only worn-gear estimates may replace the infobox and its Setup DPS.
		if (npc != null && !wornSource)
			return;
		host.dpsResult(new DpsOverlay.Result(name, pet, estimate.dps, null, metrics, npc, estimate.ticks));
		int weapon = EquipmentInventorySlot.WEAPON.getSlotIdx();
		int ammo = EquipmentInventorySlot.AMMO.getSlotIdx();
		if (planned[weapon] < 1 || ranged && (useQuiver || isToxicBlowpipe(planned[weapon])))
			return;
		host.dpsWornGear(worn ->
		{
			if (request != revision || worn == null || worn.length != planned.length || worn[weapon] != planned[weapon]
					|| ranged && worn[ammo] != planned[ammo] || java.util.Arrays.equals(planned, worn))
				return;
			host.dpsGear(worn, bonuses ->
			{
				if (request != revision || bonuses.error != null)
					return;
				try
				{
					double difference = estimate.dps - calculation.apply(worn, bonuses).dps;
					host.dpsResult(
							new DpsOverlay.Result(name, pet, estimate.dps, difference, metrics, npc, estimate.ticks));
				}
				catch (IllegalArgumentException ignored)
				{
					// A planned estimate can still be shown if the comparison cannot be calculated.
				}
			});
		});
	}

	void alternative(int slot, int replacement, Consumer<String> resultText)
	{
		if (!builderSource || scenario == null || baseline == null || slot < 0 || slot >= equipment.size())
		{
			resultText.accept("Calculate DPS first to compare gear.");
			return;
		}
		int[] ids = equipmentIds();
		CombatEstimate.Style selected = (CombatEstimate.Style) style.getSelectedItem();
		if (slot == EquipmentInventorySlot.WEAPON.getSlotIdx()
				|| slot == EquipmentInventorySlot.AMMO.getSlotIdx()
				|| selected == CombatEstimate.Style.RANGED && slot == EquipmentInventorySlot.CAPE.getSlotIdx())
		{
			resultText.accept("Compare this swap in Builder to confirm style and ammo.");
			return;
		}
		ids[slot] = replacement;
		long request = revision;
		double current = baseline.dps;
		DpsScenario candidate = scenario;
		boolean ranged = selected == CombatEstimate.Style.RANGED;
		int loadedDart = ranged ? ((Dart) darts.getSelectedItem()).id : -1;
		host.dpsGear(withLoadedDart(ids, loadedDart, ranged), gear ->
		{
			if (request != revision)
				return;
			try
			{
				resultText.accept(String.format(Locale.ROOT, "%+.2f DPS", candidate.apply(ids, gear).dps - current));
			}
			catch (IllegalArgumentException ex)
			{
				resultText.accept(ex.getMessage());
			}
		});
	}

	private static int[] withLoadedDart(int[] ids, int dart, boolean ranged)
	{
		if (!ranged || !isToxicBlowpipe(ids[EquipmentInventorySlot.WEAPON.getSlotIdx()]))
			return ids;
		int[] result = Arrays.copyOf(ids, ids.length + 1);
		result[EquipmentInventorySlot.AMMO.getSlotIdx()] = -1;
		result[ids.length] = dart;
		return result;
	}

	private enum Dart
	{
		CHOOSE("Select darts…", -1),
		BRONZE("Bronze", ItemID.BRONZE_DART),
		IRON("Iron", ItemID.IRON_DART),
		STEEL("Steel", ItemID.STEEL_DART),
		MITHRIL("Mithril", ItemID.MITHRIL_DART),
		ADAMANT("Adamant", ItemID.ADAMANT_DART),
		RUNE("Rune", ItemID.RUNE_DART),
		AMETHYST("Amethyst", ItemID.AMETHYST_DART),
		DRAGON("Dragon", ItemID.DRAGON_DART);

		private final String label;
		private final int id;

		Dart(String label, int id)
		{
			this.label = label;
			this.id = id;
		}

		@Override
		public String toString()
		{
			return label;
		}
	}

	private static boolean isDart(int id)
	{
		return id >= ItemID.BRONZE_DART && id <= ItemID.RUNE_DART || id == ItemID.BLACK_DART
				|| id == ItemID.AMETHYST_DART || id == ItemID.DRAGON_DART;
	}

	private int boostedMagicLevel(int base, LoadoutStudioConfig config)
	{
		LoadoutStudioConfig.MagicBoost selected = (LoadoutStudioConfig.MagicBoost) magicBoost.getSelectedItem();
		int activeLevel = selected == null ? base : selected.level(base);
		return prePot.isSelected() ? Math.max(activeLevel, config.dpsBarrelMagicBoost().level(base)) : activeLevel;
	}

	private int[] equipmentIds()
	{
		return equipmentIds(equipment, quiverAmmo, "open");
	}

	private int[] equipmentIds(JsonArray equipment, int quiverAmmo, String setupName)
	{
		int[] ids = new int[equipment.size()];
		for (int slot = 0; slot < ids.length; slot++)
		{
			JsonElement item = equipment.get(slot);
			ids[slot] = SetupCodec.id(item);
			if (ids[slot] == 0)
				throw new IllegalArgumentException("Resolve the equipment items first.");
		}
		if (quiver.isSelected() && style.getSelectedItem() == CombatEstimate.Style.RANGED)
		{
			if (quiverAmmo < 1)
				throw new IllegalArgumentException("The " + setupName + " setup has no resolved quiver ammo.");
			ids[EquipmentInventorySlot.AMMO.getSlotIdx()] = quiverAmmo;
		}
		return ids;
	}

	private static int number(JTextField input, String name, int minimum, int maximum)
	{
		int value;
		try
		{
			value = Integer.parseInt(input.getText().trim());
		}
		catch (NumberFormatException ex)
		{
			throw new IllegalArgumentException(name + " must be a whole number.");
		}
		if (value < minimum || value > maximum)
			throw new IllegalArgumentException(name + " must be between " + minimum + " and " + maximum + ".");
		return value;
	}

	private static final class AttackStyleException extends IllegalArgumentException
	{
		AttackStyleException(String message)
		{
			super(message);
		}
	}
}

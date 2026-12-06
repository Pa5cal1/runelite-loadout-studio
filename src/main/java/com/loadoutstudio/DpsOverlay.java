/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.runelite.api.Point;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;

final class DpsOverlay extends OverlayPanel
{
	private static final int WIDTH = 132;
	private static final int MINI_WIDTH = 112;
	private static final int ICON_SIZE = 16;

	enum Metric
	{
		MAX_HIT("Max hit", LoadoutStudioConfig::dpsInfoboxMaxHit),
		ACCURACY("Accuracy", LoadoutStudioConfig::dpsInfoboxAccuracy),
		SPEED("Attack speed", LoadoutStudioConfig::dpsInfoboxSpeed),
		TTK("Est. TTK", LoadoutStudioConfig::dpsInfoboxTtk),
		KPH("Est. KPH", LoadoutStudioConfig::dpsInfoboxKph);

		final String label;
		final Predicate<LoadoutStudioConfig> enabled;

		Metric(String label, Predicate<LoadoutStudioConfig> enabled)
		{
			this.label = label;
			this.enabled = enabled;
		}
	}

	static final class Result
	{
		final String target;
		final String targetName;
		final String estimate;
		final String comparison;
		final int petItemId;
		final double dps;
		final Map<Metric, String> metrics;
		final DpsNpc trackedNpc;
		final int attackTicks;

		Result(String target, int petItemId, double dps, Double delta, Map<Metric, String> metrics)
		{
			this(target, petItemId, dps, delta, metrics, null);
		}

		Result(String target, int petItemId, double dps, Double delta, Map<Metric, String> metrics, DpsNpc trackedNpc)
		{
			this(target, petItemId, dps, delta, metrics, trackedNpc, 0);
		}

		Result(String target, int petItemId, double dps, Double delta, Map<Metric, String> metrics, DpsNpc trackedNpc,
				int attackTicks)
		{
			this.attackTicks = Math.max(0, attackTicks);
			String plain = target.replaceAll("[<>\\p{Cntrl}]", "").trim();
			this.target = plain.length() > 20 ? plain.substring(0, 19) + "…" : plain;
			this.targetName = target;
			this.petItemId = petItemId;
			this.dps = dps;
			this.metrics = Map.copyOf(metrics);
			this.trackedNpc = trackedNpc;
			estimate = String.format(Locale.ROOT, "%.2f", dps);
			comparison = delta == null ? "" : Math.abs(delta) < 0.005 ? "0.00"
					: String.format(Locale.ROOT, "%+.2f", delta);
		}
	}

	private final BooleanSupplier visible;
	private final IntFunction<BufferedImage> petImage;
	private final LoadoutStudioConfig config;
	private final Supplier<Point> mousePosition;
	private final Consumer<String> tooltip;
	private volatile Display display;

	private static final class Display
	{
		final Result result;
		final BufferedImage icon;
		final String actual;
		final Color actualColor;

		Display(Result result, BufferedImage icon, String actual, Color actualColor)
		{
			this.result = result;
			this.icon = icon;
			this.actual = actual;
			this.actualColor = actualColor;
		}
	}

	DpsOverlay(BooleanSupplier visible, IntFunction<BufferedImage> petImage, LoadoutStudioConfig config,
			Supplier<Point> mousePosition, Consumer<String> tooltip)
	{
		this.visible = visible;
		this.petImage = petImage;
		this.config = config;
		this.mousePosition = mousePosition;
		this.tooltip = tooltip;
		setPosition(OverlayPosition.TOP_LEFT);
		setResizable(false);
		panelComponent.setPreferredSize(new Dimension(WIDTH, 0));
	}

	synchronized void setResult(Result result)
	{
		Display previous = display;
		display = result == null ? null : new Display(result, result.petItemId < 1 ? null
				: previous != null && previous.result.petItemId == result.petItemId
						? previous.icon : petImage.apply(result.petItemId), null, null);
	}

	Result result()
	{
		Display showing = display;
		return showing == null ? null : showing.result;
	}

	synchronized void showMeasured(Result baseline, double actual)
	{
		Display showing = display;
		if (showing != null && sameBaseline(showing.result, baseline))
			display = new Display(showing.result, showing.icon, String.format(Locale.ROOT, "%.2f", actual),
					performanceColor(actual, baseline.dps));
	}

	synchronized void clearMeasured(Result baseline)
	{
		Display showing = display;
		if (showing != null && sameBaseline(showing.result, baseline) && showing.actual != null)
			display = new Display(showing.result, showing.icon, null, null);
	}

	private static boolean sameBaseline(Result current, Result baseline)
	{
		return current.trackedNpc == baseline.trackedNpc && current.targetName.equals(baseline.targetName)
				&& current.dps == baseline.dps;
	}

	static Color performanceColor(double actual, double expected)
	{
		Color neutral = Color.WHITE;
		if (Math.abs(actual - expected) < 0.005)
			return neutral;
		Color end = actual > expected ? new Color(128, 225, 148) : new Color(255, 134, 139);
		double weight = expected <= 0 ? 1 : Math.min(1, Math.abs(actual - expected) / expected / 0.25);
		return new Color((int) Math.round(neutral.getRed() + (end.getRed() - neutral.getRed()) * weight),
				(int) Math.round(neutral.getGreen() + (end.getGreen() - neutral.getGreen()) * weight),
				(int) Math.round(neutral.getBlue() + (end.getBlue() - neutral.getBlue()) * weight));
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		Display showing = display;
		if (showing == null || !visible.getAsBoolean())
			return null;
		Result current = showing.result;
		boolean mini = config.dpsInfoboxMode() == LoadoutStudioConfig.InfoboxMode.MINI;
		int width = mini ? MINI_WIDTH : WIDTH;
		panelComponent.setPreferredSize(new Dimension(width, 0));
		if (mini)
		{
			String actual = showing.actual == null ? "-" : String.format(Locale.ROOT, "<col=%06x>%s<col=c0c0c0>",
					showing.actualColor.getRGB() & 0xffffff, showing.actual);
			panelComponent.getChildren().add(LineComponent.builder().left(actual + " / " + current.estimate)
					.leftColor(Color.LIGHT_GRAY).build());
		}
		else
		{
			panelComponent.getChildren().add(LineComponent.builder().left(fitTarget(current.target,
					graphics.getFontMetrics(), showing.icon == null ? WIDTH - 12 : WIDTH - 12 - ICON_SIZE)).build());
			panelComponent.getChildren().add(LineComponent.builder().left("Actual DPS").right(actualText(showing))
					.rightColor(showing.actualColor == null ? Color.LIGHT_GRAY : showing.actualColor).build());
			panelComponent.getChildren().add(LineComponent.builder().left("Setup DPS").right(current.estimate)
					.leftColor(Color.LIGHT_GRAY).rightColor(Color.LIGHT_GRAY).build());
			for (Metric metric : Metric.values())
			{
				String value = current.metrics.get(metric);
				if (value != null && metric.enabled.test(config))
					panelComponent.getChildren().add(LineComponent.builder().left(metric.label).right(value)
							.leftColor(Color.LIGHT_GRAY).rightColor(Color.LIGHT_GRAY).build());
			}
		}
		Point mouse = mousePosition.get();
		if (mouse != null && getBounds().contains(mouse.getX(), mouse.getY()))
			tooltip.accept(tooltipText(showing));
		Dimension size = super.render(graphics);
		if (showing.icon != null)
		{
			int iconWidth = showing.icon.getWidth(), height = showing.icon.getHeight();
			double scale = Math.min((double) ICON_SIZE / iconWidth, (double) ICON_SIZE / height);
			graphics.drawImage(showing.icon, width - 4 - ICON_SIZE, 4,
					Math.max(1, (int) Math.round(iconWidth * scale)), Math.max(1, (int) Math.round(height * scale)), null);
		}
		return size;
	}

	private static String actualText(Display showing)
	{
		return showing.actual == null ? "-" : showing.actual;
	}

	private static String tooltipText(Display showing)
	{
		Result current = showing.result;
		StringBuilder text = new StringBuilder("<col=ffd075>").append(current.target).append("<col=c0c0c0>")
				.append("<br>Actual DPS: ").append(actualText(showing))
				.append("<br>Setup DPS: ").append(current.estimate);
		for (Metric metric : Metric.values())
		{
			String value = current.metrics.get(metric);
			if (value != null)
				text.append("<br>").append(metric.label).append(": ").append(value);
		}
		if (!current.comparison.isEmpty())
			text.append("<br>vs worn: ").append(current.comparison);
		if (current.metrics.containsKey(Metric.KPH))
			text.append("<br>TTK and KPH use combat time.");
		return text.toString();
	}

	private static String fitTarget(String target, FontMetrics metrics, int available)
	{
		if (metrics.stringWidth(target) <= available)
			return target;
		int end = target.length();
		while (end > 0 && metrics.stringWidth(target.substring(0, end) + "…") > available)
			end = target.offsetByCodePoints(end, -1);
		return target.substring(0, end) + "…";
	}
}

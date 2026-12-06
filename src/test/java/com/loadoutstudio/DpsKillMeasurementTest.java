package com.loadoutstudio;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import net.runelite.api.Point;
import org.junit.Test;

public class DpsKillMeasurementTest
{
	@Test
	public void deathWithoutOwnHitsAndFightsShorterThanFiveTicksHaveNoSample()
	{
		DpsKillMeasurement unstarted = new DpsKillMeasurement();
		unstarted.end(10);
		assertNull(unstarted.dps(20));
		assertTrue(unstarted.finished(20));

		DpsKillMeasurement shortFight = new DpsKillMeasurement();
		shortFight.hit(10, 100);
		shortFight.end(13);
		assertNull(shortFight.dps(20));
	}

	@Test
	public void infoboxRejectsMeasurementsFromAnEarlierSelectionOfTheSameNpc()
	{
		DpsNpc first = new DpsNpc(1174, "Chicken", 1, 1, null);
		DpsNpc second = new DpsNpc(1174, "Chicken", 1, 1, null);
		DpsOverlay.Result old = new DpsOverlay.Result("Chicken", -1, 5, null, Map.of(), first);
		DpsOverlay.Result current = new DpsOverlay.Result("Chicken", -1, 5, null, Map.of(), second);
		AtomicReference<String> tooltip = new AtomicReference<>();
		DpsOverlay overlay = new DpsOverlay(() -> true, id -> null, new LoadoutStudioConfig()
		{
		}, () -> new Point(4, 4), tooltip::set);
		overlay.setBounds(new Rectangle(0, 0, 132, 80));
		BufferedImage image = new BufferedImage(160, 120, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = image.createGraphics();
		try
		{
			overlay.setResult(current);
			overlay.showMeasured(old, 12);
			overlay.render(graphics);
			assertTrue(tooltip.get().contains("Actual DPS: -"));
			overlay.showMeasured(current, 7.5);
			overlay.clearMeasured(old);
			overlay.render(graphics);
			assertTrue(tooltip.get().contains("Actual DPS: 7.50"));
			overlay.clearMeasured(current);
			overlay.render(graphics);
			assertTrue(tooltip.get().contains("Actual DPS: -"));
		}
		finally
		{
			graphics.dispose();
		}
	}

	@Test
	public void keepsHitsWhileTheEstimateIsPending()
	{
		DpsNpc target = new DpsNpc(1174, "Chicken", 1, 1, null);
		DpsNpc other = new DpsNpc(1174, "Chicken", 1, 1, null);
		DpsOverlay.Result baseline = new DpsOverlay.Result("Chicken", -1, 5, null, Map.of(), target);
		DpsOverlay.Result stale = new DpsOverlay.Result("Chicken", -1, 9, null, Map.of(), other);
		DpsKillMeasurement measurement = new DpsKillMeasurement();

		measurement.hit(10, 12);
		measurement.captureBaseline(null, target);
		measurement.hit(13, 6);
		measurement.captureBaseline(stale, target);
		assertNull(measurement.baseline());
		measurement.captureBaseline(baseline, target);
		assertSame(baseline, measurement.baseline());
		assertEquals(6, measurement.dps(14), 0.001);
	}

	@Test
	public void recalculatingForTheSameNpcKeepsDamageAndUpdatesTheBaseline()
	{
		DpsNpc target = new DpsNpc(1174, "Chicken", 1, 1, null);
		DpsKillMeasurement measurement = new DpsKillMeasurement();
		measurement.hit(10, 30);
		measurement.captureBaseline(new DpsOverlay.Result("Chicken", -1, 5, null, Map.of(), target), target);
		DpsOverlay.Result recalculated = new DpsOverlay.Result("Chicken", -1, 6, null, Map.of(), target);
		measurement.captureBaseline(recalculated, target);
		assertSame(recalculated, measurement.baseline());
		assertEquals(10, measurement.dps(14), 0.001);
	}

	@Test
	public void tracksElapsedTimeDuringCombatAndIncludesDeathTickHits()
	{
		DpsKillMeasurement measurement = new DpsKillMeasurement();
		measurement.hit(10, 30);
		assertNull(measurement.dps(13));
		assertEquals(10, measurement.dps(14), 0.001);
		assertEquals(5, measurement.dps(19), 0.001);
		measurement.end(19);
		measurement.hit(19, 30);
		measurement.hit(20, 10);
		assertFalse(measurement.finished(19));
		assertTrue(measurement.finished(20));
		assertEquals(10, measurement.dps(25), 0.001);
	}

	@Test
	public void comparisonFadesFromNeutralTowardsRedOrGreen()
	{
		assertEquals(Color.WHITE, DpsOverlay.performanceColor(5, 5));
		Color slightLoss = DpsOverlay.performanceColor(4.9, 5);
		Color largeLoss = DpsOverlay.performanceColor(3, 5);
		assertTrue(slightLoss.getGreen() > largeLoss.getGreen());
		assertTrue(largeLoss.getRed() > largeLoss.getGreen());
		Color slightGain = DpsOverlay.performanceColor(5.1, 5);
		Color largeGain = DpsOverlay.performanceColor(7, 5);
		assertTrue(slightGain.getRed() > largeGain.getRed());
		assertTrue(largeGain.getGreen() > largeGain.getRed());
	}
}

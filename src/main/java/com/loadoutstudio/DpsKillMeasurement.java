/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

final class DpsKillMeasurement
{
	private static final int MIN_TICKS = 5;
	private int firstTick = -1;
	private int deathTick = -1;
	private long damage;
	private DpsOverlay.Result baseline;

	DpsOverlay.Result baseline()
	{
		return baseline;
	}

	void captureBaseline(DpsOverlay.Result result, DpsNpc target)
	{
		if (started() && result != null && result.trackedNpc == target)
			baseline = result;
	}

	boolean started()
	{
		return firstTick >= 0;
	}

	void hit(int tick, int amount)
	{
		if (deathTick >= 0 && tick > deathTick)
			return;
		if (!started())
			firstTick = tick;
		damage += amount;
	}

	void end(int tick)
	{
		deathTick = tick;
	}

	boolean finished(int tick)
	{
		return deathTick >= 0 && tick > deathTick;
	}

	boolean ending()
	{
		return deathTick >= 0;
	}

	Double dps(int tick)
	{
		int end = ending() ? deathTick : tick;
		int observed = end - firstTick + 1;
		if (!started() || observed < MIN_TICKS)
			return null;
		// The first hitsplat closes the first attack interval, so count one full interval before it.
		int interval = baseline != null && baseline.attackTicks > 0 ? baseline.attackTicks : 1;
		return damage / ((end - firstTick + interval) * 0.6);
	}
}

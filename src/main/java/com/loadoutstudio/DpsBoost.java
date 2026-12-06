/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

enum DpsBoost
{
	SUPER_COMBAT(5, 15),
	RANGING(4, 10);

	private final int flat;
	private final int percent;

	DpsBoost(int flat, int percent)
	{
		this.flat = flat;
		this.percent = percent;
	}

	int level(int base, boolean enabled)
	{
		return enabled ? base + flat + base * percent / 100 : base;
	}
}

/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.IntFunction;

/** Bounded per-item cache for definitions that do not change during a session. Not thread-safe. */
final class StaticItemCache<T>
{
	private final IntFunction<T> loader;
	private final Map<Integer, T> values;

	StaticItemCache(int capacity, IntFunction<T> loader)
	{
		this.loader = loader;
		values = new LinkedHashMap<>(16, 0.75f, true)
		{
			@Override
			protected boolean removeEldestEntry(Map.Entry<Integer, T> eldest)
			{
				return size() > capacity;
			}
		};
	}

	T get(int id)
	{
		T value = values.get(id);
		if (value == null)
		{
			value = loader.apply(id);
			values.put(id, value);
		}
		return value;
	}

	void clear()
	{
		values.clear();
	}
}

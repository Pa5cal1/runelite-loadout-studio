/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;
import java.util.*;
import java.util.function.IntUnaryOperator;
/** Positions refer to the original child index; no item data is rewritten. */
final class BankViewPlan
{
	/** Native operation IDs, including when a hidden source has no action labels yet. */
	static String[] bankActions(int type, int requested, String[] original)
	{
		String[] result = StudioPotionStorage.actions(type, requested);
		result[10] = "Examine";
		if (original != null)
		{
			if (original.length > 8)
				result[8] = original[8];
			if (original.length > 9)
				result[9] = original[9];
		}
		return result;
	}

	static int[] duplicateSources(int[] ids, int[] amounts, int[] cells, int[] occupied, IntUnaryOperator canonical)
	{
		int[] result = new int[cells.length];
		Arrays.fill(result, -1);
		Set<Integer> used = new HashSet<>();
		for (int position : occupied)
			if (position >= 0)
				used.add(position);
		Map<Integer, Integer> firstSource = new HashMap<>();
		for (int source = 0; source < ids.length; source++)
			if (ids[source] > 0 && amounts[source] > 0)
				firstSource.putIfAbsent(canonical.applyAsInt(ids[source]), source);
		for (int pos = 0; pos < cells.length; pos++)
			if (cells[pos] > 0 && !used.contains(pos))
			{
				Integer source = firstSource.get(canonical.applyAsInt(cells[pos]));
				if (source != null)
					result[pos] = source;
			}
		return result;
	}

	/** Duplicate visual cells show real observed stock, never a fabricated stack. */
	static Map<Integer, Integer> stock(int[] ids, int[] quantities, IntUnaryOperator canonical)
	{
		Map<Integer, Integer> result = new HashMap<>();
		for (int i = 0; i < ids.length; i++)
			if (ids[i] > 0)
				result.merge(canonical.applyAsInt(ids[i]), Math.max(0, quantities[i]), Math::max);
		return result;
	}

	static int[] positions(int[] ids, int[] layout, IntUnaryOperator canonical)
	{
		return positions(ids, layout, canonical, null);
	}

	/** Stacks with stock claim layout cells before empty placeholders that map to the same cell. */
	static int[] positions(int[] ids, int[] layout, IntUnaryOperator canonical, int[] amounts)
	{
		int[] result = new int[ids.length];
		Arrays.fill(result, -1);
		Map<Integer, Deque<Integer>> slots = new HashMap<>();
		for (int i = 0; i < layout.length; i++)
			if (layout[i] > 0)
				slots.computeIfAbsent(canonical.applyAsInt(layout[i]), id -> new ArrayDeque<>()).addLast(i);
		int[] keys = new int[ids.length];
		for (int source = 0; source < ids.length; source++)
			keys[source] = ids[source] < 1 ? 0 : canonical.applyAsInt(ids[source]);
		int next = layout.length;
		for (int pass = 0; pass < (amounts == null ? 1 : 2); pass++)
			for (int source = 0; source < ids.length; source++)
			{
				if (ids[source] < 1)
					continue;
				if (amounts != null && (pass == 0) != (source < amounts.length && amounts[source] > 0))
					continue;
				Deque<Integer> positions = slots.get(keys[source]);
				result[source] = positions == null || positions.isEmpty() ? next++ : positions.removeFirst();
			}
		return result;
	}

	static void callback(String name, int[] stack, int size, java.util.function.IntPredicate matches)
	{
		if (name.equals("bankSearchFilter") && size >= 2)
		{
			int id = stack[size - 1];
			stack[size - 2] = id > 0 && matches.test(id) ? 1 : 0;
		}
		else if ((name.equals("bankBuildTab") || name.equals("getSearchingTagTab")) && size > 0)
			stack[size - 1] = 1;
	}

	/** Every unoccupied requested cell gets a visual-only item; holes remain empty. */
	static int[] placeholders(int[] layout, int[] occupiedPositions)
	{
		int[] result = layout.clone();
		for (int position : occupiedPositions)
			if (position >= 0 && position < result.length)
				result[position] = -1;
		return result;
	}
}

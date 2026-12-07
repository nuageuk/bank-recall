/*
 * Copyright (c) 2026, Oliver <oliver.boniface7@gmail.com>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * * Redistributions of source code must retain the above copyright notice, this
 *   list of conditions and the following disclaimer.
 *
 * * Redistributions in binary form must reproduce the above copyright notice,
 *   this list of conditions and the following disclaimer in the documentation
 *   and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE
 * FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL
 * DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
 * SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER
 * CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY,
 * OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
 * OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.bankrecall;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/**
 * Remembers the last deposited inventory and equipment and works out what still needs withdrawing.
 * Quantities are keyed by canonical item id.
 */
class RecallTracker
{
	private volatile Map<Integer, Integer> inventorySnapshot = Collections.emptyMap();
	private volatile Map<Integer, Integer> equipmentSnapshot = Collections.emptyMap();
	private volatile Map<Integer, Integer> inventoryFloor;
	private volatile Map<Integer, Integer> wornFloor;

	/**
	 * Records an inventory deposit.
	 *
	 * @return whether anything was recorded; an empty inventory is ignored
	 */
	boolean depositInventory(Map<Integer, Integer> inventory, Map<Integer, Integer> worn, boolean trackEquipment)
	{
		if (inventory.isEmpty())
		{
			return false;
		}

		if (trackEquipment)
		{
			equipmentSnapshot = reconcile(equipmentSnapshot, worn, inventory, inventorySnapshot, inventoryFloor);
		}
		wornFloor = worn;
		inventorySnapshot = inventory;
		return true;
	}

	/**
	 * Records a worn items deposit.
	 *
	 * @return whether anything was recorded; no worn items is ignored
	 */
	boolean depositWorn(Map<Integer, Integer> inventory, Map<Integer, Integer> worn)
	{
		if (worn.isEmpty())
		{
			return false;
		}

		inventorySnapshot = reconcile(inventorySnapshot, inventory, worn, equipmentSnapshot, wornFloor);
		inventoryFloor = inventory;
		equipmentSnapshot = worn;
		return true;
	}

	void inventoryChanged(Map<Integer, Integer> inventory)
	{
		inventoryFloor = lower(inventoryFloor, inventory);
	}

	void wornChanged(Map<Integer, Integer> worn)
	{
		wornFloor = lower(wornFloor, worn);
	}

	boolean hasHistory()
	{
		return !inventorySnapshot.isEmpty() || !equipmentSnapshot.isEmpty();
	}

	Map<Integer, Integer> getInventoryRemaining(Map<Integer, Integer> inventory)
	{
		Map<Integer, Integer> remaining = new HashMap<>();
		inventorySnapshot.forEach((id, needed) ->
			addPositive(remaining, id, needed - inventory.getOrDefault(id, 0)));
		return remaining;
	}

	Map<Integer, Integer> getEquipmentRemaining(Map<Integer, Integer> inventory, Map<Integer, Integer> worn,
		boolean trackEquipment)
	{
		Map<Integer, Integer> remaining = new HashMap<>();
		if (!trackEquipment)
		{
			return remaining;
		}

		equipmentSnapshot.forEach((id, needed) ->
		{
			int surplus = Math.max(0, inventory.getOrDefault(id, 0) - inventorySnapshot.getOrDefault(id, 0));
			addPositive(remaining, id, needed - worn.getOrDefault(id, 0) - surplus);
		});
		return remaining;
	}

	void clearEquipment()
	{
		equipmentSnapshot = Collections.emptyMap();
		inventoryFloor = null;
	}

	void clear()
	{
		inventorySnapshot = Collections.emptyMap();
		equipmentSnapshot = Collections.emptyMap();
		inventoryFloor = null;
		wornFloor = null;
	}

	private static Map<Integer, Integer> reconcile(Map<Integer, Integer> other, Map<Integer, Integer> otherHeld,
		Map<Integer, Integer> carried, Map<Integer, Integer> replaced, Map<Integer, Integer> floor)
	{
		if (floor == null)
		{
			return other;
		}

		Map<Integer, Integer> result = new HashMap<>();
		other.forEach((id, quantity) ->
		{
			int outstanding = Math.max(0, quantity - otherHeld.getOrDefault(id, 0));
			int held = carried.getOrDefault(id, 0);
			int recovered = Math.min(outstanding, Math.min(
				Math.max(0, held - replaced.getOrDefault(id, 0)),
				Math.max(0, held - floor.getOrDefault(id, 0))));
			addPositive(result, id, quantity - recovered);
		});
		return result;
	}

	private static Map<Integer, Integer> lower(Map<Integer, Integer> floor, Map<Integer, Integer> current)
	{
		if (floor == null)
		{
			return null;
		}

		Map<Integer, Integer> lowered = new HashMap<>();
		floor.forEach((id, quantity) -> lowered.put(id, Math.min(quantity, current.getOrDefault(id, 0))));
		return lowered;
	}

	private static void addPositive(Map<Integer, Integer> quantities, int id, int quantity)
	{
		if (quantity > 0)
		{
			quantities.merge(id, quantity, Integer::sum);
		}
	}
}

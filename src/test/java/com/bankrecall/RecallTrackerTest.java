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

import java.util.HashMap;
import java.util.Map;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class RecallTrackerTest
{
	private static final int SWORD = 1;
	private static final int FOOD = 2;
	private static final int ARROWS = 3;

	private static final Map<Integer, Integer> NONE = Map.of();

	private RecallTracker tracker;

	@Before
	public void setUp()
	{
		tracker = new RecallTracker();
	}

	private static Map<Integer, Integer> items(int... idQuantityPairs)
	{
		Map<Integer, Integer> items = new HashMap<>();
		for (int i = 0; i < idQuantityPairs.length; i += 2)
		{
			items.put(idQuantityPairs[i], idQuantityPairs[i + 1]);
		}
		return items;
	}

	private Map<Integer, Integer> inventoryRemaining(Map<Integer, Integer> inventory)
	{
		return tracker.getInventoryRemaining(inventory);
	}

	private Map<Integer, Integer> equipmentRemaining(Map<Integer, Integer> inventory, Map<Integer, Integer> worn)
	{
		return tracker.getEquipmentRemaining(inventory, worn, true);
	}

	@Test
	public void startsEmpty()
	{
		assertFalse(tracker.hasHistory());
		assertEquals(NONE, inventoryRemaining(NONE));
		assertEquals(NONE, equipmentRemaining(NONE, NONE));
	}

	@Test
	public void inventoryDepositReplacesPreviousSnapshot()
	{
		assertTrue(tracker.depositInventory(items(FOOD, 5), NONE, true));
		assertTrue(tracker.depositInventory(items(ARROWS, 100), NONE, true));

		assertEquals(items(ARROWS, 100), inventoryRemaining(NONE));
	}

	@Test
	public void wornDepositReplacesPreviousSnapshot()
	{
		assertTrue(tracker.depositWorn(NONE, items(SWORD, 1)));
		assertTrue(tracker.depositWorn(NONE, items(ARROWS, 40)));

		assertEquals(items(ARROWS, 40), equipmentRemaining(NONE, NONE));
	}

	@Test
	public void inventoryAndEquipmentSnapshotsAreIndependent()
	{
		tracker.depositInventory(items(FOOD, 5), NONE, true);
		tracker.depositWorn(NONE, items(SWORD, 1));

		assertEquals(items(FOOD, 5), inventoryRemaining(NONE));
		assertEquals(items(SWORD, 1), equipmentRemaining(NONE, NONE));
	}

	@Test
	public void emptyInventoryDepositKeepsExistingSnapshot()
	{
		tracker.depositInventory(items(FOOD, 5), NONE, true);

		assertFalse(tracker.depositInventory(NONE, NONE, true));

		assertEquals(items(FOOD, 5), inventoryRemaining(NONE));
	}

	@Test
	public void emptyWornDepositKeepsExistingSnapshot()
	{
		tracker.depositWorn(NONE, items(SWORD, 1));

		assertFalse(tracker.depositWorn(NONE, NONE));

		assertEquals(items(SWORD, 1), equipmentRemaining(NONE, NONE));
	}

	@Test
	public void emptyDepositsRecordNothing()
	{
		assertFalse(tracker.depositInventory(NONE, items(SWORD, 1), true));
		assertFalse(tracker.depositWorn(items(FOOD, 5), NONE));

		assertFalse(tracker.hasHistory());
	}

	@Test
	public void repeatedDepositIsIdempotent()
	{
		tracker.depositInventory(items(FOOD, 5), items(SWORD, 1), true);
		tracker.depositInventory(items(FOOD, 5), items(SWORD, 1), true);

		assertEquals(items(FOOD, 5), inventoryRemaining(NONE));
		assertEquals(NONE, equipmentRemaining(NONE, items(SWORD, 1)));
	}

	@Test
	public void repeatedDepositAfterPartialWithdrawalReplacesSnapshot()
	{
		tracker.depositInventory(items(FOOD, 5), NONE, true);
		tracker.depositInventory(items(FOOD, 2), NONE, true);

		assertEquals(items(FOOD, 2), inventoryRemaining(NONE));
	}

	@Test
	public void rapidInventoryThenWornDepositKeepsBothSnapshots()
	{
		// Both clicks land before either container update arrives, so the second deposit still sees the full inventory.
		tracker.depositInventory(items(FOOD, 5), items(SWORD, 1), true);
		tracker.depositWorn(items(FOOD, 5), items(SWORD, 1));

		assertEquals(items(FOOD, 5), inventoryRemaining(NONE));
		assertEquals(items(SWORD, 1), equipmentRemaining(NONE, NONE));
	}

	@Test
	public void rapidWornThenInventoryDepositKeepsBothSnapshots()
	{
		tracker.depositWorn(items(FOOD, 5), items(SWORD, 1));
		tracker.depositInventory(items(FOOD, 5), items(SWORD, 1), true);

		assertEquals(items(FOOD, 5), inventoryRemaining(NONE));
		assertEquals(items(SWORD, 1), equipmentRemaining(NONE, NONE));
	}

	@Test
	public void rapidInventoryDepositsKeepTheLatest()
	{
		tracker.depositInventory(items(FOOD, 5), NONE, true);
		tracker.depositInventory(items(FOOD, 5, ARROWS, 10), NONE, true);
		tracker.depositInventory(items(ARROWS, 10), NONE, true);

		assertEquals(items(ARROWS, 10), inventoryRemaining(NONE));
	}

	@Test
	public void partialInventoryWithdrawalLeavesTheRest()
	{
		tracker.depositInventory(items(FOOD, 5, ARROWS, 100), NONE, true);

		assertEquals(items(FOOD, 3, ARROWS, 100), inventoryRemaining(items(FOOD, 2)));
		assertEquals(items(FOOD, 3, ARROWS, 40), inventoryRemaining(items(FOOD, 2, ARROWS, 60)));
	}

	@Test
	public void completeInventoryWithdrawalLeavesNothing()
	{
		tracker.depositInventory(items(FOOD, 5, ARROWS, 100), NONE, true);

		assertEquals(NONE, inventoryRemaining(items(FOOD, 5, ARROWS, 100)));
	}

	@Test
	public void overWithdrawalNeverGoesNegative()
	{
		tracker.depositInventory(items(FOOD, 5), NONE, true);

		assertEquals(NONE, inventoryRemaining(items(FOOD, 20)));
	}

	@Test
	public void unrelatedInventoryItemsAreIgnored()
	{
		tracker.depositInventory(items(FOOD, 5), NONE, true);

		assertEquals(items(FOOD, 5), inventoryRemaining(items(ARROWS, 100)));
	}

	@Test
	public void partialAndCompleteEquipmentWithdrawal()
	{
		tracker.depositWorn(NONE, items(ARROWS, 40, SWORD, 1));

		assertEquals(items(ARROWS, 40), equipmentRemaining(NONE, items(SWORD, 1)));
		assertEquals(items(ARROWS, 15), equipmentRemaining(NONE, items(SWORD, 1, ARROWS, 25)));
		assertEquals(NONE, equipmentRemaining(NONE, items(SWORD, 1, ARROWS, 40)));
	}

	@Test
	public void equipmentWithdrawnToInventoryCountsAsRecovered()
	{
		tracker.depositInventory(items(FOOD, 5), items(SWORD, 1), true);
		tracker.depositWorn(NONE, items(SWORD, 1));

		assertEquals(items(SWORD, 1), equipmentRemaining(NONE, NONE));
		assertEquals(NONE, equipmentRemaining(items(SWORD, 1), NONE));
		assertEquals(items(FOOD, 5), inventoryRemaining(items(SWORD, 1)));
	}

	@Test
	public void genuineDuplicatesAreKeptWhenInventoryIsDepositedFirst()
	{
		tracker.depositInventory(items(SWORD, 1), items(SWORD, 1), true);
		tracker.depositWorn(NONE, items(SWORD, 1));

		assertEquals(items(SWORD, 1), inventoryRemaining(NONE));
		assertEquals(items(SWORD, 1), equipmentRemaining(NONE, NONE));
	}

	@Test
	public void oneSwordDoesNotSatisfyBothGenuineDuplicates()
	{
		tracker.depositInventory(items(SWORD, 1), items(SWORD, 1), true);
		tracker.depositWorn(NONE, items(SWORD, 1));

		assertEquals(NONE, inventoryRemaining(items(SWORD, 1)));
		assertEquals(items(SWORD, 1), equipmentRemaining(items(SWORD, 1), NONE));
		assertEquals(NONE, equipmentRemaining(items(SWORD, 2), NONE));
		assertEquals(NONE, equipmentRemaining(items(SWORD, 1), items(SWORD, 1)));
	}

	@Test
	public void genuineDuplicatesAreKeptWhenWornItemsAreDepositedFirst()
	{
		tracker.depositWorn(items(SWORD, 1), items(SWORD, 1));
		tracker.depositInventory(items(SWORD, 1), NONE, true);

		assertEquals(items(SWORD, 1), inventoryRemaining(NONE));
		assertEquals(items(SWORD, 1), equipmentRemaining(NONE, NONE));
	}

	@Test
	public void sharedItemsAreCountedPerSnapshot()
	{
		tracker.depositInventory(items(ARROWS, 50), items(ARROWS, 30), true);
		tracker.depositWorn(NONE, items(ARROWS, 30));

		assertEquals(items(ARROWS, 50), inventoryRemaining(NONE));
		assertEquals(items(ARROWS, 30), equipmentRemaining(NONE, NONE));
		assertEquals(items(ARROWS, 30), equipmentRemaining(items(ARROWS, 50), NONE));
		assertEquals(NONE, equipmentRemaining(items(ARROWS, 80), NONE));
	}

	@Test
	public void recoveredEquipmentRedepositedIntoInventoryMovesToTheInventorySnapshot()
	{
		tracker.depositInventory(items(FOOD, 5), items(SWORD, 1), true);
		tracker.depositWorn(NONE, items(SWORD, 1));

		// The sword is withdrawn unequipped, then the inventory is deposited again.
		tracker.inventoryChanged(items(SWORD, 1));
		tracker.depositInventory(items(SWORD, 1), NONE, true);

		assertEquals(items(SWORD, 1), inventoryRemaining(NONE));
		assertEquals(NONE, equipmentRemaining(NONE, NONE));
	}

	@Test
	public void recoveredEquipmentIsOnlyCountedOnce()
	{
		tracker.depositInventory(items(FOOD, 5), items(SWORD, 1), true);
		tracker.depositWorn(NONE, items(SWORD, 1));
		tracker.inventoryChanged(items(SWORD, 1));
		tracker.depositInventory(items(SWORD, 1), NONE, true);

		tracker.depositInventory(items(SWORD, 1), NONE, true);

		assertEquals(items(SWORD, 1), inventoryRemaining(NONE));
		assertEquals(NONE, equipmentRemaining(NONE, NONE));
	}

	@Test
	public void inventoryFloorStopsCarriedItemsCountingAsRecovered()
	{
		// A spare sword was already in the inventory when the worn sword was deposited.
		tracker.depositWorn(items(SWORD, 1), items(SWORD, 1));

		tracker.depositInventory(items(SWORD, 1), NONE, true);

		assertEquals(items(SWORD, 1), equipmentRemaining(NONE, NONE));
	}

	@Test
	public void inventoryFloorLowersWhenTheSpareLeavesTheInventory()
	{
		tracker.depositWorn(items(SWORD, 1), items(SWORD, 1));
		tracker.inventoryChanged(NONE);

		// The worn sword is then withdrawn unequipped and deposited back with the inventory.
		tracker.depositInventory(items(SWORD, 1), NONE, true);

		assertEquals(NONE, equipmentRemaining(NONE, NONE));
		assertEquals(items(SWORD, 1), inventoryRemaining(NONE));
	}

	@Test
	public void inventoryFloorOnlyLowers()
	{
		tracker.depositWorn(items(SWORD, 1), items(SWORD, 1));
		tracker.inventoryChanged(NONE);
		tracker.inventoryChanged(items(SWORD, 1));

		tracker.depositInventory(items(SWORD, 1), NONE, true);

		assertEquals(NONE, equipmentRemaining(NONE, NONE));
	}

	@Test
	public void wornFloorStopsCarriedItemsCountingAsRecovered()
	{
		// A spare sword is worn when the inventory is deposited, then the inventory holds a sword on the worn deposit.
		tracker.depositInventory(items(SWORD, 1), items(SWORD, 1), true);

		tracker.depositWorn(NONE, items(SWORD, 1));

		assertEquals(items(SWORD, 1), inventoryRemaining(NONE));
	}

	@Test
	public void wornFloorLowersWhenTheWornItemIsRemoved()
	{
		tracker.depositInventory(items(SWORD, 1), items(SWORD, 1), true);
		tracker.wornChanged(NONE);

		// The worn sword is unequipped to the inventory, then the worn slot is filled and deposited.
		tracker.depositWorn(NONE, items(SWORD, 1));

		assertEquals(NONE, inventoryRemaining(NONE));
		assertEquals(items(SWORD, 1), equipmentRemaining(NONE, NONE));
	}

	@Test
	public void floorsAreIgnoredWhenNothingWasDeposited()
	{
		tracker.inventoryChanged(items(SWORD, 1));
		tracker.wornChanged(items(SWORD, 1));

		assertFalse(tracker.hasHistory());
	}

	@Test
	public void disabledTrackingLeavesEquipmentHistoryAlone()
	{
		tracker.depositWorn(NONE, items(SWORD, 1));

		tracker.depositInventory(items(FOOD, 5), items(SWORD, 1), false);

		assertEquals(items(FOOD, 5), inventoryRemaining(NONE));
		assertEquals(items(SWORD, 1), equipmentRemaining(NONE, NONE));
	}

	@Test
	public void disabledTrackingReportsNoEquipment()
	{
		tracker.depositWorn(NONE, items(SWORD, 1));

		assertEquals(NONE, tracker.getEquipmentRemaining(NONE, NONE, false));
		assertEquals(items(SWORD, 1), tracker.getEquipmentRemaining(NONE, NONE, true));
	}

	@Test
	public void clearingEquipmentDropsItsHistoryButKeepsTheInventory()
	{
		tracker.depositInventory(items(FOOD, 5), NONE, true);
		tracker.depositWorn(NONE, items(SWORD, 1));

		tracker.clearEquipment();

		assertEquals(NONE, equipmentRemaining(NONE, NONE));
		assertEquals(items(FOOD, 5), inventoryRemaining(NONE));
		assertTrue(tracker.hasHistory());
	}

	@Test
	public void staleEquipmentDoesNotReappearWhenTrackingIsReEnabled()
	{
		tracker.depositWorn(NONE, items(SWORD, 1));

		tracker.clearEquipment();
		tracker.depositInventory(items(FOOD, 5), NONE, false);

		assertEquals(NONE, equipmentRemaining(NONE, NONE));
		assertEquals(items(FOOD, 5), inventoryRemaining(NONE));
	}

	@Test
	public void equipmentTrackedAfterReEnablingIsRecalled()
	{
		tracker.depositWorn(NONE, items(SWORD, 1));
		tracker.clearEquipment();

		tracker.depositWorn(NONE, items(ARROWS, 40));

		assertEquals(items(ARROWS, 40), equipmentRemaining(NONE, NONE));
	}

	@Test
	public void clearRemovesAllHistory()
	{
		tracker.depositInventory(items(FOOD, 5), items(SWORD, 1), true);
		tracker.depositWorn(NONE, items(SWORD, 1));

		tracker.clear();

		assertFalse(tracker.hasHistory());
		assertEquals(NONE, inventoryRemaining(NONE));
		assertEquals(NONE, equipmentRemaining(NONE, NONE));
	}

	@Test
	public void clearResetsFloorsSoTheNextSessionStartsFresh()
	{
		tracker.depositWorn(items(SWORD, 1), items(SWORD, 1));
		tracker.depositInventory(items(FOOD, 5), items(SWORD, 1), true);

		tracker.clear();
		tracker.inventoryChanged(NONE);
		tracker.wornChanged(NONE);
		tracker.depositWorn(NONE, items(ARROWS, 40));
		tracker.depositInventory(items(SWORD, 1), NONE, true);

		assertEquals(items(SWORD, 1), inventoryRemaining(NONE));
		assertEquals(items(ARROWS, 40), equipmentRemaining(NONE, NONE));
	}

	@Test
	public void trackerRecordsDepositsAfterClear()
	{
		tracker.depositInventory(items(FOOD, 5), NONE, true);
		tracker.clear();

		assertTrue(tracker.depositInventory(items(ARROWS, 10), NONE, true));

		assertEquals(items(ARROWS, 10), inventoryRemaining(NONE));
	}
}

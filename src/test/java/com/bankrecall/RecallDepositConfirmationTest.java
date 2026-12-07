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

/**
 * Deposits are only recorded once the items are seen leaving their container. Each test plays the sequence the
 * plugin produces: a click ({@code beginDeposit}), container updates, then the tick-end {@code resolveDeposits}.
 */
public class RecallDepositConfirmationTest
{
	private static final int SWORD = 1;
	private static final int FOOD = 2;
	private static final int ARROWS = 3;
	private static final int SHIELD = 4;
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

	private Map<Integer, Integer> inventoryRemaining()
	{
		return tracker.getInventoryRemaining(NONE);
	}

	private Map<Integer, Integer> equipmentRemaining()
	{
		return tracker.getEquipmentRemaining(NONE, NONE, true);
	}

	@Test
	public void successfulInventoryDepositReplacesTheSnapshot()
	{
		tracker.depositInventory(items(ARROWS, 10), NONE, true);

		tracker.beginDeposit(false, items(FOOD, 5), NONE, 100);
		assertTrue(tracker.resolveDeposits(NONE, NONE, true, 101));

		assertEquals(items(FOOD, 5), inventoryRemaining());
		assertFalse(tracker.hasPendingDeposit());
	}

	@Test
	public void successfulWornDepositReplacesTheSnapshot()
	{
		tracker.depositWorn(NONE, items(ARROWS, 10));

		tracker.beginDeposit(true, NONE, items(SWORD, 1), 100);
		assertTrue(tracker.resolveDeposits(NONE, NONE, true, 101));

		assertEquals(items(SWORD, 1), equipmentRemaining());
	}

	@Test
	public void nothingIsRecordedBeforeTheItemsLeave()
	{
		tracker.beginDeposit(false, items(FOOD, 5), NONE, 100);

		assertFalse(tracker.resolveDeposits(items(FOOD, 5), NONE, true, 100));

		assertFalse(tracker.hasHistory());
		assertTrue(tracker.hasPendingDeposit());
	}

	@Test
	public void failedDepositKeepsExistingHistory()
	{
		tracker.depositInventory(items(ARROWS, 10), NONE, true);
		tracker.depositWorn(NONE, items(SWORD, 1));

		tracker.beginDeposit(false, items(FOOD, 5), NONE, 100);
		tracker.beginDeposit(true, items(FOOD, 5), items(SHIELD, 1), 100);
		assertFalse(tracker.resolveDeposits(items(FOOD, 5), items(SHIELD, 1), true, 103));
		assertFalse(tracker.resolveDeposits(items(FOOD, 5), items(SHIELD, 1), true, 104));
		assertFalse(tracker.resolveDeposits(items(FOOD, 5), items(SHIELD, 1), true, 108));

		assertFalse(tracker.hasPendingDeposit());
		assertEquals(items(ARROWS, 10), inventoryRemaining());
		assertEquals(items(SWORD, 1), equipmentRemaining());
	}

	@Test
	public void emptyDepositIsIgnored()
	{
		tracker.depositInventory(items(FOOD, 5), NONE, true);

		tracker.beginDeposit(false, NONE, items(SWORD, 1), 100);
		tracker.beginDeposit(true, items(FOOD, 5), NONE, 100);

		assertFalse(tracker.hasPendingDeposit());
		assertFalse(tracker.resolveDeposits(NONE, NONE, true, 101));
		assertEquals(items(FOOD, 5), inventoryRemaining());
	}

	@Test
	public void changeAfterTheTimeoutIsNotADeposit()
	{
		tracker.depositInventory(items(ARROWS, 10), NONE, true);

		tracker.beginDeposit(false, items(FOOD, 5), NONE, 100);

		assertFalse(tracker.resolveDeposits(NONE, NONE, true, 104));
		assertEquals(items(ARROWS, 10), inventoryRemaining());
	}

	@Test
	public void partialInventoryDepositRecordsTheDepositedQuantities()
	{
		tracker.beginDeposit(false, items(FOOD, 5, ARROWS, 10, SWORD, 1), NONE, 100);

		// The bank was full for the sword and part of the arrows.
		assertTrue(tracker.resolveDeposits(items(ARROWS, 4, SWORD, 1), NONE, true, 101));

		assertEquals(items(FOOD, 5, ARROWS, 6), inventoryRemaining());
	}

	@Test
	public void partialWornDepositRecordsTheDepositedQuantities()
	{
		tracker.beginDeposit(true, NONE, items(SWORD, 1, ARROWS, 40), 100);

		assertTrue(tracker.resolveDeposits(NONE, items(ARROWS, 15), true, 101));

		assertEquals(items(SWORD, 1, ARROWS, 25), equipmentRemaining());
	}

	@Test
	public void depositedItemsThatAreWithdrawnAgainAreRemaining()
	{
		tracker.beginDeposit(false, items(FOOD, 5), NONE, 100);
		tracker.resolveDeposits(NONE, NONE, true, 101);

		assertEquals(items(FOOD, 3), tracker.getInventoryRemaining(items(FOOD, 2)));
	}

	@Test
	public void repeatedClickBeforeTheItemsLeaveIsRecordedOnce()
	{
		tracker.beginDeposit(false, items(FOOD, 5), NONE, 100);
		tracker.beginDeposit(false, items(FOOD, 5), NONE, 100);

		assertTrue(tracker.resolveDeposits(NONE, NONE, true, 101));
		assertFalse(tracker.resolveDeposits(NONE, NONE, true, 101));

		assertEquals(items(FOOD, 5), inventoryRemaining());
	}

	@Test
	public void clickOnTheEmptiedInventoryDoesNotWipeTheSnapshot()
	{
		tracker.beginDeposit(false, items(FOOD, 5), NONE, 100);
		tracker.resolveDeposits(NONE, NONE, true, 101);

		tracker.beginDeposit(false, NONE, NONE, 101);
		tracker.resolveDeposits(NONE, NONE, true, 102);

		assertEquals(items(FOOD, 5), inventoryRemaining());
	}

	@Test
	public void changedInventoryReplacesAnUnresolvedClick()
	{
		tracker.beginDeposit(false, items(FOOD, 5), NONE, 100);
		tracker.beginDeposit(false, items(FOOD, 5, ARROWS, 10), NONE, 101);

		tracker.resolveDeposits(NONE, NONE, true, 102);

		assertEquals(items(FOOD, 5, ARROWS, 10), inventoryRemaining());
	}

	@Test
	public void rapidInventoryThenWornDepositsAreBothRecorded()
	{
		tracker.beginDeposit(false, items(FOOD, 5), items(SWORD, 1), 100);
		tracker.beginDeposit(true, items(FOOD, 5), items(SWORD, 1), 100);

		assertTrue(tracker.resolveDeposits(NONE, NONE, true, 101));

		assertEquals(items(FOOD, 5), inventoryRemaining());
		assertEquals(items(SWORD, 1), equipmentRemaining());
	}

	@Test
	public void rapidDepositsApplyInClickOrderWhateverOrderTheContainersUpdate()
	{
		tracker.beginDeposit(false, items(FOOD, 5), items(SWORD, 1), 100);
		tracker.beginDeposit(true, items(FOOD, 5), items(SWORD, 1), 100);

		// The worn container empties first: the inventory deposit is still ahead of it in the queue.
		assertFalse(tracker.resolveDeposits(items(FOOD, 5), NONE, true, 101));
		assertEquals(NONE, equipmentRemaining());
		assertTrue(tracker.resolveDeposits(NONE, NONE, true, 101));

		assertEquals(items(FOOD, 5), inventoryRemaining());
		assertEquals(items(SWORD, 1), equipmentRemaining());
	}

	@Test
	public void inventoryDepositBehindAFailedWornDepositWaitsThenRecords()
	{
		tracker.beginDeposit(true, items(FOOD, 5), items(SWORD, 1), 100);
		tracker.beginDeposit(false, items(FOOD, 5), items(SWORD, 1), 100);

		assertFalse(tracker.resolveDeposits(NONE, items(SWORD, 1), true, 101));
		assertFalse(tracker.hasHistory());
		assertTrue(tracker.resolveDeposits(NONE, items(SWORD, 1), true, 104));

		assertEquals(items(FOOD, 5), inventoryRemaining());
		assertEquals(NONE, equipmentRemaining());
	}

	@Test
	public void consecutiveDepositsEachReplaceTheSnapshot()
	{
		tracker.beginDeposit(false, items(FOOD, 5), NONE, 100);
		tracker.resolveDeposits(NONE, NONE, true, 101);
		tracker.beginDeposit(false, items(ARROWS, 10), NONE, 110);
		tracker.resolveDeposits(NONE, NONE, true, 111);

		assertEquals(items(ARROWS, 10), inventoryRemaining());
	}

	@Test
	public void genuineDuplicatesSurviveConfirmedDeposits()
	{
		tracker.beginDeposit(false, items(SWORD, 1), items(SWORD, 1), 100);
		tracker.resolveDeposits(NONE, items(SWORD, 1), true, 101);

		tracker.beginDeposit(true, NONE, items(SWORD, 1), 110);
		// The worn update lands before the tick-end check, as it does in the plugin.
		tracker.wornChanged(NONE);
		tracker.resolveDeposits(NONE, NONE, true, 111);

		assertEquals(items(SWORD, 1), inventoryRemaining());
		assertEquals(items(SWORD, 1), equipmentRemaining());
	}

	@Test
	public void floorsAreNotLoweredByTheDepositBeingRecorded()
	{
		tracker.beginDeposit(false, items(SWORD, 1), items(SWORD, 1), 100);
		tracker.resolveDeposits(NONE, items(SWORD, 1), true, 101);
		tracker.beginDeposit(true, NONE, items(SWORD, 1), 110);

		// Lowering the worn floor to the emptied container first would treat the worn sword as recovered.
		tracker.wornChanged(NONE);
		tracker.resolveDeposits(NONE, NONE, true, 111);

		assertEquals(items(SWORD, 1), inventoryRemaining());
	}

	@Test
	public void floorsLowerAgainOnceNothingIsPending()
	{
		tracker.beginDeposit(false, items(SWORD, 1), items(SWORD, 1), 100);
		tracker.resolveDeposits(NONE, items(SWORD, 1), true, 101);
		tracker.wornChanged(NONE);

		// The worn sword left before the deposit, so the next worn deposit counts it as recovered.
		tracker.beginDeposit(true, NONE, items(SWORD, 1), 110);
		tracker.resolveDeposits(NONE, NONE, true, 111);

		assertEquals(NONE, inventoryRemaining());
		assertEquals(items(SWORD, 1), equipmentRemaining());
	}

	@Test
	public void wornDepositIsDroppedWhenTrackingIsDisabled()
	{
		tracker.beginDeposit(true, NONE, items(SWORD, 1), 100);

		assertFalse(tracker.resolveDeposits(NONE, NONE, false, 101));

		assertFalse(tracker.hasPendingDeposit());
		assertFalse(tracker.hasHistory());
	}

	@Test
	public void inventoryDepositWithTrackingDisabledLeavesEquipmentAlone()
	{
		tracker.depositWorn(NONE, items(SWORD, 1));

		tracker.beginDeposit(false, items(FOOD, 5), NONE, 100);
		tracker.resolveDeposits(NONE, NONE, false, 101);

		assertEquals(items(FOOD, 5), inventoryRemaining());
		assertEquals(items(SWORD, 1), equipmentRemaining());
	}

	@Test
	public void clearDiscardsPendingDeposits()
	{
		tracker.beginDeposit(false, items(FOOD, 5), NONE, 100);

		tracker.clear();

		assertFalse(tracker.hasPendingDeposit());
		assertFalse(tracker.resolveDeposits(NONE, NONE, true, 101));
		assertFalse(tracker.hasHistory());
	}

	@Test
	public void retryOfAFailedDepositRestartsTheTimeout()
	{
		tracker.beginDeposit(false, items(FOOD, 5), NONE, 100);
		assertFalse(tracker.resolveDeposits(items(FOOD, 5), NONE, true, 101));

		// No container event expired the first click; the retry long afterwards must still be recorded.
		tracker.beginDeposit(false, items(FOOD, 5), NONE, 150);
		assertTrue(tracker.resolveDeposits(NONE, NONE, true, 151));

		assertEquals(items(FOOD, 5), inventoryRemaining());
	}

	@Test
	public void retryOfAFailedWornDepositRestartsTheTimeout()
	{
		tracker.beginDeposit(true, NONE, items(SWORD, 1), 100);

		tracker.beginDeposit(true, NONE, items(SWORD, 1), 150);
		assertTrue(tracker.resolveDeposits(NONE, NONE, true, 151));

		assertEquals(items(SWORD, 1), equipmentRemaining());
	}

	@Test
	public void floorsResumeLoweringOnceAFailedDepositExpires()
	{
		tracker.depositWorn(items(SWORD, 1), items(SWORD, 1));
		tracker.beginDeposit(true, items(SWORD, 1), items(ARROWS, 40), 100);

		// The spare sword leaves while the failed deposit is still pending, so the floor is held.
		tracker.inventoryChanged(NONE);
		assertFalse(tracker.resolveDeposits(NONE, items(ARROWS, 40), true, 101));
		assertTrue(tracker.hasPendingDeposit());
		assertFalse(tracker.resolveDeposits(NONE, items(ARROWS, 40), true, 104));
		assertFalse(tracker.hasPendingDeposit());

		// With the floor lowered after expiry, the sword that comes back in is recovered equipment.
		tracker.depositInventory(items(SWORD, 1), NONE, true);

		assertEquals(NONE, equipmentRemaining());
	}

	@Test
	public void floorsStayHeldWhileADepositIsStillPending()
	{
		tracker.depositWorn(items(SWORD, 1), items(SWORD, 1));
		tracker.beginDeposit(true, items(SWORD, 1), items(ARROWS, 40), 100);

		tracker.inventoryChanged(NONE);
		assertFalse(tracker.resolveDeposits(NONE, items(ARROWS, 40), true, 102));
		tracker.depositInventory(items(SWORD, 1), NONE, true);

		assertEquals(items(SWORD, 1), equipmentRemaining());
	}

	@Test
	public void depositRecordedAfterAnExpiredOneStillCountsOnceTheQueueAdvances()
	{
		tracker.beginDeposit(true, NONE, items(SWORD, 1), 100);
		tracker.beginDeposit(false, items(FOOD, 5), NONE, 150);

		assertTrue(tracker.resolveDeposits(NONE, items(SWORD, 1), true, 151));

		assertEquals(items(FOOD, 5), inventoryRemaining());
		assertEquals(NONE, equipmentRemaining());
	}

	@Test
	public void clearedSessionCannotBeRepopulatedByAPendingDeposit()
	{
		tracker.beginDeposit(false, items(FOOD, 5), NONE, 100);
		tracker.beginDeposit(true, NONE, items(SWORD, 1), 100);

		tracker.clear();

		assertFalse(tracker.resolveDeposits(NONE, NONE, true, 101));
		assertFalse(tracker.hasHistory());
	}
}

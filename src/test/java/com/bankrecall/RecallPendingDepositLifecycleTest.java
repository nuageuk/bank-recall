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
 * Pending deposit lifecycle at the {@link RecallTracker} level. A game tick with no container change is modelled
 * by calling {@code resolveDeposits} again with unchanged containers and a later tick number.
 *
 * These tests do not cover the plugin's RuneLite wiring: that {@code GameTick} queues the check only while a deposit
 * is pending, that the check runs on the client thread, or that the configuration change handler calls
 * {@code clearEquipment}. Those need an in-game check.
 */
public class RecallPendingDepositLifecycleTest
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

	@Test
	public void successfulEquipmentDepositBehindAFailedInventoryDepositResolvesWithoutAnotherContainerChange()
	{
		tracker.beginDeposit(false, items(FOOD, 5), items(SWORD, 1), 100);
		tracker.beginDeposit(true, items(FOOD, 5), items(SWORD, 1), 100);

		// The worn items leave; the inventory deposit fails and nothing else changes from here on.
		assertFalse(tracker.resolveDeposits(items(FOOD, 5), NONE, true, 101));
		assertFalse(tracker.resolveDeposits(items(FOOD, 5), NONE, true, 102));
		assertFalse(tracker.resolveDeposits(items(FOOD, 5), NONE, true, 103));
		assertEquals(NONE, tracker.getEquipmentRemaining(NONE, NONE, true));

		assertTrue(tracker.resolveDeposits(items(FOOD, 5), NONE, true, 104));

		assertEquals(items(SWORD, 1), tracker.getEquipmentRemaining(NONE, NONE, true));
		assertEquals(NONE, tracker.getInventoryRemaining(items(FOOD, 5)));
		assertFalse(tracker.hasPendingDeposit());
	}

	@Test
	public void pendingDepositsExpireWithoutAnyPlayerInteraction()
	{
		tracker.beginDeposit(false, items(FOOD, 5), NONE, 100);
		tracker.beginDeposit(true, NONE, items(SWORD, 1), 100);

		for (int tick = 101; tick <= 103; tick++)
		{
			assertFalse(tracker.resolveDeposits(items(FOOD, 5), items(SWORD, 1), true, tick));
			assertTrue(tracker.hasPendingDeposit());
		}

		// The second deposit's timeout starts when it reaches the front, so it outlasts the first by three ticks.
		assertFalse(tracker.resolveDeposits(items(FOOD, 5), items(SWORD, 1), true, 104));
		assertTrue(tracker.hasPendingDeposit());
		assertFalse(tracker.resolveDeposits(items(FOOD, 5), items(SWORD, 1), true, 108));

		assertFalse(tracker.hasPendingDeposit());
		assertFalse(tracker.hasHistory());
	}

	@Test
	public void floorsResumeLoweringAfterExpiryWithoutContainerChanges()
	{
		tracker.depositWorn(items(SWORD, 1), items(SWORD, 1));
		tracker.beginDeposit(true, items(SWORD, 1), items(ARROWS, 40), 100);

		tracker.inventoryChanged(NONE);
		assertFalse(tracker.resolveDeposits(items(SWORD, 1), items(ARROWS, 40), true, 104));
		assertFalse(tracker.hasPendingDeposit());

		// Lowering is back on, so the spare sword leaving now lowers the floor immediately.
		tracker.inventoryChanged(NONE);
		tracker.depositInventory(items(SWORD, 1), NONE, true);

		assertEquals(NONE, tracker.getEquipmentRemaining(NONE, NONE, true));
	}

	@Test
	public void reEnablingTrackingDoesNotResurrectAPendingEquipmentDeposit()
	{
		tracker.beginDeposit(true, NONE, items(SWORD, 1), 100);

		// Tracking is disabled and enabled again before the pending deposit is checked.
		tracker.clearEquipment();

		assertFalse(tracker.hasPendingDeposit());
		assertFalse(tracker.resolveDeposits(NONE, NONE, true, 101));
		assertEquals(NONE, tracker.getEquipmentRemaining(NONE, NONE, true));
		assertFalse(tracker.hasHistory());
	}

	@Test
	public void disablingTrackingKeepsPendingInventoryDeposits()
	{
		tracker.beginDeposit(false, items(FOOD, 5), items(SWORD, 1), 100);
		tracker.beginDeposit(true, items(FOOD, 5), items(SWORD, 1), 100);

		tracker.clearEquipment();

		assertTrue(tracker.hasPendingDeposit());
		assertTrue(tracker.resolveDeposits(NONE, NONE, false, 101));

		assertEquals(items(FOOD, 5), tracker.getInventoryRemaining(NONE));
		assertEquals(NONE, tracker.getEquipmentRemaining(NONE, NONE, true));
		assertFalse(tracker.hasPendingDeposit());
	}

	@Test
	public void disablingTrackingKeepsInventoryHistory()
	{
		tracker.depositInventory(items(FOOD, 5), items(SWORD, 1), true);
		tracker.depositWorn(NONE, items(SWORD, 1));

		tracker.clearEquipment();

		assertEquals(items(FOOD, 5), tracker.getInventoryRemaining(NONE));
		assertEquals(NONE, tracker.getEquipmentRemaining(NONE, NONE, true));
	}

	@Test
	public void equipmentDepositAfterReEnablingIsRecorded()
	{
		tracker.beginDeposit(true, NONE, items(SWORD, 1), 100);
		tracker.clearEquipment();

		tracker.beginDeposit(true, NONE, items(ARROWS, 40), 110);
		assertTrue(tracker.resolveDeposits(NONE, NONE, true, 111));

		assertEquals(items(ARROWS, 40), tracker.getEquipmentRemaining(NONE, NONE, true));
	}
}

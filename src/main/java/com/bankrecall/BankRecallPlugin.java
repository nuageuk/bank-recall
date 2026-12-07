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

import com.google.inject.Binder;
import com.google.inject.Provides;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.ScriptID;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.PluginChanged;
import net.runelite.client.events.RuneScapeProfileChanged;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDependency;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.banktags.BankTagsPlugin;
import net.runelite.client.ui.overlay.OverlayManager;

@PluginDependency(BankTagsPlugin.class)
@PluginDescriptor(
	name = "Bank Recall",
	description = "Accidentally deposited your inventory or equipment? Filter your bank to easily withdraw your items again.",
	tags = {"bank", "recall", "deposit", "withdraw", "inventory", "equipment", "undo", "gear", "filter", "highlight"}
)
public class BankRecallPlugin extends Plugin
{
	private static final Set<Integer> DEPOSIT_INVENTORY_WIDGETS = Set.of(
		InterfaceID.Bankmain.DEPOSITINV,
		InterfaceID.BankDepositbox.DEPOSIT_INV);
	private static final Set<Integer> DEPOSIT_WORN_WIDGETS = Set.of(
		InterfaceID.Bankmain.DEPOSITWORN,
		InterfaceID.BankDepositbox.DEPOSIT_WORN);

	@Inject
	private Client client;

	@Inject
	private OverlayManager overlayManager;

	@Inject
	private BankRecallOverlay overlay;

	@Inject
	private BankRecallButton button;

	@Inject
	private BankRecallView view;

	@Inject
	private BankRecallLayout layout;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ItemManager itemManager;

	@Inject
	private BankRecallConfig config;

	private final RecallTracker tracker = new RecallTracker();
	private boolean running;
	private boolean recallActive;
	private RecallOption mode = RecallOption.ALL;
	private boolean layoutQueued;
	private boolean refreshQueued;
	private boolean buttonRefreshQueued;
	private boolean depositCheckQueued;

	@Override
	public void configure(Binder binder)
	{
		binder.bind(BankRecallView.class);
	}

	@Override
	protected void startUp()
	{
		running = true;
		overlayManager.add(overlay);
	}

	@Override
	protected void shutDown()
	{
		running = false;
		overlayManager.remove(overlay);
		clientThread.invoke(() ->
		{
			deactivate();
			button.hide();
			tracker.clear();
		});
	}

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
	{
		clientThread.invoke(() ->
		{
			deactivate();
			tracker.clear();
		});
	}

	@Subscribe(priority = -1) // run after the bank value plugin rewrites the title
	public void onScriptPostFired(ScriptPostFired event)
	{
		if (event.getScriptId() == ScriptID.BANKMAIN_BUILD)
		{
			// Recently Banked Items adds its header controls once the build script has finished, which is after
			// BANKMAIN_FINISHBUILDING has fired, so the button is positioned again once they exist.
			if (view.isRecentItemsActive())
			{
				refreshButton();
			}
			return;
		}

		if (event.getScriptId() != ScriptID.BANKMAIN_FINISHBUILDING)
		{
			return;
		}

		if (recallActive && (!view.isOpen() || view.isRecentItemsActive()))
		{
			deactivate();
		}
		else if (!recallActive && view.isOrphaned())
		{
			view.close();
		}
		if (recallActive)
		{
			queueLayout();
		}
		refreshButton();
	}

	@Subscribe(priority = 1)
	public void onWidgetClosed(WidgetClosed event)
	{
		if (event.getGroupId() == InterfaceID.BANKMAIN && event.isUnload())
		{
			deactivate();
		}
	}

	@Subscribe
	public void onPluginChanged(PluginChanged event)
	{
		if (event.getPlugin() instanceof BankTagsPlugin)
		{
			clientThread.invoke(() ->
			{
				if (!event.isLoaded())
				{
					deactivate();
				}
				refreshButton();
			});
		}
		else if (BankRecallView.isRecentItemsPlugin(event.getPlugin()))
		{
			clientThread.invoke(this::yieldToRecentItems);
		}
	}

	// Recently Banked Items lays the bank out itself, so Recall exits (keeping its history) while that view is active.
	private void yieldToRecentItems()
	{
		if (recallActive && view.isRecentItemsActive())
		{
			deactivate();
		}
		refreshButton();
	}

	@Subscribe
	public void onConfigChanged(ConfigChanged event)
	{
		if (BankRecallView.isRecentItemsChange(event.getGroup(), event.getKey()))
		{
			clientThread.invoke(this::yieldToRecentItems);
		}
		if (BankRecallConfig.GROUP.equals(event.getGroup()) && "trackEquipment".equals(event.getKey()))
		{
			clientThread.invoke(() ->
			{
				if (!config.trackEquipment())
				{
					tracker.clearEquipment();
				}
				if (recallActive && view.isOpen())
				{
					showRecall();
				}
				refreshButton();
			});
		}
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGIN_SCREEN)
		{
			deactivate();
			tracker.clear();
		}
	}

	private void toggleRecall()
	{
		if (recallActive)
		{
			deactivate();
		}
		else if (isBanked(getEquipmentRemaining().keySet()) || isBanked(getInventoryRemaining().keySet()))
		{
			showRecall();
		}
		updateButton();
	}

	private void selectOption(RecallOption option)
	{
		if (option == RecallOption.CLEAR)
		{
			deactivate();
			tracker.clear();
		}
		else
		{
			mode = option;
			showRecall();
		}
		updateButton();
	}

	private void refreshButton()
	{
		updateButton();
		if (buttonRefreshQueued)
		{
			return;
		}

		buttonRefreshQueued = true;
		clientThread.invokeAtTickEnd(() ->
		{
			buttonRefreshQueued = false;
			updateButton();
		});
	}

	private void showRecall()
	{
		if (view.isRecentItemsActive())
		{
			return;
		}

		recallActive = true;
		Set<Integer> equipmentIds = getDisplayedEquipment().keySet();
		Set<Integer> inventoryIds = getDisplayedInventory().keySet();
		Set<Integer> itemIds = new HashSet<>(inventoryIds);
		itemIds.addAll(equipmentIds);
		layout.open(equipmentIds, inventoryIds);
		view.open(itemIds);
		queueLayout();
	}

	private void queueRefresh()
	{
		if (refreshQueued)
		{
			return;
		}

		refreshQueued = true;
		clientThread.invokeAtTickEnd(() ->
		{
			refreshQueued = false;
			if (recallActive && view.isOpen())
			{
				showRecall();
			}
		});
	}

	private void updateButton()
	{
		if (!running || client.getWidget(InterfaceID.Bankmain.TITLE) == null)
		{
			return;
		}

		if (view.isAvailable())
		{
			boolean recent = view.isRecentItemsActive();
			boolean equipment = !recent && isBanked(getEquipmentRemaining().keySet());
			boolean inventory = !recent && isBanked(getInventoryRemaining().keySet());
			button.show(recallActive, equipment || inventory, recent ? "Close Recent Items first" : "Nothing to recall",
				getOptions(equipment, inventory), this::toggleRecall, this::selectOption);
		}
		else
		{
			button.hide();
		}
	}

	private List<RecallOption> getOptions(boolean equipment, boolean inventory)
	{
		List<RecallOption> options = new ArrayList<>();
		if (equipment && inventory)
		{
			options.add(RecallOption.ALL);
		}
		if (equipment)
		{
			options.add(RecallOption.EQUIPMENT);
		}
		if (inventory)
		{
			options.add(RecallOption.INVENTORY);
		}
		if (tracker.hasHistory())
		{
			options.add(RecallOption.CLEAR);
		}
		return options;
	}

	private boolean isBanked(Set<Integer> itemIds)
	{
		ItemContainer bank = client.getItemContainer(InventoryID.BANK);
		if (bank == null || itemIds.isEmpty())
		{
			return false;
		}

		for (Item item : bank.getItems())
		{
			if (item.getId() > 0 && item.getQuantity() > 0 && itemIds.contains(itemManager.canonicalize(item.getId()))
				&& itemManager.getItemComposition(item.getId()).getPlaceholderTemplateId() == -1)
			{
				return true;
			}
		}
		return false;
	}

	private void queueLayout()
	{
		if (layoutQueued)
		{
			return;
		}

		layoutQueued = true;
		clientThread.invokeAtTickEnd(() ->
		{
			layoutQueued = false;
			if (recallActive && view.isOpen())
			{
				layout.apply(!getDisplayedInventory().isEmpty() || !getDisplayedEquipment().isEmpty());
			}
		});
	}

	private void deactivate()
	{
		recallActive = false;
		mode = RecallOption.ALL;
		layout.reset();
		view.close();
	}

	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		MenuAction action = event.getMenuAction();
		if (action != MenuAction.CC_OP && action != MenuAction.CC_OP_LOW_PRIORITY)
		{
			return;
		}

		int widgetId = event.getParam1();
		boolean inventory = DEPOSIT_INVENTORY_WIDGETS.contains(widgetId);
		if (inventory || config.trackEquipment() && DEPOSIT_WORN_WIDGETS.contains(widgetId))
		{
			tracker.beginDeposit(!inventory, readContainer(InventoryID.INV), readContainer(InventoryID.WORN),
				client.getTickCount());
		}
	}

	private void queueDepositCheck()
	{
		if (depositCheckQueued)
		{
			return;
		}

		depositCheckQueued = true;
		clientThread.invokeAtTickEnd(() ->
		{
			depositCheckQueued = false;
			if (tracker.resolveDeposits(readContainer(InventoryID.INV), readContainer(InventoryID.WORN),
				config.trackEquipment(), client.getTickCount()))
			{
				updateButton();
				if (recallActive)
				{
					queueRefresh();
				}
			}
		});
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		if (tracker.hasPendingDeposit())
		{
			queueDepositCheck();
		}
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		int containerId = event.getContainerId();
		if (containerId == InventoryID.INV || containerId == InventoryID.WORN || containerId == InventoryID.BANK)
		{
			updateButton();
		}
		if (tracker.hasPendingDeposit() && (containerId == InventoryID.INV || containerId == InventoryID.WORN))
		{
			queueDepositCheck();
		}
		if (containerId == InventoryID.INV)
		{
			tracker.inventoryChanged(readContainer(containerId));
		}
		else if (containerId == InventoryID.WORN)
		{
			tracker.wornChanged(readContainer(containerId));
		}
	}

	boolean isRecallActive()
	{
		return recallActive;
	}

	Map<Integer, Integer> getDisplayedInventory()
	{
		return recallActive && mode == RecallOption.EQUIPMENT ? Collections.emptyMap() : getInventoryRemaining();
	}

	Map<Integer, Integer> getDisplayedEquipment()
	{
		return recallActive && mode == RecallOption.INVENTORY ? Collections.emptyMap() : getEquipmentRemaining();
	}

	Map<Integer, Integer> getInventoryRemaining()
	{
		return tracker.getInventoryRemaining(readContainer(InventoryID.INV));
	}

	Map<Integer, Integer> getEquipmentRemaining()
	{
		return tracker.getEquipmentRemaining(readContainer(InventoryID.INV), readContainer(InventoryID.WORN),
			config.trackEquipment());
	}

	private Map<Integer, Integer> readContainer(int containerId)
	{
		ItemContainer container = client.getItemContainer(containerId);
		if (container == null)
		{
			return Collections.emptyMap();
		}

		Map<Integer, Integer> quantities = new HashMap<>();
		for (Item item : container.getItems())
		{
			if (item.getId() <= 0 || item.getQuantity() <= 0)
			{
				continue;
			}
			quantities.merge(itemManager.canonicalize(item.getId()), item.getQuantity(), Integer::sum);
		}
		return quantities;
	}

	@Provides
	BankRecallConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(BankRecallConfig.class);
	}
}

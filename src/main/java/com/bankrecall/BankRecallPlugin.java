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
import lombok.Value;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.ScriptID;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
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
	description = "Highlights the bank items needed to recover your last deposits",
	tags = {"bank", "inventory", "equipment", "deposit"}
)
public class BankRecallPlugin extends Plugin
{
	private static final int DEPOSIT_TIMEOUT_TICKS = 3;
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

	private volatile Map<Integer, Integer> inventorySnapshot = Collections.emptyMap();
	private volatile Map<Integer, Integer> equipmentSnapshot = Collections.emptyMap();
	private volatile Map<Integer, Integer> inventoryFloor;
	private volatile Map<Integer, Integer> wornFloor;
	private boolean running;
	private boolean recallActive;
	private RecallOption mode = RecallOption.ALL;
	private boolean layoutQueued;
	private boolean refreshQueued;
	private boolean buttonRefreshQueued;
	private boolean depositCheckQueued;
	private PendingDeposit pendingDeposit;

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
		});
		clearState();
	}

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
	{
		deactivate();
		clearState();
	}

	@Subscribe(priority = -1) // run after the bank value plugin rewrites the title
	public void onScriptPostFired(ScriptPostFired event)
	{
		if (event.getScriptId() != ScriptID.BANKMAIN_FINISHBUILDING)
		{
			return;
		}

		if (recallActive && !view.isOpen())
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
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGIN_SCREEN)
		{
			deactivate();
			clearState();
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
			clearState();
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
			boolean equipment = isBanked(getEquipmentRemaining().keySet());
			boolean inventory = isBanked(getInventoryRemaining().keySet());
			button.show(recallActive, equipment || inventory, getOptions(equipment, inventory), this::toggleRecall,
				this::selectOption);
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
		if (!inventorySnapshot.isEmpty() || !equipmentSnapshot.isEmpty())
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
		if (!inventory && !(config.trackEquipment() && DEPOSIT_WORN_WIDGETS.contains(widgetId)))
		{
			return;
		}

		int containerId = inventory ? InventoryID.INV : InventoryID.WORN;
		Map<Integer, Integer> before = readContainer(containerId);
		if (!before.isEmpty())
		{
			boolean bankOpen = client.getWidget(InterfaceID.Bankmain.ITEMS) != null;
			pendingDeposit = new PendingDeposit(containerId, client.getTickCount(), before,
				bankOpen ? readContainer(InventoryID.BANK) : null, inventory ? inventoryFloor : wornFloor);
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
			confirmDeposit();
		});
	}

	private void confirmDeposit()
	{
		PendingDeposit pending = pendingDeposit;
		if (pending == null)
		{
			return;
		}

		if (client.getTickCount() - pending.getTick() > DEPOSIT_TIMEOUT_TICKS)
		{
			pendingDeposit = null;
			return;
		}

		Map<Integer, Integer> after = readContainer(pending.getContainerId());
		Map<Integer, Integer> bank = pending.getBankBefore() == null ? null : readContainer(InventoryID.BANK);
		Map<Integer, Integer> deposited = new HashMap<>();
		pending.getBefore().forEach((id, quantity) ->
		{
			int removed = quantity - after.getOrDefault(id, 0);
			if (bank != null)
			{
				removed = Math.min(removed, bank.getOrDefault(id, 0) - pending.getBankBefore().getOrDefault(id, 0));
			}
			addPositive(deposited, id, removed);
		});
		if (deposited.isEmpty())
		{
			return;
		}

		pendingDeposit = null;
		if (pending.getContainerId() == InventoryID.INV)
		{
			if (config.trackEquipment())
			{
				equipmentSnapshot = reconcile(equipmentSnapshot, readContainer(InventoryID.WORN), deposited,
					inventorySnapshot, pending.getFloor());
			}
			wornFloor = readContainer(InventoryID.WORN);
			inventorySnapshot = deposited;
		}
		else
		{
			inventorySnapshot = reconcile(inventorySnapshot, readContainer(InventoryID.INV), deposited,
				equipmentSnapshot, pending.getFloor());
			inventoryFloor = readContainer(InventoryID.INV);
			equipmentSnapshot = deposited;
		}

		if (recallActive)
		{
			queueRefresh();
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
		if (pendingDeposit != null && (containerId == pendingDeposit.getContainerId() || containerId == InventoryID.BANK))
		{
			queueDepositCheck();
		}
		if (containerId == InventoryID.INV)
		{
			inventoryFloor = lower(inventoryFloor, containerId);
		}
		else if (containerId == InventoryID.WORN)
		{
			wornFloor = lower(wornFloor, containerId);
		}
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

	private Map<Integer, Integer> lower(Map<Integer, Integer> floor, int containerId)
	{
		if (floor == null)
		{
			return null;
		}

		Map<Integer, Integer> current = readContainer(containerId);
		Map<Integer, Integer> lowered = new HashMap<>();
		floor.forEach((id, quantity) -> lowered.put(id, Math.min(quantity, current.getOrDefault(id, 0))));
		return lowered;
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
		Map<Integer, Integer> inventory = readContainer(InventoryID.INV);
		Map<Integer, Integer> remaining = new HashMap<>();
		inventorySnapshot.forEach((id, needed) ->
			addPositive(remaining, id, needed - inventory.getOrDefault(id, 0)));
		return remaining;
	}

	Map<Integer, Integer> getEquipmentRemaining()
	{
		Map<Integer, Integer> remaining = new HashMap<>();
		if (!config.trackEquipment())
		{
			return remaining;
		}

		Map<Integer, Integer> inventory = readContainer(InventoryID.INV);
		Map<Integer, Integer> worn = readContainer(InventoryID.WORN);
		equipmentSnapshot.forEach((id, needed) ->
		{
			int surplus = Math.max(0, inventory.getOrDefault(id, 0) - inventorySnapshot.getOrDefault(id, 0));
			addPositive(remaining, id, needed - worn.getOrDefault(id, 0) - surplus);
		});
		return remaining;
	}

	private static void addPositive(Map<Integer, Integer> quantities, int id, int quantity)
	{
		if (quantity > 0)
		{
			quantities.merge(id, quantity, Integer::sum);
		}
	}

	private void clearState()
	{
		pendingDeposit = null;
		inventorySnapshot = Collections.emptyMap();
		equipmentSnapshot = Collections.emptyMap();
		inventoryFloor = null;
		wornFloor = null;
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

	@Value
	private static class PendingDeposit
	{
		int containerId;
		int tick;
		Map<Integer, Integer> before;
		Map<Integer, Integer> bankBefore;
		Map<Integer, Integer> floor;
	}
}

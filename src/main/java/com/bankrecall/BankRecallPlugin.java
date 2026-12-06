package com.bankrecall;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.google.inject.Binder;
import com.google.inject.Provides;
import java.lang.reflect.Type;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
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
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.ScriptPostFired;
import net.runelite.api.events.WidgetClosed;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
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
	private static final String INVENTORY_KEY = "inventorySnapshot";
	private static final String EQUIPMENT_KEY = "equipmentSnapshot";
	private static final Type SNAPSHOT_TYPE = new TypeToken<Map<Integer, Integer>>()
	{
	}.getType();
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
	private ConfigManager configManager;

	@Inject
	private Gson gson;

	@Inject
	private ItemManager itemManager;

	@Inject
	private BankRecallConfig config;

	private volatile Map<Integer, Integer> inventorySnapshot = Collections.emptyMap();
	private volatile Map<Integer, Integer> equipmentSnapshot = Collections.emptyMap();
	private boolean recallActive;
	private boolean layoutQueued;

	@Override
	public void configure(Binder binder)
	{
		binder.bind(BankRecallView.class);
	}

	@Override
	protected void startUp()
	{
		overlayManager.add(overlay);
		clientThread.invoke(() ->
		{
			if (client.getGameState() == GameState.LOGGED_IN)
			{
				loadSnapshots();
			}
		});
	}

	@Override
	protected void shutDown()
	{
		overlayManager.remove(overlay);
		clientThread.invoke(() ->
		{
			deactivate();
			button.hide();
		});
		inventorySnapshot = Collections.emptyMap();
		equipmentSnapshot = Collections.emptyMap();
	}

	@Subscribe
	public void onRuneScapeProfileChanged(RuneScapeProfileChanged event)
	{
		deactivate();
		loadSnapshots();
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
		if (recallActive)
		{
			queueLayout();
		}
		if (view.isAvailable())
		{
			button.show(recallActive, this::toggleRecall);
		}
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
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGIN_SCREEN)
		{
			deactivate();
		}
	}

	private void toggleRecall()
	{
		if (recallActive)
		{
			deactivate();
		}
		else
		{
			Set<Integer> equipmentIds = getEquipmentRemaining().keySet();
			Set<Integer> inventoryIds = getInventoryRemaining().keySet();
			Set<Integer> itemIds = new HashSet<>(inventoryIds);
			itemIds.addAll(equipmentIds);
			if (!itemIds.isEmpty())
			{
				layout.open(equipmentIds, inventoryIds);
				recallActive = true;
				view.open(itemIds);
				queueLayout();
			}
		}
		button.show(recallActive, this::toggleRecall);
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
				layout.apply();
			}
		});
	}

	private void deactivate()
	{
		recallActive = false;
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
		if (DEPOSIT_INVENTORY_WIDGETS.contains(widgetId))
		{
			Map<Integer, Integer> snapshot = readContainer(InventoryID.INV);
			if (!snapshot.isEmpty())
			{
				inventorySnapshot = snapshot;
				saveSnapshot(INVENTORY_KEY, snapshot);
			}
		}
		else if (config.trackEquipment() && DEPOSIT_WORN_WIDGETS.contains(widgetId))
		{
			Map<Integer, Integer> snapshot = readContainer(InventoryID.WORN);
			if (!snapshot.isEmpty())
			{
				equipmentSnapshot = snapshot;
				saveSnapshot(EQUIPMENT_KEY, snapshot);
			}
		}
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
			int surplus = inventorySnapshot.containsKey(id)
				? Math.max(0, inventory.getOrDefault(id, 0) - inventorySnapshot.get(id))
				: 0;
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

	private void loadSnapshots()
	{
		inventorySnapshot = Collections.emptyMap();
		equipmentSnapshot = Collections.emptyMap();
		if (configManager.getRSProfileKey() == null)
		{
			return;
		}

		inventorySnapshot = loadSnapshot(INVENTORY_KEY);
		equipmentSnapshot = loadSnapshot(EQUIPMENT_KEY);
	}

	private Map<Integer, Integer> loadSnapshot(String key)
	{
		String json = configManager.getRSProfileConfiguration(BankRecallConfig.GROUP, key);
		if (json == null)
		{
			return Collections.emptyMap();
		}

		try
		{
			Map<Integer, Integer> snapshot = gson.fromJson(json, SNAPSHOT_TYPE);
			return snapshot == null ? Collections.emptyMap() : snapshot;
		}
		catch (RuntimeException e)
		{
			return Collections.emptyMap();
		}
	}

	private void saveSnapshot(String key, Map<Integer, Integer> snapshot)
	{
		if (configManager.getRSProfileKey() != null)
		{
			configManager.setRSProfileConfiguration(BankRecallConfig.GROUP, key, gson.toJson(snapshot, SNAPSHOT_TYPE));
		}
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

package com.bankrecall;

import com.google.inject.Provides;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@PluginDescriptor(
	name = "Bank Recall",
	description = "Highlights the bank items needed to recover your last deposits",
	tags = {"bank", "inventory", "equipment", "deposit"}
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
	private ItemManager itemManager;

	@Inject
	private BankRecallConfig config;

	private volatile Map<Integer, Integer> inventorySnapshot = Collections.emptyMap();
	private volatile Map<Integer, Integer> equipmentSnapshot = Collections.emptyMap();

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
			}
		}
		else if (config.trackEquipment() && DEPOSIT_WORN_WIDGETS.contains(widgetId))
		{
			Map<Integer, Integer> snapshot = readContainer(InventoryID.WORN);
			if (!snapshot.isEmpty())
			{
				equipmentSnapshot = snapshot;
			}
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

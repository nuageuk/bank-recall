package com.bankrecall;

import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.plugins.banktags.BankTagsPlugin;
import net.runelite.client.plugins.banktags.BankTagsService;
import net.runelite.client.plugins.banktags.TagManager;

@Singleton
class BankRecallView
{
	private static final String TAG = "bankrecall";

	private final BankTagsService bankTagsService;
	private final TagManager tagManager;
	private final ItemManager itemManager;
	private final PluginManager pluginManager;
	private final ClientThread clientThread;
	private int session;

	@Inject
	BankRecallView(BankTagsService bankTagsService, TagManager tagManager, ItemManager itemManager,
		PluginManager pluginManager, ClientThread clientThread)
	{
		this.bankTagsService = bankTagsService;
		this.tagManager = tagManager;
		this.itemManager = itemManager;
		this.pluginManager = pluginManager;
		this.clientThread = clientThread;
	}

	boolean isAvailable()
	{
		return pluginManager.getPlugins().stream()
			.anyMatch(plugin -> plugin instanceof BankTagsPlugin && pluginManager.isPluginEnabled(plugin));
	}

	boolean isOpen()
	{
		return isAvailable() && TAG.equals(bankTagsService.getActiveTag());
	}

	void open(Set<Integer> itemIds)
	{
		if (!isAvailable())
		{
			return;
		}

		session++;
		tagManager.registerTag(TAG, itemId -> itemIds.contains(itemManager.canonicalize(itemId)));
		bankTagsService.openBankTag(TAG, BankTagsService.OPTION_NO_LAYOUT);
	}

	void close()
	{
		if (!isAvailable())
		{
			return;
		}

		boolean owned = isOpen();
		int closing = session;
		clientThread.invokeAtTickEnd(() ->
		{
			if (closing != session)
			{
				return;
			}

			String activeTag = bankTagsService.getActiveTag();
			if (owned && (activeTag == null || TAG.equals(activeTag)))
			{
				bankTagsService.closeBankTag();
			}
			tagManager.unregisterTag(TAG);
		});
	}
}

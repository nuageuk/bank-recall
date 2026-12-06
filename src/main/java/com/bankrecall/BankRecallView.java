package com.bankrecall;

import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.plugins.banktags.BankTagsPlugin;
import net.runelite.client.plugins.banktags.BankTagsService;
import net.runelite.client.plugins.banktags.TagManager;

@Singleton
class BankRecallView
{
	private static final String TAG = "bankrecall";

	@com.google.inject.Inject(optional = true)
	private BankTagsService bankTagsService;

	@com.google.inject.Inject(optional = true)
	private TagManager tagManager;

	@Inject
	private ItemManager itemManager;

	@Inject
	private PluginManager pluginManager;

	boolean isAvailable()
	{
		return bankTagsService != null && tagManager != null && pluginManager.getPlugins().stream()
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

		tagManager.registerTag(TAG, itemId -> itemIds.contains(itemManager.canonicalize(itemId)));
		bankTagsService.openBankTag(TAG, BankTagsService.OPTION_NO_LAYOUT);
	}

	void close()
	{
		if (!isAvailable())
		{
			return;
		}

		if (isOpen())
		{
			bankTagsService.closeBankTag();
		}
		tagManager.unregisterTag(TAG);
	}
}

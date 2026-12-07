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
	private static final String TAG = "bank-recall-temporary";

	private final BankTagsService bankTagsService;
	private final TagManager tagManager;
	private final ItemManager itemManager;
	private final PluginManager pluginManager;
	private final ClientThread clientThread;
	private int session;
	private boolean closePending;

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

	boolean isOrphaned()
	{
		return !closePending && isOpen();
	}

	void open(Set<Integer> itemIds)
	{
		if (!isAvailable())
		{
			return;
		}

		session++;
		closePending = false;
		tagManager.registerTag(TAG, itemId -> itemIds.contains(itemManager.canonicalize(itemId)));
		bankTagsService.openBankTag(TAG, BankTagsService.OPTION_NO_LAYOUT);
	}

	void close()
	{
		boolean owned = isOpen();
		int closing = session;
		closePending = true;
		clientThread.invokeAtTickEnd(() ->
		{
			if (closing != session)
			{
				return;
			}

			closePending = false;
			String activeTag = bankTagsService.getActiveTag();
			if (owned && isAvailable() && (activeTag == null || TAG.equals(activeTag)))
			{
				bankTagsService.closeBankTag();
			}
			tagManager.unregisterTag(TAG);
		});
	}
}

package com.bankrecall;

import com.google.inject.Provides;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@PluginDescriptor(
	name = "Bank Recall",
	description = "Highlights the bank items needed to recover your last deposits",
	tags = {"bank", "inventory", "equipment", "deposit"}
)
public class BankRecallPlugin extends Plugin
{
	@Provides
	BankRecallConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(BankRecallConfig.class);
	}
}

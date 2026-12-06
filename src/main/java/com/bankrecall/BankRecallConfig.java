package com.bankrecall;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(BankRecallConfig.GROUP)
public interface BankRecallConfig extends Config
{
	String GROUP = "bank-recall";

	@Alpha
	@ConfigItem(
		keyName = "highlightColour",
		name = "Highlight colour",
		description = "Colour used to highlight items to withdraw",
		position = 0
	)
	default Color highlightColour()
	{
		return new Color(0, 255, 0, 100);
	}

	@ConfigItem(
		keyName = "trackEquipment",
		name = "Track equipment",
		description = "Remember and highlight worn items deposited with Deposit Worn Items",
		position = 1
	)
	default boolean trackEquipment()
	{
		return true;
	}
}

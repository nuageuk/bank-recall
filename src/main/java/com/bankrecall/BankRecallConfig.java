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
		name = "Inventory colour",
		description = "Colour used to highlight items to withdraw into your inventory",
		position = 0
	)
	default Color highlightColour()
	{
		return new Color(0, 200, 190, 100);
	}

	@Alpha
	@ConfigItem(
		keyName = "equipmentHighlightColour",
		name = "Equipment colour",
		description = "Colour used to highlight items to withdraw and equip",
		position = 1
	)
	default Color equipmentHighlightColour()
	{
		return new Color(160, 90, 220, 100);
	}

	@ConfigItem(
		keyName = "trackEquipment",
		name = "Track equipment",
		description = "Remember and highlight worn items deposited with Deposit Worn Items",
		position = 2
	)
	default boolean trackEquipment()
	{
		return true;
	}

	@ConfigItem(
		keyName = "highlightStyle",
		name = "Highlight style",
		description = "Highlight whole item slots or only the item outline",
		position = 3
	)
	default HighlightStyle highlightStyle()
	{
		return HighlightStyle.OUTLINE;
	}

	@ConfigItem(
		keyName = "highlightVisibility",
		name = "Highlight visibility",
		description = "Show highlights always, or only while the Recall view is active",
		position = 4
	)
	default HighlightVisibility highlightVisibility()
	{
		return HighlightVisibility.ALWAYS;
	}
}

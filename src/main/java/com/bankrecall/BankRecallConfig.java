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
		keyName = "inventoryHighlightColour",
		name = "Inventory colour",
		description = "Colour used to highlight items to withdraw into your inventory. Transparency applies to the Box style only",
		position = 0
	)
	default Color inventoryHighlightColour()
	{
		return new Color(0, 200, 190, 100);
	}

	@Alpha
	@ConfigItem(
		keyName = "equipmentHighlightColour",
		name = "Equipment colour",
		description = "Colour used to highlight items to withdraw and equip. Transparency applies to the Box style only",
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

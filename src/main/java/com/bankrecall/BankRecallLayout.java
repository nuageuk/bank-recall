package com.bankrecall;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import javax.inject.Singleton;
import lombok.Value;
import net.runelite.api.Client;
import net.runelite.api.FontID;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.ScriptID;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.widgets.ItemQuantityMode;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetTextAlignment;
import net.runelite.api.widgets.WidgetType;
import net.runelite.client.game.ItemManager;

@Singleton
class BankRecallLayout
{
	private static final int MESSAGE = 2;
	private static final int ITEMS_PER_ROW = 8;
	private static final int START_X = 51;
	private static final int COLUMN_WIDTH = 48;
	private static final int ROW_HEIGHT = 36;
	private static final int HEADING_HEIGHT = 18;
	private static final int SECTION_GAP = 6;
	private static final String TITLE = "Bank Recall";
	private static final int HEADING_COLOUR = 0xff981f;

	@Inject
	private Client client;

	@Inject
	private ItemManager itemManager;

	private final List<Integer> equipment = new ArrayList<>();
	private final List<Integer> inventory = new ArrayList<>();
	private final Widget[] headings = new Widget[3];
	private final List<Widget> placed = new ArrayList<>();
	private final List<ModifiedItem> modified = new ArrayList<>();
	private String originalTitle;

	void open(Set<Integer> equipmentIds, Set<Integer> inventoryIds)
	{
		equipment.clear();
		inventory.clear();
		ItemContainer bank = client.getItemContainer(InventoryID.BANK);
		if (bank == null)
		{
			return;
		}

		for (Item item : bank.getItems())
		{
			int itemId = itemManager.canonicalize(item.getId());
			if (item.getId() <= 0 || item.getQuantity() <= 0 || equipment.contains(itemId) || inventory.contains(itemId))
			{
				continue;
			}

			if (equipmentIds.contains(itemId))
			{
				equipment.add(itemId);
			}
			else if (inventoryIds.contains(itemId))
			{
				inventory.add(itemId);
			}
		}
	}

	void apply(boolean outstanding)
	{
		Widget container = client.getWidget(InterfaceID.Bankmain.ITEMS);
		Widget[] children = container == null || container.isHidden() ? null : container.getDynamicChildren();
		if (children == null)
		{
			return;
		}

		placed.clear();
		modified.removeIf(item -> item.getWidget().getItemQuantityMode() != ItemQuantityMode.NEVER);
		Map<Integer, Widget> visible = new HashMap<>();
		for (Widget child : children)
		{
			if (child == null || isHeading(child))
			{
				continue;
			}

			if (!child.isSelfHidden() && child.getItemId() > 0 && child.getItemQuantity() > 0)
			{
				visible.putIfAbsent(itemManager.canonicalize(child.getItemId()), child);
			}
			child.setHidden(true);
		}

		int y = layoutSection(container, 0, "Equipment", equipment, visible, 0);
		y = layoutSection(container, 1, "Inventory", inventory, visible, y);
		y = layoutMessage(container, outstanding, y);
		setTitle();
		container.setScrollHeight(y);
		client.runScript(ScriptID.UPDATE_SCROLLBAR, InterfaceID.Bankmain.SCROLLBAR, InterfaceID.Bankmain.ITEMS_CONTAINER,
			Math.min(container.getScrollY(), Math.max(0, y - container.getHeight())));
	}

	void reset()
	{
		restoreTitle();
		restoreQuantityModes();
		placed.clear();
		equipment.clear();
		inventory.clear();
		for (Widget heading : headings)
		{
			if (heading != null)
			{
				heading.setHidden(true);
			}
		}
	}

	private void restoreQuantityModes()
	{
		Widget container = client.getWidget(InterfaceID.Bankmain.ITEMS);
		for (ModifiedItem item : modified)
		{
			Widget widget = item.getWidget();
			if (container != null && container.getChild(widget.getIndex()) == widget
				&& widget.getItemId() == item.getItemId() && widget.getItemQuantityMode() == ItemQuantityMode.NEVER)
			{
				widget.setItemQuantityMode(item.getQuantityMode());
			}
		}
		modified.clear();
	}

	@Value
	private static class ModifiedItem
	{
		Widget widget;
		int itemId;
		int quantityMode;
	}

	private void setTitle()
	{
		Widget title = client.getWidget(InterfaceID.Bankmain.TITLE);
		if (title != null && !TITLE.equals(title.getText()))
		{
			originalTitle = title.getText();
			title.setText(TITLE);
		}
	}

	private void restoreTitle()
	{
		Widget title = client.getWidget(InterfaceID.Bankmain.TITLE);
		if (title != null && originalTitle != null && TITLE.equals(title.getText()))
		{
			title.setText(originalTitle);
		}
		originalTitle = null;
	}

	private int layoutSection(Widget container, int section, String title, List<Integer> itemIds,
		Map<Integer, Widget> visible, int y)
	{
		if (itemIds.isEmpty())
		{
			if (headings[section] != null)
			{
				headings[section].setHidden(true);
			}
			return y;
		}

		Widget heading = getHeading(container, section);
		heading.setText(title);
		heading.setOriginalX(START_X);
		heading.setOriginalY(y);

		int before = placed.size();
		int top = y + HEADING_HEIGHT;
		for (int i = 0; i < itemIds.size(); i++)
		{
			Widget item = visible.get(itemIds.get(i));
			if (item != null)
			{
				item.setOriginalX(START_X + (i % ITEMS_PER_ROW) * COLUMN_WIDTH);
				item.setOriginalY(top + (i / ITEMS_PER_ROW) * ROW_HEIGHT);
				if (item.getItemQuantityMode() != ItemQuantityMode.NEVER)
				{
					modified.add(new ModifiedItem(item, item.getItemId(), item.getItemQuantityMode()));
					item.setItemQuantityMode(ItemQuantityMode.NEVER);
				}
				item.setHidden(false);
				item.revalidate();
				placed.add(item);
			}
		}

		heading.setHidden(placed.size() == before);
		heading.revalidate();

		int rows = (itemIds.size() + ITEMS_PER_ROW - 1) / ITEMS_PER_ROW;
		return top + rows * ROW_HEIGHT + SECTION_GAP;
	}

	private int layoutMessage(Widget container, boolean outstanding, int y)
	{
		if (!placed.isEmpty())
		{
			if (headings[MESSAGE] != null)
			{
				headings[MESSAGE].setHidden(true);
			}
			return y;
		}

		Widget message = getHeading(container, MESSAGE);
		message.setText(outstanding ? "Recalled items unavailable" : "All items recalled");
		message.setXTextAlignment(WidgetTextAlignment.CENTER);
		message.setOriginalX(START_X);
		message.setOriginalY(ROW_HEIGHT);
		message.setHidden(false);
		message.revalidate();
		return ROW_HEIGHT * 2;
	}

	private boolean isHeading(Widget widget)
	{
		for (Widget heading : headings)
		{
			if (widget == heading)
			{
				return true;
			}
		}
		return false;
	}

	private Widget getHeading(Widget container, int section)
	{
		Widget[] children = container.getDynamicChildren();
		if (headings[section] != null && children != null)
		{
			for (Widget child : children)
			{
				if (child == headings[section])
				{
					return child;
				}
			}
		}

		Widget heading = container.createChild(-1, WidgetType.TEXT);
		heading.setFontId(FontID.BOLD_12);
		heading.setTextColor(HEADING_COLOUR);
		heading.setTextShadowed(true);
		heading.setYTextAlignment(WidgetTextAlignment.CENTER);
		heading.setOriginalWidth(ITEMS_PER_ROW * COLUMN_WIDTH);
		heading.setOriginalHeight(HEADING_HEIGHT);
		headings[section] = heading;
		return heading;
	}
}

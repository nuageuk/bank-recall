package com.bankrecall;

import java.awt.Rectangle;
import java.util.Arrays;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.widgets.JavaScriptCallback;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.SpriteID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetPositionMode;
import net.runelite.api.widgets.WidgetType;

@Singleton
class BankRecallButton
{
	private static final int SIZE = 20;
	private static final int MARGIN = 4;
	private static final int MAX_SEARCH_DEPTH = 4;
	private static final int INACTIVE_OPACITY = 150;

	@Inject
	private Client client;

	private Widget button;

	void show(boolean active, Runnable onClick)
	{
		Widget title = client.getWidget(InterfaceID.Bankmain.TITLE);
		if (title == null || title.getParent() == null)
		{
			return;
		}

		Widget parent = title.getParent();
		if (!isAttached(parent))
		{
			button = parent.createChild(-1, WidgetType.GRAPHIC);
			button.setSpriteId(SpriteID.Bankbuttons.RAID_SEND_TO_INVENTORY);
			button.setOriginalWidth(SIZE);
			button.setOriginalHeight(SIZE);
			button.setHasListener(true);
			button.setOnOpListener((JavaScriptCallback) event -> onClick.run());
		}

		button.setXPositionMode(WidgetPositionMode.ABSOLUTE_RIGHT);
		button.setOriginalX(parent.getWidth() - getRightLimit(title, parent) + MARGIN);
		button.setOriginalY(title.getRelativeY() + (title.getHeight() - SIZE) / 2);
		button.setOpacity(active ? 0 : INACTIVE_OPACITY);
		button.setAction(0, active ? "Hide Recall" : "Show Recall");
		button.setHidden(false);
		button.revalidate();
	}

	void hide()
	{
		if (button != null)
		{
			button.setHidden(true);
			button.revalidate();
			button = null;
		}
	}

	private int getRightLimit(Widget title, Widget parent)
	{
		Rectangle titleBounds = title.getBounds();
		int limit = title.getRelativeX() + title.getWidth();
		for (Widget[] siblings : new Widget[][]{parent.getStaticChildren(), parent.getDynamicChildren()})
		{
			if (siblings == null)
			{
				continue;
			}

			for (Widget sibling : siblings)
			{
				if (sibling == null || sibling == button || sibling.isHidden() || sibling.getWidth() <= 0)
				{
					continue;
				}

				Rectangle bounds = sibling.getBounds();
				if (bounds.x >= titleBounds.x + titleBounds.width / 2
					&& bounds.y < titleBounds.y + titleBounds.height
					&& bounds.y + bounds.height > titleBounds.y)
				{
					limit = Math.min(limit, sibling.getRelativeX());
				}
			}
		}
		Widget close = findClose(client.getWidget(InterfaceID.Bankmain.FRAME), 0);
		if (close != null)
		{
			limit = Math.min(limit, close.getBounds().x - parent.getBounds().x);
		}
		return limit;
	}

	private Widget findClose(Widget widget, int depth)
	{
		if (widget == null || depth > MAX_SEARCH_DEPTH)
		{
			return null;
		}

		String[] actions = widget.getActions();
		if (actions != null && !widget.isHidden() && Arrays.asList(actions).contains("Close"))
		{
			return widget;
		}

		for (Widget[] children : new Widget[][]{widget.getStaticChildren(), widget.getDynamicChildren(), widget.getNestedChildren()})
		{
			if (children == null)
			{
				continue;
			}

			for (Widget child : children)
			{
				Widget close = findClose(child, depth + 1);
				if (close != null)
				{
					return close;
				}
			}
		}
		return null;
	}

	private boolean isAttached(Widget parent)
	{
		Widget[] children = parent.getDynamicChildren();
		if (button == null || children == null)
		{
			return false;
		}

		for (Widget child : children)
		{
			if (child == button)
			{
				return true;
			}
		}
		return false;
	}
}

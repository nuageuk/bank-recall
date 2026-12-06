package com.bankrecall;

import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.widgets.JavaScriptCallback;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.SpriteID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetType;

@Singleton
class BankRecallButton
{
	private static final int SIZE = 20;
	private static final int MARGIN = 4;
	private static final int NARROW_TITLE_WIDTH = 150;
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

		int x = title.getWidth() < NARROW_TITLE_WIDTH
			? title.getRelativeX() - SIZE - MARGIN
			: title.getRelativeX() + MARGIN;
		button.setOriginalX(x);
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

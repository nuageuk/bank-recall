package com.bankrecall;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Shape;
import java.util.Map;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.widgets.Widget;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

public class BankRecallOverlay extends Overlay
{
	@Inject
	private Client client;

	@Inject
	private ItemManager itemManager;

	@Inject
	private BankRecallPlugin plugin;

	@Inject
	private BankRecallConfig config;

	public BankRecallOverlay()
	{
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		Widget viewport = client.getWidget(InterfaceID.Bankmain.ITEMS_CONTAINER);
		Widget items = client.getWidget(InterfaceID.Bankmain.ITEMS);
		if (viewport == null || viewport.isHidden() || items == null)
		{
			return null;
		}

		Widget[] children = items.getDynamicChildren();
		if (children == null)
		{
			return null;
		}

		Map<Integer, Integer> remaining = plugin.getRemaining();
		if (remaining.isEmpty())
		{
			return null;
		}

		Shape previousClip = graphics.getClip();
		graphics.clip(getVisibleBounds(viewport));
		graphics.setFont(FontManager.getRunescapeSmallFont());
		for (Widget child : children)
		{
			if (child == null || child.isHidden() || child.getItemId() <= 0 || child.getItemQuantity() <= 0)
			{
				continue;
			}

			int quantity = remaining.getOrDefault(itemManager.canonicalize(child.getItemId()), 0);
			if (quantity > 0)
			{
				drawHighlight(graphics, child.getBounds(), quantity);
			}
		}
		graphics.setClip(previousClip);
		return null;
	}

	private Rectangle getVisibleBounds(Widget viewport)
	{
		Rectangle visible = new Rectangle(viewport.getBounds());
		Widget footer = client.getWidget(InterfaceID.Bankmain.BOTTOM);
		if (footer != null && !footer.isHidden())
		{
			int footerTop = footer.getBounds().y;
			if (footerTop > visible.y && footerTop < visible.y + visible.height)
			{
				visible.height = footerTop - visible.y;
			}
		}
		return visible;
	}

	private void drawHighlight(Graphics2D graphics, Rectangle bounds, int quantity)
	{
		Color colour = config.highlightColour();
		graphics.setColor(colour);
		graphics.fill(bounds);
		graphics.setColor(new Color(colour.getRGB()));
		graphics.draw(bounds);

		if (quantity > 1)
		{
			String text = String.valueOf(quantity);
			FontMetrics metrics = graphics.getFontMetrics();
			int x = bounds.x + bounds.width - metrics.stringWidth(text) - 1;
			int y = bounds.y + bounds.height - 2;
			graphics.setColor(Color.BLACK);
			graphics.drawString(text, x + 1, y + 1);
			graphics.setColor(Color.WHITE);
			graphics.drawString(text, x, y);
		}
	}
}

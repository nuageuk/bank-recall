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
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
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

	private HighlightVisibility visibility;
	private HighlightStyle style;
	private Color inventoryColour;
	private Color equipmentColour;
	private FontMetrics metrics;

	public BankRecallOverlay()
	{
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_WIDGETS);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		visibility = config.highlightVisibility();
		if (visibility != HighlightVisibility.ALWAYS && !plugin.isRecallActive())
		{
			return null;
		}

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

		Map<Integer, Integer> inventory = plugin.getInventoryRemaining();
		Map<Integer, Integer> equipment = plugin.getEquipmentRemaining();
		if (inventory.isEmpty() && equipment.isEmpty())
		{
			return null;
		}

		Shape previousClip = graphics.getClip();
		graphics.clip(getVisibleBounds(viewport, items));
		graphics.setFont(FontManager.getRunescapeSmallFont());
		metrics = graphics.getFontMetrics();
		style = config.highlightStyle();
		inventoryColour = config.highlightColour();
		equipmentColour = config.equipmentHighlightColour();
		for (Widget child : children)
		{
			if (child == null || child.isHidden() || child.getItemId() <= 0 || child.getItemQuantity() <= 0)
			{
				continue;
			}

			int itemId = itemManager.canonicalize(child.getItemId());
			int inventoryQuantity = inventory.getOrDefault(itemId, 0);
			int equipmentQuantity = equipment.getOrDefault(itemId, 0);
			if (inventoryQuantity > 0 || equipmentQuantity > 0)
			{
				drawHighlight(graphics, child, inventoryQuantity, equipmentQuantity);
			}
		}
		graphics.setClip(previousClip);
		return null;
	}

	private Rectangle getVisibleBounds(Widget viewport, Widget items)
	{
		Rectangle visible = viewport.getBounds().intersection(items.getBounds());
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

	private void drawHighlight(Graphics2D graphics, Widget item, int inventoryQuantity, int equipmentQuantity)
	{
		Rectangle bounds = item.getBounds();
		if (visibility == HighlightVisibility.OFF)
		{
			drawQuantity(graphics, bounds, inventoryQuantity + equipmentQuantity);
			return;
		}

		if (inventoryQuantity > 0 && equipmentQuantity > 0)
		{
			int half = bounds.width / 2;
			drawPart(graphics, item, bounds, new Rectangle(bounds.x, bounds.y, half, bounds.height), inventoryColour);
			drawPart(graphics, item, bounds, new Rectangle(bounds.x + half, bounds.y, bounds.width - half, bounds.height),
				equipmentColour);
		}
		else
		{
			drawPart(graphics, item, bounds, bounds, inventoryQuantity > 0 ? inventoryColour : equipmentColour);
		}

		drawQuantity(graphics, bounds, inventoryQuantity + equipmentQuantity);
	}

	private void drawQuantity(Graphics2D graphics, Rectangle bounds, int quantity)
	{
		if (quantity > 1)
		{
			String text = String.valueOf(quantity);
			int x = bounds.x + bounds.width - metrics.stringWidth(text) - 1;
			int y = bounds.y + bounds.height - 2;
			graphics.setColor(Color.BLACK);
			graphics.drawString(text, x + 1, y + 1);
			graphics.setColor(Color.WHITE);
			graphics.drawString(text, x, y);
		}
	}

	private void drawPart(Graphics2D graphics, Widget item, Rectangle bounds, Rectangle area, Color colour)
	{
		if (style == HighlightStyle.OUTLINE)
		{
			Shape previousClip = graphics.getClip();
			graphics.clip(area);
			graphics.drawImage(itemManager.getItemOutline(item.getItemId(), item.getItemQuantity(),
				new Color(colour.getRGB())), bounds.x, bounds.y, null);
			graphics.setClip(previousClip);
		}
		else
		{
			drawBox(graphics, area, colour);
		}
	}

	private static void drawBox(Graphics2D graphics, Rectangle bounds, Color colour)
	{
		graphics.setColor(colour);
		graphics.fill(bounds);
		graphics.setColor(new Color(colour.getRGB()));
		graphics.draw(bounds);
	}
}

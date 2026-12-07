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

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.ScriptEvent;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.SpriteID;
import net.runelite.api.widgets.JavaScriptCallback;
import net.runelite.api.widgets.Widget;
import net.runelite.api.widgets.WidgetPositionMode;
import net.runelite.api.widgets.WidgetType;

@Singleton
class BankRecallButton
{
	// The slot is the header space reserved for the button. The highlight and icon are centred within it.
	private static final int SLOT_WIDTH = 20;
	private static final int HIGHLIGHT_WIDTH = 18;
	private static final int ICON_SIZE = 16;
	private static final int MAX_SEARCH_DEPTH = 4;
	private static final int INACTIVE_OPACITY = 150;
	private static final int HIGHLIGHT_COLOUR = 0xff981f;
	private static final int HIGHLIGHT_OPACITY = 140;
	// The highlight extends this far above and below the slot.
	private static final int HIGHLIGHT_TOP = 2;
	private static final int HIGHLIGHT_BOTTOM = 3;

	@Inject
	private Client client;

	private Widget button;
	private Widget highlight;
	private List<RecallOption> options = List.of();
	private Runnable onToggle;
	private Consumer<RecallOption> onOption;

	void show(boolean active, boolean available, String idleAction, List<RecallOption> options, Runnable onToggle,
		Consumer<RecallOption> onOption)
	{
		Widget title = client.getWidget(InterfaceID.Bankmain.TITLE);
		if (title == null || title.getParent() == null)
		{
			return;
		}

		this.options = options;
		this.onToggle = onToggle;
		this.onOption = onOption;
		Widget parent = title.getParent();
		if (!isAttached(parent, button) || !isAttached(parent, highlight))
		{
			highlight = parent.createChild(-1, WidgetType.RECTANGLE);
			highlight.setFilled(true);
			highlight.setTextColor(HIGHLIGHT_COLOUR);
			highlight.setOpacity(HIGHLIGHT_OPACITY);
			highlight.setOriginalWidth(HIGHLIGHT_WIDTH);
			highlight.setOriginalHeight(SLOT_WIDTH + HIGHLIGHT_TOP + HIGHLIGHT_BOTTOM);
			button = parent.createChild(-1, WidgetType.GRAPHIC);
			button.setSpriteId(SpriteID.Bankbuttons.RAID_SEND_TO_INVENTORY);
			button.setOriginalWidth(ICON_SIZE);
			button.setOriginalHeight(ICON_SIZE);
			button.setHasListener(true);
			button.setOnOpListener((JavaScriptCallback) this::onOp);
		}

		position(title, parent);
		style(active, available, idleAction);
	}

	private void position(Widget title, Widget parent)
	{
		int parentX = parent.getBounds().x;
		Widget close = findClose(client.getWidget(InterfaceID.Bankmain.FRAME), 0);
		int limit = close != null ? close.getBounds().x - parentX : title.getRelativeX() + title.getWidth();
		List<int[]> controls = new ArrayList<>();
		Widget root = client.getWidget(InterfaceID.Bankmain.UNIVERSE);
		if (root != null)
		{
			// With the close button known, wider widgets that span it are not neighbours.
			findControls(root, title, parentX, close != null ? limit : Integer.MAX_VALUE, controls, 0);
		}

		// The slot sits flush against the close button, so the button stays put however much room the header has. It only
		// moves left of a neighbouring control when the gap cannot hold the slot itself.
		for (int[] control = nearest(controls, limit); control != null; control = nearest(controls, limit))
		{
			if (limit - control[1] - SLOT_WIDTH >= 0)
			{
				break;
			}
			limit = control[0];
			controls.remove(control);
		}

		// The highlight is sized the same whether or not it is shown, so the button never moves when toggled.
		int slotRight = parent.getWidth() - limit;
		int slotTop = title.getRelativeY() + (title.getHeight() - SLOT_WIDTH) / 2;
		highlight.setXPositionMode(WidgetPositionMode.ABSOLUTE_RIGHT);
		highlight.setOriginalX(slotRight + (SLOT_WIDTH - HIGHLIGHT_WIDTH) / 2);
		highlight.setOriginalY(slotTop - HIGHLIGHT_TOP);
		highlight.revalidate();

		button.setXPositionMode(WidgetPositionMode.ABSOLUTE_RIGHT);
		button.setOriginalX(slotRight + (SLOT_WIDTH - ICON_SIZE) / 2);
		button.setOriginalY(slotTop + (SLOT_WIDTH - ICON_SIZE) / 2);
		button.revalidate();
	}

	private void style(boolean active, boolean available, String idleAction)
	{
		boolean clearable = options.contains(RecallOption.CLEAR);
		highlight.setHidden(!active);
		button.setOpacity(active || available ? 0 : INACTIVE_OPACITY);
		button.clearActions();
		button.setHasListener(active || available || clearable);
		if (active || available || clearable)
		{
			// With nothing to show, the primary action must be a no-op so that Clear Recall is never the left-click.
			button.setAction(0, active ? "Hide Recall" : available ? "Show Recall" : idleAction);
			for (RecallOption option : options)
			{
				button.setAction(option.ordinal() + 1, option.getLabel());
			}
		}
		button.setHidden(false);
	}

	private void onOp(ScriptEvent event)
	{
		int index = event.getOp() - 1;
		if (index == 0)
		{
			onToggle.run();
		}
		else if (index <= RecallOption.values().length)
		{
			RecallOption option = RecallOption.values()[index - 1];
			if (options.contains(option))
			{
				onOption.accept(option);
			}
		}
	}

	void hide()
	{
		if (button != null)
		{
			highlight.setHidden(true);
			highlight.revalidate();
			button.setHidden(true);
			button.revalidate();
			highlight = null;
			button = null;
		}
	}

	// Collects the left and right edges, relative to the parent, of header controls right of the title's middle.
	// A widget created this frame has no canvas position until the client lays it out, so siblings of the title are
	// measured from their relative layout, which is valid immediately and shares the title's coordinate space.
	// Other widgets are measured from their canvas bounds, and skipped while those are not yet valid.
	private void findControls(Widget widget, Widget title, int parentX, int ceiling, List<int[]> controls, int depth)
	{
		for (Widget child : getChildren(widget, true))
		{
			if (child == button || child == highlight || child.isHidden())
			{
				continue;
			}

			boolean sibling = child.getParentId() == title.getParentId();
			Rectangle header;
			Rectangle bounds;
			int offset;
			if (sibling)
			{
				header = new Rectangle(title.getRelativeX(), title.getRelativeY(), title.getWidth(), title.getHeight());
				bounds = new Rectangle(child.getRelativeX(), child.getRelativeY(), child.getWidth(), child.getHeight());
				offset = 0;
			}
			else
			{
				header = title.getBounds();
				bounds = child.getBounds();
				offset = parentX;
				if (bounds.x < 0 || bounds.y < 0)
				{
					continue;
				}
			}

			if (bounds.y >= header.y + header.height || bounds.y + bounds.height <= header.y)
			{
				continue;
			}

			if (bounds.width > 0 && bounds.x >= header.x + header.width / 2 && bounds.x + bounds.width - offset <= ceiling
				&& isControl(child))
			{
				controls.add(new int[]{bounds.x - offset, bounds.x + bounds.width - offset});
			}
			if (depth < MAX_SEARCH_DEPTH)
			{
				findControls(child, title, parentX, ceiling, controls, depth + 1);
			}
		}
	}

	private static int[] nearest(List<int[]> controls, int limit)
	{
		int[] nearest = null;
		for (int[] control : controls)
		{
			if (control[0] < limit && (nearest == null || control[1] > nearest[1]))
			{
				nearest = control;
			}
		}
		return nearest;
	}

	private static boolean isControl(Widget widget)
	{
		String[] actions = widget.getActions();
		return widget.hasListener() || actions != null && Arrays.stream(actions).anyMatch(Objects::nonNull);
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

		for (Widget child : getChildren(widget, true))
		{
			Widget close = findClose(child, depth + 1);
			if (close != null)
			{
				return close;
			}
		}
		return null;
	}

	private static List<Widget> getChildren(Widget widget, boolean includeNested)
	{
		List<Widget> children = new ArrayList<>();
		for (Widget[] group : new Widget[][]{widget.getStaticChildren(), widget.getDynamicChildren(),
			includeNested ? widget.getNestedChildren() : null})
		{
			if (group != null)
			{
				for (Widget child : group)
				{
					if (child != null)
					{
						children.add(child);
					}
				}
			}
		}
		return children;
	}

	private boolean isAttached(Widget parent, Widget widget)
	{
		Widget[] children = parent.getDynamicChildren();
		return widget != null && children != null && Arrays.asList(children).contains(widget);
	}
}

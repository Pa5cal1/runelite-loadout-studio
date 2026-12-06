/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import java.awt.*;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import net.runelite.client.ui.FontManager;
import net.runelite.client.util.AsyncBufferedImage;

/** Counts are an overlay inside the cell, not a second layout row above its icon. */
final class LoadoutSlotButton extends JButton
{
	@Override
	public javax.swing.JToolTip createToolTip()
	{
		javax.swing.JToolTip tip = new SlotTooltip();
		tip.setComponent(this);
		tip.putClientProperty("html.disable", true);
		return StudioTheme.tooltip(tip);
	}

	private static final class SlotTooltip extends javax.swing.JToolTip
	{
		@Override
		public Dimension getPreferredSize()
		{
			String text = getTipText();
			if (text == null || !text.contains("\n"))
				return super.getPreferredSize();
			FontMetrics metrics = getFontMetrics(getFont());
			Insets insets = getInsets();
			int width = 0;
			String[] lines = text.split("\n");
			for (String line : lines)
				width = Math.max(width, metrics.stringWidth(line));
			return new Dimension(width + insets.left + insets.right,
					lines.length * metrics.getHeight() + insets.top + insets.bottom);
		}

		@Override
		protected void paintComponent(Graphics graphics)
		{
			String text = getTipText();
			if (text == null || !text.contains("\n"))
			{
				super.paintComponent(graphics);
				return;
			}
			graphics.setColor(getBackground());
			graphics.fillRect(0, 0, getWidth(), getHeight());
			graphics.setColor(getForeground());
			graphics.setFont(getFont());
			FontMetrics metrics = graphics.getFontMetrics();
			Insets insets = getInsets();
			int y = insets.top + metrics.getAscent();
			for (String line : text.split("\n"))
			{
				graphics.drawString(line, insets.left, y);
				y += metrics.getHeight();
			}
		}
	}
	private String amount = "";
	private boolean fuzzy;
	void fuzzy(boolean value)
	{
		fuzzy = value;
		putClientProperty("fuzzy", value);
		repaint();
	}
	java.util.function.Function<Boolean, javax.swing.JPopupMenu> menuFactory;
	@Override
	protected void processMouseEvent(java.awt.event.MouseEvent event)
	{
		if (menuFactory != null && (event.isPopupTrigger() || javax.swing.SwingUtilities.isRightMouseButton(event)))
			setComponentPopupMenu(menuFactory.apply(event.isShiftDown()));
		super.processMouseEvent(event);
	}

	LoadoutSlotButton(String text)
	{
		super(text);
		putClientProperty("html.disable", true);
	}

	/** RuneLite sprites arrive asynchronously; its helper repaints this cell on completion. */
	void itemIcon(Icon icon)
	{
		if (icon instanceof ImageIcon && ((ImageIcon) icon).getImage() instanceof AsyncBufferedImage)
			((AsyncBufferedImage) ((ImageIcon) icon).getImage()).addTo(this);
		else
			setIcon(icon);
	}

	void amount(String value)
	{
		amount = value;
		repaint();
	}

	@Override
	protected void paintComponent(Graphics graphics)
	{
		super.paintComponent(graphics);
		if (amount.isEmpty() && !fuzzy)
			return;
		Graphics2D g = (Graphics2D) graphics.create();
		g.setClip(0, 0, getWidth(), getHeight());
		g.setFont(amount.equals("∞") ? new Font(Font.SANS_SERIF, Font.BOLD, 12) : FontManager.getRunescapeSmallFont());
		int baseline = Math.min(getHeight() - 2, g.getFontMetrics().getAscent() + 1);
		if (fuzzy)
		{
			g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
			int x = Math.max(2, getWidth() - 11);
			g.setColor(Color.BLACK);
			g.drawString("*", x + 1, 13);
			g.setColor(Color.YELLOW);
			g.drawString("*", x, 12);
			g.setFont(FontManager.getRunescapeSmallFont());
		}
		g.setColor(Color.BLACK);
		g.drawString(amount, 3, baseline + 1);
		g.setColor(Color.YELLOW);
		g.drawString(amount, 2, baseline);
		g.dispose();
	}
}

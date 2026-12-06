/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;
import java.awt.Dimension;
import javax.swing.JTextArea;
final class GrowingNotesArea extends JTextArea
{
	GrowingNotesArea()
	{
		super(10, 0);
		setLineWrap(true);
		setWrapStyleWord(true);
		setSize(176, 200);
	}

	@Override
	public Dimension getPreferredSize()
	{
		Dimension size = super.getPreferredSize();
		return new Dimension(176, Math.max(200, size.height));
	}
}

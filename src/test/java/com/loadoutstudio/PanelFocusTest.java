/* SPDX-License-Identifier: BSD-2-Clause
 * Copyright (c) 2026, Pa5cal1
 */
package com.loadoutstudio;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import org.junit.Test;

public class PanelFocusTest
{
	private static final class FocusedEditor extends JTextArea
	{
		@Override
		public boolean isFocusOwner()
		{
			return true;
		}
	}

	@Test
	public void findsTheEditorWithinNestedSidebarContainers() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			JPanel sidebar = new JPanel(), nested = new JPanel();
			FocusedEditor editor = new FocusedEditor();
			nested.add(editor);
			sidebar.add(nested);
			assertSame(editor, StudioPanel.focusOwnerIn(sidebar));
		});
	}

	@Test
	public void ignoresFocusOutsideTheSuppliedPluginRoots() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			JPanel sidebar = new JPanel(), unrelated = new JPanel();
			unrelated.add(new FocusedEditor());
			assertNull(StudioPanel.focusOwnerIn(sidebar));
			assertNull(StudioPanel.focusOwnerIn());
		});
	}
}

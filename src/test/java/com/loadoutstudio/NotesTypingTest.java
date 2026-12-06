/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;
import static org.junit.Assert.*;

import javax.swing.SwingUtilities;
import org.junit.Test;
public class NotesTypingTest
{
	private static void type(GrowingNotesArea area, char c)
	{
		// DefaultEditorKit's key-typed action inserts typed text through replaceSelection.
		area.replaceSelection(String.valueOf(c));
	}

	@Test
	public void typedCharactersFollowTheCaret() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			GrowingNotesArea area = new GrowingNotesArea();
			type(area, 'a');
			type(area, 'b');
			type(area, 'c');
			assertEquals("abc", area.getText());
			assertEquals(3, area.getCaretPosition());
		});
	}
}

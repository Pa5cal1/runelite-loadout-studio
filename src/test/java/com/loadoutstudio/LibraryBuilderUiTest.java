/* SPDX-License-Identifier: BSD-2-Clause */
package com.loadoutstudio;

import static org.junit.Assert.*;

import java.awt.Component;
import java.awt.EventQueue;
import java.awt.Toolkit;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.util.Map;
import java.util.function.BiConsumer;
import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import net.runelite.http.api.RuneLiteAPI;
import org.junit.Test;

public class LibraryBuilderUiTest
{
	static class Host extends RecoveryAndImportPanelTest.Host
	{
		int gearRequests;
		int bankRegistrations;

		@Override
		public String read(String scope)
		{
			return saved;
		}

		@Override
		public void requestGear()
		{
			gearRequests++;
		}

		@Override
		public void observeBank(BiConsumer<Map<Integer, Integer>, Map<Integer, Integer>> observer)
		{
			if (observer != null)
				bankRegistrations++;
		}
	}

	private static Component find(StudioPanel panel, String name)
	{
		return OwnedGearPanelTest.find(panel, name);
	}

	private static void click(StudioPanel panel, String name)
	{
		AbstractButton button = (AbstractButton) find(panel, name);
		assertNotNull(name, button);
		button.doClick();
	}

	private static JTextArea notes(StudioPanel panel)
	{
		return (JTextArea) find(panel, "loadoutNotes");
	}

	private static SetupLibrary stored(Host host)
	{
		return SetupLibrary.read(host.saved, RuneLiteAPI.GSON);
	}

	private static String recovery(String name, String editingId)
	{
		return DraftRecovery.encode(SetupCodec.blank(name), editingId, null, false, BankLayouts.Mode.PRESET, false,
				false, RuneLiteAPI.GSON);
	}

	@Test
	public void duplicateSectionNamesKeepTheChosenSection() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			SetupLibrary library = new SetupLibrary();
			SetupLibrary.Section first = new SetupLibrary.Section("Raids"), second = new SetupLibrary.Section("Raids");
			library.sections.add(first);
			library.sections.add(second);
			SetupLibrary.Entry entry = new SetupLibrary.Entry(SetupCodec.blank("Theatre"));
			entry.section = second.id;
			library.setups.add(entry);
			host.saved = library.serialize(RuneLiteAPI.GSON);
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			panel.openSaved(entry.id);
			notes(panel).setText("Changed");
			assertTrue(panel.autoSaveNow());
			assertEquals(second.id, stored(host).find(entry.id).section);
			panel.dispose();
		});
	}

	@Test
	public void comparisonPickerKeepsTheChosenSetupWhenNamesMatch() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			SetupLibrary library = new SetupLibrary();
			SetupLibrary.Entry current = new SetupLibrary.Entry(SetupCodec.blank("Current"));
			library.setups.add(current);
			library.setups.add(new SetupLibrary.Entry(SetupCodec.blank("Same")));
			library.setups.add(new SetupLibrary.Entry(SetupCodec.blank("Same")));
			host.saved = library.serialize(RuneLiteAPI.GSON);
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			panel.openSaved(current.id);
			click(panel, "compareBuilderSetup");
			JComboBox<?> targets = (JComboBox<?>) find(panel, "comparisonTarget");
			targets.setSelectedIndex(1);
			assertEquals(1, targets.getSelectedIndex());
			panel.dispose();
		});
	}

	@Test
	public void autosaveKeepsTheNameCaret() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			SetupLibrary library = new SetupLibrary();
			SetupLibrary.Entry entry = new SetupLibrary.Entry(SetupCodec.blank("Raids"));
			library.setups.add(entry);
			host.saved = library.serialize(RuneLiteAPI.GSON);
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			panel.openSaved(entry.id);
			JTextField name = (JTextField) find(panel, "setupName");
			name.setCaretPosition(2);
			name.replaceSelection("X");
			assertTrue(panel.autoSaveNow());
			assertEquals("RaXids", name.getText());
			assertEquals(3, name.getCaretPosition());
			assertEquals("RaXids", SetupCodec.name(stored(host).find(entry.id).portable));
			panel.dispose();
		});
	}

	@Test
	public void libraryFavoriteUpdatesTheBuilderToggle() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			SetupLibrary library = new SetupLibrary();
			SetupLibrary.Entry entry = new SetupLibrary.Entry(SetupCodec.blank("Vorkath"));
			library.setups.add(entry);
			host.saved = library.serialize(RuneLiteAPI.GSON);
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			panel.openSaved(entry.id);
			click(panel, "libraryFavorite:" + entry.id);
			assertEquals(Boolean.TRUE, ((JButton) find(panel, "setupToggle:favorite")).getClientProperty("selected"));
			click(panel, "libraryFavorite:" + entry.id);
			assertEquals(Boolean.FALSE, ((JButton) find(panel, "setupToggle:favorite")).getClientProperty("selected"));
			panel.dispose();
		});
	}

	@Test
	public void emptyStatesDistinguishArchivedLibrariesAndStorageErrors() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			SetupLibrary library = new SetupLibrary();
			SetupLibrary.Section raids = new SetupLibrary.Section("Raids");
			library.sections.add(raids);
			SetupLibrary.Entry entry = new SetupLibrary.Entry(SetupCodec.blank("Old"));
			entry.archived = true;
			library.setups.add(entry);
			host.saved = library.serialize(RuneLiteAPI.GSON);
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			assertNull(find(panel, "Start a loadout"));
			click(panel, "Show archived");
			assertNotNull(find(panel, "libraryOpen:" + entry.id));
			assertNotNull(find(panel, "libraryGroup:"));
			assertNull(find(panel, "libraryGroup:" + raids.id));
			panel.dispose();

			host.saved = "{not a library";
			StudioPanel broken = new StudioPanel(host, RuneLiteAPI.GSON);
			assertNull(find(broken, "Start a loadout"));
			broken.dispose();

			host.saved = null;
			StudioPanel empty = new StudioPanel(host, RuneLiteAPI.GSON);
			assertNotNull(find(empty, "Start a loadout"));
			empty.dispose();
		});
	}

	@Test
	public void removingASectionNeedsConfirmationAndNamesTheMovedSetups() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			SetupLibrary library = new SetupLibrary();
			SetupLibrary.Section raids = new SetupLibrary.Section("Raids");
			library.sections.add(raids);
			for (String name : new String[]{"One", "Two"})
			{
				SetupLibrary.Entry entry = new SetupLibrary.Entry(SetupCodec.blank(name));
				entry.section = raids.id;
				library.setups.add(entry);
			}
			host.saved = library.serialize(RuneLiteAPI.GSON);
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			String prompt = panel.removeSectionPrompt(raids.id);
			assertTrue(prompt, prompt.contains("2 setups") && prompt.contains("Unfiled"));
			String owner = host.recoveryOwner();
			assertFalse(panel.removeSection(raids.id, host.scope, owner, false));
			assertEquals(1, stored(host).sections.size());
			assertTrue(panel.removeSection(raids.id, host.scope, owner, true));
			assertTrue(stored(host).sections.isEmpty());
			assertTrue(stored(host).setups.stream().allMatch(e -> e.section == null));
			panel.dispose();
		});
	}

	@Test
	public void doubleClickOnARowActionDoesNotReachTheNextRow() throws Exception
	{
		Host host = new Host();
		SetupLibrary library = new SetupLibrary();
		SetupLibrary.Entry first = new SetupLibrary.Entry(SetupCodec.blank("Alpha"));
		SetupLibrary.Entry second = new SetupLibrary.Entry(SetupCodec.blank("Bravo"));
		library.setups.add(first);
		library.setups.add(second);
		host.saved = library.serialize(RuneLiteAPI.GSON);
		StudioPanel[] panel = new StudioPanel[1];
		JButton[] next = new JButton[1];
		SwingUtilities.invokeAndWait(() ->
		{
			panel[0] = new StudioPanel(host, RuneLiteAPI.GSON);
			click(panel[0], "libraryArchive:" + first.id);
			next[0] = (JButton) find(panel[0], "libraryArchive:" + second.id);
			next[0].setSize(28, 30);
		});
		press(next[0], 2);
		SwingUtilities.invokeAndWait(() -> assertFalse(stored(host).find(second.id).archived));
		press(next[0], 1);
		SwingUtilities.invokeAndWait(() ->
		{
			assertTrue(stored(host).find(second.id).archived);
			panel[0].dispose();
		});
	}

	private static void press(JButton button, int clicks) throws Exception
	{
		EventQueue queue = Toolkit.getDefaultToolkit().getSystemEventQueue();
		long when = System.currentTimeMillis();
		queue.postEvent(new MouseEvent(button, MouseEvent.MOUSE_PRESSED, when, InputEvent.BUTTON1_DOWN_MASK, 5, 5,
				clicks, false, MouseEvent.BUTTON1));
		queue.postEvent(new MouseEvent(button, MouseEvent.MOUSE_RELEASED, when, 0, 5, 5, clicks, false,
				MouseEvent.BUTTON1));
		SwingUtilities.invokeAndWait(() ->
		{
		});
	}

	@Test
	public void deletingAnArchivedSetupClearsItsRecoveryWhileAnotherSetupIsOpen() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			SetupLibrary library = new SetupLibrary();
			SetupLibrary.Entry archived = new SetupLibrary.Entry(SetupCodec.blank("Gone"));
			archived.archived = true;
			SetupLibrary.Entry open = new SetupLibrary.Entry(SetupCodec.blank("Open"));
			library.setups.add(archived);
			library.setups.add(open);
			host.saved = library.serialize(RuneLiteAPI.GSON);
			host.recovery.put(host.recoveryOwner(), recovery("Gone", archived.id));
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			panel.openSaved(open.id);
			assertTrue(panel.deleteArchived(archived.id, true));
			assertNull(host.recovery.get(host.recoveryOwner()));
			assertNull(find(panel, "restoreDraft"));
			panel.dispose();
		});
	}

	@Test
	public void nameAndNotesStopAtTheirSavedLimits() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			panel.newDraft(SetupCodec.blank("Limits"));
			JTextField name = (JTextField) find(panel, "setupName");
			name.setCaretPosition(name.getText().length());
			name.replaceSelection("x".repeat(60));
			assertEquals(50, name.getText().length());
			JTextArea notes = notes(panel);
			notes.replaceSelection("n".repeat(10_050));
			assertEquals(10_000, notes.getText().length());
			assertTrue(panel.autoSaveNow());
			assertEquals(50, SetupCodec.name(stored(host).setups.get(0).portable).length());
			panel.dispose();
		});
	}

	@Test
	public void editsKeepTheVisibleExportPreviewCurrent() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			panel.newDraft(SetupCodec.blank("Export me"));
			JTextArea notes = notes(panel);
			click(panel, "setupExport");
			JTextArea code = (JTextArea) find(panel, "exportCode");
			assertFalse(code.getText().isEmpty());
			notes.setText("Fresh export note");
			assertFalse(code.getText().isEmpty());
			assertTrue(find(panel, "Copy code").isEnabled());
			panel.preferencesChanged();
			assertFalse(code.getText().isEmpty());
			click(panel, "nav:Builder");
			notes.setText("Hidden export");
			assertEquals("", code.getText());
			assertFalse(find(panel, "Copy code").isEnabled());
			panel.dispose();
		});
	}

	@Test
	public void dialogsIgnoreAnswersAfterTheProfileChanged() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			SetupLibrary library = new SetupLibrary();
			SetupLibrary.Section raids = new SetupLibrary.Section("Raids");
			library.sections.add(raids);
			host.saved = library.serialize(RuneLiteAPI.GSON);
			String firstOwner = host.recoveryOwner();
			host.recovery.put(firstOwner, recovery("First", null));
			host.profile = "two";
			String secondOwner = host.recoveryOwner();
			host.recovery.put(secondOwner, recovery("Second", null));
			host.profile = "one";
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			String scope = host.scope;
			host.profile = "two";
			panel.reloadScope();
			assertFalse(panel.discardRecovery(scope, firstOwner, true));
			assertNotNull(host.recovery.get(secondOwner));
			assertFalse(panel.addSection("Added", scope, firstOwner));
			assertFalse(panel.renameSection(raids.id, "Renamed", scope, firstOwner));
			assertFalse(panel.removeSection(raids.id, scope, firstOwner, true));
			assertEquals(1, stored(host).sections.size());
			assertEquals("Raids", stored(host).sections.get(0).name);
			assertTrue(panel.discardRecovery(scope, secondOwner, true));
			assertNull(host.recovery.get(secondOwner));
			assertTrue(panel.renameSection(raids.id, "Renamed", scope, secondOwner));
			assertEquals("Renamed", stored(host).sections.get(0).name);
			panel.dispose();
		});
	}

	@Test
	public void restoringALibraryBackupRepublishesGearAndBank() throws Exception
	{
		SwingUtilities.invokeAndWait(() ->
		{
			Host host = new Host();
			StudioPanel panel = new StudioPanel(host, RuneLiteAPI.GSON);
			int requests = host.gearRequests, registrations = host.bankRegistrations;
			SetupLibrary backup = new SetupLibrary();
			backup.setups.add(new SetupLibrary.Entry(SetupCodec.blank("Restored")));
			panel.restoreLibraryBackup(backup);
			assertEquals(1, stored(host).setups.size());
			assertTrue(host.gearRequests > requests);
			assertTrue(host.bankRegistrations > registrations);
			panel.dispose();
		});
	}
}

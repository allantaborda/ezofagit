/*
 * EzofaGit - Git client with a Java Swing interface
 * Copyright (C) 2026 Allan Taborda dos Santos
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the GNU General
 * Public License as published by the Free Software Foundation, version 3 of the License.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the
 * implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program. If not, see
 * <https://www.gnu.org/licenses/>.
 */
package com.allantaborda.ezofagit.presentation;

import com.allantaborda.ezofagit.business.Branch;
import com.allantaborda.ezofagit.business.ChangedFile;
import com.allantaborda.ezofagit.business.ChangedFile.State;
import com.allantaborda.ezofagit.business.GitTools;
import com.allantaborda.ezofagit.business.Settings;
import com.allantaborda.ezofagit.business.Texts;
import java.awt.BorderLayout;
import java.awt.Component;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;

/** Dialogs for choosing from a list, typing a name and confirming operations that lose data. */
final class Dialogs {

    /** Number of files mentioned by name, so that the dialog fits on the screen. */
    private static final int MAX_NAMES = 10;

    private Dialogs() {
    }

    /**
     * Opens a list of options and waits for the choice. {@code suggested} is already selected, if it is in the
     * list, and {@code label} defines how each option is shown. {@code filterText} is the text in which the
     * filter below the list searches; with null, there is no filter.
     *
     * @return the chosen option or null if the user cancels or closes the dialog
     */
    static <T> T choose(Component parent, String title, String text, List<T> options, T suggested,
            Function<? super T, String> label, Function<? super T, String> filterText) {
        DefaultListModel<T> model = new DefaultListModel<>();
        model.addAll(options);
        JList<T> list = new JList<>(model);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> source, Object value, int index,
                    boolean selected, boolean focused) {
                String optionText = label.apply(model.get(index));
                return super.getListCellRendererComponent(source, optionText, index, selected, focused);
            }
        });
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setVisibleRowCount(12);

        // With no option selected, there is nothing to confirm.
        JButton ok = new JButton(Texts.get("button.ok"));
        ok.setEnabled(false);
        list.addListSelectionListener(e -> ok.setEnabled(!list.isSelectionEmpty()));
        list.setSelectedValue(suggested, true);

        JPanel content = new JPanel(new BorderLayout());
        content.add(new JScrollPane(list), BorderLayout.CENTER);
        if (filterText != null) {
            JTextField filterField = new JTextField();
            ListFilter.onTextChange(filterField, () -> {
                T selected = list.getSelectedValue();
                model.clear();
                model.addAll(ListFilter.apply(options, filterField, filterText));
                list.setSelectedValue(selected, true); // Keeps the selection if it is still in the list.
            });
            content.add(ListFilter.createPanel(new JLabel(Texts.get("label.filter")), filterField),
                    BorderLayout.SOUTH);
        }
        return showOkCancel(parent, title, text, content, list, ok) ? list.getSelectedValue() : null;
    }

    /** Asks for a one-line text, such as a name; returns null if the user cancels or closes the dialog. */
    static String askForText(Component parent, String title, String text) {
        return askForText(parent, title, text, "");
    }

    /** Starts with the current text in the field and only accepts a different one. */
    static String askForText(Component parent, String title, String text, String current) {
        JTextField field = new JTextField(current, 40);
        field.selectAll();
        JButton ok = new JButton(Texts.get("button.ok"));
        ok.setEnabled(false);
        ListFilter.onTextChange(field,
                () -> ok.setEnabled(!field.getText().isBlank() && !field.getText().trim().equals(current)));
        return showOkCancel(parent, title, text, field, field, ok) ? field.getText().trim() : null;
    }

    /** {@code inside} tells whether the folder already belongs to another repository. */
    static boolean confirmRepositoryCreation(Component parent, Path folder, boolean inside) {
        String text = Texts.get("dialog.create_repository.text", folder);
        if (inside) {
            text += "\n\n" + Texts.get("dialog.create_repository.inside");
        }
        return confirm(parent, "button.create_repository", text, "button.create_repository", "button.cancel");
    }

    /** {@code lostCommits} is the number of commits that exist only in the branch. */
    static boolean confirmDeletion(Component parent, Branch branch, int lostCommits) {
        String text = Texts.get(branch.isRemote() ? "dialog.delete_branch.remote" : "dialog.delete_branch.text",
                branch.getName());
        if (lostCommits > 0) {
            text += "\n\n" + Texts.get("dialog.delete_branch.loss", lostCommits);
        }
        return confirm(parent, "button.delete_branch", text, "button.delete", "button.cancel");
    }

    static boolean confirmStashDeletion(Component parent, String description) {
        return confirm(parent, "button.stash", Texts.get("dialog.delete_stash.text", description),
                "button.delete", "button.cancel");
    }

    static boolean confirmProtection(Component parent, String branch) {
        String text = Settings.getCurrent().isCreateHooks()
                ? "dialog.protect.text_with_hooks" : "dialog.protect.text";
        return confirm(parent, "button.protect", Texts.get(text, branch, GitTools.getTerminalName()),
                "button.protect", "button.cancel");
    }

    static boolean confirmUnprotection(Component parent, String branch) {
        return confirm(parent, "button.unprotect", Texts.get("dialog.unprotect.text", branch),
                "button.unprotect", "button.cancel");
    }

    static boolean confirmMergeAbort(Component parent, String current) {
        // "Cancel" would be ambiguous here, so the other button is called Go Back.
        return confirm(parent, "button.abort_merge", Texts.get("dialog.abort_merge.text", current),
                "button.abort_merge", "button.go_back");
    }

    static boolean confirmRebaseAbort(Component parent) {
        return confirm(parent, "button.abort_rebase", Texts.get("dialog.abort_rebase.text"),
                "button.abort_rebase", "button.go_back");
    }

    static boolean confirmDiscard(Component parent, List<ChangedFile> files) {
        int newFiles = count(files, State.NEW);
        int deletedFiles = count(files, State.DELETED);
        int modifiedFiles = files.size() - newFiles - deletedFiles;

        StringBuilder text = new StringBuilder(Texts.get("dialog.discard.text")).append("\n");
        text.append(listNames(files)).append("\n");
        if (modifiedFiles > 0) {
            text.append("\n").append(Texts.get("dialog.discard.modified", modifiedFiles));
        }
        if (deletedFiles > 0) {
            text.append("\n").append(Texts.get("dialog.discard.deleted", deletedFiles));
        }
        if (newFiles > 0) {
            text.append("\n").append(Texts.get("dialog.discard.new", newFiles));
        }
        return confirm(parent, "button.discard", text.toString(), "button.confirm_discard", "button.cancel");
    }

    static boolean confirmConflictMarkers(Component parent, List<ChangedFile> withMarkers) {
        String text = Texts.get("dialog.markers.text") + "\n" + listNames(withMarkers) + "\n\n"
                + Texts.get("dialog.markers.consequence");
        return confirm(parent, "dialog.markers.title", text, "button.move_anyway", "button.cancel");
    }

    /** One name per line, up to the limit. */
    private static String listNames(List<ChangedFile> files) {
        StringBuilder names = new StringBuilder();
        for (ChangedFile file : files.subList(0, Math.min(files.size(), MAX_NAMES))) {
            names.append("\n    ").append(file.getPath());
        }
        if (files.size() > MAX_NAMES) {
            names.append("\n    ")
                    .append(Texts.get("dialog.more_files", files.size() - MAX_NAMES));
        }
        return names.toString();
    }

    private static int count(List<ChangedFile> files, State state) {
        return (int) files.stream().filter(file -> file.getState() == state).count();
    }

    /**
     * The title and the buttons are text keys. The button that gives up is the default one, so that an
     * accidental Enter does not confirm.
     */
    private static boolean confirm(Component parent, String title, String text, String action,
            String dismiss) {
        Object[] buttons = {Texts.get(action), Texts.get(dismiss)};
        return JOptionPane.showOptionDialog(parent, text, Texts.get(title),
                JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE, null, buttons, buttons[1]) == 0;
    }

    /**
     * Shows the dialog with the OK and Cancel buttons and the initial focus on {@code focus}. {@code text} can
     * be null.
     */
    static boolean showOkCancel(Component parent, String title, String text, JComponent center,
            JComponent focus, JButton ok) {
        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.add(new JLabel(text), BorderLayout.NORTH);
        content.add(center, BorderLayout.CENTER);

        JButton cancelButton = new JButton(Texts.get("button.cancel"));
        JOptionPane pane = new JOptionPane(content, JOptionPane.PLAIN_MESSAGE, JOptionPane.DEFAULT_OPTION,
                null, new Object[] {ok, cancelButton}, ok) {
            @Override
            public void selectInitialValue() {
                super.selectInitialValue(); // Makes OK the button triggered by Enter.
                focus.requestFocusInWindow();
            }
        };
        ok.addActionListener(e -> pane.setValue(ok));
        cancelButton.addActionListener(e -> pane.setValue(cancelButton));

        pane.createDialog(parent, title).setVisible(true);
        return pane.getValue() == ok;
    }
}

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

import com.allantaborda.ezofagit.business.Stash;
import com.allantaborda.ezofagit.business.Texts;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Vector;
import java.util.function.BiConsumer;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;

/** Dialog for saving the current changes or choosing one of the stashes to restore or delete. */
final class StashDialog extends JDialog {

    enum Action {
        SAVE, RESTORE, DELETE
    }

    private static final int GAP = 8;

    private final JTextField descriptionField = new JTextField(30);
    private final JList<Stash> list;
    private Action action;

    private StashDialog(Frame parent, List<Stash> stashes, boolean hasChanges,
            BiConsumer<StashDialog, Stash> onView) {
        super(parent, Texts.get("button.stash"), true);
        list = new JList<>(new Vector<>(stashes));
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setVisibleRowCount(10);
        list.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> source, Object value, int index,
                    boolean selected, boolean focused) {
                Stash stash = (Stash) value;
                return super.getListCellRendererComponent(source, stash.getDate() + "  " + stash.getDescription(),
                        index, selected, focused);
            }
        });

        JButton saveButton = createButton("button.save_stash", Action.SAVE);
        saveButton.setEnabled(hasChanges);
        descriptionField.setEnabled(hasChanges);
        JButton viewButton = new JButton(Texts.get("button.view_stash"));
        viewButton.addActionListener(e -> onView.accept(this, list.getSelectedValue()));
        MainWindow.onDoubleClick(list, stash -> onView.accept(this, stash));
        JButton restoreButton = createButton("button.restore_stash", Action.RESTORE);
        JButton deleteButton = createButton("button.delete", Action.DELETE);
        list.addListSelectionListener(e -> {
            viewButton.setEnabled(!list.isSelectionEmpty());
            restoreButton.setEnabled(!list.isSelectionEmpty());
            deleteButton.setEnabled(!list.isSelectionEmpty());
        });
        viewButton.setEnabled(false);
        restoreButton.setEnabled(false);
        deleteButton.setEnabled(false);
        list.setSelectedIndex(0); // Does nothing if the list is empty.
        JButton closeButton = new JButton(Texts.get("button.close"));
        closeButton.addActionListener(e -> dispose());

        JPanel savePanel = new JPanel(new BorderLayout(GAP, GAP / 2));
        savePanel.add(createLabel("dialog.stash.description", descriptionField), BorderLayout.NORTH);
        savePanel.add(descriptionField, BorderLayout.CENTER);
        savePanel.add(saveButton, BorderLayout.EAST);

        JScrollPane scroll = new JScrollPane(list);
        scroll.setPreferredSize(new Dimension(520, scroll.getPreferredSize().height));
        JPanel listPanel = new JPanel(new BorderLayout(0, GAP / 2));
        listPanel.add(createLabel("dialog.stash.list", list), BorderLayout.NORTH);
        listPanel.add(scroll, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, GAP, 0));
        buttons.add(viewButton);
        buttons.add(restoreButton);
        buttons.add(deleteButton);
        buttons.add(closeButton);

        JPanel content = new JPanel(new BorderLayout(0, GAP * 2));
        content.setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
        content.add(savePanel, BorderLayout.NORTH);
        content.add(listPanel, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);
        setContentPane(content);

        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        pack();
        setLocationRelativeTo(parent);
    }

    /**
     * Opens the dialog and waits for the user. {@link #getAction()} then tells what was chosen. {@code onView} is
     * called, with the dialog still open, when the user wants to see the contents of a stash.
     */
    static StashDialog open(Frame parent, List<Stash> stashes, boolean hasChanges,
            BiConsumer<StashDialog, Stash> onView) {
        StashDialog dialog = new StashDialog(parent, stashes, hasChanges, onView);
        dialog.setVisible(true);
        return dialog;
    }

    /** Returns null if the user closed the dialog without choosing anything. */
    Action getAction() {
        return action;
    }

    Stash getSelected() {
        return list.getSelectedValue();
    }

    String getDescription() {
        return descriptionField.getText();
    }

    private JButton createButton(String key, Action chosen) {
        JButton button = new JButton(Texts.get(key));
        button.addActionListener(e -> {
            action = chosen;
            dispose();
        });
        return button;
    }

    private static JLabel createLabel(String key, JComponent target) {
        JLabel label = new JLabel(Texts.get(key));
        label.setLabelFor(target);
        return label;
    }
}

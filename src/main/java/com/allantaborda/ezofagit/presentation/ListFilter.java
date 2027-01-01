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

import java.awt.BorderLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.JTextComponent;

/** Text field that reduces a list to the items containing what was typed. */
final class ListFilter {

    private static final int GAP = 8;

    private ListFilter() {
    }

    /** Returns the items that contain the text of the field, ignoring case. */
    static <T> List<T> apply(List<T> items, JTextField field, Function<? super T, String> text) {
        String searched = field.getText().trim().toLowerCase(Locale.ROOT);
        List<T> found = new ArrayList<>(items);
        found.removeIf(item -> !text.apply(item).toLowerCase(Locale.ROOT).contains(searched));
        return found;
    }

    /** Panel with the label and the field, to be placed below the list. */
    static JComponent createPanel(JLabel label, JTextField field) {
        label.setLabelFor(field);
        JPanel panel = new JPanel(new BorderLayout(GAP, 0));
        panel.setBorder(BorderFactory.createEmptyBorder(GAP / 2, GAP / 2, 0, 0));
        panel.add(label, BorderLayout.WEST);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    static void onTextChange(JTextComponent field, Runnable action) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                action.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                action.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                // Only happens in fields with formatting.
            }
        });
    }
}

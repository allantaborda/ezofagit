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

import com.allantaborda.ezofagit.business.Texts;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Window;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextPane;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultStyledDocument;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;

/** Shows the text of a git diff, with added lines in green and removed lines in red. */
class DifferencesWindow extends ReadOnlyWindow {

    /** Above this, the Swing text component becomes too slow. */
    private static final int MAX_LINES = 10_000;

    private static final AttributeSet NORMAL = style(Color.BLACK, false);
    private static final AttributeSet ADDED = style(new Color(0, 110, 0), false);
    private static final AttributeSet REMOVED = style(new Color(180, 0, 0), false);
    private static final AttributeSet HUNK = style(new Color(0, 80, 170), false);
    private static final AttributeSet HEADER = style(Color.DARK_GRAY, true);

    DifferencesWindow(Window parent, String title, String diff) {
        super(parent, title, createText(diff));
    }

    private static JScrollPane createText(String diff) {
        JTextPane text = new JTextPane();
        text.setEditable(false);
        text.setBackground(Color.WHITE);
        text.setDocument(createDocument(diff));
        text.setCaretPosition(0);

        // Inside a panel, the text keeps the width of the lines instead of wrapping them.
        JPanel noWrapPanel = new JPanel(new BorderLayout());
        noWrapPanel.add(text, BorderLayout.CENTER);
        JScrollPane scroll = new JScrollPane(noWrapPanel);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.getHorizontalScrollBar().setUnitIncrement(16);
        return scroll;
    }

    private static DefaultStyledDocument createDocument(String diff) {
        String[] lines = diff.split("\r?\n");
        DefaultStyledDocument document = new DefaultStyledDocument();
        try {
            // Number of + and - columns at the start of the lines; zero while in the header.
            int columns = 0;
            for (int i = 0; i < lines.length && i < MAX_LINES; i++) {
                String line = lines[i];
                AttributeSet style;
                if (line.startsWith("@@")) {
                    // A file in conflict is compared with two versions and uses @@@ and two columns.
                    columns = line.indexOf(' ') - 1;
                    style = HUNK;
                } else if (line.startsWith("diff ")) {
                    columns = 0;
                    style = HEADER;
                } else {
                    style = columns == 0 ? HEADER : changeStyle(line, columns);
                }
                document.insertString(document.getLength(), line + "\n", style);
            }
            if (lines.length > MAX_LINES) {
                document.insertString(document.getLength(), "\n"
                        + Texts.get("differences.limit", MAX_LINES, lines.length), HEADER);
            }
        } catch (BadLocationException e) {
            throw new IllegalStateException(e); // The text is always inserted at the end of the document.
        }
        return document;
    }

    private static AttributeSet changeStyle(String line, int columns) {
        if (line.startsWith("\\")) {
            return HEADER; // Notice from git, such as "\ No newline at end of file".
        }
        String prefix = line.substring(0, Math.min(columns, line.length()));
        if (prefix.contains("+")) {
            return ADDED;
        }
        return prefix.contains("-") ? REMOVED : NORMAL;
    }

    private static AttributeSet style(Color color, boolean bold) {
        SimpleAttributeSet style = new SimpleAttributeSet();
        StyleConstants.setFontFamily(style, Font.MONOSPACED);
        StyleConstants.setFontSize(style, 12);
        StyleConstants.setForeground(style, color);
        StyleConstants.setBold(style, bold);
        return style;
    }
}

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

import com.allantaborda.ezofagit.business.Commit;
import com.allantaborda.ezofagit.business.Texts;
import java.awt.Frame;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

/** Shows a list of commits in a table and tells when the user double-clicks one of them. */
class HistoryWindow extends ReadOnlyWindow {

    private static final String[] COLUMNS = {"commit", "date", "author", "message"};
    private static final int[] WIDTHS = {70, 110, 150, 450};
    private static final int MESSAGE_COLUMN = 3;

    /** Limits that keep the tooltip from being larger than the screen. */
    private static final int TOOLTIP_COLUMNS = 100;
    private static final int TOOLTIP_LINES = 30;

    HistoryWindow(Frame parent, String title, List<Commit> commits, Consumer<Commit> onOpen) {
        super(parent, title, new JScrollPane(createTable(commits, onOpen)));
    }

    private static JTable createTable(List<Commit> commits, Consumer<Commit> onOpen) {
        DefaultTableModel model = new DefaultTableModel() {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (String column : COLUMNS) {
            model.addColumn(Texts.get("history.column." + column));
        }
        for (Commit commit : commits) {
            model.addRow(new Object[] {commit.getHash(), commit.getDate(), commit.getAuthor(), commit.getMessage()});
        }

        JTable table = new JTable(model) {
            @Override
            public String getToolTipText(MouseEvent e) {
                int row = rowAtPoint(e.getPoint());
                int column = columnAtPoint(e.getPoint());
                if (row < 0 || column < 0) {
                    return null;
                }
                return toolTipOf(column == MESSAGE_COLUMN
                        ? commits.get(row).getFullMessage() : getValueAt(row, column).toString());
            }
        };
        table.setFillsViewportHeight(true);
        table.getTableHeader().setReorderingAllowed(false);
        // Extra or missing space goes to the message, which is the last column.
        table.setAutoResizeMode(JTable.AUTO_RESIZE_LAST_COLUMN);
        for (int i = 0; i < WIDTHS.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(WIDTHS[i]);
        }
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (row >= 0 && e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    onOpen.accept(commits.get(row));
                }
            }
        });
        return table;
    }

    /** Keeps the line breaks of the text and also breaks the lines that are too long. */
    static String toolTipOf(String text) {
        if (text.isBlank()) {
            return null;
        }
        List<String> lines = new ArrayList<>();
        for (String line : text.split("\r?\n")) {
            String rest = line;
            while (rest.length() > TOOLTIP_COLUMNS) {
                int space = rest.lastIndexOf(' ', TOOLTIP_COLUMNS);
                int end = space > 0 ? space : TOOLTIP_COLUMNS;
                lines.add(escape(rest.substring(0, end)));
                rest = rest.substring(end).trim();
            }
            lines.add(escape(rest));
        }
        if (lines.size() > TOOLTIP_LINES) {
            lines = new ArrayList<>(lines.subList(0, TOOLTIP_LINES));
            lines.add("...");
        }
        return "<html>" + String.join("<br>", lines) + "</html>";
    }

    /** Keeps characters of the text from being taken as HTML, which would also join consecutive spaces. */
    private static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("  ", "&nbsp;&nbsp;");
    }
}

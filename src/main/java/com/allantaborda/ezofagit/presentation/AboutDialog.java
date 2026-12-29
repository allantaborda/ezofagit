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
import com.allantaborda.ezofagit.business.WebBrowser;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.io.IOException;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

/** Dialog with the image, the authorship, the address and the license of the program. */
final class AboutDialog {

    private static final int IMAGE_SIZE = 320;
    private static final Color LINK_COLOR = new Color(0, 80, 170);

    private AboutDialog() {
    }

    static void open(Component parent) {
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JLabel name = new JLabel(EzofaGit.NAME + " v" + EzofaGit.VERSION);
        name.setFont(name.getFont().deriveFont(Font.BOLD, 18f));
        add(content, new JLabel(ProgramIcon.loadWhole(IMAGE_SIZE)), 0);
        add(content, name, 12);
        add(content, new JLabel(Texts.get("about.creator", EzofaGit.CREATOR)), 8);
        add(content, new JLabel(Texts.get("about.ai", EzofaGit.AI_MODEL)), 4);
        add(content, createLink(EzofaGit.PROJECT_URL, EzofaGit.PROJECT_URL), 12);
        add(content, new JLabel(Texts.get("about.license")), 12);
        add(content, createLink(Texts.get("about.read_license"), EzofaGit.LICENSE_URL), 4);

        String title = Texts.get("button.about", EzofaGit.NAME);
        Object[] buttons = {Texts.get("button.close")};
        JOptionPane.showOptionDialog(parent, content, title, JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE,
                null, buttons, buttons[0]);
    }

    private static void add(JPanel content, JComponent component, int spaceAbove) {
        component.setAlignmentX(Component.CENTER_ALIGNMENT);
        content.add(Box.createVerticalStrut(spaceAbove));
        content.add(component);
    }

    /** It is a button, not a label, so that it can also be used with the keyboard. */
    private static JButton createLink(String text, String url) {
        JButton link = new JButton("<html><u>" + text + "</u></html>");
        link.setForeground(LINK_COLOR);
        link.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        link.setContentAreaFilled(false);
        link.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        link.setToolTipText(url);
        link.addActionListener(e -> {
            try {
                new WebBrowser().open(url);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(link, Texts.get("error.open_browser", url),
                        Texts.get("button.about", EzofaGit.NAME), JOptionPane.ERROR_MESSAGE);
            }
        });
        return link;
    }
}

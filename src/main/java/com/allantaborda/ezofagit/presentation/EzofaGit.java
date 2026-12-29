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
import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;
import javax.swing.UIManager;

/** Application entry point. */
public final class EzofaGit {

    public static final String NAME = "EzofaGit";
    public static final String VERSION = "0.1";
    static final String CREATOR = "Allan Taborda dos Santos";
    static final String AI_MODEL = "Claude Opus 5.6";
    static final String PROJECT_URL = "https://github.com/allantaborda/ezofagit";
    static final String LICENSE_URL = "https://www.gnu.org/licenses/gpl-3.0.html";

    private EzofaGit() {
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception e) {
                // Without the native look and feel, Swing keeps the default one.
                System.err.println(Texts.get("error.look_and_feel", e.getMessage()));
            }
            // The default of 4 seconds is too short to read a long commit message.
            ToolTipManager.sharedInstance().setDismissDelay(30_000);
            new MainWindow().setVisible(true);
        });
    }
}

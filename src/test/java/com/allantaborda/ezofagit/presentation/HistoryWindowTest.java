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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class HistoryWindowTest {

    @Test
    void toolTipShowsTheTextAsItIs() {
        assertEquals("<html>fix List&lt;T&gt; &amp; &lt;b&gt;</html>", HistoryWindow.toolTipOf("fix List<T> & <b>"));
    }

    @Test
    void toolTipBreaksLongTextsBetweenWords() {
        String first = "a".repeat(60);
        String second = "b".repeat(60);
        assertEquals("<html>" + first + "<br>" + second + "</html>", HistoryWindow.toolTipOf(first + " " + second));
    }

    @Test
    void toolTipBreaksWordsThatAreTooLong() {
        assertEquals("<html>" + "a".repeat(100) + "<br>" + "a".repeat(100) + "<br>a</html>",
                HistoryWindow.toolTipOf("a".repeat(201)));
    }

    @Test
    void toolTipKeepsLineBreaksAndIndentation() {
        assertEquals("<html>title<br><br>- item<br>&nbsp;&nbsp;detail</html>",
                HistoryWindow.toolTipOf("title\n\n- item\r\n  detail"));
    }

    @Test
    void toolTipHasALimitOfLines() {
        assertEquals("<html>" + "x<br>".repeat(30) + "...</html>", HistoryWindow.toolTipOf("x\n".repeat(31)));
        assertEquals("<html>" + "x<br>".repeat(29) + "x</html>", HistoryWindow.toolTipOf("x\n".repeat(30)));
    }

    @Test
    void emptyTextHasNoToolTip() {
        assertNull(HistoryWindow.toolTipOf(""));
    }
}

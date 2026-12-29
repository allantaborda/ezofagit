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
package com.allantaborda.ezofagit.business;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import org.junit.jupiter.api.Test;

class UserFileTest extends GitTestCase {

    @Test
    void missingFileIsEmpty() throws IOException {
        assertEquals(List.of(), new UserFile("list.txt").read());
    }

    @Test
    void writesOneItemPerLineWithUnixLineEndings() throws IOException {
        new UserFile("list.txt").write(List.of("C:\\ação", "two"));
        assertEquals("C:\\ação\ntwo\n", Files.readString(homeFile("list.txt")));
    }

    @Test
    void ignoresBlankLinesAndSurroundingSpaces() throws IOException {
        Files.writeString(homeFile("list.txt"), "  one \r\n\r\n   \ntwo");
        assertEquals(List.of("one", "two"), new UserFile("list.txt").read());
    }

    @Test
    void renamesTheOldFile() throws IOException {
        Files.writeString(homeFile("old.txt"), "one\n");
        assertEquals(List.of("one"), new UserFile("new.txt", "old.txt").read());
        assertTrue(Files.exists(homeFile("new.txt")));
        assertFalse(Files.exists(homeFile("old.txt")));
    }

    @Test
    void oldFileDoesNotReplaceTheNewOne() throws IOException {
        Files.writeString(homeFile("old.txt"), "old\n");
        Files.writeString(homeFile("new.txt"), "new\n");
        assertEquals(List.of("new"), new UserFile("new.txt", "old.txt").read());
    }
}

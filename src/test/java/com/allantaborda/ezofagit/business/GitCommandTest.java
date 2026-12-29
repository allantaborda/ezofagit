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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class GitCommandTest extends GitTestCase {

    @Test
    void failureCarriesTheMessageFromGit() {
        IOException error = assertThrows(IOException.class,
                () -> GitCommand.run(folder, "not-a-command").outputOrThrow());
        assertTrue(error.getMessage().contains("not-a-command"));
    }

    @Test
    void refusesMissingFolders() {
        assertThrows(IOException.class, () -> GitCommand.run(folder.resolve("missing"), "status"));
    }

    @Test
    void readsLinesInUtf8AndInWindows1252() throws IOException {
        Path repository = createRepository("repo");
        byte[] utf8 = "ação €\n".getBytes(StandardCharsets.UTF_8);
        byte[] windows = "função\n".getBytes(Charset.forName("windows-1252"));
        byte[] both = new byte[utf8.length + windows.length];
        System.arraycopy(utf8, 0, both, 0, utf8.length);
        System.arraycopy(windows, 0, both, utf8.length, windows.length);
        Files.write(repository.resolve("a.txt"), both);
        git(repository, "add", "a.txt");
        assertEquals("ação €\nfunção\n", GitCommand.run(repository, "show", ":a.txt").outputOrThrow());
    }

    @Test
    void sendsTheInputInUtf8() throws IOException {
        Path repository = createRepository("repo");
        String hash = GitCommand.runWithInput(repository, "ação", "hash-object", "-w", "--stdin").outputOrThrow();
        assertEquals("ação", git(repository, "cat-file", "-p", hash.trim()));
    }
}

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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class RepositoryListTest extends GitTestCase {

    @Test
    void showsInAlphabeticalOrderAndKeepsTheFirstLineAsDefault() throws IOException {
        Files.writeString(homeFile("ezofagit-repos.txt"), "C:\\b\nC:\\C\nC:\\a\n");
        assertEquals(List.of("C:\\a", "C:\\b", "C:\\C"), newList().load());
        assertEquals("C:\\b", newList().getDefault());
    }

    @Test
    void newDefaultGoesToTheFirstLine() throws IOException {
        Files.writeString(homeFile("ezofagit-repos.txt"), "C:\\b\nC:\\c\nC:\\a\n");
        newList().setDefault("C:\\a");
        assertEquals("C:\\a\nC:\\b\nC:\\c\n", Files.readString(homeFile("ezofagit-repos.txt")));
    }

    @Test
    void defaultRemovedFromTheFileDoesNotComeBack() throws IOException {
        Files.writeString(homeFile("ezofagit-repos.txt"), "C:\\b\n");
        newList().setDefault("C:\\a");
        assertEquals(List.of("C:\\b"), newList().load());
    }

    @Test
    void addsAndRemovesARepository() throws IOException {
        Path repository = createRepository("repo");
        assertEquals(repository.toString(), newList().add(repository));
        assertEquals(List.of(repository.toString()), newList().load());
        newList().remove(repository.toString());
        assertEquals(List.of(), newList().load());
        assertNull(newList().getDefault());
        assertTrue(Files.isDirectory(repository));
    }

    @Test
    void refusesDuplicatesAndOrdinaryFolders() throws IOException {
        Path repository = createRepository("repo");
        newList().add(repository);
        assertThrows(IOException.class, () -> newList().add(repository.resolve("..").resolve("repo")));
        assertThrows(IOException.class, () -> newList().add(folder));
    }

    /** The home folder is only defined when each test starts. */
    private static RepositoryList newList() {
        return new RepositoryList();
    }
}

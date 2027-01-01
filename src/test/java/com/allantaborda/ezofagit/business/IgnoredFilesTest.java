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

import com.allantaborda.ezofagit.business.ChangedFile.State;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class IgnoredFilesTest extends GitTestCase {

    private final IgnoredFiles ignoredFiles = new IgnoredFiles();

    @Test
    void ignoresOnlyTheChosenFilesWhateverTheirNames() throws IOException {
        Path repository = createRepository("repo");
        Files.createDirectory(repository.resolve("sub"));
        List<String> names = List.of("#a.txt", "!b.txt", "[c].txt", "ação nova.txt", "sub/d.txt");
        for (String name : names) {
            Files.writeString(repository.resolve(name), "1");
        }
        Files.writeString(repository.resolve("c.txt"), "1"); // [c].txt without escaping would match it.
        Files.writeString(repository.resolve("d.txt"), "1");

        List<ChangedFile> chosen = new ArrayList<>(unstaged(repository));
        chosen.removeIf(file -> !names.contains(file.getPath()));
        assertEquals(names.size(), chosen.size());
        ignoredFiles.ignore(repository, chosen);
        assertEquals(List.of(newFile(".gitignore"), newFile("c.txt"), newFile("d.txt")), unstaged(repository));
    }

    @Test
    void escapesCharactersThatWindowsDoesNotAllow() throws IOException {
        Path repository = createRepository("repo");
        ignoredFiles.ignore(repository, List.of(newFile("a*b?c"), newFile("d\\e"), newFile("f ")));
        assertEquals("/a\\*b\\?c\n/d\\\\e\n/f\\ \n", Files.readString(repository.resolve(".gitignore")));
    }

    @Test
    void keepsTheExistingContentAndItsLineBreaks() throws IOException {
        Path repository = createRepository("repo");
        Path gitignore = repository.resolve(".gitignore");
        Files.writeString(gitignore, "*.log\r\n# é");
        Files.writeString(repository.resolve("a.txt"), "1");
        Files.writeString(repository.resolve("b.log"), "1");
        ignoredFiles.ignore(repository, List.of(newFile("a.txt")));
        assertEquals("*.log\r\n# é\r\n/a.txt\r\n", Files.readString(gitignore));
        assertEquals(List.of(newFile(".gitignore")), unstaged(repository));
    }

    @Test
    void onlyNewFilesCanBeIgnored() {
        assertTrue(ignoredFiles.canIgnore(List.of(newFile("a"), newFile("b"))));
        assertFalse(ignoredFiles.canIgnore(List.of(newFile("a"), new ChangedFile(State.MODIFIED, "b", null))));
        assertFalse(ignoredFiles.canIgnore(List.of()));
    }

    private static ChangedFile newFile(String path) {
        return new ChangedFile(State.NEW, path, null);
    }
}

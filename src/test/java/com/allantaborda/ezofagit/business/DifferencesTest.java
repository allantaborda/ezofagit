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

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.allantaborda.ezofagit.business.ChangedFile.State;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class DifferencesTest extends GitTestCase {

    private final Differences differences = new Differences();

    @Test
    void separatesStagedFromUnstaged() throws IOException {
        Path repository = createRepositoryWithCommit("repo");
        Files.writeString(repository.resolve("a.txt"), "staged\n");
        git(repository, "add", "a.txt");
        Files.writeString(repository.resolve("a.txt"), "unstaged\n");
        ChangedFile file = new ChangedFile(State.MODIFIED, "a.txt", null);

        String staged = differences.readStaged(repository, file);
        assertTrue(staged.contains("-one") && staged.contains("+staged"));
        String unstaged = differences.readUnstaged(repository, file);
        assertTrue(unstaged.contains("-staged") && unstaged.contains("+unstaged"));
    }

    @Test
    void newFileAppearsAsAdded() throws IOException {
        Path repository = createRepository("repo");
        Files.writeString(repository.resolve("[ação].txt"), "new\n");
        assertTrue(differences.readUnstaged(repository, unstaged(repository).get(0)).contains("+new"));
    }

    @Test
    void showsACommit() throws IOException {
        Path repository = createRepositoryWithCommit("repo");
        commitFile(repository, "a.txt", "two\n", "second");
        String text = differences.readCommit(repository, new History().read(repository).get(0));
        assertTrue(text.contains("Author: Tester <tester@example.com>"));
        assertTrue(text.contains("    second"));
        assertTrue(text.contains("-one") && text.contains("+two"));
    }

    @Test
    void showsStagedUnstagedAndNewFilesOfAStash() throws IOException {
        Path repository = createRepositoryWithCommit("repo");
        commitFile(repository, "b.txt", "one\n", "second");
        Files.writeString(repository.resolve("a.txt"), "staged\n");
        git(repository, "add", "a.txt");
        Files.writeString(repository.resolve("b.txt"), "unstaged\n");
        Files.writeString(repository.resolve("ação.txt"), "new\n");
        StashOperations operations = new StashOperations();
        operations.save(repository, "older");
        Files.writeString(repository.resolve("a.txt"), "newer\n");
        operations.save(repository, "");

        String older = differences.readStash(repository, operations.list(repository).get(1));
        assertTrue(older.contains("-one") && older.contains("+staged") && older.contains("+unstaged"), older);
        assertTrue(older.contains("b/ação.txt") && older.contains("+new\n"), older);
        // This one has no new files.
        String newer = differences.readStash(repository, operations.list(repository).get(0));
        assertTrue(newer.contains("+newer") && !newer.contains("b.txt"), newer);
    }
}

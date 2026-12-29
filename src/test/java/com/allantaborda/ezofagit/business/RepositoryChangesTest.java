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

import com.allantaborda.ezofagit.business.ChangedFile.State;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class RepositoryChangesTest extends GitTestCase {

    @Test
    void separatesStagedFromUnstaged() throws IOException {
        Path repository = createRepositoryWithCommit("repo");
        commitFile(repository, "b.txt", "b\n", "second");
        Files.writeString(repository.resolve("a.txt"), "staged\n");
        git(repository, "add", "a.txt");
        Files.writeString(repository.resolve("a.txt"), "unstaged\n");
        Files.delete(repository.resolve("b.txt"));
        Files.createDirectory(repository.resolve("folder"));
        Files.writeString(repository.resolve("folder").resolve("new ação.txt"), "new\n");

        RepositoryChanges changes = RepositoryChanges.read(repository);
        assertEquals(List.of(new ChangedFile(State.MODIFIED, "a.txt", null)), changes.getStaged());
        assertEquals(List.of(new ChangedFile(State.MODIFIED, "a.txt", null),
                new ChangedFile(State.DELETED, "b.txt", null),
                new ChangedFile(State.NEW, "folder/new ação.txt", null)), changes.getUnstaged());
    }

    @Test
    void renameKeepsTheOriginalPath() throws IOException {
        Path repository = createRepositoryWithCommit("repo");
        git(repository, "mv", "a.txt", "renamed.txt");
        assertEquals(List.of(new ChangedFile(State.RENAMED, "renamed.txt", "a.txt")),
                RepositoryChanges.read(repository).getStaged());
    }

    @Test
    void conflictAppearsOnlyInUnstaged() throws IOException {
        Path repository = createRepositoryWithCommit("repo");
        git(repository, "switch", "--create", "other");
        commitFile(repository, "a.txt", "other\n", "other");
        git(repository, "switch", "master");
        commitFile(repository, "a.txt", "master\n", "master");
        assertFalse(gitAccepts(repository, "merge", "other"));

        RepositoryChanges changes = RepositoryChanges.read(repository);
        assertEquals(List.of(new ChangedFile(State.IN_CONFLICT, "a.txt", null)), changes.getUnstaged());
        assertEquals(List.of(), changes.getStaged());
    }

    @Test
    void unchangedRepositoryHasNoFiles() throws IOException {
        Path repository = createRepositoryWithCommit("repo");
        assertEquals(List.of(), RepositoryChanges.read(repository).getUnstaged());
        assertEquals(List.of(), RepositoryChanges.read(repository).getStaged());
    }
}

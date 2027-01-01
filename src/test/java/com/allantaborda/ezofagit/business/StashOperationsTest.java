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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.allantaborda.ezofagit.business.ChangedFile.State;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StashOperationsTest extends GitTestCase {

    private final StashOperations operations = new StashOperations();
    private Path repository;

    @BeforeEach
    void createRepository() throws IOException {
        repository = createRepositoryWithCommit("repo");
    }

    @Test
    void savesAndRestoresStagedUnstagedAndNewFiles() throws IOException {
        commitFile(repository, "b.txt", "one\n", "second");
        change("a.txt", "two\n");
        git(repository, "add", "a.txt");
        change("b.txt", "two\n");
        change("new.txt", "1");

        operations.save(repository, "Meu \"trabalho\" não terminado");
        assertEquals("", git(repository, "status", "--porcelain"));
        assertFalse(Files.exists(repository.resolve("new.txt")));
        List<Stash> stashes = operations.list(repository);
        assertEquals(1, stashes.size());
        assertEquals("On master: Meu 'trabalho' não terminado", stashes.get(0).getDescription());
        assertFalse(stashes.get(0).getDate().isBlank());

        operations.restore(repository, stashes.get(0));
        RepositoryChanges changes = RepositoryChanges.read(repository);
        assertEquals(List.of(new ChangedFile(State.MODIFIED, "a.txt", null)), changes.getStaged());
        assertEquals(List.of(new ChangedFile(State.MODIFIED, "b.txt", null),
                new ChangedFile(State.NEW, "new.txt", null)), changes.getUnstaged());
        assertEquals(List.of(), operations.list(repository));
    }

    @Test
    void theDescriptionIsOptional() throws IOException {
        change("a.txt", "two\n");
        operations.save(repository, "  ");
        assertTrue(operations.list(repository).get(0).getDescription().startsWith("WIP on master: "));
    }

    @Test
    void usesTheChosenStashEvenIfItsPositionChanged() throws IOException {
        saveChange("first");
        Stash first = operations.list(repository).get(0);
        saveChange("second");
        saveChange("third");

        operations.delete(repository, first);
        List<Stash> stashes = operations.list(repository);
        assertEquals(2, stashes.size());
        assertEquals("On master: third", stashes.get(0).getDescription());
        assertThrows(IOException.class, () -> operations.delete(repository, first));
        assertThrows(IOException.class, () -> operations.restore(repository, first));

        operations.restore(repository, stashes.get(1));
        assertEquals("second", Files.readString(repository.resolve("a.txt")));
        assertEquals("On master: third", operations.list(repository).get(0).getDescription());
    }

    @Test
    void keepsTheStashIfThereAreConflicts() throws IOException {
        saveChange("mine");
        commitFile(repository, "a.txt", "other\n", "second");

        String text = operations.restore(repository, operations.list(repository).get(0));
        assertTrue(text.endsWith(Texts.get("notice.stash_conflict")), text);
        assertEquals(List.of(new ChangedFile(State.IN_CONFLICT, "a.txt", null)), unstaged(repository));
        assertEquals(1, operations.list(repository).size());
    }

    @Test
    void restoresAsUnstagedWhatCannotBeStagedAgain() throws IOException {
        commitFile(repository, "a.txt", "1\n2\n3\n4\n5\n6\n7\n8\n9\n", "lines");
        change("a.txt", "1\n2\n3\n4\n5\n6\n7\n8\nstaged\n");
        git(repository, "add", "a.txt");
        change("a.txt", "mine\n2\n3\n4\n5\n6\n7\n8\nsame\n");
        operations.save(repository, "");
        // The staged line no longer fits, but the files still do.
        commitFile(repository, "a.txt", "1\n2\n3\n4\n5\n6\n7\n8\nsame\n", "same");

        Stash stash = operations.list(repository).get(0);
        assertFalse(gitAccepts(repository, "stash", "apply", "--index", "stash@{0}"));
        operations.restore(repository, stash);
        assertEquals("mine\n2\n3\n4\n5\n6\n7\n8\nsame\n", Files.readString(repository.resolve("a.txt")));
        assertEquals(List.of(new ChangedFile(State.MODIFIED, "a.txt", null)), unstaged(repository));
        assertEquals(List.of(), RepositoryChanges.read(repository).getStaged());
        assertEquals(List.of(), operations.list(repository));
    }

    @Test
    void refusesToOverwriteOtherChanges() throws IOException {
        saveChange("mine");
        change("a.txt", "other");
        Stash stash = operations.list(repository).get(0);
        assertThrows(IOException.class, () -> operations.restore(repository, stash));
        assertEquals("other", Files.readString(repository.resolve("a.txt")));
        assertEquals(1, operations.list(repository).size());
    }

    @Test
    void refusesToSaveDuringAMerge() throws IOException {
        git(repository, "switch", "--create", "other");
        commitFile(repository, "a.txt", "two\n", "second");
        git(repository, "switch", "master");
        commitFile(repository, "a.txt", "three\n", "third");
        assertFalse(gitAccepts(repository, "merge", "other"));
        git(repository, "add", "a.txt");

        assertThrows(IOException.class, () -> operations.save(repository, ""));
        assertEquals(OngoingOperation.MERGE, OngoingOperation.read(repository));
        assertEquals(List.of(), operations.list(repository));
    }

    private void change(String file, String content) throws IOException {
        Files.writeString(repository.resolve(file), content);
    }

    private void saveChange(String text) throws IOException {
        change("a.txt", text);
        operations.save(repository, text);
    }
}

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

import com.allantaborda.ezofagit.business.ChangedFile.State;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class StagingAreaTest extends GitTestCase {

    private final StagingArea area = new StagingArea();

    @Test
    void movesOnlyTheChosenFiles() throws IOException {
        Path repository = createRepository("repo");
        Files.writeString(repository.resolve("[a].txt"), "1");
        Files.writeString(repository.resolve("a.txt"), "2");
        ChangedFile chosen = new ChangedFile(State.NEW, "[a].txt", null);

        area.add(repository, List.of(chosen));
        assertEquals(List.of(chosen), RepositoryChanges.read(repository).getStaged());
        area.remove(repository, List.of(chosen));
        assertEquals(List.of(), RepositoryChanges.read(repository).getStaged());
        assertEquals("1", Files.readString(repository.resolve("[a].txt")));
    }

    @Test
    void doesNothingWithoutFiles() throws IOException {
        Path repository = createRepository("repo");
        Files.writeString(repository.resolve("a.txt"), "1");
        area.add(repository, List.of());
        assertEquals(List.of(), RepositoryChanges.read(repository).getStaged());
    }

    @Test
    void unstagesBothSidesOfARename() throws IOException {
        Path repository = createRepositoryWithCommit("repo");
        git(repository, "mv", "a.txt", "b.txt");
        area.remove(repository, RepositoryChanges.read(repository).getStaged());
        assertEquals(List.of(), RepositoryChanges.read(repository).getStaged());
    }

    @Test
    void commitsWithTheWholeMessage() throws IOException {
        Path repository = createRepository("repo");
        Files.writeString(repository.resolve("a.txt"), "1");
        area.add(repository, unstaged(repository));
        area.commit(repository, "Título\n\n\"Detalhes\" da ação");
        assertEquals("Título\n\n\"Detalhes\" da ação", git(repository, "log", "-1", "--format=%B"));
    }

    @Test
    void refusesABlankMessage() throws IOException {
        Path repository = createRepository("repo");
        assertThrows(IOException.class, () -> area.commit(repository, " \n "));
    }
}

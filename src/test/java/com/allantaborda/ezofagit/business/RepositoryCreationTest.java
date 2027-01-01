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
import org.junit.jupiter.api.Test;

class RepositoryCreationTest extends GitTestCase {

    private final RepositoryCreation creation = new RepositoryCreation();

    @Test
    void createsARepositoryThatCanBeAddedAndKeepsTheFiles() throws IOException {
        Path project = Files.createDirectory(folder.resolve("projeto novo"));
        Files.writeString(project.resolve("a.txt"), "1");
        assertFalse(creation.isRepository(project));
        assertThrows(IOException.class, () -> new RepositoryList().add(project));

        creation.create(project);
        assertTrue(creation.isRepository(project));
        new RepositoryList().add(project);
        assertEquals("1", Files.readString(project.resolve("a.txt")));
        assertEquals(List.of(new ChangedFile(State.NEW, "a.txt", null)), unstaged(project));
    }

    @Test
    void recognizesFoldersInsideAnotherRepository() throws IOException {
        Path repository = createRepository("repo");
        Path inner = Files.createDirectory(repository.resolve("inner"));
        assertTrue(creation.isInsideRepository(inner));
        assertFalse(creation.isInsideRepository(repository));
        assertFalse(creation.isInsideRepository(Files.createDirectory(folder.resolve("loose"))));
    }
}

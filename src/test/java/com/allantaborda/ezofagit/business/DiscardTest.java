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

/** New files are not covered because discarding them would fill the Recycle Bin of whoever runs the tests. */
class DiscardTest extends GitTestCase {

    private final Discard discard = new Discard();

    @Test
    void returnsToTheStagedVersion() throws IOException {
        Path repository = createRepositoryWithCommit("repo");
        commitFile(repository, "b.txt", "b\n", "second");
        Files.writeString(repository.resolve("a.txt"), "staged\n");
        git(repository, "add", "a.txt");
        Files.writeString(repository.resolve("a.txt"), "unstaged\n");
        Files.delete(repository.resolve("b.txt"));

        discard.discard(repository, unstaged(repository));
        assertEquals("staged\n", Files.readString(repository.resolve("a.txt")));
        assertEquals("b\n", Files.readString(repository.resolve("b.txt")));
    }

    @Test
    void discardsNothingIfOneOfTheFilesCannotBeDiscarded() throws IOException {
        Path repository = createRepositoryWithCommit("repo");
        Files.writeString(repository.resolve("a.txt"), "mine\n");
        List<ChangedFile> files = List.of(new ChangedFile(State.MODIFIED, "a.txt", null),
                new ChangedFile(State.IN_CONFLICT, "b.txt", null));
        assertThrows(IOException.class, () -> discard.discard(repository, files));
        assertEquals("mine\n", Files.readString(repository.resolve("a.txt")));
    }

    @Test
    void refusesRenamesAndOtherRepositories() {
        assertThrows(IOException.class,
                () -> discard.validate(List.of(new ChangedFile(State.RENAMED, "b.txt", "a.txt"))));
        assertThrows(IOException.class, () -> discard.validate(List.of(new ChangedFile(State.NEW, "nested/", null))));
    }
}

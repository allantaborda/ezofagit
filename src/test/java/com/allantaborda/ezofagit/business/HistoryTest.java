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
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class HistoryTest extends GitTestCase {

    @Test
    void listsFromNewestToOldest() throws IOException {
        Path repository = createRepositoryWithCommit("repo");
        commitFile(repository, "a.txt", "two\n", "second | \"ação\"");

        List<Commit> commits = new History().read(repository);
        assertEquals(2, commits.size());
        assertEquals("second | \"ação\"", commits.get(0).getMessage());
        assertEquals("first", commits.get(1).getMessage());
        assertEquals("Tester", commits.get(0).getAuthor());
        assertEquals(git(repository, "rev-parse", "--short", "HEAD"), commits.get(0).getHash());
        assertTrue(commits.get(0).getDate().matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}"));
    }

    @Test
    void separatesTheFirstLineFromTheWholeMessage() throws IOException {
        Path repository = createRepositoryWithCommit("repo");
        commitFile(repository, "a.txt", "two\n", "title\n\nfirst detail\n\n- second detail\n");

        List<Commit> commits = new History().read(repository);
        assertEquals("title", commits.get(0).getMessage());
        assertEquals("title\n\nfirst detail\n\n- second detail", commits.get(0).getFullMessage());
        assertEquals("first", commits.get(1).getFullMessage());
    }

    @Test
    void failsWithoutCommits() throws IOException {
        Path repository = createRepository("repo");
        assertThrows(IOException.class, () -> new History().read(repository));
    }
}

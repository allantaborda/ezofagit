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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class RepositoryBranchesTest extends GitTestCase {

    @Test
    void hidesRemoteBranchesThatALocalOneTracks() throws IOException {
        Path remote = createRemote("remote.git");
        git(remote, "branch", "feature/x");
        Path repository = cloneOf(remote, "repo");

        RepositoryBranches branches = RepositoryBranches.read(repository);
        assertEquals(List.of(new Branch("master", false), new Branch("origin/feature/x", true)),
                branches.getBranches());
        assertEquals("master", branches.getCurrent());
        assertEquals("origin", branches.getRemoteName());
        assertEquals(List.of(new Branch("origin/feature/x", true)), branches.getMergeable());
    }

    @Test
    void readsRepositoriesWithoutCommits() throws IOException {
        RepositoryBranches branches = RepositoryBranches.read(createRepository("repo"));
        assertEquals("master", branches.getCurrent());
        assertEquals("", branches.getRemoteName());
        assertEquals(List.of(), branches.getBranches());
    }

    @Test
    void describesADetachedHead() throws IOException {
        Path repository = createRepositoryWithCommit("repo");
        git(repository, "switch", "--detach");
        String hash = git(repository, "rev-parse", "--short", "HEAD");
        assertEquals("HEAD at " + hash, RepositoryBranches.read(repository).getCurrent());
        assertNull(RepositoryBranches.readCurrentName(repository));
    }

    @Test
    void marksProtectedBranches() throws IOException {
        Path repository = createRepositoryWithCommit("repo");
        git(repository, "branch", "other");
        new BranchProtection().protect(repository, "master");

        RepositoryBranches branches = RepositoryBranches.read(repository);
        assertTrue(branches.isCurrentProtected());
        assertTrue(branches.hasProtectedOnlyInThisProgram());
        assertFalse(branch(repository, "other").isProtected());
    }
}

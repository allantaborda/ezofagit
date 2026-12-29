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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SynchronizationTest extends GitTestCase {

    private final Synchronization synchronization = new Synchronization();
    private Path remote;
    private Path repository;

    @BeforeEach
    void createRepositories() throws IOException {
        remote = createRemote("remote.git");
        repository = cloneOf(remote, "repo");
    }

    @Test
    void pushSendsTheCommits() throws IOException {
        commitFile(repository, "a.txt", "two\n", "second");
        synchronization.push(repository);
        assertEquals("second", lastMessage(remote, "master"));
    }

    @Test
    void pullBringsTheCommits() throws IOException {
        Path colleague = cloneOf(remote, "colleague");
        commitFile(colleague, "a.txt", "two\n", "second");
        git(colleague, "push");
        synchronization.pull(repository);
        assertEquals("second", lastMessage(repository, "master"));
    }

    @Test
    void publishingStartsTracking() throws IOException {
        git(repository, "remote", "add", "backup", remote.toString());
        git(repository, "switch", "--no-track", "--create", "feature");
        assertEquals(List.of("backup", "origin"), synchronization.listRemotesForPublishing(repository));
        synchronization.publish(repository, "backup");
        assertEquals("backup", RepositoryBranches.read(repository).getRemoteName());
        assertEquals(List.of(), synchronization.listRemotesForPublishing(repository));
        assertTrue(gitAccepts(remote, "rev-parse", "--verify", "refs/heads/feature"));
    }

    @Test
    void updateDropsBranchesDeletedFromTheRemote() throws IOException {
        git(remote, "branch", "old");
        synchronization.updateBranches(repository, "origin");
        assertTrue(RepositoryBranches.read(repository).getBranches().contains(new Branch("origin/old", true)));
        git(remote, "branch", "-D", "old");
        synchronization.updateBranches(repository, "origin");
        assertFalse(RepositoryBranches.read(repository).getBranches().contains(new Branch("origin/old", true)));
    }

    @Test
    void findsRemotesWithSlashesInTheName() throws IOException {
        git(repository, "remote", "add", "team/a", remote.toString());
        assertEquals("team/a", synchronization.findRemote(repository, new Branch("team/a/master", true)));
        assertEquals("origin", synchronization.findRemote(repository, new Branch("origin/master", true)));
        assertNull(synchronization.findRemote(repository, new Branch("gone/master", true)));
    }
}

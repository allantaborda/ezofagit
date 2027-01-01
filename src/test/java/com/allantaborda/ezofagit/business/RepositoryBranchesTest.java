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

    @Test
    void hasSomethingToPushOnlyWithNewCommits() throws IOException {
        Path repository = cloneOf(createRemote("remote.git"), "repo");
        assertFalse(RepositoryBranches.read(repository).hasSomethingToPush());
        commitFile(repository, "a.txt", "two\n", "second");
        assertTrue(RepositoryBranches.read(repository).hasSomethingToPush());
        new Synchronization().push(repository);
        assertFalse(RepositoryBranches.read(repository).hasSomethingToPush());
    }

    @Test
    void unpublishedBranchesCanBePushedIfThereIsARemote() throws IOException {
        Path repository = cloneOf(createRemote("remote.git"), "repo");
        git(repository, "switch", "--no-track", "--create", "feature");
        RepositoryBranches branches = RepositoryBranches.read(repository);
        assertEquals("", branches.getRemoteName());
        assertTrue(branches.hasSomethingToPush());

        assertFalse(RepositoryBranches.read(createRepositoryWithCommit("local")).hasSomethingToPush());
    }

    @Test
    void branchesDeletedFromTheRemoteCanBePushedAgain() throws IOException {
        Path repository = cloneOf(createRemote("remote.git"), "repo");
        git(repository, "update-ref", "-d", "refs/remotes/origin/master");
        assertTrue(RepositoryBranches.read(repository).hasSomethingToPush());
    }

    @Test
    void cloneOfAnEmptyRepositoryHasARemoteButNothingToPush() throws IOException {
        git(folder, "init", "--bare", "--initial-branch=master", "empty.git");
        RepositoryBranches branches = RepositoryBranches.read(cloneOf(folder.resolve("empty.git"), "repo"));
        assertEquals("origin", branches.getRemoteName());
        assertFalse(branches.hasSomethingToPush());
    }

    @Test
    void onlyCommitsNotSentCanBeAmended() throws IOException {
        Path repository = cloneOf(createRemote("remote.git"), "repo");
        assertFalse(RepositoryBranches.read(repository).canAmend());

        commitFile(repository, "a.txt", "two\n", "second");
        RepositoryBranches branches = RepositoryBranches.read(repository);
        assertTrue(branches.canAmend());
        assertEquals(git(repository, "rev-parse", "HEAD"), branches.getLastCommit());

        new BranchProtection().protect(repository, "master");
        assertFalse(RepositoryBranches.read(repository).canAmend());
    }

    @Test
    void thereIsNothingToAmendWithoutCommitsOrDuringAMerge() throws IOException {
        Path repository = createRepository("repo");
        assertFalse(RepositoryBranches.read(repository).canAmend());

        commitFile(repository, "a.txt", "one\n", "first");
        git(repository, "switch", "--create", "other");
        commitFile(repository, "a.txt", "two\n", "second");
        git(repository, "switch", "master");
        commitFile(repository, "a.txt", "three\n", "third");
        assertTrue(RepositoryBranches.read(repository).canAmend());
        assertFalse(gitAccepts(repository, "merge", "other"));
        assertFalse(RepositoryBranches.read(repository).canAmend());
    }

    @Test
    void countsTheCommitsToPushAndToPull() throws IOException {
        Path remote = createRemote("remote.git");
        Path repository = cloneOf(remote, "repo");
        assertCommits(0, 0, branch(repository, "master"));

        Path colleague = cloneOf(remote, "colleague");
        commitFile(colleague, "b.txt", "1", "theirs");
        git(colleague, "push");
        commitFile(repository, "c.txt", "1", "mine");
        commitFile(repository, "c.txt", "2", "mine again");
        // What the colleague sent is only known after an update.
        assertCommits(2, 0, branch(repository, "master"));
        new Synchronization().updateBranches(repository, "origin");
        git(repository, "switch", "--no-track", "--create", "unpublished");
        assertCommits(2, 1, branch(repository, "master"));
        assertCommits(0, 0, branch(repository, "unpublished"));

        git(repository, "branch", "behind", "master~2");
        git(repository, "branch", "--set-upstream-to=origin/master", "behind");
        assertCommits(0, 1, branch(repository, "behind"));
        git(repository, "update-ref", "-d", "refs/remotes/origin/master");
        assertCommits(0, 0, branch(repository, "master"));
    }

    private static void assertCommits(int toPush, int toPull, Branch branch) {
        assertEquals(toPush, branch.getCommitsToPush());
        assertEquals(toPull, branch.getCommitsToPull());
    }
}

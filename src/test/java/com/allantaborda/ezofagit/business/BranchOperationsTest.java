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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class BranchOperationsTest extends GitTestCase {

    private final BranchOperations operations = new BranchOperations();

    @Test
    void createsFromTheCurrentBranchKeepingTheChanges() throws IOException {
        Path repository = createRepositoryWithCommit("repo");
        Files.writeString(repository.resolve("a.txt"), "changed\n");
        operations.create(repository, "feature/x");
        assertEquals("feature/x", RepositoryBranches.read(repository).getCurrent());
        assertEquals("changed\n", Files.readString(repository.resolve("a.txt")));
    }

    @Test
    void switchingToARemoteBranchCreatesALocalOne() throws IOException {
        Path remote = createRemote("remote.git");
        git(remote, "branch", "feature");
        Path repository = cloneOf(remote, "repo");
        operations.switchTo(repository, branch(repository, "origin/feature"));

        RepositoryBranches branches = RepositoryBranches.read(repository);
        assertEquals("feature", branches.getCurrent());
        assertEquals("origin", branches.getRemoteName());
        assertFalse(branches.getBranches().contains(new Branch("origin/feature", true)));
    }

    @Test
    void refusesToSwitchIfChangesWouldBeLost() throws IOException {
        Path repository = createRepositoryWithCommit("repo");
        operations.create(repository, "other");
        commitFile(repository, "a.txt", "other\n", "other");
        Files.writeString(repository.resolve("a.txt"), "mine\n");
        assertThrows(IOException.class, () -> operations.switchTo(repository, branch(repository, "master")));
        assertEquals("mine\n", Files.readString(repository.resolve("a.txt")));
    }

    @Test
    void countsTheCommitsThatDeletingWouldLose() throws IOException {
        Path repository = createRepositoryWithCommit("repo");
        operations.create(repository, "other");
        commitFile(repository, "b.txt", "1\n", "second");
        commitFile(repository, "b.txt", "2\n", "third");
        git(repository, "switch", "master");
        assertEquals(2, operations.countExclusiveCommits(repository, branch(repository, "other")));
        git(repository, "tag", "v1", "other");
        assertEquals(0, operations.countExclusiveCommits(repository, branch(repository, "other")));
        operations.delete(repository, "other");
        assertFalse(RepositoryBranches.read(repository).getBranches().contains(new Branch("other", false)));
    }

    @Test
    void mergesTheBranchEvenIfATagHasTheSameName() throws IOException {
        Path repository = createRepositoryWithCommit("repo");
        git(repository, "tag", "other");
        operations.create(repository, "other");
        commitFile(repository, "b.txt", "b\n", "second");
        git(repository, "switch", "master");
        operations.merge(repository, branch(repository, "other"));
        assertTrue(Files.exists(repository.resolve("b.txt")));
    }

    @Test
    void updatesTheRemoteBranchBeforeMergingIt() throws IOException {
        Path remote = createRemote("remote.git");
        git(remote, "branch", "feature");
        Path repository = cloneOf(remote, "repo");
        Path colleague = cloneOf(remote, "colleague");
        git(colleague, "switch", "feature");
        commitFile(colleague, "new.txt", "new\n", "from the colleague");
        git(colleague, "push");

        operations.merge(repository, branch(repository, "origin/feature"));
        assertTrue(Files.exists(repository.resolve("new.txt")));
    }

    @Test
    void abortsAMerge() throws IOException {
        Path repository = createConflictingBranches();
        assertThrows(IOException.class, () -> operations.merge(repository, branch(repository, "other")));
        assertEquals(OngoingOperation.MERGE, OngoingOperation.read(repository));
        operations.abortMerge(repository);
        assertEquals(OngoingOperation.NONE, OngoingOperation.read(repository));
        assertEquals("master\n", Files.readString(repository.resolve("a.txt")));
    }

    @Test
    void continuesARebaseAfterTheConflictIsResolved() throws IOException {
        Path repository = createConflictingBranches();
        assertFalse(gitAccepts(repository, "rebase", "other"));
        assertEquals(OngoingOperation.REBASE, OngoingOperation.read(repository));
        assertEquals("master", OngoingOperation.readBranchBeingRebased(repository));

        Files.writeString(repository.resolve("a.txt"), "both\n");
        git(repository, "add", "a.txt");
        operations.continueRebase(repository);
        assertEquals(OngoingOperation.NONE, OngoingOperation.read(repository));
        assertEquals("master", lastMessage(repository, "master"));
        assertEquals("other", lastMessage(repository, "master~1"));
    }

    @Test
    void abortsARebase() throws IOException {
        Path repository = createConflictingBranches();
        String before = git(repository, "rev-parse", "master");
        assertFalse(gitAccepts(repository, "rebase", "other"));
        operations.abortRebase(repository);
        assertEquals(OngoingOperation.NONE, OngoingOperation.read(repository));
        assertEquals(before, git(repository, "rev-parse", "HEAD"));
    }

    /** The branches master and other change the same line; master is the current one. */
    private Path createConflictingBranches() throws IOException {
        Path repository = createRepositoryWithCommit("repo");
        operations.create(repository, "other");
        commitFile(repository, "a.txt", "other\n", "other");
        git(repository, "switch", "master");
        commitFile(repository, "a.txt", "master\n", "master");
        return repository;
    }

    @Test
    void renamesTheCurrentBranchAndTheOthers() throws IOException {
        Path repository = createRepositoryWithCommit("repo");
        git(repository, "branch", "other");
        assertEquals(Texts.get("result.branch_renamed", "master", "main"),
                operations.rename(repository, "master", "main"));
        operations.rename(repository, "other", "feature/x");

        RepositoryBranches branches = RepositoryBranches.read(repository);
        assertEquals("main", branches.getCurrent());
        assertEquals(List.of(new Branch("feature/x", false), new Branch("main", false)), branches.getBranches());
    }

    @Test
    void renamingAPublishedBranchAllowsPublishingItAgain() throws IOException {
        Path remote = createRemote("remote.git");
        Path repository = cloneOf(remote, "repo");
        String result = operations.rename(repository, "master", "main");
        assertTrue(result.endsWith(Texts.get("notice.remote_not_renamed", "master")), result);

        RepositoryBranches branches = RepositoryBranches.read(repository);
        assertEquals("", branches.getRemoteName());
        assertTrue(branches.hasSomethingToPush());
        new Synchronization().publish(repository, "origin");
        assertTrue(gitAccepts(remote, "rev-parse", "--verify", "refs/heads/main"));
        assertTrue(gitAccepts(remote, "rev-parse", "--verify", "refs/heads/master"));
    }

    @Test
    void renamingKeepsTrackingARemoteBranchWithAnotherName() throws IOException {
        Path repository = cloneOf(createRemote("remote.git"), "repo");
        git(repository, "branch", "feature", "--track", "origin/master");
        operations.rename(repository, "feature", "topic");
        assertEquals("origin/master", git(repository, "rev-parse", "--abbrev-ref", "topic@{upstream}"));
    }

    @Test
    void refusesToRenameProtectedBranchesOrToReplaceAnother() throws IOException {
        Path repository = createRepositoryWithCommit("repo");
        git(repository, "branch", "other");
        assertThrows(IOException.class, () -> operations.rename(repository, "other", "master"));
        assertThrows(IOException.class, () -> operations.rename(repository, "other", "in valid"));

        new BranchProtection().protect(repository, "master");
        assertThrows(IOException.class, () -> new BranchOperations().rename(repository, "master", "main"));
        assertEquals("master", RepositoryBranches.read(repository).getCurrent());
    }

    @Test
    void countsTheCommitsThatExistOnlyInARemoteBranch() throws IOException {
        Path remote = createRemote("remote.git");
        Path colleague = cloneOf(remote, "colleague");
        git(colleague, "switch", "--create", "feature");
        commitFile(colleague, "b.txt", "1", "second");
        git(colleague, "push", "origin", "feature");
        Path repository = cloneOf(remote, "repo");
        // Even if the remote's main branch is the one to be deleted.
        git(repository, "symbolic-ref", "refs/remotes/origin/HEAD", "refs/remotes/origin/feature");

        Branch feature = branch(repository, "origin/feature");
        assertEquals(1, operations.countExclusiveCommits(repository, feature));
        git(repository, "branch", "copy", "origin/feature", "--no-track");
        assertEquals(0, operations.countExclusiveCommits(repository, feature));
    }
}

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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BranchProtectionTest extends GitTestCase {

    private Path remote;
    private Path repository;
    private BranchProtection protection;

    @BeforeEach
    void protectMaster() throws IOException {
        remote = createRemote("remote.git");
        repository = cloneOf(remote, "my repo");
        protection = new BranchProtection();
        protection.protect(repository, "master");
    }

    @Test
    void savesPathTabAndBranch() throws IOException {
        protection.protect(repository, "master");
        assertEquals(repository + "\tmaster\n", Files.readString(homeFile("ezofagit-protected-repos.txt")));
        protection.unprotect(repository, "master");
        assertEquals(List.of(), protection.list(repository));
    }

    @Test
    void acceptsAFileEditedByHand() throws IOException {
        String path = repository.toString();
        // Windows ignores case in paths; on Linux, it would be another folder.
        String line = (OperatingSystem.isWindows() ? path.toUpperCase(Locale.ROOT) : path) + " master\r\n";
        Files.writeString(homeFile("ezofagit-protected-repos.txt"), line);
        assertEquals(List.of("master"), protection.list(repository));
    }

    @Test
    void refusesToCommitMergePublishAndDelete() throws IOException {
        git(repository, "branch", "other");
        Files.writeString(repository.resolve("a.txt"), "two\n");
        git(repository, "add", "a.txt");
        String before = git(repository, "rev-parse", "master");

        assertThrows(IOException.class, () -> new StagingArea().commit(repository, "message"));
        assertThrows(IOException.class, () -> new BranchOperations().merge(repository, new Branch("other", false)));
        assertThrows(IOException.class, () -> new BranchOperations().delete(repository, "master"));
        assertThrows(IOException.class, () -> new Synchronization().push(repository));
        assertThrows(IOException.class, () -> new Synchronization().publish(repository, "origin"));
        assertEquals(before, git(repository, "rev-parse", "master"));
    }

    @Test
    void refusesIfTheProtectionFileCannotBeRead() throws IOException {
        Files.write(homeFile("ezofagit-protected-repos.txt"), new byte[] {(byte) 0xff, 'a'});
        assertThrows(IOException.class, () -> new StagingArea().commit(repository, "message"));
    }

    @Test
    void refusesAPushFromAnotherBranchThatWouldChangeIt() throws IOException {
        git(repository, "switch", "--create", "other", "--track", "origin/master");
        git(repository, "config", "push.default", "upstream");
        commitFile(repository, "a.txt", "two\n", "second");
        assertThrows(IOException.class, () -> new Synchronization().push(repository));
        assertEquals("first", lastMessage(remote, "master"));
    }

    @Test
    void acceptsCommitsPulledFromTheRemote() throws IOException {
        pushFromColleague();
        new Synchronization().pull(repository);
        assertEquals("from the colleague", lastMessage(repository, "master"));
    }

    @Test
    void refusesAPullThatWouldCreateAMerge() throws IOException {
        commitFile(repository, "b.txt", "mine\n", "mine");
        pushFromColleague();
        assertThrows(IOException.class, () -> new Synchronization().pull(repository));
        assertEquals("mine", lastMessage(repository, "master"));
        assertEquals(OngoingOperation.NONE, OngoingOperation.read(repository));
    }

    @Test
    void refusesToContinueItsRebaseButAllowsAborting() throws IOException {
        git(repository, "switch", "--create", "other");
        commitFile(repository, "a.txt", "other\n", "other");
        git(repository, "switch", "master");
        commitFile(repository, "a.txt", "master\n", "master");
        assertFalse(gitAccepts(repository, "rebase", "other"));
        assertThrows(IOException.class, () -> new BranchOperations().continueRebase(repository));
        new BranchOperations().abortRebase(repository);
        assertEquals("master", lastMessage(repository, "HEAD"));
    }

    @Test
    void otherBranchesStayFree() throws IOException {
        new BranchOperations().create(repository, "other");
        Files.writeString(repository.resolve("a.txt"), "two\n");
        git(repository, "add", "a.txt");
        new StagingArea().commit(repository, "second");
        new Synchronization().publish(repository, "origin");
        assertEquals("second", lastMessage(remote, "other"));
    }

    private void pushFromColleague() throws IOException {
        Path colleague = cloneOf(remote, "colleague");
        commitFile(colleague, "a.txt", "two\n", "from the colleague");
        git(colleague, "push");
    }
}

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
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.allantaborda.ezofagit.business.ChangedFile.State;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** What git itself refuses, as in a terminal. Requires git 2.54, the first version that runs these hooks. */
class ProtectionHooksTest extends GitTestCase {

    private Path remote;
    private Path repository;
    private BranchProtection protection;

    @BeforeEach
    void protectMasterWithHooks() throws IOException {
        useSettings(true);
        remote = createRemote("remote.git");
        repository = cloneOf(remote, "my [repo] ção");
        protection = new BranchProtection();
        protection.protect(repository, "master");
        assumeTrue(protection.appliesOutsideProgram(repository), "The installed git does not support these hooks");
    }

    @Test
    void gitRefusesToCommitEvenSkippingTheCommitHooks() throws IOException {
        GitCommand commit = GitCommand.run(repository, "commit", "--allow-empty", "-m", "x");
        IOException error = assertThrows(IOException.class, commit::outputOrThrow);
        assertTrue(error.getMessage().contains("EzofaGit: The branch is protected: master"));
        assertFalse(gitAccepts(repository, "commit", "--no-verify", "--allow-empty", "-m", "x"));
        assertEquals("first", lastMessage(repository, "master"));
    }

    @Test
    void gitRefusesToDeleteRenameAndRewrite() throws IOException {
        git(repository, "switch", "--create", "other");
        commitFile(repository, "a.txt", "two\n", "second");
        assertFalse(gitAccepts(repository, "branch", "-D", "master"));
        assertFalse(gitAccepts(repository, "branch", "-m", "master", "renamed"));
        assertFalse(gitAccepts(repository, "branch", "-f", "master", "other"));
        assertEquals("first", lastMessage(repository, "master"));
    }

    @Test
    void refusedFastForwardMergeCanBeUndone() throws IOException {
        git(repository, "switch", "--create", "other");
        commitFile(repository, "a.txt", "two\n", "second");
        git(repository, "switch", "master");
        Files.writeString(repository.resolve("staged.txt"), "mine");
        git(repository, "add", "staged.txt");

        assertFalse(gitAccepts(repository, "merge", "other"));
        assertEquals("first", lastMessage(repository, "master"));
        git(repository, "read-tree", "-m", "-u", "other", "HEAD"); // The command suggested by the hook.
        assertEquals("one\n", Files.readString(repository.resolve("a.txt")).replace("\r", ""));
        assertEquals(List.of(new ChangedFile(State.NEW, "staged.txt", null)),
                RepositoryChanges.read(repository).getStaged());
    }

    @Test
    void gitRefusesToPushToIt() throws IOException {
        git(repository, "switch", "--create", "other");
        commitFile(repository, "a.txt", "two\n", "second");
        assertFalse(gitAccepts(repository, "push", "origin", "other:master"));
        assertTrue(gitAccepts(repository, "push", "origin", "other"));
        assertEquals("first", lastMessage(remote, "master"));
    }

    @Test
    void gitStillPullsAndCleansUp() throws IOException {
        Path colleague = cloneOf(remote, "colleague");
        commitFile(colleague, "a.txt", "two\n", "second");
        git(colleague, "push");
        git(repository, "pull");
        assertEquals("second", lastMessage(repository, "master"));

        // git gc copies the branch to another file and deletes the original one. If a hook refuses the deletion,
        // git only shows its message, without failing.
        assertEquals("", GitCommand.run(repository, "gc", "--quiet").fullTextOrThrow());
        assertFalse(Files.exists(repository.resolve(".git").resolve("refs").resolve("heads").resolve("master")));
        assertEquals("second", lastMessage(repository, "master"));
    }

    @Test
    void keepsTheHooksThatTheRepositoryAlreadyHas() throws IOException {
        Path hook = repository.resolve(".git").resolve("hooks").resolve("pre-commit");
        Files.createDirectories(hook.getParent());
        Files.writeString(hook, "#!/bin/sh\necho ran > own-hook.txt\n");
        assertTrue(hook.toFile().setExecutable(true));
        git(repository, "switch", "--create", "other");
        git(repository, "commit", "--allow-empty", "-m", "second");
        assertTrue(Files.exists(repository.resolve("own-hook.txt")));
    }

    @Test
    void unprotectingRemovesEverything() throws IOException {
        protection.unprotect(repository, "master");
        assertNoHooks();
        assertTrue(gitAccepts(repository, "commit", "--allow-empty", "-m", "x"));
    }

    @Test
    void turningTheSettingOffRemovesThemFromAllRepositories() throws IOException {
        useSettings(false);
        assertEquals(1, protection.updateAllHooks());
        assertNoHooks();
        useSettings(true);
        protection.updateAllHooks();
        assertFalse(gitAccepts(repository, "commit", "--allow-empty", "-m", "x"));
    }

    private void assertNoHooks() throws IOException {
        assertFalse(gitAccepts(repository, "config", "--local", "--get-all", "include.path"));
        assertFalse(Files.exists(repository.resolve(".git").resolve("ezofagit-protection.config")));
    }
}

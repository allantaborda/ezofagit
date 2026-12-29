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

import java.io.IOException;
import java.nio.file.Path;

/** Operations on the local branches of a repository. */
public class BranchOperations {

    private final Synchronization synchronization = new Synchronization();
    private final BranchProtection protection = new BranchProtection();

    /** Creates the branch from the current one and switches to it, keeping uncommitted changes. */
    public String create(Path repository, String branch) throws IOException {
        return GitCommand.run(repository, "switch", "--create", branch).fullTextOrThrow();
    }

    /**
     * Switches to the branch. If it is remote, first creates a local one with the same name that tracks it.
     * Git refuses to switch if that would overwrite uncommitted changes.
     */
    public String switchTo(Path repository, Branch branch) throws IOException {
        if (branch.isRemote()) {
            return GitCommand.run(repository, "switch", "--track", "refs/remotes/" + branch.getName())
                    .fullTextOrThrow();
        }
        // --no-guess prevents git from creating a branch from the remote if the local one no longer exists.
        return GitCommand.run(repository, "switch", "--no-guess", branch.getName()).fullTextOrThrow();
    }

    /**
     * Counts the commits that exist only in the branch: they are not in any other branch, local or remote, nor
     * in tags.
     */
    public int countExclusiveCommits(Path repository, String branch) throws IOException {
        // --exclude only applies to the --branches that comes right after it.
        String total = GitCommand.run(repository, "rev-list", "--count", "refs/heads/" + branch,
                "--not", "--exclude=" + branch, "--branches", "--remotes", "--tags").outputOrThrow();
        return Integer.parseInt(total.trim());
    }

    /**
     * Deletes the local branch, even if it has commits that are nowhere else. The caller must ask for
     * confirmation first, using {@link #countExclusiveCommits}.
     */
    public String delete(Path repository, String branch) throws IOException {
        protection.requireUnprotected(repository, branch);
        return GitCommand.run(repository, "branch", "-D", "--", branch).fullTextOrThrow();
    }

    /**
     * Merges the given branch into the current one and returns the text written by git. If it is remote, first
     * updates the branches of its remote, to merge the latest version, and does not create a local one. If the
     * update fails, the merge is not done.
     */
    public String merge(Path repository, Branch branch) throws IOException {
        protection.requireCurrentUnprotected(repository);
        String updateOutput = "";
        if (branch.isRemote()) {
            String remoteName = synchronization.findRemote(repository, branch);
            if (remoteName != null) {
                updateOutput = synchronization.updateBranches(repository, remoteName) + "\n";
            }
        }
        // --no-edit prevents git from opening an editor for the message.
        return updateOutput + GitCommand.run(repository,
                "merge", "--no-edit", mergeReference(repository, branch)).fullTextOrThrow();
    }

    /** Undoes the ongoing merge, going back to the state before it. What was already resolved is lost. */
    public void abortMerge(Path repository) throws IOException {
        GitCommand.run(repository, "merge", "--abort").outputOrThrow();
    }

    /**
     * Goes on with the rebase after the conflicts are resolved and staged, keeping the original message of
     * each commit. It can stop again if another commit also has conflicts.
     */
    public String continueRebase(Path repository) throws IOException {
        protection.requireCurrentUnprotected(repository);
        return GitCommand.run(repository, "rebase", "--continue").fullTextOrThrow();
    }

    /** Undoes the ongoing rebase, going back to the branch and to the state before it. */
    public void abortRebase(Path repository) throws IOException {
        GitCommand.run(repository, "rebase", "--abort").outputOrThrow();
    }

    /**
     * Git prefers tags and then local branches when names are the same. The full name solves this, but it is
     * only used in that case because it also appears in the message of the merge commit.
     */
    private static String mergeReference(Path repository, Branch branch) throws IOException {
        String name = branch.getName();
        boolean ambiguous = exists(repository, "refs/tags/" + name)
                || branch.isRemote() && exists(repository, "refs/heads/" + name);
        if (!ambiguous) {
            return name;
        }
        return (branch.isRemote() ? "refs/remotes/" : "refs/heads/") + name;
    }

    private static boolean exists(Path repository, String reference) throws IOException {
        return GitCommand.run(repository, "show-ref", "--verify", "--quiet", reference).succeeded();
    }
}

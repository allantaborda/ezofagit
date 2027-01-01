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

import com.allantaborda.ezofagit.business.ChangedFile.State;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Moves files in and out of the staging area and commits them. Does not change the contents of the files in
 * the working tree.
 */
public class StagingArea {

    private final BranchProtection protection = new BranchProtection();

    /** For files in conflict, this is the same as marking the conflict as resolved. */
    public void add(Path repository, List<ChangedFile> files) throws IOException {
        GitCommand.runWithPaths(repository, pathsOf(files), "add", "--all");
    }

    public void remove(Path repository, List<ChangedFile> files) throws IOException {
        // Uses reset instead of restore because it also works in repositories without commits.
        GitCommand.runWithPaths(repository, pathsOf(files), "reset", "--quiet");
    }

    /** Commits what is staged and returns the summary written by git. */
    public String commit(Path repository, String message) throws IOException {
        requireCanCommit(repository, message);
        return GitCommand.runWithInput(repository, message, "commit", "--file=-").outputOrThrow().trim();
    }

    /**
     * Replaces the last commit with another one, which has the given message and also includes what is staged.
     * Refuses if the commit has already been sent to a remote.
     */
    public String amend(Path repository, String message) throws IOException {
        requireCanCommit(repository, message);
        if (RepositoryBranches.isLastCommitPublished(repository)) {
            throw new IOException(Texts.get("reason.already_published"));
        }
        return GitCommand.runWithInput(repository, message, "commit", "--amend", "--file=-").outputOrThrow().trim();
    }

    public String readLastMessage(Path repository) throws IOException {
        return GitCommand.run(repository, "log", "-1", "--no-color", "--no-show-signature", "--encoding=UTF-8",
                "--format=%B").outputOrThrow().stripTrailing();
    }

    private void requireCanCommit(Path repository, String message) throws IOException {
        if (message.isBlank()) {
            throw new IOException(Texts.get("reason.empty_message"));
        }
        protection.requireCurrentUnprotected(repository);
    }

    private static List<String> pathsOf(List<ChangedFile> files) {
        List<String> paths = new ArrayList<>();
        for (ChangedFile file : files) {
            paths.add(file.getPath());
            if (file.getState() == State.RENAMED) {
                // A rename is two changes: the new path and the removal of the old one.
                paths.add(file.getOriginalPath());
            }
        }
        return paths;
    }
}

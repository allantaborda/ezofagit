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
import java.nio.file.Files;
import java.nio.file.Path;

/** Git operation that stopped, usually because of a conflict, and has not been finished or aborted yet. */
public enum OngoingOperation {
    NONE, MERGE, REBASE;

    /** Recognizes the operation by the files that git keeps until it ends. */
    static OngoingOperation read(Path repository) throws IOException {
        // --git-path also finds the files in worktrees, which do not have a .git folder of their own.
        String[] paths = GitCommand.run(repository, "rev-parse", "--git-path", "MERGE_HEAD",
                "--git-path", "rebase-merge", "--git-path", "rebase-apply").outputOrThrow().split("\r?\n");
        Path mergeHead = repository.resolve(paths[0]);
        Path rebaseMerge = repository.resolve(paths[1]);
        Path rebaseApply = repository.resolve(paths[2]);

        // git am also uses the rebase-apply folder, but with a file called applying.
        boolean rebaseWithApply = Files.exists(rebaseApply) && !Files.exists(rebaseApply.resolve("applying"));
        // Rebase comes first because there can be a merge among its steps.
        if (Files.exists(rebaseMerge) || rebaseWithApply) {
            return REBASE;
        }
        return Files.exists(mergeHead) ? MERGE : NONE;
    }

    /** Returns the name of the branch that the ongoing rebase is rewriting or null if there is none. */
    static String readBranchBeingRebased(Path repository) throws IOException {
        String[] paths = GitCommand.run(repository, "rev-parse", "--git-path", "rebase-merge/head-name",
                "--git-path", "rebase-apply/head-name").outputOrThrow().split("\r?\n");
        for (String path : paths) {
            Path file = repository.resolve(path);
            if (Files.exists(file)) {
                String reference = Files.readString(file).trim();
                // Without a branch, git writes "detached HEAD".
                return reference.startsWith("refs/heads/") ? reference.substring("refs/heads/".length()) : null;
            }
        }
        return null;
    }
}

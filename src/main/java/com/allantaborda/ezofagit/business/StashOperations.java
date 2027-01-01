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

/** Saves uncommitted changes, leaving the files as in the last commit, and restores them later. */
public class StashOperations {

    /** Returns the stashes of the repository, from newest to oldest. */
    public List<Stash> list(Path repository) throws IOException {
        // The same separators used in the history.
        String output = GitCommand.run(repository, "stash", "list", "-z", "--no-color", "--no-show-signature",
                "--encoding=UTF-8", "--date=format-local:" + Texts.get("format.date"),
                "--format=%H%x1f%cd%x1f%gs").outputOrThrow();
        List<Stash> stashes = new ArrayList<>();
        for (String item : output.split("\0")) {
            String[] fields = item.split("\u001f", 3);
            if (fields.length == 3) {
                stashes.add(new Stash(fields[0].trim(), fields[1], fields[2].trim()));
            }
        }
        return stashes;
    }

    /** Saves all the changes, staged or not, including new files. The description can be blank. */
    public String save(Path repository, String description) throws IOException {
        if (OngoingOperation.read(repository) != OngoingOperation.NONE) {
            // Git would save the files but forget the merge, which could no longer be finished.
            throw new IOException(Texts.get("reason.stash_ongoing"));
        }
        List<String> command = new ArrayList<>(List.of("stash", "push", "--include-untracked"));
        if (!description.isBlank()) {
            // Git only accepts the description as an argument, and Java does not pass quotation marks correctly in
            // arguments on Windows.
            command.add("--message=" + description.trim().replace('"', '\''));
        }
        return GitCommand.run(repository, command.toArray(new String[0])).fullTextOrThrow();
    }

    /**
     * Returns the changes to the files and removes the stash from the list. If there are conflicts, git marks
     * them in the files and keeps the stash.
     */
    public String restore(Path repository, Stash stash) throws IOException {
        String reference = find(repository, stash);
        String before = readState(repository);
        GitCommand restore = GitCommand.run(repository, "stash", "pop", "--index", reference);
        if (!restore.succeeded() && readState(repository).equals(before)) {
            // Git refuses everything if it cannot stage again what was staged. Without this option, the changes
            // return as unstaged.
            restore = GitCommand.run(repository, "stash", "pop", reference);
        }
        if (!restore.succeeded() && !readState(repository).equals(before) && hasConflicts(repository)) {
            return restore.fullText() + "\n" + Texts.get("notice.stash_conflict");
        }
        return restore.fullTextOrThrow();
    }

    /** Deletes the stash without restoring it. */
    public String delete(Path repository, Stash stash) throws IOException {
        return GitCommand.run(repository, "stash", "drop", find(repository, stash)).fullTextOrThrow();
    }

    /** Returns the current position of the stash, which may have changed since the list was read. */
    private String find(Path repository, Stash stash) throws IOException {
        List<Stash> stashes = list(repository);
        for (int i = 0; i < stashes.size(); i++) {
            if (stashes.get(i).getHash().equals(stash.getHash())) {
                return "stash@{" + i + "}";
            }
        }
        throw new IOException(Texts.get("reason.stash_not_found"));
    }

    private static String readState(Path repository) throws IOException {
        return GitCommand.run(repository, "status", "--porcelain", "--untracked-files=all").outputOrThrow();
    }

    private static boolean hasConflicts(Path repository) throws IOException {
        return RepositoryChanges.read(repository).getUnstaged().stream()
                .anyMatch(file -> file.getState() == State.IN_CONFLICT);
    }
}

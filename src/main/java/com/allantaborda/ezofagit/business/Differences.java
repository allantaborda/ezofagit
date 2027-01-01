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

/** Reads what changed in a file or commit, in git diff format. */
public class Differences {

    /** Changes that are not staged yet. In a new file, all the contents appear as added. */
    public String readUnstaged(Path repository, ChangedFile file) throws IOException {
        String path = file.getPath();
        if (path.endsWith("/")) {
            throw new IOException(Texts.get("reason.other_repository", path));
        }
        if (file.getState() == State.NEW) {
            // Git does not know the file yet, so it is compared with an empty one.
            return run(repository, "--no-index", "--", "/dev/null", path);
        }
        return run(repository, withPaths(file));
    }

    /** Changes that will be part of the next commit. */
    public String readStaged(Path repository, ChangedFile file) throws IOException {
        return run(repository, withPaths(file, "--cached", "--find-renames"));
    }

    /**
     * Details, message, file summary and changes of a commit. For a merge, shows what it brought to the
     * branch, since by default git would only show the parts that had conflicts.
     */
    public String readCommit(Path repository, Commit commit) throws IOException {
        // The message is indented, as in git show, so as not to be confused with the lines of the differences.
        return GitCommand.run(repository, "show", "--no-ext-diff", "--no-color", "--no-show-signature",
                "--encoding=UTF-8", "--diff-merges=first-parent", "--stat=120", "--patch",
                "--date=format-local:" + Texts.get("format.date"),
                "--format=" + Texts.get("format.commit") + "%n%n%w(0,4,4)%B", commit.getHash(), "--")
                .outputOrThrow();
    }

    /** All the saved changes, staged or not, compared with the commit on which they were made. */
    public String readStash(Path repository, Stash stash) throws IOException {
        // A stash is a commit. Its first parent is the one on which the changes were made and the third, which
        // may not exist, has only the new files.
        String text = run(repository, stash.getHash() + "^1", stash.getHash(), "--");
        String newFiles = stash.getHash() + "^3";
        if (GitCommand.run(repository, "rev-parse", "--verify", "--quiet", newFiles).succeeded()) {
            text += GitCommand.run(repository, "diff-tree", "--root", "--no-commit-id", "--patch", "-r",
                    "--no-ext-diff", "--no-color", newFiles, "--").outputOrThrow();
        }
        return text;
    }

    private static String[] withPaths(ChangedFile file, String... options) {
        List<String> arguments = new ArrayList<>(List.of(options));
        arguments.add("--");
        arguments.add(file.getPath());
        if (file.getOriginalPath() != null) {
            arguments.add(file.getOriginalPath());
        }
        return arguments.toArray(new String[0]);
    }

    private static String run(Path repository, String... arguments) throws IOException {
        List<String> command = new ArrayList<>(
                List.of("--no-optional-locks", "--literal-pathspecs", "diff", "--no-ext-diff", "--no-color"));
        command.addAll(List.of(arguments));
        return GitCommand.run(repository, command.toArray(new String[0])).diffOutputOrThrow();
    }
}

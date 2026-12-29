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
import java.util.Collections;
import java.util.List;
import java.util.Set;

/** Changed files of a repository, split between unstaged and staged. */
public class RepositoryChanges {

    /** Combinations that git status uses for files with merge conflicts. */
    private static final Set<String> CONFLICTS = Set.of("DD", "AU", "UD", "UA", "DU", "AA", "UU");

    private final List<ChangedFile> unstaged = new ArrayList<>();
    private final List<ChangedFile> staged = new ArrayList<>();

    private RepositoryChanges() {
    }

    public static RepositoryChanges read(Path repository) throws IOException {
        // --no-optional-locks avoids disturbing another git running in the same repository.
        String output = GitCommand.run(repository, "--no-optional-locks",
                "status", "--porcelain=v1", "-z", "--untracked-files=all").outputOrThrow();
        return parse(output);
    }

    /** Returns the git status text, as it appears in the terminal. */
    public static String readStatus(Path repository) throws IOException {
        return GitCommand.run(repository, "status").fullTextOrThrow();
    }

    /**
     * Each item is "XY path", where X is the staged state and Y the unstaged one. For renamed or copied files,
     * the next item is the original path.
     */
    private static RepositoryChanges parse(String output) throws IOException {
        RepositoryChanges changes = new RepositoryChanges();
        String[] items = output.split("\0");
        for (int i = 0; i < items.length; i++) {
            if (items[i].isEmpty()) {
                continue;
            }
            String code = items[i].substring(0, 2);
            String path = items[i].substring(3);
            if (code.equals("??")) {
                changes.unstaged.add(new ChangedFile(State.NEW, path, null));
            } else if (CONFLICTS.contains(code)) {
                changes.unstaged.add(new ChangedFile(State.IN_CONFLICT, path, null));
            } else {
                boolean hasOriginal = code.contains("R") || code.contains("C");
                String original = hasOriginal ? items[++i] : null;
                add(changes.staged, code.charAt(0), path, original);
                add(changes.unstaged, code.charAt(1), path, original);
            }
        }
        return changes;
    }

    private static void add(List<ChangedFile> list, char code, String path, String original)
            throws IOException {
        if (code == ' ') {
            return;
        }
        State state = stateOf(code);
        boolean keepsOriginal = state == State.RENAMED || state == State.COPIED;
        list.add(new ChangedFile(state, path, keepsOriginal ? original : null));
    }

    private static State stateOf(char code) throws IOException {
        switch (code) {
            case 'A': return State.NEW;
            case 'M': return State.MODIFIED;
            case 'D': return State.DELETED;
            case 'R': return State.RENAMED;
            case 'C': return State.COPIED;
            case 'T': return State.TYPE_CHANGED;
            default: throw new IOException(Texts.get("reason.unknown_state", code));
        }
    }

    public List<ChangedFile> getUnstaged() {
        return Collections.unmodifiableList(unstaged);
    }

    public List<ChangedFile> getStaged() {
        return Collections.unmodifiableList(staged);
    }
}

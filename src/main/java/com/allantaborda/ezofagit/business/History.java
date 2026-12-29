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
import java.util.ArrayList;
import java.util.List;

/** Reads the commit history. */
public class History {

    public static final int MAX_COMMITS = 200;

    /** Returns the last commits of the current branch, from newest to oldest. */
    public List<Commit> read(Path repository) throws IOException {
        // The fields are separated by a control character (0x1F), which does not appear in ordinary text, and
        // the commits by a null character (-z).
        String output = GitCommand.run(repository, "log", "-z", "--max-count=" + MAX_COMMITS,
                "--no-color", "--no-show-signature", "--encoding=UTF-8",
                "--date=format-local:" + Texts.get("format.date"),
                "--format=%h%x1f%ad%x1f%an%x1f%s%x1f%B").outputOrThrow();

        List<Commit> commits = new ArrayList<>();
        for (String item : output.split("\0")) {
            String[] fields = item.split("\u001f", 5);
            if (fields.length == 5) {
                commits.add(new Commit(fields[0].trim(), fields[1], fields[2], fields[3], fields[4].stripTrailing()));
            }
        }
        return commits;
    }
}

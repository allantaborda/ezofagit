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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

/** Adds new files to the .gitignore at the root of the repository, so that git stops listing them. */
public class IgnoredFiles {

    /** Ignoring has no effect on files that git already controls. */
    public boolean canIgnore(List<ChangedFile> files) {
        return !files.isEmpty() && files.stream().allMatch(file -> file.getState() == State.NEW);
    }

    /** Keeps what .gitignore already has, including its line breaks, and creates it if it does not exist. */
    public void ignore(Path repository, List<ChangedFile> files) throws IOException {
        Path gitignore = repository.resolve(".gitignore");
        // The content is only examined, so any encoding that keeps one character per byte will do.
        String current = Files.exists(gitignore)
                ? new String(Files.readAllBytes(gitignore), StandardCharsets.ISO_8859_1) : "";
        String lineBreak = current.contains("\r\n") ? "\r\n" : "\n";

        StringBuilder added = new StringBuilder();
        if (!current.isEmpty() && !current.endsWith("\n")) {
            added.append(lineBreak);
        }
        for (ChangedFile file : files) {
            added.append(patternOf(file.getPath())).append(lineBreak);
        }
        Files.write(gitignore, added.toString().getBytes(StandardCharsets.UTF_8),
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    /** The slash at the start makes the pattern apply only to this path, not to others with the same name. */
    private static String patternOf(String path) {
        String escaped = path.replaceAll("[\\\\*?\\[]", "\\\\$0");
        // Git ignores spaces at the end of the line, unless they are escaped.
        return "/" + (escaped.endsWith(" ") ? escaped.substring(0, escaped.length() - 1) + "\\ " : escaped);
    }
}

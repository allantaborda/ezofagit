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

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/** UTF-8 text file in the user's home folder, with one item per line and Unix line endings. */
class UserFile {

    private final Path file;
    private final Path oldFile;

    UserFile(String name) {
        this(name, null);
    }

    /** {@code oldName} is the name used in earlier versions or null if the file was never renamed. */
    UserFile(String name, String oldName) {
        String folder = System.getProperty("user.home");
        file = Paths.get(folder, name);
        oldFile = oldName != null ? Paths.get(folder, oldName) : null;
    }

    /** Returns the lines that are not blank; the list is empty if the file does not exist. */
    List<String> read() throws IOException {
        renameOld();
        List<String> lines = new ArrayList<>();
        if (Files.exists(file)) {
            for (String line : Files.readAllLines(file)) {
                if (!line.isBlank()) {
                    lines.add(line.trim());
                }
            }
        }
        return lines;
    }

    void write(List<String> lines) throws IOException {
        StringBuilder content = new StringBuilder();
        for (String line : lines) {
            content.append(line).append('\n');
        }
        Files.writeString(file, content);
    }

    private void renameOld() throws IOException {
        if (oldFile != null && !Files.exists(file) && Files.exists(oldFile)) {
            Files.move(oldFile, file);
        }
    }

    /** File compares paths the way the system does: on Windows, it ignores case. */
    static boolean samePath(String a, String b) {
        return new File(a).equals(new File(b));
    }
}

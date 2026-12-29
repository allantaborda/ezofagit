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
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/** Differences between Windows and the other systems, which are treated as Linux. */
final class OperatingSystem {

    private OperatingSystem() {
    }

    static boolean isWindows() {
        return System.getProperty("os.name").startsWith("Windows");
    }

    /** Returns the folders of the PATH, in which the system looks for programs. */
    static List<Path> programFolders() {
        List<Path> folders = new ArrayList<>();
        String path = System.getenv("PATH");
        if (path != null) {
            for (String entry : path.split(File.pathSeparator)) {
                String folder = entry.replace("\"", "").trim();
                try {
                    if (!folder.isEmpty()) {
                        folders.add(Paths.get(folder));
                    }
                } catch (InvalidPathException e) {
                    // Invalid entry in the PATH: there is nothing to look for in it.
                }
            }
        }
        return folders;
    }

    /** Returns the program in the first of the folders that has it or null if none does. */
    static Path findProgram(String name, List<Path> folders) {
        for (Path folder : folders) {
            Path program = folder.resolve(name);
            if (Files.isRegularFile(program) && Files.isExecutable(program)) {
                return program;
            }
        }
        return null;
    }

    /** Moves the file to the trash with the tool of the Linux desktops, which Java 11 does not support. */
    static boolean moveToLinuxTrash(Path file) throws IOException {
        Path gio = findProgram("gio", programFolders());
        if (gio == null) {
            return false;
        }
        Process process = new ProcessBuilder(gio.toString(), "trash", "--", file.toString())
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(ProcessBuilder.Redirect.DISCARD)
                .start();
        try {
            return process.waitFor() == 0;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}

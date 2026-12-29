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
import java.lang.ProcessBuilder.Redirect;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Opens the external Git tools in a folder. */
public class GitTools {

    /**
     * Terminals of the Linux desktops and the option with which each one receives the initial folder. The first one is
     * the terminal chosen by the user on Debian and Ubuntu; the ones without an option use the current folder.
     */
    private static final String[][] LINUX_TERMINALS = {
        {"x-terminal-emulator"},
        {"ptyxis", "--new-window", "--working-directory"},
        {"kgx", "--working-directory"},
        {"gnome-terminal", "--working-directory"},
        {"konsole", "--workdir"},
        {"xfce4-terminal", "--working-directory"},
        {"mate-terminal", "--working-directory"},
        {"tilix", "--working-directory"},
        {"lxterminal", "--working-directory"},
        {"qterminal", "--workdir"},
        {"xterm"}
    };

    /** Name of the terminal, which is the same in all languages. */
    public static String getTerminalName() {
        return OperatingSystem.isWindows() ? "Git Bash" : "Terminal";
    }

    /** Opens Git Bash or, on Linux, the terminal of the desktop. */
    public void openTerminal(Path folder) throws IOException {
        validateFolder(folder);
        List<String> command = OperatingSystem.isWindows()
                ? List.of(GitInstallation.locate().gitBash().toString())
                : linuxTerminalCommand(folder, OperatingSystem.programFolders());
        start(command, folder);
    }

    static List<String> linuxTerminalCommand(Path folder, List<Path> programFolders) throws IOException {
        for (String[] terminal : LINUX_TERMINALS) {
            Path program = OperatingSystem.findProgram(terminal[0], programFolders);
            if (program != null) {
                List<String> command = new ArrayList<>(List.of(terminal));
                command.set(0, program.toString());
                if (terminal.length > 1) {
                    command.add(folder.toString());
                }
                return command;
            }
        }
        throw new IOException(Texts.get("reason.terminal_not_found"));
    }

    /** Gitk only works inside a repository, unlike the terminal. */
    public void openGitk(Path folder) throws IOException {
        validateFolder(folder);
        if (!isInRepository(folder)) {
            throw new IOException(Texts.get("reason.outside_repository", folder));
        }
        start(List.of(GitInstallation.locate().gitk().toString()), folder);
    }

    /** Returns the Git installation folder that is or contains the given folder. */
    public static Path findInstallation(Path folder) throws IOException {
        return GitInstallation.locateIn(folder.toString()).getFolder();
    }

    private static void validateFolder(Path folder) throws IOException {
        if (!Files.isDirectory(folder)) {
            throw new IOException(Texts.get("reason.folder_not_found", folder));
        }
    }

    /** .git can be a file (worktrees and submodules), so it is enough that it exists. */
    private static boolean isInRepository(Path folder) {
        for (Path current = folder.toAbsolutePath(); current != null; current = current.getParent()) {
            if (Files.exists(current.resolve(".git"))) {
                return true;
            }
        }
        return false;
    }

    private static void start(List<String> command, Path folder) throws IOException {
        ProcessBuilder builder = new ProcessBuilder(command)
                .directory(folder.toFile())
                .redirectOutput(Redirect.DISCARD)
                .redirectError(Redirect.DISCARD);
        if (!OperatingSystem.isWindows()) {
            // Programs can prefer this variable to the current folder, and Java does not update it.
            builder.environment().put("PWD", folder.toString());
        }
        builder.start();
    }
}

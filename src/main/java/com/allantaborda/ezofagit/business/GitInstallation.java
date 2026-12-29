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
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Locates the programs of the Git installation: Git for Windows or, on Linux, the folder that contains bin/git, such
 * as /usr.
 */
class GitInstallation {

    private final Path folder;

    private GitInstallation(Path folder) {
        this.folder = folder;
    }

    /** Returns the installation defined in the settings. */
    static GitInstallation locate() throws IOException {
        Settings settings = Settings.getCurrent();
        return settings.isUseSystemGit() ? locateInSystem() : locateIn(settings.getGitPath());
    }

    /** Accepts the installation folder or any folder inside it, such as bin. */
    static GitInstallation locateIn(String chosenFolder) throws IOException {
        GitInstallation installation = findFrom(Paths.get(chosenFolder));
        if (installation == null) {
            throw new IOException(Texts.get("reason.git_not_found_in", chosenFolder, productName()));
        }
        return installation;
    }

    /** Looks first based on the git found in the PATH and then in the default installation folders. */
    private static GitInstallation locateInSystem() throws IOException {
        for (Path programs : OperatingSystem.programFolders()) {
            if (Files.isRegularFile(programs.resolve(OperatingSystem.isWindows() ? "git.exe" : "git"))) {
                GitInstallation installation = findFrom(programs);
                if (installation != null) {
                    return installation;
                }
            }
        }
        for (Path candidate : defaultFolders()) {
            GitInstallation installation = new GitInstallation(candidate);
            if (installation.isValid()) {
                return installation;
            }
        }
        throw new IOException(Texts.get("reason.git_not_found", productName()));
    }

    /**
     * Looks in the folder and in those above it, since git is in subfolders of the installation, such as bin or, on
     * Windows, cmd and ucrt64\bin. Returns null if there is no installation.
     */
    private static GitInstallation findFrom(Path start) {
        for (Path current = start; current != null; current = current.getParent()) {
            GitInstallation installation = new GitInstallation(current);
            if (installation.isValid()) {
                return installation;
            }
        }
        return null;
    }

    private boolean isValid() {
        return Files.isRegularFile(git()) && (!OperatingSystem.isWindows() || Files.isRegularFile(gitBash()));
    }

    private static String productName() {
        return OperatingSystem.isWindows() ? "Git for Windows" : "Git";
    }

    Path getFolder() {
        return folder;
    }

    Path git() {
        return OperatingSystem.isWindows() ? folder.resolve("cmd").resolve("git.exe")
                : folder.resolve("bin").resolve("git");
    }

    /** Only exists on Windows. */
    Path gitBash() {
        return folder.resolve("git-bash.exe");
    }

    /** On Linux, Gitk is usually a separate package, so it may be missing or be in another folder. */
    Path gitk() throws IOException {
        if (OperatingSystem.isWindows()) {
            return folder.resolve("cmd").resolve("gitk.exe");
        }
        List<Path> folders = new ArrayList<>();
        folders.add(folder.resolve("bin"));
        folders.addAll(OperatingSystem.programFolders());
        Path gitk = OperatingSystem.findProgram("gitk", folders);
        if (gitk == null) {
            throw new IOException(Texts.get("reason.gitk_not_found"));
        }
        return gitk;
    }

    private static List<Path> defaultFolders() {
        List<Path> folders = new ArrayList<>();
        if (OperatingSystem.isWindows()) {
            addFolder(folders, "ProgramFiles", "Git");
            addFolder(folders, "ProgramFiles(x86)", "Git");
            addFolder(folders, "LOCALAPPDATA", "Programs", "Git");
        } else {
            folders.add(Paths.get("/usr"));
            folders.add(Paths.get("/usr/local"));
        }
        return folders;
    }

    private static void addFolder(List<Path> folders, String variable, String... subfolders) {
        String base = System.getenv(variable);
        if (base != null) {
            folders.add(Paths.get(base, subfolders));
        }
    }
}

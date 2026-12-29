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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class GitInstallationTest extends GitTestCase {

    @Test
    void findsTheInstallationFromAnyFolderInsideIt() throws IOException {
        Path installation = fakeInstallation();
        Path inside = Files.createDirectories(installation.resolve("ucrt64").resolve("bin"));
        assertEquals(installation, GitInstallation.locateIn(inside.toString()).getFolder());
        assertEquals(installation, GitInstallation.locateIn(installation.toString()).getFolder());
    }

    @Test
    void refusesFoldersWithoutGit() {
        assertThrows(IOException.class, () -> GitInstallation.locateIn(folder.toString()));
    }

    @Test
    void usesTheInstallationChosenInTheSettings() throws IOException {
        Path installation = fakeInstallation();
        Settings.change(new Settings(Language.ENGLISH, false, false, installation.toString()));
        assertEquals(installation, GitInstallation.locate().getFolder());
        Settings.change(new Settings(Language.ENGLISH, false, true, installation.toString()));
        assertNotEquals(installation, GitInstallation.locate().getFolder());
    }

    @Test
    void findsTheInstallationOnLinux() throws IOException {
        Path programs = Files.createDirectories(folder.resolve("usr").resolve("bin"));
        Files.createFile(programs.resolve("git"));
        Path gitk = Files.createFile(programs.resolve("gitk"));
        assertTrue(gitk.toFile().setExecutable(true));

        GitInstallation installation = asOnLinux(() -> GitInstallation.locateIn(programs.toString()));
        assertEquals(folder.resolve("usr"), installation.getFolder());
        assertEquals(programs.resolve("git"), asOnLinux(installation::git));
        assertEquals(gitk, asOnLinux(installation::gitk));
    }

    @Test
    void refusesFoldersWithoutGitOnLinux() {
        assertThrows(IOException.class, () -> asOnLinux(() -> GitInstallation.locateIn(folder.toString())));
    }

    private Path fakeInstallation() throws IOException {
        Path installation = folder.resolve("My Git");
        if (!OperatingSystem.isWindows()) {
            Files.createDirectories(installation.resolve("bin"));
            Files.createFile(installation.resolve("bin").resolve("git"));
            return installation;
        }
        Files.createDirectories(installation.resolve("cmd"));
        Files.createFile(installation.resolve("git-bash.exe"));
        Files.createFile(installation.resolve("cmd").resolve("git.exe"));
        return installation;
    }
}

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
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class CloningTest extends GitTestCase {

    private final Cloning cloning = new Cloning();

    @ParameterizedTest
    @CsvSource({
        "https://server/group/project.git, project",
        "https://server/group/project/, project",
        "git@server:project.git, project",
        "git@server:group/project.git, project",
        "C:\\repositories\\my project, my project",
        "/repositories/project/.git, project",
        "https://server/group/project.name, project.name"
    })
    void namesTheFolderAfterTheRepository(String url, String expected) throws IOException {
        assertEquals(folder.resolve(expected), cloning.targetFolder(url, folder));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/", "..", "C:\\repositories\\.."})
    void refusesAddressesWithoutAName(String url) {
        assertThrows(IOException.class, () -> cloning.targetFolder(url, folder));
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    void refusesNamesThatWindowsDoesNotAccept() {
        assertThrows(IOException.class, () -> cloning.targetFolder("https://server/a?b", folder));
    }

    @Test
    void clonesIntoTheFolder() throws IOException {
        Path remote = createRemote("my project.git");
        Path target = cloning.targetFolder(remote.toString(), Files.createDirectory(folder.resolve("ação")));
        cloning.run(remote.toString(), target);
        assertEquals("one\n", Files.readString(target.resolve("a.txt")).replace("\r", ""));
        assertEquals("origin", RepositoryBranches.read(target).getRemoteName());
    }

    @Test
    void doesNotTouchAFolderThatHasFiles() throws IOException {
        Path remote = createRemote("remote.git");
        Path target = Files.createDirectory(folder.resolve("full"));
        Files.writeString(target.resolve("mine.txt"), "mine");
        assertThrows(IOException.class, () -> cloning.run(remote.toString(), target));
        assertEquals("mine", Files.readString(target.resolve("mine.txt")));
    }
}

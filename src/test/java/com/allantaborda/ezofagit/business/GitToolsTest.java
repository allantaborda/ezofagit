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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Only the choice of the Linux terminal is covered, since opening the tools would show windows. */
class GitToolsTest extends GitTestCase {

    @Test
    void opensTheInstalledTerminalInTheFolder() throws IOException {
        Path konsole = createProgram("konsole");
        createProgram("xterm");
        assertEquals(List.of(konsole.toString(), "--workdir", folder.toString()),
                GitTools.linuxTerminalCommand(folder, List.of(folder.resolve("missing"), folder)));
    }

    @Test
    void prefersTheTerminalChosenByTheUser() throws IOException {
        createProgram("gnome-terminal");
        Path chosen = createProgram("x-terminal-emulator");
        assertEquals(List.of(chosen.toString()), GitTools.linuxTerminalCommand(folder, List.of(folder)));
    }

    @Test
    void failsWithoutAKnownTerminal() {
        assertThrows(IOException.class, () -> GitTools.linuxTerminalCommand(folder, List.of(folder)));
    }

    private Path createProgram(String name) throws IOException {
        Path program = Files.createFile(folder.resolve(name));
        assertTrue(program.toFile().setExecutable(true));
        return program;
    }
}

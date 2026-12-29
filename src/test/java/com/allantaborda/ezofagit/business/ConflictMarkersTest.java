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

import com.allantaborda.ezofagit.business.ChangedFile.State;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ConflictMarkersTest extends GitTestCase {

    @ParameterizedTest
    @CsvSource({
        "<<<<<<< HEAD, IN_CONFLICT, true",
        ">>>>>>> other, MODIFIED, true",
        "=======, IN_CONFLICT, true",
        "=======, MODIFIED, false",
        "========, IN_CONFLICT, false",
        "<<<<<<<x, IN_CONFLICT, false",
        " <<<<<<< HEAD, NEW, false"
    })
    void recognizesOnlyRealMarkers(String line, State state, boolean expected) throws IOException {
        ChangedFile file = new ChangedFile(state, "a.txt", null);
        for (String lineEnding : List.of("\n", "\r\n", "")) {
            Files.writeString(folder.resolve("a.txt"), "text\n" + line + lineEnding);
            assertEquals(expected ? List.of(file) : List.of(), new ConflictMarkers().find(folder, List.of(file)));
        }
    }

    @Test
    void ignoresFilesDeletedInTheConflict() throws IOException {
        ChangedFile file = new ChangedFile(State.IN_CONFLICT, "missing.txt", null);
        assertEquals(List.of(), new ConflictMarkers().find(folder, List.of(file)));
    }
}

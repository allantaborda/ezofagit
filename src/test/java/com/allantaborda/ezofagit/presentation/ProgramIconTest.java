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
package com.allantaborda.ezofagit.presentation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.Image;
import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class ProgramIconTest {

    @Test
    void hasTheSizesUsedByWindows() {
        List<Image> images = ProgramIcon.load();
        assertEquals(List.of(16, 20, 24, 32, 40, 48, 64, 128, 256),
                images.stream().map(image -> image.getWidth(null)).collect(Collectors.toList()));
    }
}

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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import org.junit.jupiter.api.Test;

class SettingsTest extends GitTestCase {

    @Test
    void savesOneSettingPerLine() throws IOException {
        Settings.change(new Settings(Language.PORTUGUESE, true, false, "C:\\My Git"));
        assertEquals("language=pt\ncreate-hooks=true\nuse-system-git=false\ngit-path=C:\\My Git\n",
                Files.readString(homeFile("ezofagit-config.txt")));
    }

    @Test
    void readsWhatWasSaved() throws IOException {
        Settings.change(new Settings(Language.POLISH, true, false, "C:\\a=b"));
        Settings read = Settings.read();
        assertEquals(Language.POLISH, read.getLanguage());
        assertTrue(read.isCreateHooks());
        assertFalse(read.isUseSystemGit());
        assertEquals("C:\\a=b", read.getGitPath());
    }

    @Test
    void usesDefaultValuesWithoutTheFile() throws IOException {
        Files.delete(homeFile("ezofagit-config.txt"));
        Settings read = Settings.read();
        assertEquals(Language.ofSystem(), read.getLanguage());
        assertFalse(read.isCreateHooks());
        assertTrue(read.isUseSystemGit());
        assertEquals("", read.getGitPath());
    }

    @Test
    void keepsTheLanguageSavedByEarlierVersions() throws IOException {
        Files.delete(homeFile("ezofagit-config.txt"));
        Files.writeString(homeFile("ezofagit-language.txt"), "eo\n");
        assertEquals(Language.ESPERANTO, Settings.read().getLanguage());
        assertFalse(Files.exists(homeFile("ezofagit-language.txt")));
    }

    @Test
    void ignoresUnknownValues() throws IOException {
        Files.writeString(homeFile("ezofagit-config.txt"), "language=xx\nother=1\nuse-system-git=maybe\n");
        assertEquals(Language.ofSystem(), Settings.read().getLanguage());
        assertTrue(Settings.read().isUseSystemGit());
    }

    @Test
    void changingTheLanguageChangesTheTexts() throws IOException {
        Settings.change(new Settings(Language.GERMAN, false, true, ""));
        assertEquals("Einstellungen", Texts.get("button.settings"));
    }
}

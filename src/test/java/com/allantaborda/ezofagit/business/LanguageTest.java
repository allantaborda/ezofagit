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
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class LanguageTest {

    @ParameterizedTest
    @CsvSource({"de-AT, GERMAN", "pt-PT, PORTUGUESE", "uk-UA, UKRAINIAN", "ja-JP, ENGLISH"})
    void followsTheSystemLanguageWhateverTheCountry(String system, Language expected) {
        Locale previous = Locale.getDefault(Locale.Category.DISPLAY);
        try {
            Locale.setDefault(Locale.Category.DISPLAY, Locale.forLanguageTag(system));
            assertEquals(expected, Language.ofSystem());
        } finally {
            Locale.setDefault(Locale.Category.DISPLAY, previous);
        }
    }

    @ParameterizedTest
    @EnumSource
    void isFoundByItsCode(Language language) {
        assertEquals(language, Language.ofCode(language.getCode()));
    }

    @Test
    void unknownCodeHasNoLanguage() {
        assertNull(Language.ofCode("xx"));
        assertNull(Language.ofCode(null));
    }
}

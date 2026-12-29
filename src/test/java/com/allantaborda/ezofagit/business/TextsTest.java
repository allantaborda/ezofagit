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
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.allantaborda.ezofagit.business.ChangedFile.State;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class TextsTest extends GitTestCase {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\d}");

    @ParameterizedTest
    @EnumSource
    void everyLanguageHasTheSameKeysAndPlaceholders(Language language) throws IOException {
        Properties english = load(Language.ENGLISH);
        Properties texts = load(language);
        assertEquals(new TreeSet<>(english.stringPropertyNames()), new TreeSet<>(texts.stringPropertyNames()));
        for (String key : english.stringPropertyNames()) {
            assertFalse(texts.getProperty(key).isBlank(), key);
            assertEquals(placeholders(english.getProperty(key)), placeholders(texts.getProperty(key)), key);
        }
    }

    @ParameterizedTest
    @EnumSource
    void everyFileStateHasADescription(State state) {
        assertFalse(state.getDescription().isBlank());
    }

    @Test
    void replacesThePlaceholders() {
        assertEquals("Merging a into b...", Texts.get("progress.merge", "a", "b"));
    }

    @Test
    void keepsValuesThatLookLikePlaceholders() {
        assertEquals("Merging {1} into $1\\...", Texts.get("progress.merge", "{1}", "$1\\"));
    }

    @Test
    void refusesUnknownKeys() {
        assertThrows(IllegalArgumentException.class, () -> Texts.get("does.not.exist"));
    }

    private static Properties load(Language language) throws IOException {
        String file = "/com/allantaborda/ezofagit/texts/texts_" + language.getCode() + ".properties";
        Properties texts = new Properties();
        try (Reader reader = new InputStreamReader(TextsTest.class.getResourceAsStream(file), StandardCharsets.UTF_8)) {
            texts.load(reader);
        }
        return texts;
    }

    private static Set<String> placeholders(String text) {
        return PLACEHOLDER.matcher(text).results().map(result -> result.group()).collect(Collectors.toSet());
    }
}

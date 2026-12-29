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
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Interface texts in the current language, read from its file, such as texts_en.properties. */
public final class Texts {

    private static final String FILE = "/com/allantaborda/ezofagit/texts/texts_%s.properties";
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{(\\d)}");

    // Also read by background tasks, which is why they are volatile.
    private static volatile Language language;
    private static volatile Properties texts;

    static {
        use(Settings.getCurrent().getLanguage());
    }

    private Texts() {
    }

    public static Language getLanguage() {
        return language;
    }

    /** Returns the text of the key, with {0}, {1}... replaced with the values. */
    public static String get(String key, Object... values) {
        String text = texts.getProperty(key);
        if (text == null) {
            throw new IllegalArgumentException("Text not found in " + language + ": " + key);
        }
        // Replaces everything at once, so that a value containing {1}, such as a file name, stays as it is.
        return PLACEHOLDER.matcher(text).replaceAll(placeholder -> {
            int index = Integer.parseInt(placeholder.group(1));
            return Matcher.quoteReplacement(
                    index < values.length ? String.valueOf(values[index]) : placeholder.group());
        });
    }

    static void use(Language newLanguage) {
        texts = load(newLanguage);
        language = newLanguage;
    }

    private static Properties load(Language language) {
        String file = String.format(FILE, language.getCode());
        try (InputStream input = Texts.class.getResourceAsStream(file)) {
            if (input == null) {
                throw new IllegalStateException("Texts file not found: " + file);
            }
            Properties loaded = new Properties();
            Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8);
            loaded.load(reader);
            return loaded;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

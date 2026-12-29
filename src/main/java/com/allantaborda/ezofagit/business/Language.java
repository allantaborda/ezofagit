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

import java.util.Locale;

/**
 * Languages in which the interface is available, in the order in which they appear in the selection dialog.
 * Each one has its own texts_(code).properties file.
 */
public enum Language {
    GERMAN("Deutsch", new Locale("de")),
    ENGLISH("English", new Locale("en")),
    SPANISH("Español", new Locale("es")),
    ESPERANTO("Esperanto", new Locale("eo")),
    FRENCH("Français", new Locale("fr")),
    ITALIAN("Italiano", new Locale("it")),
    DUTCH("Nederlands", new Locale("nl")),
    POLISH("Polski", new Locale("pl")),
    PORTUGUESE("Português", new Locale("pt", "BR")),
    GREEK("Ελληνικά", new Locale("el")),
    RUSSIAN("Русский", new Locale("ru")),
    UKRAINIAN("Українська", new Locale("uk"));

    private final String name;
    private final Locale locale;

    Language(String name, Locale locale) {
        this.name = name;
        this.locale = locale;
    }

    /** System language, whatever the country, or English if the interface is not available in it. */
    static Language ofSystem() {
        Language language = ofCode(Locale.getDefault(Locale.Category.DISPLAY).getLanguage());
        return language != null ? language : ENGLISH;
    }

    /** Returns null if the interface is not available in the language. */
    static Language ofCode(String code) {
        for (Language language : values()) {
            if (language.getCode().equals(code)) {
                return language;
            }
        }
        return null;
    }

    /** Two-letter code, such as pt or en. */
    String getCode() {
        return locale.getLanguage();
    }

    /** Name in the language itself, so that its speakers recognize it whatever the current language is. */
    public String getName() {
        return name;
    }

    /**
     * Used for Java's own texts, such as those of the folder chooser. For Portuguese, Java only has the
     * Brazilian translation; for languages it has no translation for, it shows these texts in English.
     */
    public Locale getLocale() {
        return locale;
    }
}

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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The user's settings, saved in a text file in the home folder with one "name=value" per line. Without the file,
 * the default values are used.
 */
public final class Settings {

    private static final String LANGUAGE = "language";
    private static final String CREATE_HOOKS = "create-hooks";
    private static final String USE_SYSTEM_GIT = "use-system-git";
    private static final String GIT_PATH = "git-path";

    // Also read by background tasks, which is why it is volatile.
    private static volatile Settings current = read();

    private final Language language;
    private final boolean createHooks;
    private final boolean useSystemGit;
    private final String gitPath;

    /** {@code gitPath} is the installation folder used when {@code useSystemGit} is false; it can be empty. */
    public Settings(Language language, boolean createHooks, boolean useSystemGit, String gitPath) {
        this.language = language;
        this.createHooks = createHooks;
        this.useSystemGit = useSystemGit;
        this.gitPath = gitPath;
    }

    public static Settings getCurrent() {
        return current;
    }

    /** Applies the settings and saves them for next time. They take effect even if saving fails. */
    public static void change(Settings newSettings) throws IOException {
        current = newSettings;
        Texts.use(newSettings.language);
        file().write(List.of(
                LANGUAGE + "=" + newSettings.language.getCode(),
                CREATE_HOOKS + "=" + newSettings.createHooks,
                USE_SYSTEM_GIT + "=" + newSettings.useSystemGit,
                GIT_PATH + "=" + newSettings.gitPath));
    }

    public Language getLanguage() {
        return language;
    }

    /** Whether protecting a branch also creates hooks, so that git itself refuses to change it. */
    public boolean isCreateHooks() {
        return createHooks;
    }

    /** Whether to use the git found in the system instead of the one in {@link #getGitPath()}. */
    public boolean isUseSystemGit() {
        return useSystemGit;
    }

    public String getGitPath() {
        return gitPath;
    }

    private static UserFile file() {
        return new UserFile("ezofagit-config.txt", "ezofagit-language.txt");
    }

    static Settings read() {
        Map<String, String> values = new HashMap<>();
        try {
            for (String line : file().read()) {
                int separator = line.indexOf('=');
                if (separator > 0) {
                    values.put(line.substring(0, separator).trim(), line.substring(separator + 1).trim());
                } else {
                    values.put(LANGUAGE, line); // Earlier versions saved only the language code.
                }
            }
        } catch (IOException e) {
            // The program must open even so; the default values are enough for that.
        }
        Language saved = Language.ofCode(values.get(LANGUAGE));
        return new Settings(saved != null ? saved : Language.ofSystem(),
                Boolean.parseBoolean(values.get(CREATE_HOOKS)),
                !"false".equalsIgnoreCase(values.get(USE_SYSTEM_GIT)),
                values.getOrDefault(GIT_PATH, ""));
    }
}

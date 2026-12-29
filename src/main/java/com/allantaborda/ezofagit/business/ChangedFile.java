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
import java.util.Objects;

/** File with a change, staged or unstaged. */
public class ChangedFile {

    public enum State {
        NEW, MODIFIED, DELETED, RENAMED, COPIED, TYPE_CHANGED, IN_CONFLICT;

        /** Name of the state in the current interface language. */
        public String getDescription() {
            return Texts.get("state." + name().toLowerCase(Locale.ROOT));
        }
    }

    private final State state;
    private final String path;
    private final String originalPath;

    ChangedFile(State state, String path, String originalPath) {
        this.state = state;
        this.path = path;
        this.originalPath = originalPath;
    }

    public State getState() {
        return state;
    }

    /** Path relative to the repository root. */
    public String getPath() {
        return path;
    }

    /** Previous path of a renamed or copied file; null in all other cases. */
    public String getOriginalPath() {
        return originalPath;
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof ChangedFile)) {
            return false;
        }
        ChangedFile file = (ChangedFile) other;
        return state == file.state
                && path.equals(file.path)
                && Objects.equals(originalPath, file.originalPath);
    }

    @Override
    public int hashCode() {
        return Objects.hash(state, path, originalPath);
    }
}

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
import java.nio.file.Files;
import java.nio.file.Path;

/** Creates repositories in folders that already exist, without changing the files in them. */
public class RepositoryCreation {

    /** Tells whether the folder is the root of a repository. */
    public boolean isRepository(Path folder) {
        return Files.exists(folder.resolve(".git"));
    }

    /** Tells whether the folder belongs to a repository that starts in a folder above it. */
    public boolean isInsideRepository(Path folder) throws IOException {
        return !isRepository(folder) && GitCommand.run(folder, "rev-parse", "--git-dir").succeeded();
    }

    public void create(Path folder) throws IOException {
        GitCommand.run(folder, "init").outputOrThrow();
    }
}

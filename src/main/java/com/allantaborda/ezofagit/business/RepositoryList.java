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

import static com.allantaborda.ezofagit.business.UserFile.samePath;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * The user's list of repositories, saved in a UTF-8 text file in the home folder: one absolute path per line,
 * with Unix line endings. The first line is the default repository.
 *
 * <p>Each change reads the file again before writing it. This way, a read failure never causes the saved list
 * to be overwritten with an empty one.
 */
public class RepositoryList {

    private final UserFile file = new UserFile("ezofagit-repos.txt");

    /** Returns the repositories in alphabetical order, whatever their order in the file. */
    public List<String> load() throws IOException {
        List<String> repositories = file.read();
        repositories.sort(String.CASE_INSENSITIVE_ORDER);
        return repositories;
    }

    /** Returns the default repository or null if the list is empty. */
    public String getDefault() throws IOException {
        List<String> repositories = file.read();
        return repositories.isEmpty() ? null : repositories.get(0);
    }

    /** Moves the repository to the first line of the file, keeping the order of the others. */
    public void setDefault(String path) throws IOException {
        List<String> repositories = file.read();
        if (repositories.isEmpty() || samePath(repositories.get(0), path)) {
            return;
        }
        // If it is no longer in the file, it was removed outside the program and must not come back.
        if (repositories.removeIf(repository -> samePath(repository, path))) {
            repositories.add(0, path);
            file.write(repositories);
        }
    }

    /** Adds the folder to the list and returns the absolute path that was saved. */
    public String add(Path folder) throws IOException {
        String path = folder.toAbsolutePath().normalize().toString();
        if (!Files.exists(folder.resolve(".git"))) {
            throw new IOException(Texts.get("reason.not_a_repository", path));
        }

        List<String> repositories = file.read();
        for (String repository : repositories) {
            if (samePath(repository, path)) {
                throw new IOException(Texts.get("reason.duplicate_repository", repository));
            }
        }
        repositories.add(path);
        file.write(repositories);
        return path;
    }

    /** Removes the repository from the list only; its folder is not changed. */
    public void remove(String path) throws IOException {
        List<String> repositories = file.read();
        repositories.removeIf(repository -> samePath(repository, path));
        file.write(repositories);
    }
}

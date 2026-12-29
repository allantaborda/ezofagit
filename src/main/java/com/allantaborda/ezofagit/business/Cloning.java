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
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

/** Creates local copies of remote repositories. */
public class Cloning {

    /** Returns the folder that the clone will create inside the given one, named after the repository. */
    public Path targetFolder(String url, Path parent) throws IOException {
        String name = url.replaceFirst("[/\\\\]+$", "").replaceFirst("[/\\\\]?\\.git$", "");
        // In addresses such as git@server:project.git, the name can come right after the colon.
        name = name.replaceFirst("^.*[/\\\\:]", "");
        if (name.isBlank() || name.equals(".") || name.equals("..")) {
            throw new IOException(Texts.get("reason.invalid_url", url));
        }
        try {
            return parent.resolve(name).toAbsolutePath().normalize();
        } catch (InvalidPathException e) {
            throw new IOException(Texts.get("reason.invalid_url", url), e);
        }
    }

    /** Clones the repository and returns the text written by git, which refuses a folder that has files. */
    public String run(String url, Path target) throws IOException {
        // "--" prevents an address that starts with a hyphen from being taken as an option.
        return GitCommand.run(target.getParent(), "clone", "--", url, target.getFileName().toString())
                .fullTextOrThrow();
    }
}

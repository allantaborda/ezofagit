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

import com.allantaborda.ezofagit.business.ChangedFile.State;
import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Undoes unstaged changes. What is already staged is not changed. */
public class Discard {

    /**
     * Restores modified or deleted files to the staged version or, if there is none, to the one in the last
     * commit. New files, which git could not recover, go to the Recycle Bin.
     */
    public void discard(Path repository, List<ChangedFile> files) throws IOException {
        validate(files);

        List<String> toRestore = new ArrayList<>();
        List<Path> toRecycleBin = new ArrayList<>();
        for (ChangedFile file : files) {
            if (file.getState() == State.NEW) {
                toRecycleBin.add(repository.resolve(file.getPath()));
            } else {
                toRestore.add(file.getPath());
            }
        }

        GitCommand.runWithPaths(repository, toRestore, "restore", "--worktree");
        for (Path file : toRecycleBin) {
            moveToRecycleBin(file);
        }
    }

    /** Checks everything before starting, so as not to discard only some of the files. */
    public void validate(List<ChangedFile> files) throws IOException {
        for (ChangedFile file : files) {
            String path = file.getPath();
            if (file.getState() == State.IN_CONFLICT) {
                throw new IOException(Texts.get("reason.in_conflict", path));
            }
            if (path.endsWith("/")) {
                throw new IOException(Texts.get("reason.other_repository", path));
            }
            if (file.getOriginalPath() != null) {
                throw new IOException(Texts.get("reason.rename", path, GitTools.getTerminalName()));
            }
        }
    }

    private static void moveToRecycleBin(Path file) throws IOException {
        if (!Files.exists(file, LinkOption.NOFOLLOW_LINKS)) {
            return; // Already deleted outside the program.
        }
        File target = file.toFile();
        boolean moved = Desktop.isDesktopSupported()
                && Desktop.getDesktop().isSupported(Desktop.Action.MOVE_TO_TRASH)
                && Desktop.getDesktop().moveToTrash(target);
        if (!moved && !OperatingSystem.isWindows()) {
            moved = OperatingSystem.moveToLinuxTrash(file.toAbsolutePath());
        }
        if (!moved) {
            throw new IOException(Texts.get("reason.recycle_bin", file));
        }
    }
}

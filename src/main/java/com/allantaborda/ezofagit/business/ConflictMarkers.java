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
import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Looks for the markers that git writes in files in conflict and that must be removed when resolving it. */
public class ConflictMarkers {

    private static final int MARKER_LENGTH = 7;

    /** Returns, among the given files, those that still have conflict markers. */
    public List<ChangedFile> find(Path repository, List<ChangedFile> files) throws IOException {
        List<ChangedFile> withMarkers = new ArrayList<>();
        for (ChangedFile file : files) {
            // A file that was staged and then unstaged is no longer in conflict and appears as modified.
            boolean inConflict = file.getState() == State.IN_CONFLICT;
            if (!inConflict && file.getState() != State.MODIFIED) {
                continue;
            }
            Path path = repository.resolve(file.getPath());
            // In a conflict, the file may not exist if one of the sides deleted it.
            if (Files.isRegularFile(path) && hasMarkers(path, inConflict)) {
                withMarkers.add(file);
            }
        }
        return withMarkers;
    }

    /** Reads byte by byte because the file can be binary or in any encoding. */
    private static boolean hasMarkers(Path file, boolean inConflict) throws IOException {
        // Keeps only the start of each line: the marker and the character after it.
        byte[] lineStart = new byte[MARKER_LENGTH + 1];
        int length = 0;
        try (InputStream input = new BufferedInputStream(Files.newInputStream(file), 1 << 16)) {
            int readByte;
            while ((readByte = input.read()) != -1) {
                if (readByte == '\n') {
                    if (isMarker(lineStart, length, inConflict)) {
                        return true;
                    }
                    length = 0;
                } else if (length < lineStart.length) {
                    lineStart[length++] = (byte) readByte;
                }
            }
        }
        return isMarker(lineStart, length, inConflict);
    }

    private static boolean isMarker(byte[] lineStart, int length, boolean inConflict) {
        if (length < MARKER_LENGTH) {
            return false;
        }
        boolean endsAtMarker = length == MARKER_LENGTH || lineStart[MARKER_LENGTH] == '\r';
        boolean hasLabel = length > MARKER_LENGTH && lineStart[MARKER_LENGTH] == ' ';
        String marker = new String(lineStart, 0, MARKER_LENGTH, StandardCharsets.ISO_8859_1);
        switch (marker) {
            case "<<<<<<<":
            case ">>>>>>>":
                return endsAtMarker || hasLabel;
            case "=======":
                // Also used to underline titles in texts, so it only counts in files in conflict.
                return inConflict && endsAtMarker;
            default:
                return false;
        }
    }
}

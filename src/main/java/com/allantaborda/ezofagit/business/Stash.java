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

/** Uncommitted changes that were saved to be restored later. */
public class Stash {

    private final String hash;
    private final String date;
    private final String description;

    Stash(String hash, String date, String description) {
        this.hash = hash;
        this.date = date;
        this.description = description;
    }

    /** Identifies the stash, unlike its position, which changes when others are saved or deleted. */
    String getHash() {
        return hash;
    }

    /** Date and time in this computer's time zone, in the format of the interface language. */
    public String getDate() {
        return date;
    }

    /** Text written by git, with the branch and the user's description or, without one, the last commit. */
    public String getDescription() {
        return description;
    }
}

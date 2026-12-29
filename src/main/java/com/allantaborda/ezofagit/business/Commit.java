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

/** Summary of a commit, as shown in the history. */
public class Commit {

    private final String hash;
    private final String date;
    private final String author;
    private final String message;
    private final String fullMessage;

    Commit(String hash, String date, String author, String message, String fullMessage) {
        this.hash = hash;
        this.date = date;
        this.author = author;
        this.message = message;
        this.fullMessage = fullMessage;
    }

    /** Abbreviated hash, which git accepts in commands. */
    public String getHash() {
        return hash;
    }

    /** Date and time in this computer's time zone, in the format of the interface language. */
    public String getDate() {
        return date;
    }

    public String getAuthor() {
        return author;
    }

    /** First line of the message. */
    public String getMessage() {
        return message;
    }

    /** The whole message, with the description that comes after the first line, if there is one. */
    public String getFullMessage() {
        return fullMessage;
    }
}

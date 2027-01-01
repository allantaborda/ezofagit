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

/** Local or remote branch. The name of a remote branch includes the remote, as in origin/master. */
public class Branch {

    private final String name;
    private final boolean remote;
    private final boolean isProtected;
    private final int commitsToPush;
    private final int commitsToPull;

    Branch(String name, boolean remote) {
        this(name, remote, false, 0, 0);
    }

    Branch(String name, boolean remote, boolean isProtected, int commitsToPush, int commitsToPull) {
        this.name = name;
        this.remote = remote;
        this.isProtected = isProtected;
        this.commitsToPush = commitsToPush;
        this.commitsToPull = commitsToPull;
    }

    public String getName() {
        return name;
    }

    public boolean isRemote() {
        return remote;
    }

    /** True if the branch can only receive commits pulled from the remote. */
    public boolean isProtected() {
        return isProtected;
    }

    /** Commits that the tracked remote branch does not have; zero if the branch does not track any. */
    public int getCommitsToPush() {
        return commitsToPush;
    }

    /**
     * Commits that only the tracked remote branch has, as known since the last communication with the remote;
     * zero if the branch does not track any.
     */
    public int getCommitsToPull() {
        return commitsToPull;
    }

    /** Only the name identifies the branch: it is the same after being protected or receiving commits. */
    @Override
    public boolean equals(Object other) {
        return other instanceof Branch && name.equals(((Branch) other).name) && remote == ((Branch) other).remote;
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }
}

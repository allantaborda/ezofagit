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

    Branch(String name, boolean remote) {
        this(name, remote, false);
    }

    Branch(String name, boolean remote, boolean isProtected) {
        this.name = name;
        this.remote = remote;
        this.isProtected = isProtected;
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

    /** Protection is not part of the identity: the branch is the same before and after being protected. */
    @Override
    public boolean equals(Object other) {
        return other instanceof Branch && name.equals(((Branch) other).name) && remote == ((Branch) other).remote;
    }

    @Override
    public int hashCode() {
        return name.hashCode();
    }
}

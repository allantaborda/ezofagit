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
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Branches of a repository, with the current branch and the remote it tracks. */
public class RepositoryBranches {

    private static final String LOCAL_PREFIX = "refs/heads/";
    private static final String REMOTE_PREFIX = "refs/remotes/";

    private final List<Branch> branches;
    private final String current;
    private final String remoteName;
    private final OngoingOperation ongoingOperation;
    private final boolean protectionAppliesOutside;

    private RepositoryBranches(List<Branch> branches, String current, String remoteName,
            OngoingOperation ongoingOperation, boolean protectionAppliesOutside) {
        this.branches = Collections.unmodifiableList(branches);
        this.current = current;
        this.remoteName = remoteName;
        this.ongoingOperation = ongoingOperation;
        this.protectionAppliesOutside = protectionAppliesOutside;
    }

    public static RepositoryBranches read(Path repository) throws IOException {
        // Each line: "*" for the current branch or a space for the others, full name, tracked remote branch, its
        // remote and the target of the symbolic reference. The last three can be empty. Branch names cannot
        // contain spaces, so a space works as the separator. Git returns the lines in alphabetical order of the
        // full name: first the local ones, then the remote ones.
        String output = GitCommand.run(repository, "for-each-ref",
                "--format=%(HEAD)%(refname) %(upstream) %(upstream:remotename) %(symref)",
                LOCAL_PREFIX, REMOTE_PREFIX).outputOrThrow();

        BranchProtection protection = new BranchProtection();
        List<String> protectedBranches = protection.list(repository);
        List<Branch> branches = new ArrayList<>();
        Set<String> tracked = new HashSet<>();
        String current = null;
        String remoteName = "";
        for (String line : output.split("\n")) {
            if (line.isEmpty()) {
                continue;
            }
            String[] parts = line.substring(1).split(" ", -1);
            String reference = parts[0];
            if (reference.startsWith(LOCAL_PREFIX)) {
                String name = reference.substring(LOCAL_PREFIX.length());
                branches.add(new Branch(name, false, protectedBranches.contains(name)));
                tracked.add(parts[1]);
                if (line.charAt(0) == '*') {
                    current = name;
                    remoteName = parts[2];
                }
            } else if (parts[3].isEmpty() && !tracked.contains(reference)) {
                // Leaves out origin/HEAD, which only points to another branch, and those that already have a
                // local one.
                branches.add(new Branch(reference.substring(REMOTE_PREFIX.length()), true));
            }
        }
        return new RepositoryBranches(branches, current != null ? current : readHead(repository), remoteName,
                OngoingOperation.read(repository), protection.appliesOutsideProgram(repository));
    }

    /**
     * Handles the cases in which no branch in the list is the current one: repository without commits or
     * detached HEAD.
     */
    private static String readHead(Path repository) throws IOException {
        String branchWithoutCommits = readCurrentName(repository);
        if (branchWithoutCommits != null) {
            return branchWithoutCommits;
        }
        String commit = GitCommand.run(repository, "rev-parse", "--short", "HEAD").outputOrThrow().trim();
        return Texts.get("title.head", commit);
    }

    /** Returns the name of the current branch, even without commits, or null if HEAD is detached. */
    static String readCurrentName(Path repository) throws IOException {
        GitCommand head = GitCommand.run(repository, "symbolic-ref", "--quiet", "HEAD");
        return head.succeeded() ? head.outputOrThrow().trim().substring(LOCAL_PREFIX.length()) : null;
    }

    public boolean isCurrentProtected() {
        return branches.stream().anyMatch(branch -> !branch.isRemote() && branch.isProtected()
                && branch.getName().equals(current));
    }

    private boolean hasProtected() {
        return branches.stream().anyMatch(Branch::isProtected);
    }

    /** Tells whether there are protected branches that other programs, such as a terminal, can still change. */
    public boolean hasProtectedOnlyInThisProgram() {
        return hasProtected() && !protectionAppliesOutside;
    }

    /** All local branches, followed by the remote ones that no local branch tracks. */
    public List<Branch> getBranches() {
        return branches;
    }

    /** Branches that can be merged into the current one: all of {@link #getBranches()} except itself. */
    public List<Branch> getMergeable() {
        List<Branch> mergeable = new ArrayList<>(branches);
        mergeable.remove(new Branch(current, false));
        return mergeable;
    }

    /** Name of the current branch or, if HEAD is detached, a text with the commit hash. */
    public String getCurrent() {
        return current;
    }

    public OngoingOperation getOngoingOperation() {
        return ongoingOperation;
    }

    /** Remote tracked by the current branch; empty if there is none. */
    public String getRemoteName() {
        return remoteName;
    }
}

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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Branches of a repository, with the current branch and the remote it tracks. */
public class RepositoryBranches {

    private static final String LOCAL_PREFIX = "refs/heads/";
    private static final String REMOTE_PREFIX = "refs/remotes/";

    /** Git writes, for example, "ahead 2, behind 1", without translating it, and leaves out what is zero. */
    private static final Pattern AHEAD = Pattern.compile("ahead (\\d+)");
    private static final Pattern BEHIND = Pattern.compile("behind (\\d+)");

    private final List<Branch> branches;
    private final String current;
    private final String remoteName;
    private final OngoingOperation ongoingOperation;
    private final boolean protectionAppliesOutside;
    private final boolean somethingToPush;
    private final String lastCommit;
    private final boolean lastCommitPublished;

    private RepositoryBranches(List<Branch> branches, String current, String remoteName,
            OngoingOperation ongoingOperation, boolean protectionAppliesOutside,
            boolean somethingToPush, String lastCommit, boolean lastCommitPublished) {
        this.branches = Collections.unmodifiableList(branches);
        this.current = current;
        this.remoteName = remoteName;
        this.ongoingOperation = ongoingOperation;
        this.protectionAppliesOutside = protectionAppliesOutside;
        this.somethingToPush = somethingToPush;
        this.lastCommit = lastCommit;
        this.lastCommitPublished = lastCommitPublished;
    }

    public static RepositoryBranches read(Path repository) throws IOException {
        // Each line: "*" for the current branch or a space for the others, full name, tracked remote branch, its
        // remote, the target of the symbolic reference, the last commit and the comparison with the tracked
        // branch. Only the full name and the commit are never empty. Branch names cannot contain spaces, so a
        // space works as the separator; only the comparison, which comes last, has others. Git returns the lines
        // in alphabetical order of the full name: first the local ones, then the remote ones.
        String output = GitCommand.run(repository, "for-each-ref",
                "--format=%(HEAD)%(refname) %(upstream) %(upstream:remotename) %(symref) %(objectname)"
                        + " %(upstream:track,nobracket)",
                LOCAL_PREFIX, REMOTE_PREFIX).outputOrThrow();

        BranchProtection protection = new BranchProtection();
        List<String> protectedBranches = protection.list(repository);
        List<Branch> branches = new ArrayList<>();
        Set<String> tracked = new HashSet<>();
        String current = null;
        String remoteName = "";
        String lastCommit = null;
        for (String line : output.split("\n")) {
            if (line.isEmpty()) {
                continue;
            }
            String[] parts = line.substring(1).split(" ", 6);
            String reference = parts[0];
            if (reference.startsWith(LOCAL_PREFIX)) {
                String name = reference.substring(LOCAL_PREFIX.length());
                branches.add(new Branch(name, false, protectedBranches.contains(name),
                        readCount(AHEAD, parts[5]), readCount(BEHIND, parts[5])));
                tracked.add(parts[1]);
                if (line.charAt(0) == '*') {
                    current = name;
                    remoteName = parts[2];
                    lastCommit = parts[4];
                }
            } else if (parts[3].isEmpty() && !tracked.contains(reference)) {
                // Leaves out origin/HEAD, which only points to another branch, and those that already have a
                // local one.
                branches.add(new Branch(reference.substring(REMOTE_PREFIX.length()), true));
            }
        }
        boolean somethingToPush = current != null && readSomethingToPush(repository, remoteName);
        boolean lastCommitPublished = current != null && isLastCommitPublished(repository);
        if (current == null) {
            current = readHead(repository);
            // The clone of an empty repository has a branch that already has a remote, but is not listed above.
            remoteName = GitCommand.run(repository, "config", "--get", "branch." + current + ".remote")
                    .getOutput().trim();
        }
        return new RepositoryBranches(branches, current, remoteName, OngoingOperation.read(repository),
                protection.appliesOutsideProgram(repository), somethingToPush, lastCommit, lastCommitPublished);
    }

    /**
     * A branch that does not track a remote yet can be published if there is one. The others depend on having
     * commits that, as far as is known since the last communication with the remote, do not exist there.
     */
    private static boolean readSomethingToPush(Path repository, String remoteName) throws IOException {
        if (remoteName.isEmpty()) {
            return !GitCommand.run(repository, "remote").outputOrThrow().isBlank();
        }
        GitCommand commits = GitCommand.run(repository, "rev-list", "--count", "@{push}..HEAD");
        // It fails if the destination is unknown, such as a branch deleted from the remote. In this case, allows
        // the push, which creates the branch again or explains the problem.
        return !commits.succeeded() || !commits.outputOrThrow().trim().equals("0");
    }

    private static int readCount(Pattern pattern, String comparison) {
        Matcher matcher = pattern.matcher(comparison);
        return matcher.find() ? Integer.parseInt(matcher.group(1)) : 0;
    }

    /** Tells whether any remote branch, as known since the last communication with the remote, has the commit. */
    static boolean isLastCommitPublished(Path repository) throws IOException {
        return !GitCommand.run(repository, "for-each-ref", "--count=1", "--contains", "HEAD", REMOTE_PREFIX)
                .outputOrThrow().isBlank();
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

    /** Tells whether the current branch has commits to send to the remote or has not been published yet. */
    public boolean hasSomethingToPush() {
        return somethingToPush;
    }

    /** Hash of the last commit of the current branch; null without commits or if HEAD is detached. */
    public String getLastCommit() {
        return lastCommit;
    }

    /**
     * Tells whether the last commit can be replaced: it must belong to a branch without protection and not have
     * been sent to a remote, since others may already have it, and no operation can be in progress.
     */
    public boolean canAmend() {
        return lastCommit != null && !lastCommitPublished && !isCurrentProtected()
                && ongoingOperation == OngoingOperation.NONE;
    }

    /** Remote tracked by the current branch; empty if there is none. */
    public String getRemoteName() {
        return remoteName;
    }
}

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
import java.util.Arrays;
import java.util.List;

/** Exchanges commits with the remote repository. The methods return the text written by git. */
public class Synchronization {

    private final BranchProtection protection = new BranchProtection();

    /**
     * Follows the user's configuration for integrating the commits (merge, rebase or fast-forward only). On a
     * protected branch, only accepts a fast-forward, which brings the remote's commits without creating or
     * rewriting any.
     */
    public String pull(Path repository) throws IOException {
        String current = RepositoryBranches.readCurrentName(repository);
        if (current != null && protection.list(repository).contains(current)) {
            return GitCommand.run(repository, "pull", "--no-rebase", "--ff-only").fullTextOrThrow();
        }
        // --no-edit prevents git from opening an editor for the merge message.
        return GitCommand.run(repository, "pull", "--no-edit").fullTextOrThrow();
    }

    /** Sends the commits of the current branch to the remote it tracks. */
    public String push(Path repository) throws IOException {
        return send(repository);
    }

    /** Sends the current branch to the remote, with the same name, and starts tracking it. */
    public String publish(Path repository, String remoteName) throws IOException {
        return send(repository, "--set-upstream", remoteName, "HEAD");
    }

    private String send(Path repository, String... arguments) throws IOException {
        protection.requireCurrentUnprotected(repository);
        requireUnprotectedDestinations(repository, arguments);
        return GitCommand.run(repository, command(List.of("push"), arguments)).fullTextOrThrow();
    }

    /**
     * Depending on the configuration, a push can send other branches or have a branch with another name as its
     * destination. For this reason, if any branch is protected, simulates the push and checks the destinations
     * before doing it.
     */
    private void requireUnprotectedDestinations(Path repository, String... arguments) throws IOException {
        List<String> protectedBranches = protection.list(repository);
        if (protectedBranches.isEmpty()) {
            return;
        }
        List<String> protectedDestinations = listDestinations(repository, protectedBranches);
        // If the simulation fails, the real push fails for the same reason and explains it.
        String simulation = GitCommand.run(repository,
                command(List.of("push", "--dry-run", "--porcelain"), arguments)).getOutput();
        for (String line : simulation.split("\r?\n")) {
            // Each destination comes as "state<TAB>source:destination<TAB>summary"; "=" means that nothing would
            // change.
            String[] fields = line.split("\t");
            if (fields.length < 2 || fields[0].equals("=")) {
                continue;
            }
            String destination = fields[1].substring(fields[1].indexOf(':') + 1);
            if (protectedDestinations.contains(destination)) {
                throw new IOException(Texts.get("reason.push_protected", destination.replaceFirst("^refs/heads/", "")));
            }
        }
    }

    /** Returns the full names, on the remote, of the given local branches. */
    private static List<String> listDestinations(Path repository, List<String> branches) throws IOException {
        List<String> destinations = new ArrayList<>();
        for (String branch : branches) {
            destinations.add("refs/heads/" + branch);
            // The branch can have another name on the remote.
            destinations.add(GitCommand.run(repository, "for-each-ref",
                    "--format=%(upstream:remoteref)", "refs/heads/" + branch).outputOrThrow().trim());
        }
        return destinations;
    }

    /** Throws an exception if the remote branch cannot be deleted, such as when a protected one is published to it. */
    public void requireCanDelete(Path repository, Branch branch) throws IOException {
        String destination = destinationOf(branch, requireRemote(repository, branch));
        if (listDestinations(repository, protection.list(repository)).contains(destination)) {
            throw new IOException(Texts.get("reason.protected", branch.getName()));
        }
    }

    /**
     * Deletes the branch from the remote, for everyone who uses it. Refuses if it received commits there that are
     * not known here yet, since nobody was warned that they would be lost.
     */
    public String delete(Path repository, Branch branch) throws IOException {
        requireCanDelete(repository, branch);
        String remoteName = requireRemote(repository, branch);
        String destination = destinationOf(branch, remoteName);
        String lastCommit = GitCommand.run(repository, "rev-parse", "--verify", "refs/remotes/" + branch.getName())
                .outputOrThrow().trim();
        GitCommand push = GitCommand.run(repository, "push", "--force-with-lease=" + destination + ":" + lastCommit,
                remoteName, ":" + destination);
        if (!push.succeeded() && push.fullText().contains("(stale info)")) {
            throw new IOException(Texts.get("reason.remote_changed"));
        }
        return push.fullTextOrThrow();
    }

    private String requireRemote(Path repository, Branch branch) throws IOException {
        String remoteName = findRemote(repository, branch);
        if (remoteName == null) {
            throw new IOException(Texts.get("reason.unknown_remote", branch.getName()));
        }
        return remoteName;
    }

    private static String destinationOf(Branch branch, String remoteName) {
        return "refs/heads/" + branch.getName().substring(remoteName.length() + 1);
    }

    private static String[] command(List<String> start, String... arguments) {
        List<String> command = new ArrayList<>(start);
        command.addAll(List.of(arguments));
        return command.toArray(new String[0]);
    }

    /**
     * Returns the remotes to which the current branch can be published. The list is empty if it already tracks
     * a remote or if there is no branch with commits to publish; {@link #push} is the right call in those
     * cases.
     */
    public List<String> listRemotesForPublishing(Path repository) throws IOException {
        RepositoryBranches branches = RepositoryBranches.read(repository);
        boolean currentHasCommits = branches.getBranches().contains(new Branch(branches.getCurrent(), false));
        return branches.getRemoteName().isEmpty() && currentHasCommits ? listRemotes(repository) : List.of();
    }

    /** Updates the references to the remote's branches and drops those of branches that no longer exist there. */
    public String updateBranches(Path repository, String remoteName) throws IOException {
        return GitCommand.run(repository, "remote", "update", remoteName, "--prune").fullTextOrThrow();
    }

    /** Returns the remote of a remote branch or null if it is no longer configured. */
    String findRemote(Path repository, Branch branch) throws IOException {
        String found = null;
        for (String remoteName : listRemotes(repository)) {
            // Remote names can contain slashes; the longest match is the most specific one.
            if (branch.getName().startsWith(remoteName + "/")
                    && (found == null || remoteName.length() > found.length())) {
                found = remoteName;
            }
        }
        return found;
    }

    public List<String> listRemotes(Path repository) throws IOException {
        String output = GitCommand.run(repository, "remote").outputOrThrow().trim();
        return output.isEmpty() ? List.of() : Arrays.asList(output.split("\n"));
    }
}

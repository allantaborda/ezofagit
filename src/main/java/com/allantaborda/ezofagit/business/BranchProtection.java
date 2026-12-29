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

import static com.allantaborda.ezofagit.business.UserFile.samePath;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Local branches that can only receive commits pulled from the remote. They are saved in a file in the user's
 * home folder, with the repository path, a tab and the branch name on each line.
 *
 * <p>The file is read again on every check and, if it cannot be read, the operation is refused. If the user
 * chooses so in the settings, the protection is copied to hooks in each repository, so that it also applies in
 * other programs, such as a terminal.
 */
public class BranchProtection {

    private final UserFile file = new UserFile("ezofagit-protected-repos.txt");

    public void protect(Path repository, String branch) throws IOException {
        List<String> lines = file.read();
        if (lines.stream().noneMatch(line -> matches(line, repository, branch))) {
            lines.add(repository + "\t" + branch);
            file.write(lines);
        }
        updateHooks(repository);
    }

    public void unprotect(Path repository, String branch) throws IOException {
        List<String> lines = file.read();
        lines.removeIf(line -> matches(line, repository, branch));
        file.write(lines);
        updateHooks(repository);
    }

    /**
     * Makes the hooks of all repositories with protected branches match the settings and returns how many
     * repositories were updated. A failure in one of them does not prevent the others from being updated.
     */
    public int updateAllHooks() throws IOException {
        Set<Path> repositories = new LinkedHashSet<>();
        for (String line : file.read()) {
            int separator = separatorPosition(line);
            if (separator > 0) {
                Path repository = Paths.get(line.substring(0, separator).trim());
                if (Files.isDirectory(repository)) { // The folder may have been moved or deleted.
                    repositories.add(repository);
                }
            }
        }
        List<String> failures = new ArrayList<>();
        for (Path repository : repositories) {
            try {
                updateHooks(repository);
            } catch (IOException e) {
                failures.add(repository + ": " + e.getMessage());
            }
        }
        if (!failures.isEmpty()) {
            throw new IOException(String.join("\n", failures));
        }
        return repositories.size();
    }

    /**
     * Tells whether there are protected branches and the protection also applies outside this program. Before
     * that, makes the hooks match the settings and the file, which may have been edited by hand.
     */
    boolean appliesOutsideProgram(Path repository) {
        try {
            updateHooks(repository);
            return !list(repository).isEmpty() && new ProtectionHooks(repository).areActive();
        } catch (IOException e) {
            return false; // Does not prevent the use of the repository: in this program, the protection still applies.
        }
    }

    /** Synchronized because two simultaneous writes to the repository configuration would fail. */
    private void updateHooks(Path repository) throws IOException {
        synchronized (BranchProtection.class) {
            try {
                ProtectionHooks hooks = new ProtectionHooks(repository);
                if (!Settings.getCurrent().isCreateHooks()) {
                    hooks.apply(List.of());
                    return;
                }
                List<String> protectedLines = new ArrayList<>();
                for (String branch : list(repository)) {
                    protectedLines.add(repository + "\t" + branch);
                }
                for (String line : hooks.readProtectedLines()) {
                    if (belongsToOtherWorktree(line, repository)) {
                        protectedLines.add(line);
                    }
                }
                hooks.apply(protectedLines);
            } catch (IOException e) {
                throw new IOException(Texts.get("reason.hooks", e.getMessage()), e);
            }
        }
    }

    /**
     * The worktrees of a repository share the same configuration, but each one has its own lines in the file.
     * Lines of a folder that was moved, copied or unprotected do not count.
     */
    private boolean belongsToOtherWorktree(String line, Path repository) throws IOException {
        int separator = separatorPosition(line);
        Path other = Paths.get(line.substring(0, separator));
        String branch = line.substring(separator + 1);
        if (samePath(other.toString(), repository.toString()) || !list(other).contains(branch)) {
            return false;
        }
        try {
            return ProtectionHooks.gitFolder(other).equals(ProtectionHooks.gitFolder(repository));
        } catch (IOException e) {
            return false; // The folder no longer exists or is no longer a repository.
        }
    }

    /** Returns the names of the protected branches of the repository. */
    List<String> list(Path repository) throws IOException {
        List<String> branches = new ArrayList<>();
        for (String line : file.read()) {
            int separator = separatorPosition(line);
            if (separator > 0 && samePath(line.substring(0, separator).trim(), repository.toString())) {
                branches.add(line.substring(separator + 1));
            }
        }
        return branches;
    }

    void requireUnprotected(Path repository, String branch) throws IOException {
        if (list(repository).contains(branch)) {
            throw new IOException(Texts.get("reason.protected", branch));
        }
    }

    /** During a rebase, checks the branch being rewritten. Outside a branch, there is nothing to protect. */
    void requireCurrentUnprotected(Path repository) throws IOException {
        String branch = RepositoryBranches.readCurrentName(repository);
        if (branch == null) {
            branch = OngoingOperation.readBranchBeingRebased(repository);
        }
        if (branch != null) {
            requireUnprotected(repository, branch);
        }
    }

    private static boolean matches(String line, Path repository, String branch) {
        int separator = separatorPosition(line);
        return separator > 0 && line.substring(separator + 1).equals(branch)
                && samePath(line.substring(0, separator).trim(), repository.toString());
    }

    /**
     * Branch names have no spaces, but paths can, so the last separator on the line is the one that counts.
     * Also accepts an ordinary space, in case the file is edited by hand.
     */
    private static int separatorPosition(String line) {
        return Math.max(line.lastIndexOf('\t'), line.lastIndexOf(' '));
    }
}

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
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

/**
 * Base of the tests: each one runs with its own home folder and creates its repositories in a temporary folder, so
 * that the user's files and repositories are never touched.
 */
abstract class GitTestCase {

    @TempDir
    Path folder;

    @BeforeEach
    void isolateFromUser() throws IOException {
        Path home = Files.createDirectory(folder.resolve("home"));
        System.setProperty("user.home", home.toString());
        useSettings(false);
    }

    static void useSettings(boolean createHooks) throws IOException {
        Settings.change(new Settings(Language.ENGLISH, createHooks, true, ""));
    }

    /** Runs the code as if the system were Linux. It cannot call git, which would be looked for in the wrong place. */
    static <T> T asOnLinux(GitCode<T> code) throws IOException {
        String system = System.getProperty("os.name");
        System.setProperty("os.name", "Linux");
        try {
            return code.run();
        } finally {
            System.setProperty("os.name", system);
        }
    }

    interface GitCode<T> {
        T run() throws IOException;
    }

    Path homeFile(String name) {
        return folder.resolve("home").resolve(name);
    }

    static String git(Path repository, String... arguments) throws IOException {
        return GitCommand.run(repository, arguments).outputOrThrow().trim();
    }

    static boolean gitAccepts(Path repository, String... arguments) throws IOException {
        return GitCommand.run(repository, arguments).succeeded();
    }

    /** Creates a repository without commits, on the branch master. */
    Path createRepository(String name) throws IOException {
        git(folder, "init", "--initial-branch=master", name);
        return configure(folder.resolve(name));
    }

    /** Creates a repository with one commit, which contains the file a.txt. */
    Path createRepositoryWithCommit(String name) throws IOException {
        Path repository = createRepository(name);
        commitFile(repository, "a.txt", "one\n", "first");
        return repository;
    }

    /** Creates a bare repository with one commit, to be used as the remote of others. */
    Path createRemote(String name) throws IOException {
        Path source = createRepositoryWithCommit(name + "-source");
        git(folder, "clone", "--bare", source.toString(), name);
        return folder.resolve(name);
    }

    Path cloneOf(Path remote, String name) throws IOException {
        // Must be set before the checkout, or the files would be created with the line breaks of the user's settings.
        git(folder, "clone", "--config", "core.autocrlf=false", remote.toString(), name);
        return configure(folder.resolve(name));
    }

    static void commitFile(Path repository, String file, String content, String message) throws IOException {
        Files.writeString(repository.resolve(file), content);
        git(repository, "add", "--all");
        // Through the input because Java does not pass quotation marks correctly in arguments on Windows.
        GitCommand.runWithInput(repository, message, "commit", "--file=-").outputOrThrow();
    }

    static String lastMessage(Path repository, String reference) throws IOException {
        return git(repository, "log", "-1", "--format=%s", reference);
    }

    static Branch branch(Path repository, String name) throws IOException {
        return RepositoryBranches.read(repository).getBranches().stream()
                .filter(branch -> branch.getName().equals(name)).findFirst().orElseThrow();
    }

    static List<ChangedFile> unstaged(Path repository) throws IOException {
        return RepositoryChanges.read(repository).getUnstaged();
    }

    /**
     * Keeps the result from depending on the user's global configuration. Writes to the file because running git once
     * per setting would make the tests much slower.
     */
    private static Path configure(Path repository) throws IOException {
        String settings = "[user]\nname = Tester\nemail = tester@example.com\n[core]\nautocrlf = false\n"
                + "[commit]\ngpgSign = false\n[pull]\nrebase = false\n[push]\ndefault = simple\n"
                + "[maintenance]\nauto = false\n";
        Files.writeString(repository.resolve(".git").resolve("config"), settings, StandardOpenOption.APPEND);
        return repository;
    }
}

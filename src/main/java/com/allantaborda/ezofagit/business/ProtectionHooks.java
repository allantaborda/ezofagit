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
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

/**
 * Hooks that make git itself refuse changes to the protected branches, even outside this program.
 *
 * <p>They are registered in the repository configuration, not in the hooks folder, so that they can coexist
 * with any hooks it already has. They live in a file of their own, included by the configuration: it is
 * replaced all at once, so git never sees it half written. Git only runs these hooks from version 2.54 on; in
 * earlier versions, the protection only applies in this program.
 */
class ProtectionHooks {

    private static final String RESOURCE = "/com/allantaborda/ezofagit/hooks/protection.sh";
    private static final String FILE = "ezofagit-protection.config";
    private static final String PREFIX = "ezofagit-";
    private static final List<String> HOOKS =
            List.of("pre-commit", "pre-merge-commit", "pre-rebase", "pre-push", "reference-transaction");

    private final Path repository;
    private final Path file;

    ProtectionHooks(Path repository) throws IOException {
        this.repository = repository;
        file = gitFolder(repository).resolve(FILE);
    }

    /** Returns the lines of the protection file that were copied to the repository. */
    List<String> readProtectedLines() throws IOException {
        if (!Files.exists(file)) {
            return List.of();
        }
        String output = GitCommand.run(repository, "config", "--file", file.toString(),
                "--get-all", "ezofagit.protected").outputOrThrow();
        return List.of(output.trim().split("\r?\n"));
    }

    /** Makes the hooks match the given lines, removing the hooks if there are none. */
    void apply(List<String> protectedLines) throws IOException {
        boolean included = GitCommand.run(repository, "config", "--local", "--fixed-value",
                "--get-all", "include.path", FILE).succeeded();
        if (protectedLines.isEmpty()) {
            if (included) {
                GitCommand.run(repository, "config", "--local", "--fixed-value",
                        "--unset-all", "include.path", FILE).outputOrThrow();
            }
            Files.deleteIfExists(file);
            return;
        }
        String content = buildConfig(protectedLines);
        if (!Files.exists(file) || !Files.readString(file).equals(content)) {
            Path temporary = Files.createTempFile(file.getParent(), PREFIX, ".tmp");
            try {
                Files.writeString(temporary, content);
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } finally {
                Files.deleteIfExists(temporary);
            }
        }
        if (!included) {
            // The relative path starts at the git folder, so the repository can be moved.
            GitCommand.run(repository, "config", "--local", "--add", "include.path", FILE).outputOrThrow();
        }
    }

    /** Checks whether the installed git version recognizes the registered hooks. */
    boolean areActive() throws IOException {
        String output = GitCommand.run(repository, "hook", "list", HOOKS.get(0)).getOutput();
        return List.of(output.split("\r?\n")).contains(PREFIX + HOOKS.get(0));
    }

    /** Folder where git keeps the repository; it is the same for all of its worktrees. */
    static Path gitFolder(Path repository) throws IOException {
        String folder = GitCommand.run(repository, "rev-parse", "--git-common-dir").outputOrThrow().trim();
        return repository.resolve(folder).toRealPath();
    }

    private static String buildConfig(List<String> protectedLines) throws IOException {
        StringBuilder text = new StringBuilder();
        text.append("# Created by EzofaGit, which rewrites and removes it according to the protection.\n[ezofagit]\n");
        for (String line : protectedLines) {
            add(text, "protected", line);
        }
        // The script replaces {0} with the branch name or with the command.
        add(text, "message", Texts.get("reason.protected", "{0}"));
        add(text, "pushmessage", Texts.get("reason.push_protected", "{0}"));
        add(text, "undo", Texts.get("reason.undo", "{0}"));
        String script = "name_match=" + (OperatingSystem.isWindows() ? "-Fqxi" : "-Fqx") + "\n" + readResource();
        for (String hook : HOOKS) {
            text.append("[hook \"").append(PREFIX).append(hook).append("\"]\n");
            add(text, "event", hook);
            add(text, "command", script + "run_hook " + hook);
        }
        return text.toString();
    }

    private static void add(StringBuilder text, String key, String value) {
        String escaped = value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\t", "\\t");
        text.append('\t').append(key).append(" = \"").append(escaped).append("\"\n");
    }

    private static String readResource() throws IOException {
        try (InputStream input = ProtectionHooks.class.getResourceAsStream(RESOURCE)) {
            if (input == null) {
                throw new IllegalStateException("File not found: " + RESOURCE);
            }
            // sh does not accept Windows line endings.
            return new String(input.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
    }
}

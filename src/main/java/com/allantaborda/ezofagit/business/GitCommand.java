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
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Runs git in a folder and keeps the result. */
class GitCommand {

    private static final Charset WINDOWS_1252 = Charset.forName("windows-1252");

    private final int exitCode;
    private final String output;
    private final String errors;

    private GitCommand(int exitCode, String output, String errors) {
        this.exitCode = exitCode;
        this.output = output;
        this.errors = errors;
    }

    static GitCommand run(Path folder, String... arguments) throws IOException {
        return runWithInput(folder, "", arguments);
    }

    /** Runs git, sending the text through standard input. */
    static GitCommand runWithInput(Path folder, String input, String... arguments) throws IOException {
        if (!Files.isDirectory(folder)) {
            throw new IOException(Texts.get("reason.folder_not_found", folder));
        }
        List<String> command = new ArrayList<>();
        command.add(GitInstallation.locate().git().toString());
        // Without this, git replaces the accented characters in file names with codes.
        command.addAll(List.of("-c", "core.quotePath=false"));
        command.addAll(List.of(arguments));

        ProcessBuilder builder = new ProcessBuilder(command).directory(folder.toFile());
        // With no terminal to answer, git must fail instead of waiting for a user name and password. The login
        // windows of the credential manager still work.
        builder.environment().put("GIT_TERMINAL_PROMPT", "0");
        // For the same reason, accepts the suggested messages instead of opening an editor and waiting for it.
        builder.environment().put("GIT_EDITOR", "true");
        Process process = builder.start();
        // Writes the input and reads the errors in parallel, so that git does not hang if one of the channels
        // fills up.
        CompletableFuture.runAsync(() -> write(process.getOutputStream(), input));
        CompletableFuture<String> errors = CompletableFuture.supplyAsync(() -> readUnchecked(process.getErrorStream()));
        String output = read(process.getInputStream());
        try {
            return new GitCommand(process.waitFor(), output, errors.join());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException(Texts.get("reason.git_interrupted"), e);
        }
    }

    /**
     * Runs a git command on the given paths and throws an exception if it fails. The paths go through git's
     * input, free from the Windows command line size limit, and literally, so that characters such as * and [
     * are not treated as wildcards.
     */
    static void runWithPaths(Path repository, List<String> paths, String command, String option)
            throws IOException {
        if (paths.isEmpty()) {
            return; // Without paths, git could act on the whole repository.
        }
        runWithInput(repository, String.join("\0", paths) + "\0", "--literal-pathspecs",
                command, option, "--pathspec-from-file=-", "--pathspec-file-nul").outputOrThrow();
    }

    boolean succeeded() {
        return exitCode == 0;
    }

    /** Returns the output of the command, even if it failed. */
    String getOutput() {
        return output;
    }

    /** Returns the output of the command or, if it failed, throws git's error message. */
    String outputOrThrow() throws IOException {
        if (!succeeded()) {
            // Uses both channels because some failures, such as conflicts, are explained in the normal output.
            String reason = fullText();
            throw new IOException(reason.isEmpty() ? Texts.get("reason.exit_code", exitCode) : reason);
        }
        return output;
    }

    /**
     * Like {@link #outputOrThrow()}, but accepts exit code 1, which git diff can use to say that there are
     * differences.
     */
    String diffOutputOrThrow() throws IOException {
        return exitCode == 1 ? output : outputOrThrow();
    }

    /** Like {@link #outputOrThrow()}, but includes the error channel, where git also writes its progress. */
    String fullTextOrThrow() throws IOException {
        outputOrThrow();
        return fullText();
    }

    /** Returns everything that git wrote, even if the command failed. */
    String fullText() {
        return (errors.trim() + "\n" + output.trim()).trim();
    }

    private static void write(OutputStream target, String text) {
        try (target) {
            target.write(text.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            // Git finished before reading everything; its exit code and errors explain why.
        }
    }

    private static String read(InputStream input) throws IOException {
        return decode(input.readAllBytes());
    }

    /**
     * Git writes in UTF-8, but passes file contents through as they are. Lines that are not valid UTF-8 are
     * read as Windows-1252, common in old projects.
     */
    private static String decode(byte[] bytes) {
        try {
            return decodeUtf8(bytes, 0, bytes.length);
        } catch (CharacterCodingException e) {
            StringBuilder text = new StringBuilder();
            int start = 0;
            for (int i = 0; i < bytes.length; i++) {
                if (bytes[i] == '\n' || i == bytes.length - 1) {
                    text.append(decodeLine(bytes, start, i + 1 - start));
                    start = i + 1;
                }
            }
            return text.toString();
        }
    }

    private static String decodeLine(byte[] bytes, int start, int length) {
        try {
            return decodeUtf8(bytes, start, length);
        } catch (CharacterCodingException e) {
            return new String(bytes, start, length, WINDOWS_1252);
        }
    }

    /** Unlike the String constructor, fails if the bytes are not valid UTF-8. */
    private static String decodeUtf8(byte[] bytes, int start, int length) throws CharacterCodingException {
        return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes, start, length)).toString();
    }

    private static String readUnchecked(InputStream input) {
        try {
            return read(input);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

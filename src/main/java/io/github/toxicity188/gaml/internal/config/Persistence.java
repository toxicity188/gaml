/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.internal.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

import static java.nio.file.StandardCopyOption.*;

public final class Persistence {
    private Persistence() {
    }

    public static void save(Path target, String text, boolean backup) throws IOException {
        save(target, text, backup, (temp, dest) -> Files.move(temp, dest, ATOMIC_MOVE, REPLACE_EXISTING));
    }

    @FunctionalInterface
    interface Replacement {
        void move(Path temp, Path destination) throws IOException;
    }

    static void save(Path target, String text, boolean backup, Replacement replacement) throws IOException {
        var absolute = target.toAbsolutePath();
        var dir = absolute.getParent();
        var temp = Files.createTempFile(dir, ".gaml-", ".tmp");
        try {
            Files.writeString(temp, text, StandardCharsets.UTF_8);
            if (backup && !Files.notExists(absolute)) {
                var copy = Files.createTempFile(dir, absolute.getFileName() + ".", ".bak");
                try {
                    Files.copy(absolute, copy, REPLACE_EXISTING);
                } catch (IOException e) {
                    Files.deleteIfExists(copy);
                    throw e;
                }
            }
            replacement.move(temp, absolute);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}

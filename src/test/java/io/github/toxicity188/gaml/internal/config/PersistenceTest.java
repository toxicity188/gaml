/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.internal.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.*;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class PersistenceTest {
    @TempDir
    Path directory;

    @Test
    void unsupportedAtomicReplacementPreservesTargetAndCleansTemp() throws IOException {
        var file = directory.resolve("config.yml");
        Files.writeString(file, "original");
        assertThrows(AtomicMoveNotSupportedException.class, () -> Persistence.save(file, "candidate", true,
                (temp, target) -> {
                    throw new AtomicMoveNotSupportedException(temp.toString(), target.toString(), "unsupported");
                }));
        assertEquals("original", Files.readString(file));
        try (var entries = Files.list(directory)) {
            var siblings = entries.filter(p -> !p.equals(file)).toList();
            assertEquals(1, siblings.size());
            assertTrue(siblings.get(0).toString().endsWith(".bak"));
            assertEquals("original", Files.readString(siblings.get(0)));
        }
    }
}

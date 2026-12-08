/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml;

import io.github.toxicity188.gaml.config.*;
import io.github.toxicity188.gaml.config.update.*;
import io.github.toxicity188.gaml.exception.*;
import io.github.toxicity188.gaml.tree.*;

import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.nio.channels.FileChannel;

import com.sun.nio.file.ExtendedOpenOption;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class ConfigTest {
    @Test
    void mismatchWarningsAreIndependentOfChangesAndFailureRollsBack() throws IOException {
        var file = directory.resolve("warnings.yml");
        Files.writeString(file, "port: [10]\n");
        var config = YamlConfig.builder(file).defaults(defaults("port: 5")).build();
        var report = config.update();
        assertFalse(report.changed());
        assertEquals(YamlPath.of("port"), report.warnings().get(0).path());
        assertThrows(UnsupportedOperationException.class, () -> report.warnings().clear());
        var fail = new UpdatePolicy(UpdatePolicy.Missing.ADD, UpdatePolicy.Unknown.KEEP, UpdatePolicy.Comments.REPLACE,
                UpdatePolicy.Mismatch.FAIL, UpdatePolicy.Nulls.KEEP, UpdatePolicy.Order.DEFAULTS_FIRST, java.util.Set.of());
        var strict = YamlConfig.builder(file).defaults(defaults("added: 1\nport: 5")).updatePolicy(fail).build();
        var root = strict.root();
        assertThrows(ConfigUpdateException.class, strict::update);
        assertSame(root, strict.root());
        assertFalse(strict.contains("added"));
    }

    @Test
    void mergedInlineCommentsCanBeSavedAndReloadedIdempotently() throws IOException {
        var file = directory.resolve("merge.yml");
        Files.writeString(file, "port: 10 # user\n");
        var policy = new UpdatePolicy(UpdatePolicy.Missing.ADD, UpdatePolicy.Unknown.KEEP, UpdatePolicy.Comments.MERGE,
                UpdatePolicy.Mismatch.KEEP, UpdatePolicy.Nulls.KEEP, UpdatePolicy.Order.DEFAULTS_FIRST, java.util.Set.of());
        var config = YamlConfig.builder(file).defaults(defaults("port: 2 # default\n")).updatePolicy(policy).build();
        assertTrue(config.update().changed());
        config.save();
        config.reload();
        assertFalse(config.update().changed());
        assertTrue(Files.readString(file).contains("# user"));
        assertTrue(Files.readString(file).contains("# default"));
    }

    @TempDir
    Path directory;

    static InputStream defaults(String value) {
        return new ByteArrayInputStream(value.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void mergesWithoutSharingOrRewriting() throws IOException {
        var file = directory.resolve("config.yml");
        Files.writeString(file, "unknown: true\n# stale\nport: 42\nlist: [1]\nnullValue: null\n");
        var config = YamlConfig.builder(file).defaults(defaults("# current\nport: 80\nlist: [2]\nnullValue: true\nnested: {key: added}\n")).build();
        assertTrue(config.update().changed());
        assertFalse(config.update().changed());
        assertEquals(42, config.getInt("port"));
        assertEquals(1, config.getInt("list[0]"));
        assertEquals("added", config.getString("nested.key"));
        assertNull(config.get("nullValue", Boolean.class, true));
        assertTrue(config.getBoolean("unknown"));
        assertThrows(ConfigUpdateException.class, () -> config.set("port.name", "x"));
        config.save();
        assertTrue(Files.readString(file).contains("# current"));
        assertFalse(Files.readString(file).contains("# stale"));
    }

    @Test
    void migratesAcrossGapsAndPreservesMemoryAndDiskOnFailure() throws IOException {
        var file = directory.resolve("config.yml");
        Files.writeString(file, "v: 2\nold: keep\n");
        var config = YamlConfig.builder(file).defaults(defaults("v: 4\n")).versionPath("v").autoUpdate(true).autoSave(true)
                .backup(true).migration(2, 3, c -> c.move("old", "new")).build();
        assertEquals(4, config.getInt("v"));
        assertEquals("keep", config.getString("new"));
        assertFalse(config.update().changed());
        var previous = config.root();
        var conflict = "v: 2\nold: keep\nnew: collision\n";
        Files.writeString(file, conflict);
        assertThrows(ConfigUpdateException.class, config::reload);
        assertSame(previous, config.root());
        assertEquals(conflict, Files.readString(file));
        Files.writeString(file, "[");
        assertThrows(YamlParseException.class, config::reload);
        assertSame(previous, config.root());
    }

    @Test
    void initializesOnlyWhenRequested() throws IOException {
        var file = directory.resolve("config.yml");
        assertThrows(NoSuchFileException.class, () -> YamlConfig.builder(file).build());
        var config = YamlConfig.builder(file).defaults(defaults("port: 2")).build();
        assertFalse(Files.exists(file));
        config.save();
        assertEquals(2, config.getInt("port"));
    }

    @Test
    void insertsMissingVersionInDefaultOrderAndKeepsKeyComments() throws IOException {
        var file = directory.resolve("config.yml");
        Files.writeString(file, "port: 10\n");
        var config = YamlConfig.builder(file).defaults(defaults("# version\nv: 1\nport: 2")).versionPath("v").build();
        config.update();
        assertEquals(java.util.List.of("v", "port"), java.util.List.copyOf(config.root().entries().keySet()));
        assertEquals(java.util.List.of(" version"), config.root().keyComments("v").before());
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    void backupReadFailureKeepsTargetAndCleansTemporaryFiles() throws IOException {
        var file = directory.resolve("config.yml");
        Files.writeString(file, "port: 1");
        var config = YamlConfig.builder(file).backup(true).build();
        config.set("port", 2);
        try (var lock = FileChannel.open(file, StandardOpenOption.READ, ExtendedOpenOption.NOSHARE_READ)) {
            assertThrows(IOException.class, config::save);
        }
        assertEquals("port: 1", Files.readString(file));
        assertEquals(2, config.getInt("port"));
        try (var entries = Files.list(directory)) {
            assertEquals(1, entries.count());
        }
    }

    @Test
    @EnabledOnOs(OS.WINDOWS)
    void failedAutomaticReplacementKeepsPreviousLiveRoot() throws IOException {
        var file = directory.resolve("config.yml");
        Files.writeString(file, "v: 2\nport: 10");
        var config = YamlConfig.builder(file).versionPath("v").defaults(defaults("v: 2\nport: 1"))
                .autoSave(true).autoUpdate(true).build();
        var original = config.root();
        Files.writeString(file, "v: 1");
        try (var lock = FileChannel.open(file, StandardOpenOption.READ, ExtendedOpenOption.NOSHARE_DELETE)) {
            assertThrows(IOException.class, config::reload);
        }
        assertSame(original, config.root());
        assertEquals(10, config.getInt("port"));
        assertEquals("v: 1", Files.readString(file));
    }
}

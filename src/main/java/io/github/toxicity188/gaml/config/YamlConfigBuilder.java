/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.config;

import org.jetbrains.annotations.Nullable;

import io.github.toxicity188.gaml.*;
import io.github.toxicity188.gaml.config.update.*;
import io.github.toxicity188.gaml.exception.ConfigUpdateException;
import io.github.toxicity188.gaml.tree.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * Builds independent config instances. Defaults streams are consumed immediately and remain caller-owned.
 *
 * @since 1.0.0
 */
public final class YamlConfigBuilder {
    final Path path;
    Gaml gaml = new GamlBuilder().create();
    @Nullable YamlMapping defaults;
    @Nullable YamlPath version;
    boolean update, save, backup, create;
    UpdatePolicy policy = UpdatePolicy.DEFAULT;
    final SortedMap<Integer, ConfigMigration> migrations = new TreeMap<>();

    YamlConfigBuilder(Path path) {
        this.path = Objects.requireNonNull(path);
    }

    /**
     * Selects the shared binding configuration.
     *
     * <pre>{@code
     * var builder = YamlConfig.builder(path).gaml(gaml);
     * }</pre>
     *
     * @param value the designated setting
     * @return this builder
     *
     * @since 1.0.0
     */
    public YamlConfigBuilder gaml(Gaml value) {
        gaml = Objects.requireNonNull(value);
        return this;
    }

    /**
     * Parses and snapshots caller-owned defaults immediately. The stream remains open.
     *
     * <pre>{@code
     * try (var in = new ByteArrayInputStream("port: 8080\n".getBytes(StandardCharsets.UTF_8))) {
     *     builder.defaults(in);
     * }
     * var config = builder.build();
     * }</pre>
     *
     * @param stream caller-owned UTF-8 stream; a missing resource fails
     * @return this builder
     * @throws IOException if reading or writing fails
     *
     * @since 1.0.0
     */
    public YamlConfigBuilder defaults(@Nullable InputStream stream) throws IOException {
        if (stream == null) throw new FileNotFoundException("Missing defaults resource");
        defaults = mapping(gaml.parse(new InputStreamReader(stream, StandardCharsets.UTF_8)));
        return this;
    }

    static YamlMapping mapping(YamlDocument document) {
        if (document.root() instanceof YamlMapping m) return m;
        throw new ConfigUpdateException("Config requires a mapping root");
    }

    /**
     * Protects a path for monotonic integer versioning.
     *
     * <pre>{@code
     * builder.versionPath("config-version");
     * }</pre>
     *
     * @param value the designated setting
     * @return this builder
     *
     * @since 1.0.0
     */
    public YamlConfigBuilder versionPath(String value) {
        return versionPath(YamlPath.parse(value));
    }

    /**
     * Protects a path for monotonic integer versioning.
     *
     * <pre>{@code
     * builder.versionPath(YamlPath.of("metadata", "config.version"));
     * }</pre>
     *
     * @param value the designated setting
     * @return this builder
     *
     * @since 1.0.0
     */
    public YamlConfigBuilder versionPath(YamlPath value) {
        if (value.segments().isEmpty()) throw new IllegalArgumentException("Version path cannot be the root");
        version = value;
        return this;
    }

    /**
     * Controls automatic reconciliation on build and reload.
     *
     * <pre>{@code
     * builder.autoUpdate(true);
     * }</pre>
     *
     * @param enabled whether to enable this behavior
     * @return this builder
     *
     * @since 1.0.0
     */
    public YamlConfigBuilder autoUpdate(boolean enabled) {
        update = enabled;
        return this;
    }

    /**
     * Controls persistence of automatic creation and reconciliation.
     *
     * <pre>{@code
     * builder.autoUpdate(true).autoSave(true);
     * }</pre>
     *
     * @param enabled whether to enable this behavior
     * @return this builder
     *
     * @since 1.0.0
     */
    public YamlConfigBuilder autoSave(boolean enabled) {
        save = enabled;
        return this;
    }

    /**
     * Controls creation of uniquely named backups before file replacement.
     *
     * <pre>{@code
     * var config = YamlConfig.builder(path).backup(true).build();
     * config.set("port", 9090);
     * config.save();
     * }</pre>
     *
     * @param enabled whether to enable this behavior
     * @return this builder
     *
     * @since 1.0.0
     */
    public YamlConfigBuilder backup(boolean enabled) {
        backup = enabled;
        return this;
    }

    /**
     * Allows initialization of an empty config when defaults and file are absent.
     *
     * <pre>{@code
     * var config = YamlConfig.builder(path).createIfMissing(true).build();
     * }</pre>
     *
     * @param enabled whether to enable this behavior
     * @return this builder
     *
     * @since 1.0.0
     */
    public YamlConfigBuilder createIfMissing(boolean enabled) {
        create = enabled;
        return this;
    }

    /**
     * Selects the immutable reconciliation settings.
     *
     * <pre>{@code
     * var policy = new UpdatePolicy(UpdatePolicy.Missing.ADD, UpdatePolicy.Unknown.KEEP,
     *         UpdatePolicy.Comments.KEEP, UpdatePolicy.Mismatch.KEEP, UpdatePolicy.Nulls.KEEP,
     *         UpdatePolicy.Order.PRESERVE_USER, Set.of());
     * builder.updatePolicy(policy);
     * }</pre>
     *
     * @param value the designated setting
     * @return this builder
     *
     * @since 1.0.0
     */
    public YamlConfigBuilder updatePolicy(UpdatePolicy value) {
        policy = Objects.requireNonNull(value);
        return this;
    }

    /**
     * Registers one consecutive migration edge. Invalid or duplicate edges fail.
     *
     * <pre>{@code
     * builder.versionPath("version").migration(1, 2, ctx -> {
     *     if (ctx.contains("port")) ctx.move("port", "server.port");
     * });
     * }</pre>
     *
     * @param from     nonnegative starting version
     * @param to       starting version plus one
     * @param callback migration operating on a detached document
     * @return this builder
     *
     * @since 1.0.0
     */
    public YamlConfigBuilder migration(int from, int to, ConfigMigration callback) {
        if (from < 0 || to < 0 || to - from != 1 || migrations.putIfAbsent(from, Objects.requireNonNull(callback)) != null)
            throw new IllegalArgumentException("Invalid or duplicate migration edge");
        return this;
    }

    /**
     * Loads and validates the configuration using independent builder snapshots.
     *
     * <pre>{@code
     * var config = YamlConfig.builder(path).createIfMissing(true).build();
     * }</pre>
     *
     * @return the new mutable config
     * @throws IOException if reading or writing fails
     *
     * @since 1.0.0
     */
    public YamlConfig build() throws IOException {
        return new YamlConfig(this);
    }
}

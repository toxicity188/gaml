/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.config;

import org.jetbrains.annotations.Nullable;
import io.github.toxicity188.gaml.Gaml;
import io.github.toxicity188.gaml.reflect.TypeToken;
import io.github.toxicity188.gaml.tree.*;
import io.github.toxicity188.gaml.config.update.*;
import io.github.toxicity188.gaml.exception.ConfigUpdateException;
import io.github.toxicity188.gaml.internal.config.Paths;
import io.github.toxicity188.gaml.internal.config.Persistence;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/**
 * Mutable config. Synchronize concurrent access externally. Reload/update may invalidate live root references.
 *
 * @since 1.0.0
 */
public final class YamlConfig {
    private final Path path;
    private final Gaml gaml;
    private final @Nullable YamlMapping defaults;
    private final UpdatePolicy policy;
    private final @Nullable YamlPath version;
    private final boolean autoUpdate, autoSave, backup, create;
    private final SortedMap<Integer, ConfigMigration> migrations;
    private YamlMapping root;

    YamlConfig(YamlConfigBuilder b) throws IOException {
        path = b.path;
        gaml = b.gaml;
        defaults = b.defaults == null ? null : b.defaults.deepCopy();
        policy = b.policy;
        version = b.version;
        autoUpdate = b.update;
        autoSave = b.save;
        backup = b.backup;
        create = b.create;
        migrations = new TreeMap<>(b.migrations);
        if (version != null) {
            if (defaults == null) throw new ConfigUpdateException("Versioning requires defaults");
            ConfigUpdater.reconcile(defaults.deepCopy(), defaults, policy, version, migrations);
        } else if (!migrations.isEmpty()) throw new ConfigUpdateException("Migrations require a version path");
        reload();
    }

    /**
     * Creates a builder for a configuration file.
     *
     * <pre>{@code
     * var config = YamlConfig.builder(path).createIfMissing(true).build();
     * }</pre>
     *
     * @param path file location or path to the selected YAML node
     * @return an independent builder
     *
     * @since 1.0.0
     */
    public static YamlConfigBuilder builder(Path path) {
        return new YamlConfigBuilder(path);
    }

    /**
     * Returns the live root. Successful reload or update can replace it.
     *
     * <pre>{@code
     * YamlMapping root = config.root();
     * root.put("port", new YamlScalar(8080));
     * }</pre>
     *
     * @return the mutable root
     *
     * @since 1.0.0
     */
    public YamlMapping root() {
        return root;
    }

    /**
     * Loads a detached candidate and publishes it after any automatic save succeeds.
     *
     * <pre>{@code
     * config.reload();
     * YamlMapping current = config.root();
     * }</pre>
     *
     * @throws IOException           if reading or writing fails
     * @throws ConfigUpdateException if the root, version or migration is invalid
     *
     * @since 1.0.0
     */
    public void reload() throws IOException {
        YamlMapping candidate;
        boolean created = false;
        try (var reader = Files.newBufferedReader(path)) {
            candidate = YamlConfigBuilder.mapping(gaml.parse(reader));
        } catch (NoSuchFileException e) {
            if (defaults == null && !create) throw e;
            candidate = defaults == null ? new YamlMapping() : defaults.deepCopy();
            created = true;
        }
        boolean changed = autoUpdate && defaults != null && reconcile(candidate, defaults).changed();
        if (autoSave && (created || changed)) persist(candidate);
        root = candidate;
    }

    private UpdateResult reconcile(YamlMapping candidate, YamlMapping defaults) {
        return ConfigUpdater.reconcile(candidate, defaults, policy, version, migrations);
    }

    /**
     * Reconciles a detached candidate in memory and publishes actual changes.
     *
     * <pre>{@code
     * UpdateResult result = config.update();
     * if (result.changed()) config.save();
     * }</pre>
     *
     * @return an immutable change and warning report
     * @throws ConfigUpdateException if defaults are missing or reconciliation fails
     *
     * @since 1.0.0
     */
    public UpdateResult update() {
        if (defaults == null) throw new ConfigUpdateException("Update requires defaults");
        var candidate = root.deepCopy();
        var result = reconcile(candidate, defaults);
        if (result.changed()) root = candidate;
        return result;
    }

    private void persist(YamlMapping candidate) throws IOException {
        Persistence.save(path, gaml.emit(candidate), backup);
    }

    /**
     * Atomically replaces the target file with the current UTF-8 document.
     *
     * <pre>{@code
     * config.set("server.port", 9090);
     * config.save();
     * }</pre>
     *
     * @throws IOException if reading or writing fails
     *
     * @since 1.0.0
     */
    public void save() throws IOException {
        persist(root);
    }

    /**
     * Looks up a subtree. Untyped access returns a live node. Typed access binds a detached value. A supplied fallback applies only to missing paths.
     *
     * <pre>{@code
     * YamlElement node = config.get(YamlPath.of("permissions", "plugin.admin"));
     * }</pre>
     *
     * @param path file location or path to the selected YAML node
     * @return the node or bound value, or null when absent or bound to null
     *
     * @since 1.0.0
     */
    public @Nullable YamlElement get(YamlPath path) {
        return Paths.get(root, path);
    }

    /**
     * Looks up a subtree. Untyped access returns a live node. Typed access binds a detached value. A supplied fallback applies only to missing paths.
     *
     * <pre>{@code
     * YamlElement node = config.get("servers[0].host");
     * }</pre>
     *
     * @param path file location or path to the selected YAML node
     * @return the node or bound value, or null when absent or bound to null
     *
     * @since 1.0.0
     */
    public @Nullable YamlElement get(String path) {
        return get(YamlPath.parse(path));
    }

    /**
     * Checks whether the selected path exists, including explicit null.
     *
     * <pre>{@code
     * boolean present = config.contains(YamlPath.of("permissions", "plugin.admin"));
     * }</pre>
     *
     * @param path file location or path to the selected YAML node
     * @return true when the path exists
     *
     * @since 1.0.0
     */
    public boolean contains(YamlPath path) {
        return get(path) != null;
    }

    /**
     * Checks whether the selected path exists, including explicit null.
     *
     * <pre>{@code
     * boolean present = config.contains("server.port");
     * }</pre>
     *
     * @param path file location or path to the selected YAML node
     * @return true when the path exists
     *
     * @since 1.0.0
     */
    public boolean contains(String path) {
        return get(path) != null;
    }

    /**
     * Looks up a subtree. Untyped access returns a live node. Typed access binds a detached value. A supplied fallback applies only to missing paths.
     *
     * <pre>{@code
     * var type = new TypeToken<List<String>>() {};
     * List<String> hosts = config.get(YamlPath.of("hosts"), type);
     * }</pre>
     *
     * @param <T>  bound Java type
     * @param path file location or path to the selected YAML node
     * @param type complete expected Java type
     * @return the node or bound value, or null when absent or bound to null
     *
     * @since 1.0.0
     */
    public <T> @Nullable T get(YamlPath path, TypeToken<T> type) {
        var node = get(path);
        return node == null ? null : gaml.fromYamlTree(node, type);
    }

    /**
     * Looks up a subtree. Untyped access returns a live node. Typed access binds a detached value. A supplied fallback applies only to missing paths.
     *
     * <pre>{@code
     * String host = config.get(YamlPath.of("server").child("host"), String.class);
     * }</pre>
     *
     * @param <T>  bound Java type
     * @param path file location or path to the selected YAML node
     * @param type complete expected Java type
     * @return the node or bound value, or null when absent or bound to null
     *
     * @since 1.0.0
     */
    public <T> @Nullable T get(YamlPath path, Class<T> type) {
        return get(path, TypeToken.get(type));
    }

    /**
     * Looks up a subtree. Untyped access returns a live node. Typed access binds a detached value. A supplied fallback applies only to missing paths.
     *
     * <pre>{@code
     * var type = new TypeToken<List<String>>() {};
     * List<String> hosts = config.get("hosts", type);
     * }</pre>
     *
     * @param <T>  bound Java type
     * @param path file location or path to the selected YAML node
     * @param type complete expected Java type
     * @return the node or bound value, or null when absent or bound to null
     *
     * @since 1.0.0
     */
    public <T> @Nullable T get(String path, TypeToken<T> type) {
        return get(YamlPath.parse(path), type);
    }

    /**
     * Looks up a subtree. Untyped access returns a live node. Typed access binds a detached value. A supplied fallback applies only to missing paths.
     *
     * <pre>{@code
     * record Server(String host, int port) {}
     * Server server = config.get("server", Server.class);
     * }</pre>
     *
     * @param <T>  bound Java type
     * @param path file location or path to the selected YAML node
     * @param type complete expected Java type
     * @return the node or bound value, or null when absent or bound to null
     *
     * @since 1.0.0
     */
    public <T> @Nullable T get(String path, Class<T> type) {
        return get(YamlPath.parse(path), type);
    }

    /**
     * Looks up a subtree. Untyped access returns a live node. Typed access binds a detached value. A supplied fallback applies only to missing paths.
     *
     * <pre>{@code
     * String host = config.get("server.host", String.class, "localhost");
     * }</pre>
     *
     * @param <T>      bound Java type
     * @param path     file location or path to the selected YAML node
     * @param type     complete expected Java type
     * @param fallback value for a missing path
     * @return the node or bound value, or null when absent or bound to null
     *
     * @since 1.0.0
     */
    public <T> @Nullable T get(String path, Class<T> type, @Nullable T fallback) {
        return contains(path) ? get(path, type) : fallback;
    }

    /**
     * Reads a string through the configured adapters.
     *
     * <pre>{@code
     * String host = config.getString("server.host");
     * }</pre>
     *
     * @param path file location or path to the selected YAML node
     * @return the string, possibly null, or the supplied fallback when missing
     *
     * @since 1.0.0
     */
    public @Nullable String getString(String path) {
        return get(path, String.class);
    }

    /**
     * Reads a string through the configured adapters.
     *
     * <pre>{@code
     * String host = config.getString("server.host", "localhost");
     * }</pre>
     *
     * @param path     file location or path to the selected YAML node
     * @param fallback value for a missing path
     * @return the string, possibly null, or the supplied fallback when missing
     *
     * @since 1.0.0
     */
    public @Nullable String getString(String path, @Nullable String fallback) {
        return get(path, String.class, fallback);
    }

    /**
     * Reads a primitive through the configured adapters. A supplied fallback applies only when missing.
     *
     * <pre>{@code
     * int port = config.getInt("server.port");
     * }</pre>
     *
     * @param path file location or path to the selected YAML node
     * @return the bound primitive
     * @throws ConfigUpdateException if a required path is missing
     *
     * @since 1.0.0
     */
    public int getInt(String path) {
        return required(path, int.class);
    }

    /**
     * Reads a primitive through the configured adapters. A supplied fallback applies only when missing.
     *
     * <pre>{@code
     * int port = config.getInt("server.port", 8080);
     * }</pre>
     *
     * @param path     file location or path to the selected YAML node
     * @param fallback value for a missing path
     * @return the bound primitive
     * @throws ConfigUpdateException if a required path is missing
     *
     * @since 1.0.0
     */
    public int getInt(String path, int fallback) {
        return contains(path) ? getInt(path) : fallback;
    }

    /**
     * Reads a primitive through the configured adapters. A supplied fallback applies only when missing.
     *
     * <pre>{@code
     * long timeout = config.getLong("timeout-ms");
     * }</pre>
     *
     * @param path file location or path to the selected YAML node
     * @return the bound primitive
     * @throws ConfigUpdateException if a required path is missing
     *
     * @since 1.0.0
     */
    public long getLong(String path) {
        return required(path, long.class);
    }

    /**
     * Reads a primitive through the configured adapters. A supplied fallback applies only when missing.
     *
     * <pre>{@code
     * boolean enabled = config.getBoolean("server.enabled");
     * }</pre>
     *
     * @param path file location or path to the selected YAML node
     * @return the bound primitive
     * @throws ConfigUpdateException if a required path is missing
     *
     * @since 1.0.0
     */
    public boolean getBoolean(String path) {
        return required(path, boolean.class);
    }

    /**
     * Reads a primitive through the configured adapters. A supplied fallback applies only when missing.
     *
     * <pre>{@code
     * double ratio = config.getDouble("server.ratio");
     * }</pre>
     *
     * @param path file location or path to the selected YAML node
     * @return the bound primitive
     * @throws ConfigUpdateException if a required path is missing
     *
     * @since 1.0.0
     */
    public double getDouble(String path) {
        return required(path, double.class);
    }

    private <T> T required(String path, Class<T> type) {
        if (!contains(path)) throw new ConfigUpdateException("Missing required path " + path);
        return Objects.requireNonNull(get(path, type), "Adapter returned null for required path " + path);
    }

    /**
     * Binds the current root to a detached Java object.
     *
     * <pre>{@code
     * record Settings(int port) {}
     * Settings settings = config.read(Settings.class);
     * }</pre>
     *
     * @param <T>  bound Java type
     * @param type complete expected Java type
     * @return the bound value
     *
     * @since 1.0.0
     */
    public <T> @Nullable T read(Class<T> type) {
        return gaml.fromYamlTree(root, type);
    }

    /**
     * Binds the current root to a detached Java object.
     *
     * <pre>{@code
     * var type = new TypeToken<Map<String, List<String>>>() {};
     * Map<String, List<String>> settings = config.read(type);
     * }</pre>
     *
     * @param <T>  bound Java type
     * @param type complete expected Java type
     * @return the bound value
     *
     * @since 1.0.0
     */
    public <T> @Nullable T read(TypeToken<T> type) {
        return gaml.fromYamlTree(root, type);
    }

    /**
     * Replaces an entire subtree and its descendants. Missing mapping ancestors are created.
     *
     * <pre>{@code
     * config.set(YamlPath.of("permissions", "plugin.admin"), true);
     * }</pre>
     *
     * @param path  file location or path to the selected YAML node
     * @param value replacement Java value, possibly null
     * @throws ConfigUpdateException if traversal crosses an incompatible ancestor
     *
     * @since 1.0.0
     */
    public void set(YamlPath path, @Nullable Object value) {
        var node = gaml.toYamlTree(value);
        if (path.segments().isEmpty()) root = YamlConfigBuilder.mapping(new YamlDocument(node));
        else Paths.change(root, path, node);
    }

    /**
     * Replaces an entire subtree and its descendants. Missing mapping ancestors are created.
     *
     * <pre>{@code
     * config.set("server.port", 9090);
     * }</pre>
     *
     * @param path  file location or path to the selected YAML node
     * @param value replacement Java value, possibly null
     * @throws ConfigUpdateException if traversal crosses an incompatible ancestor
     *
     * @since 1.0.0
     */
    public void set(String path, @Nullable Object value) {
        set(YamlPath.parse(path), value);
    }

    /**
     * Removes a subtree and returns ownership to the caller.
     *
     * <pre>{@code
     * YamlElement previous = config.remove(YamlPath.of("permissions", "plugin.admin"));
     * }</pre>
     *
     * @param path file location or path to the selected YAML node
     * @return the removed subtree or null if missing
     * @throws ConfigUpdateException if the path denotes the root or crosses an incompatible ancestor
     *
     * @since 1.0.0
     */
    public @Nullable YamlElement remove(YamlPath path) {
        return Paths.change(root, path, null);
    }

    /**
     * Removes a subtree and returns ownership to the caller.
     *
     * <pre>{@code
     * YamlElement previous = config.remove("server.port");
     * }</pre>
     *
     * @param path file location or path to the selected YAML node
     * @return the removed subtree or null if missing
     * @throws ConfigUpdateException if the path denotes the root or crosses an incompatible ancestor
     *
     * @since 1.0.0
     */
    public @Nullable YamlElement remove(String path) {
        return remove(YamlPath.parse(path));
    }
}

/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.config.update;

import org.jetbrains.annotations.Nullable;
import io.github.toxicity188.gaml.config.YamlPath;
import io.github.toxicity188.gaml.tree.*;
import io.github.toxicity188.gaml.internal.config.Paths;
import io.github.toxicity188.gaml.exception.ConfigUpdateException;

import java.util.*;

/**
 * Edits one migration's candidate. Read values are detached to protect the version path.
 *
 * @since 1.0.0
 */
public final class MigrationContext {
    private final YamlMapping root;
    private final int from;
    private final YamlPath version;
    private final List<ConfigChange> changes;
    private boolean active = true;

    MigrationContext(YamlMapping root, int from, YamlPath version, List<ConfigChange> changes) {
        this.root = root;
        this.from = from;
        this.version = version;
        this.changes = changes;
    }

    /**
     * Returns the starting version of this edge.
     *
     * <pre>{@code
     * // Inside a registered migration callback:
     * int previous = ctx.fromVersion();
     * }</pre>
     *
     * @return the starting version
     *
     * @since 1.0.0
     */
    public int fromVersion() {
        return from;
    }

    /**
     * Returns the destination version of this edge.
     *
     * <pre>{@code
     * // Inside a registered migration callback:
     * int next = ctx.toVersion();
     * }</pre>
     *
     * @return the destination version
     *
     * @since 1.0.0
     */
    public int toVersion() {
        return from + 1;
    }

    private void writable(YamlPath p) {
        if (!active) throw new IllegalStateException("Migration has ended");
        if (p.startsWith(version) || version.startsWith(p))
            throw new ConfigUpdateException("Protected version path " + p);
    }

    void finish() {
        active = false;
    }

    private void removable(YamlPath p) {
        writable(p);
        var parts = p.segments();
        int last = parts.size() - 1;
        if (last >= 0 && parts.get(last) instanceof Integer removed && version.segments().size() > last
                && parts.subList(0, last).equals(version.segments().subList(0, last))
                && version.segments().get(last) instanceof Integer protectedIndex && removed < protectedIndex)
            throw new ConfigUpdateException("Removal would shift version path " + version);
    }

    /**
     * Tests whether a path exists.
     *
     * <pre>{@code
     * if (ctx.contains("port")) ctx.move("port", "server.port");
     * }</pre>
     *
     * @param path path relative to the root
     * @return true for any present node, including explicit null
     *
     * @since 1.0.0
     */
    public boolean contains(String path) {
        return Paths.get(root, YamlPath.parse(path)) != null;
    }

    /**
     * Reads a detached copy to isolate protected metadata.
     *
     * <pre>{@code
     * YamlElement previous = ctx.get("port");
     * }</pre>
     *
     * @param path path relative to the root
     * @return the independent subtree or null if missing
     *
     * @since 1.0.0
     */
    public @Nullable YamlElement get(String path) {
        var node = Paths.get(root, YamlPath.parse(path));
        return node == null ? null : node.deepCopy();
    }

    /**
     * Replaces a writable subtree with a deep copy.
     *
     * <pre>{@code
     * ctx.set("server.port", new YamlScalar(8080));
     * }</pre>
     *
     * @param path  path relative to the root
     * @param value replacement subtree
     *
     * @since 1.0.0
     */
    public void set(String path, YamlElement value) {
        var p = YamlPath.parse(path);
        writable(p);
        var old = Paths.change(root, p, value.deepCopy());
        changes.add(new ConfigChange(old == null ? ConfigChange.Type.ADDED : ConfigChange.Type.REPLACED, p));
    }

    /**
     * Removes a writable subtree when present.
     *
     * <pre>{@code
     * ctx.remove("obsolete");
     * }</pre>
     *
     * @param path path relative to the root
     *
     * @since 1.0.0
     */
    public void remove(String path) {
        var p = YamlPath.parse(path);
        removable(p);
        if (Paths.change(root, p, null) != null) changes.add(new ConfigChange(ConfigChange.Type.REMOVED, p));
    }

    /**
     * Transfers a subtree and key comments to an absent destination.
     *
     * <pre>{@code
     * ctx.move("port", "server.port");
     * }</pre>
     *
     * @param source      existing source path
     * @param destination absent destination path
     * @throws ConfigUpdateException if paths conflict or affect the version
     *
     * @since 1.0.0
     */
    public void move(String source, String destination) {
        var a = YamlPath.parse(source);
        var b = YamlPath.parse(destination);
        removable(a);
        writable(b);
        var value = Paths.get(root, a);
        if (value == null || b.startsWith(a) || Paths.get(root, b) != null)
            throw new ConfigUpdateException("Invalid migration move " + a + " to " + b);
        var parent = Paths.keyParent(root, a);
        var comments = parent == null ? YamlComments.EMPTY : parent.keyComments((String) a.segments().get(a.segments().size() - 1));
        Paths.change(root, b, value.deepCopy());
        var target = Paths.keyParent(root, b);
        if (target != null) target.keyComments((String) b.segments().get(b.segments().size() - 1), comments);
        Paths.change(root, a, null);
        changes.add(new ConfigChange(ConfigChange.Type.MOVED, a, b));
    }
}

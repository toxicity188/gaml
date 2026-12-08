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

import java.math.BigInteger;
import java.util.*;

import static io.github.toxicity188.gaml.config.update.ConfigChange.Type.*;

/**
 * Reconciles a detached user document and returns its change report.
 *
 * @since 1.0.0
 */
public final class ConfigUpdater {
    private final UpdatePolicy policy;
    private final @Nullable YamlPath version;
    private final List<ConfigChange> changes = new ArrayList<>();
    private final List<UpdateWarning> warnings = new ArrayList<>();

    private ConfigUpdater(UpdatePolicy policy, @Nullable YamlPath version) {
        this.policy = policy;
        this.version = version;
    }

    /**
     * Updates an exclusively owned candidate. Discard it on failure.
     *
     * <pre>{@code
     * var candidate = user.deepCopy();
     * var result = ConfigUpdater.reconcile(candidate, defaults, UpdatePolicy.DEFAULT,
     *         null, new TreeMap<>());
     * }</pre>
     *
     * @param candidate  detached working document
     * @param defaults   read-only template
     * @param policy     reconciliation options
     * @param version    protected path, or null for unversioned reconciliation
     * @param migrations registered steps indexed by starting version
     * @return immutable reconciliation report
     * @throws ConfigUpdateException if validation, reconciliation or migration fails
     *
     * @since 1.0.0
     */
    public static UpdateResult reconcile(YamlMapping candidate, YamlMapping defaults, UpdatePolicy policy,
                                         @Nullable YamlPath version, SortedMap<Integer, ConfigMigration> migrations) {
        var updater = new ConfigUpdater(policy, version);
        var previous = OptionalInt.empty();
        var current = OptionalInt.empty();
        if (version != null) {
            if (policy.ignored().stream().anyMatch(version::startsWith))
                throw new ConfigUpdateException("Version path is ignored");
            int target = version(Paths.get(defaults, version));
            var node = Paths.get(candidate, version);
            int from = node == null ? 0 : version(node);
            previous = OptionalInt.of(from);
            current = OptionalInt.of(target);
            if (from > target) throw new ConfigUpdateException("Version downgrade refused");
            if (from == target) return new UpdateResult(previous, current, List.of(), List.of());
            for (var step : migrations.subMap(from, target).entrySet()) {
                var context = new MigrationContext(candidate, step.getKey(), version, updater.changes);
                try {
                    step.getValue().migrate(context);
                } catch (Exception e) {
                    throw new ConfigUpdateException("Migration failed at version " + step.getKey(), e);
                } finally {
                    context.finish();
                }
            }
        }
        var root = YamlPath.of();
        updater.mapping(candidate, defaults, root);
        updater.nodeComments(candidate, defaults, root);
        if (version != null) {
            var updated = Objects.requireNonNull(Paths.get(defaults, version)).deepCopy();
            var old = Paths.change(candidate, version, updated);
            if (old != null) updated.comments(updater.comments(old.comments(), updated.comments()));
            var parent = Paths.keyParent(candidate, version);
            if (parent != null) {
                var parts = version.segments();
                var key = (String) parts.get(parts.size() - 1);
                var template = Objects.requireNonNull(Paths.keyParent(defaults, version));
                parent.keyComments(key, old == null ? template.keyComments(key) :
                        updater.comments(parent.keyComments(key), template.keyComments(key)));
                updater.order(parent, template, new YamlPath(parts.subList(0, parts.size() - 1)));
            }
            updater.changes.add(new ConfigChange(old == null ? ADDED : REPLACED, version));
        }
        return new UpdateResult(previous, current, updater.changes, updater.warnings);
    }

    private static int version(@Nullable YamlElement value) {
        if (value instanceof YamlScalar s && s.value() instanceof BigInteger i && i.signum() >= 0 && i.bitLength() <= 31)
            return i.intValue();
        throw new ConfigUpdateException("Expected nonnegative integer version");
    }

    private boolean ignored(YamlPath path) {
        return policy.ignored().stream().anyMatch(path::startsWith);
    }

    private void mapping(YamlMapping user, YamlMapping defaults, YamlPath path) {
        if (ignored(path)) return;
        for (var entry : defaults) {
            var key = entry.getKey();
            var p = path.child(key);
            if (ignored(p) || p.equals(version)) continue;
            var expected = entry.getValue();
            var actual = user.get(key);
            if (actual == null) {
                if (policy.missing() == UpdatePolicy.Missing.IGNORE) continue;
                var copy = expected.deepCopy();
                if (copy instanceof YamlMapping m) prune(m, p);
                user.put(key, copy);
                user.keyComments(key, defaults.keyComments(key));
                changes.add(new ConfigChange(ADDED, p));
                continue;
            }
            if (actual instanceof YamlNull) {
                if (!(expected instanceof YamlNull) && policy.nulls() == UpdatePolicy.Nulls.USE_DEFAULT)
                    replace(user, key, expected, p);
            } else if (kind(actual) != kind(expected)) {
                if (policy.mismatch() == UpdatePolicy.Mismatch.FAIL)
                    throw new ConfigUpdateException("Type mismatch at " + p);
                if (policy.mismatch() == UpdatePolicy.Mismatch.REPLACE) replace(user, key, expected, p);
                else warnings.add(new UpdateWarning(p, "Preserved value with different YAML kind"));
            } else if (actual instanceof YamlMapping m) mapping(m, (YamlMapping) expected, p);
            nodeComments(Objects.requireNonNull(user.get(key)), expected, p);
            var comments = comments(user.keyComments(key), defaults.keyComments(key));
            if (!comments.equals(user.keyComments(key))) {
                user.keyComments(key, comments);
                changes.add(new ConfigChange(COMMENT_UPDATED, p));
            }
        }
        for (var key : List.copyOf(user.entries().keySet())) {
            var p = path.child(key);
            if (!defaults.contains(key) && policy.unknown() == UpdatePolicy.Unknown.REMOVE && !protectedSubtree(p)) {
                user.remove(key);
                changes.add(new ConfigChange(REMOVED, p));
            }
        }
        order(user, defaults, path);
    }

    private void order(YamlMapping user, YamlMapping defaults, YamlPath path) {
        if (policy.order() == UpdatePolicy.Order.DEFAULTS_FIRST) {
            var order = new LinkedHashSet<>(defaults.entries().keySet());
            order.retainAll(user.entries().keySet());
            order.addAll(user.entries().keySet());
            if (!List.copyOf(order).equals(List.copyOf(user.entries().keySet()))) {
                for (var key : order) {
                    var comments = user.keyComments(key);
                    user.put(key, Objects.requireNonNull(user.remove(key)));
                    user.keyComments(key, comments);
                }
                changes.add(new ConfigChange(REORDERED, path));
            }
        }
    }

    private boolean protectedSubtree(YamlPath p) {
        return ignored(p) || policy.ignored().stream().anyMatch(i -> i.startsWith(p)) || version != null && version.startsWith(p);
    }

    private void prune(YamlMapping map, YamlPath path) {
        for (var key : List.copyOf(map.entries().keySet())) {
            var p = path.child(key);
            if (ignored(p) || p.equals(version)) map.remove(key);
            else if (map.get(key) instanceof YamlMapping child) prune(child, p);
        }
    }

    private void replace(YamlMapping user, String key, YamlElement value, YamlPath p) {
        if (protectedSubtree(p)) throw new ConfigUpdateException("Replacement crosses protected path " + p);
        user.put(key, value.deepCopy());
        changes.add(new ConfigChange(REPLACED, p));
    }

    private static Class<?> kind(YamlElement node) {
        return node instanceof YamlScalar s ? s.value().getClass() : node.getClass();
    }

    private void nodeComments(YamlElement user, YamlElement defaults, YamlPath path) {
        if (ignored(path)) return;
        var result = comments(user.comments(), defaults.comments());
        if (!result.equals(user.comments())) {
            user.comments(result);
            changes.add(new ConfigChange(COMMENT_UPDATED, path));
        }
    }

    private YamlComments comments(YamlComments user, YamlComments defaults) {
        return switch (policy.comments()) {
            case KEEP -> user;
            case REPLACE -> defaults;
            case MERGE ->
                    new YamlComments(merge(defaults.before(), user.before()), merge(defaults.inline(), user.inline()),
                            merge(defaults.after(), user.after()));
        };
    }

    private static List<String> merge(List<String> first, List<String> second) {
        var lines = new LinkedHashSet<>(first);
        lines.addAll(second);
        return List.copyOf(lines);
    }
}

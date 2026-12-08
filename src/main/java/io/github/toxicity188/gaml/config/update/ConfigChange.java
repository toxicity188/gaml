/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.config.update;

import io.github.toxicity188.gaml.config.YamlPath;

/**
 * A change at path. For moves, path is the source and destination is the target.
 *
 * <pre>{@code
 * var move = new ConfigChange(ConfigChange.Type.MOVED,
 *         YamlPath.of("port"), YamlPath.parse("server.port"));
 * assert move.destination().equals(YamlPath.parse("server.port"));
 * }</pre>
 *
 * @param type        kind of change
 * @param path        affected path or move source
 * @param destination move destination, otherwise null
 *
 * @since 1.0.0
 */
public record ConfigChange(Type type, YamlPath path, @org.jetbrains.annotations.Nullable YamlPath destination) {
    /**
     * Identifies the observable change.
     *
     * @since 1.0.0
     */
    public enum Type {
        /**
         * Inserted a missing entry.
         *
         * @since 1.0.0
         */
        ADDED,
        /**
         * Removed an entry.
         *
         * @since 1.0.0
         */
        REMOVED,
        /**
         * Replaced a subtree.
         *
         * @since 1.0.0
         */
        REPLACED,
        /**
         * Moved a subtree to a new path.
         *
         * @since 1.0.0
         */
        MOVED,
        /**
         * Changed presentation comments.
         *
         * @since 1.0.0
         */
        COMMENT_UPDATED,
        /**
         * Changed mapping entry order.
         *
         * @since 1.0.0
         */
        REORDERED
    }

    /**
     * Records a change without a move destination.
     *
     * <pre>{@code
     * var change = new ConfigChange(ConfigChange.Type.ADDED, YamlPath.of("port"));
     * }</pre>
     *
     * @param type change kind
     * @param path affected path
     *
     * @since 1.0.0
     */
    public ConfigChange(Type type, YamlPath path) {
        this(type, path, null);
    }
}

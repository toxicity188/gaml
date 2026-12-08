package io.github.toxicity188.gaml.config.update;

import io.github.toxicity188.gaml.config.YamlPath;

/**
 * A change at path. For moves, path is the source and destination is the target.
 *
 * @param type        kind of change
 * @param path        affected path or move source
 * @param destination move destination, otherwise null
 */
public record ConfigChange(Type type, YamlPath path, @org.jetbrains.annotations.Nullable YamlPath destination) {
    /**
     * Identifies the observable change.
     */
    public enum Type {
        /**
         * Inserted a missing entry.
         */
        ADDED,
        /**
         * Removed an entry.
         */
        REMOVED,
        /**
         * Replaced a subtree.
         */
        REPLACED,
        /**
         * Moved a subtree to a new path.
         */
        MOVED,
        /**
         * Changed presentation comments.
         */
        COMMENT_UPDATED,
        /**
         * Changed mapping entry order.
         */
        REORDERED
    }

    /**
     * Records a change without a move destination.
     *
     * @param type change kind
     * @param path affected path
     */
    public ConfigChange(Type type, YamlPath path) {
        this(type, path, null);
    }
}

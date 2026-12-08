/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.config.update;

import java.util.*;

import io.github.toxicity188.gaml.config.YamlPath;

/**
 * Immutable reconciliation settings. Ignored paths protect complete subtrees.
 *
 * @param missing  handling of absent default keys
 * @param unknown  handling of user keys absent from defaults
 * @param comments comment reconciliation policy
 * @param mismatch handling of incompatible node kinds
 * @param nulls    handling of explicit user null
 * @param order    mapping entry ordering
 * @param ignored  protected subtree paths, copied on construction
 *
 * @since 1.0.0
 */
public record UpdatePolicy(Missing missing, Unknown unknown, Comments comments, Mismatch mismatch,
                           Nulls nulls, Order order, Set<YamlPath> ignored) {
    /**
     * Controls insertion of absent mapping keys.
     *
     * @since 1.0.0
     */
    public enum Missing {
        /**
         * Copies a missing default subtree.
         *
         * @since 1.0.0
         */
        ADD,
        /**
         * Leaves a missing key absent.
         *
         * @since 1.0.0
         */
        IGNORE
    }

    /**
     * Controls user keys absent from defaults.
     *
     * @since 1.0.0
     */
    public enum Unknown {
        /**
         * Retains unknown keys.
         *
         * @since 1.0.0
         */
        KEEP,
        /**
         * Removes unknown keys.
         *
         * @since 1.0.0
         */
        REMOVE
    }

    /**
     * Controls comment reconciliation.
     *
     * @since 1.0.0
     */
    public enum Comments {
        /**
         * Uses default comments, including empty comments.
         *
         * @since 1.0.0
         */
        REPLACE,
        /**
         * Keeps existing comments.
         *
         * @since 1.0.0
         */
        KEEP,
        /**
         * Combines unique default and user lines in order.
         *
         * @since 1.0.0
         */
        MERGE
    }

    /**
     * Controls incompatible YAML kinds.
     *
     * @since 1.0.0
     */
    public enum Mismatch {
        /**
         * Preserves the user value and reports a warning.
         *
         * @since 1.0.0
         */
        KEEP,
        /**
         * Copies the default value.
         *
         * @since 1.0.0
         */
        REPLACE,
        /**
         * Aborts reconciliation.
         *
         * @since 1.0.0
         */
        FAIL
    }

    /**
     * Controls explicit user nulls.
     *
     * @since 1.0.0
     */
    public enum Nulls {
        /**
         * Preserves explicit null.
         *
         * @since 1.0.0
         */
        KEEP,
        /**
         * Uses a non-null default.
         *
         * @since 1.0.0
         */
        USE_DEFAULT
    }

    /**
     * Controls mapping entry order.
     *
     * @since 1.0.0
     */
    public enum Order {
        /**
         * Places known keys in default order before unknown keys.
         *
         * @since 1.0.0
         */
        DEFAULTS_FIRST,
        /**
         * Keeps existing user order.
         *
         * @since 1.0.0
         */
        PRESERVE_USER
    }

    /**
     * The value-preserving defaults-first policy.
     *
     * @since 1.0.0
     */
    public static final UpdatePolicy DEFAULT = new UpdatePolicy(Missing.ADD, Unknown.KEEP, Comments.REPLACE,
            Mismatch.KEEP, Nulls.KEEP, Order.DEFAULTS_FIRST, Set.of());

    /**
     * Copies ignored paths and validates the policy selections.
     *
     * <pre>{@code
     * var policy = new UpdatePolicy(UpdatePolicy.Missing.ADD, UpdatePolicy.Unknown.KEEP,
     *         UpdatePolicy.Comments.REPLACE, UpdatePolicy.Mismatch.KEEP, UpdatePolicy.Nulls.KEEP,
     *         UpdatePolicy.Order.DEFAULTS_FIRST, Set.of(YamlPath.of("local")));
     * builder.updatePolicy(policy);
     * }</pre>
     *
     * @param missing  handling of absent default keys
     * @param unknown  handling of user keys absent from defaults
     * @param comments comment reconciliation policy
     * @param mismatch handling of incompatible node kinds
     * @param nulls    handling of explicit user null
     * @param order    mapping entry ordering
     * @param ignored  protected subtree paths, copied on construction
     *
     * @since 1.0.0
     */
    public UpdatePolicy {
        Objects.requireNonNull(missing);
        Objects.requireNonNull(unknown);
        Objects.requireNonNull(comments);
        Objects.requireNonNull(mismatch);
        Objects.requireNonNull(nulls);
        Objects.requireNonNull(order);
        ignored = Set.copyOf(ignored);
    }
}

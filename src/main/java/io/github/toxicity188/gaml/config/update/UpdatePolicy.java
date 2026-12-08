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
 */
public record UpdatePolicy(Missing missing, Unknown unknown, Comments comments, Mismatch mismatch,
                           Nulls nulls, Order order, Set<YamlPath> ignored) {
    /**
     * Controls insertion of absent mapping keys.
     */
    public enum Missing {
        /**
         * Copies a missing default subtree.
         */
        ADD,
        /**
         * Leaves a missing key absent.
         */
        IGNORE
    }

    /**
     * Controls user keys absent from defaults.
     */
    public enum Unknown {
        /**
         * Retains unknown keys.
         */
        KEEP,
        /**
         * Removes unknown keys.
         */
        REMOVE
    }

    /**
     * Controls comment reconciliation.
     */
    public enum Comments {
        /**
         * Uses default comments, including empty comments.
         */
        REPLACE,
        /**
         * Keeps existing comments.
         */
        KEEP,
        /**
         * Combines unique default and user lines in order.
         */
        MERGE
    }

    /**
     * Controls incompatible YAML kinds.
     */
    public enum Mismatch {
        /**
         * Preserves the user value and reports a warning.
         */
        KEEP,
        /**
         * Copies the default value.
         */
        REPLACE,
        /**
         * Aborts reconciliation.
         */
        FAIL
    }

    /**
     * Controls explicit user nulls.
     */
    public enum Nulls {
        /**
         * Preserves explicit null.
         */
        KEEP,
        /**
         * Uses a non-null default.
         */
        USE_DEFAULT
    }

    /**
     * Controls mapping entry order.
     */
    public enum Order {
        /**
         * Places known keys in default order before unknown keys.
         */
        DEFAULTS_FIRST,
        /**
         * Keeps existing user order.
         */
        PRESERVE_USER
    }

    /**
     * The value-preserving defaults-first policy.
     */
    public static final UpdatePolicy DEFAULT = new UpdatePolicy(Missing.ADD, Unknown.KEEP, Comments.REPLACE,
            Mismatch.KEEP, Nulls.KEEP, Order.DEFAULTS_FIRST, Set.of());

    /**
     * Copies ignored paths and validates the policy selections.
     *
     * @param missing  handling of absent default keys
     * @param unknown  handling of user keys absent from defaults
     * @param comments comment reconciliation policy
     * @param mismatch handling of incompatible node kinds
     * @param nulls    handling of explicit user null
     * @param order    mapping entry ordering
     * @param ignored  protected subtree paths, copied on construction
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

/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.adapter;

import io.github.toxicity188.gaml.tree.YamlElement;

/**
 * Converts between Java values and detached tree nodes. Shared adapters must be thread-safe.
 *
 * @since 1.0.0
 */
public interface TypeAdapter<T> {
    /**
     * Writes a value to a real YAML node.
     *
     * <pre>{@code
     * // Inside a String adapter or a wrapper:
     * return next.write(value, context);
     * }</pre>
     *
     * @param value   Java value to write
     * @param context current operation context
     * @return a non-null tree node
     *
     * @since 1.0.0
     */
    YamlElement write(@org.jetbrains.annotations.Nullable T value, SerializationContext context);

    /**
     * Reads a value from an operation-owned subtree.
     *
     * <pre>{@code
     * // Inside an adapter wrapper:
     * return next.read(node, context);
     * }</pre>
     *
     * @param node    operation-owned source node
     * @param context current operation context
     * @return the bound value, possibly null
     *
     * @since 1.0.0
     */
    @org.jetbrains.annotations.Nullable T read(YamlElement node, DeserializationContext context);

    /**
     * Controls whether the framework dispatches null values and explicit null nodes to this adapter.
     *
     * <pre>{@code
     * @Override
     * public boolean handlesNull() {
     *     return true;
     * }
     * }</pre>
     *
     * @return true to opt into null handling
     *
     * @since 1.0.0
     */
    default boolean handlesNull() {
        return false;
    }

    /**
     * <pre>{@code
     * @Override
     * public boolean readsNull() {
     *     return true;
     * }
     * }</pre>
     *
     * @return whether reading an explicit null invokes this adapter
     *
     * @since 1.0.0
     */
    default boolean readsNull() {
        return handlesNull();
    }

    /**
     * <pre>{@code
     * @Override
     * public boolean writesNull() {
     *     return true;
     * }
     * }</pre>
     *
     * @return whether writing a Java null invokes this adapter
     *
     * @since 1.0.0
     */
    default boolean writesNull() {
        return handlesNull();
    }
}

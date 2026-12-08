/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.adapter;

import java.lang.reflect.Type;

import io.github.toxicity188.gaml.tree.YamlElement;

/**
 * Operation-local recursive conversion. Child names are diagnostic path segments.
 *
 * @since 1.0.0
 */
public interface SerializationContext {
    /**
     * Converts a child value within this operation, preserving the active cycle and path state.
     *
     * <pre>{@code
     * YamlElement host = context.serialize("localhost", String.class, "host");
     * }</pre>
     *
     * @param value Java value to write
     * @param type  complete requested Java type
     * @param child literal child key, or an empty string to keep the current path
     * @return the detached YAML node
     *
     * @since 1.0.0
     */
    YamlElement serialize(@org.jetbrains.annotations.Nullable Object value, Type type, String child);

    /**
     * Converts a child value within this operation, preserving the active cycle and path state.
     *
     * <pre>{@code
     * YamlElement host = context.serialize("localhost", String.class, "host", localAdapter);
     * }</pre>
     *
     * @param value   Java value to write
     * @param type    complete requested Java type
     * @param child   literal child key, or an empty string to keep the current path
     * @param adapter property override, or null for normal lookup
     * @return the detached YAML node
     *
     * @since 1.0.0
     */
    YamlElement serialize(@org.jetbrains.annotations.Nullable Object value, Type type, String child, @org.jetbrains.annotations.Nullable TypeAdapter<?> adapter);

    /**
     * Converts a child value within this operation, preserving the active cycle and path state.
     *
     * <pre>{@code
     * YamlElement host = context.serialize("localhost", String.class);
     * }</pre>
     *
     * @param value Java value to write
     * @param type  complete requested Java type
     * @return the detached YAML node
     *
     * @since 1.0.0
     */
    default YamlElement serialize(@org.jetbrains.annotations.Nullable Object value, Type type) {
        return serialize(value, type, "");
    }

    /**
     * Returns the current diagnostic path.
     *
     * <pre>{@code
     * String currentPath = context.path();
     * }</pre>
     *
     * @return the path from the operation root
     *
     * @since 1.0.0
     */
    String path();
}

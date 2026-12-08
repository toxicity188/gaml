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
 * Operation-local recursive conversion. The caller must supply the expected type.
 *
 * @since 1.0.0
 */
public interface DeserializationContext {
    /**
     * Binds a child node using the requested type and current diagnostic path.
     *
     * <pre>{@code
     * String host = context.deserialize(mapping.get("host"), String.class, "host");
     * }</pre>
     *
     * @param <T>   requested Java type
     * @param node  operation-owned source node
     * @param type  complete requested Java type
     * @param child literal child key, or an empty string to keep the current path
     * @return the bound value, possibly null
     *
     * @since 1.0.0
     */
    <T> @org.jetbrains.annotations.Nullable T deserialize(YamlElement node, Type type, String child);

    /**
     * Binds a child node using the requested type and current diagnostic path.
     *
     * <pre>{@code
     * String host = context.deserialize(mapping.get("host"), String.class, "host", localAdapter);
     * }</pre>
     *
     * @param <T>     requested Java type
     * @param node    operation-owned source node
     * @param type    complete requested Java type
     * @param child   literal child key, or an empty string to keep the current path
     * @param adapter property override, or null for normal lookup
     * @return the bound value, possibly null
     *
     * @since 1.0.0
     */
    <T> @org.jetbrains.annotations.Nullable T deserialize(YamlElement node, Type type, String child, @org.jetbrains.annotations.Nullable TypeAdapter<?> adapter);

    /**
     * Binds a child node using the requested type and current diagnostic path.
     *
     * <pre>{@code
     * String host = context.deserialize(node, String.class);
     * }</pre>
     *
     * @param <T>  requested Java type
     * @param node operation-owned source node
     * @param type complete requested Java type
     * @return the bound value, possibly null
     *
     * @since 1.0.0
     */
    default <T> @org.jetbrains.annotations.Nullable T deserialize(YamlElement node, Type type) {
        return deserialize(node, type, "");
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

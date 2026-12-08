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
 * Custom serializer for one direction of binding.
 *
 * @since 1.0.0
 */
@FunctionalInterface
public interface YamlSerializer<T> {
    /**
     * Writes a value using the selected Java type.
     *
     * <pre>{@code
     * YamlSerializer<Integer> serializer = (port, type, ctx) -> new YamlScalar("port-" + port);
     * }</pre>
     *
     * @param value   Java value to write
     * @param type    complete requested Java type
     * @param context current operation context
     * @return a non-null tree node
     *
     * @since 1.0.0
     */
    YamlElement serialize(@org.jetbrains.annotations.Nullable T value, Type type, SerializationContext context);
}

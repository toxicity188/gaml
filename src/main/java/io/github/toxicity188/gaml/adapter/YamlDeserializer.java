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
 * Custom deserializer for one direction of binding.
 *
 * @since 1.0.0
 */
@FunctionalInterface
public interface YamlDeserializer<T> {
    /**
     * Binds an operation-owned YAML subtree.
     *
     * <pre>{@code
     * YamlDeserializer<Integer> deserializer = (node, type, ctx) -> node.asScalar().asInt();
     * }</pre>
     *
     * @param node    operation-owned source node
     * @param type    complete requested Java type
     * @param context current operation context
     * @return the converted value, possibly null
     *
     * @since 1.0.0
     */
    @org.jetbrains.annotations.Nullable T deserialize(YamlElement node, Type type, DeserializationContext context);
}

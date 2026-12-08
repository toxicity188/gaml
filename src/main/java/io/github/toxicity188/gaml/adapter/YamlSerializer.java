package io.github.toxicity188.gaml.adapter;

import java.lang.reflect.Type;

import io.github.toxicity188.gaml.tree.YamlElement;

/**
 * Custom serializer for one direction of binding.
 */
@FunctionalInterface
public interface YamlSerializer<T> {
    /**
     * Writes a value using the selected Java type.
     *
     * @param value   Java value to write
     * @param type    complete requested Java type
     * @param context current operation context
     * @return a non-null tree node
     */
    YamlElement serialize(@org.jetbrains.annotations.Nullable T value, Type type, SerializationContext context);
}

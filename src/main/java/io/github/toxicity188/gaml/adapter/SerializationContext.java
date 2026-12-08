package io.github.toxicity188.gaml.adapter;

import java.lang.reflect.Type;

import io.github.toxicity188.gaml.tree.YamlElement;

/**
 * Operation-local recursive conversion. Child names are diagnostic path segments.
 */
public interface SerializationContext {
    /**
     * Converts a child value within this operation, preserving the active cycle and path state.
     *
     * @param value Java value to write
     * @param type  complete requested Java type
     * @param child child name for diagnostics
     * @return the detached YAML node
     */
    YamlElement serialize(@org.jetbrains.annotations.Nullable Object value, Type type, String child);

    /**
     * Converts a child value within this operation, preserving the active cycle and path state.
     *
     * @param value   Java value to write
     * @param type    complete requested Java type
     * @param child   child name for diagnostics
     * @param adapter property override, or null for normal lookup
     * @return the detached YAML node
     */
    YamlElement serialize(@org.jetbrains.annotations.Nullable Object value, Type type, String child, @org.jetbrains.annotations.Nullable TypeAdapter<?> adapter);

    /**
     * Converts a child value within this operation, preserving the active cycle and path state.
     *
     * @param value Java value to write
     * @param type  complete requested Java type
     * @return the detached YAML node
     */
    default YamlElement serialize(@org.jetbrains.annotations.Nullable Object value, Type type) {
        return serialize(value, type, "");
    }

    /**
     * Returns the current diagnostic path.
     *
     * @return the path from the operation root
     */
    String path();
}

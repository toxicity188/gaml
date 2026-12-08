package io.github.toxicity188.gaml.adapter;

import io.github.toxicity188.gaml.tree.YamlElement;

/**
 * Converts between Java values and detached tree nodes. Shared adapters must be thread-safe.
 */
public interface TypeAdapter<T> {
    /**
     * Writes a value to a real YAML node.
     *
     * @param value   Java value to write
     * @param context current operation context
     * @return a non-null tree node
     */
    YamlElement write(@org.jetbrains.annotations.Nullable T value, SerializationContext context);

    /**
     * Reads a value from an operation-owned subtree.
     *
     * @param node    operation-owned source node
     * @param context current operation context
     * @return the bound value, possibly null
     */
    @org.jetbrains.annotations.Nullable T read(YamlElement node, DeserializationContext context);

    /**
     * Controls whether the framework dispatches null values and explicit null nodes to this adapter.
     *
     * @return true to opt into null handling
     */
    default boolean handlesNull() {
        return false;
    }

    /**
     * @return whether reading an explicit null invokes this adapter
     */
    default boolean readsNull() {
        return handlesNull();
    }

    /**
     * @return whether writing a Java null invokes this adapter
     */
    default boolean writesNull() {
        return handlesNull();
    }
}

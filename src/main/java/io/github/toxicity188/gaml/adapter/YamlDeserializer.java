package io.github.toxicity188.gaml.adapter;

import java.lang.reflect.Type;

import io.github.toxicity188.gaml.tree.YamlElement;

/**
 * Custom deserializer for one direction of binding.
 */
@FunctionalInterface
public interface YamlDeserializer<T> {
    /**
     * Binds an operation-owned YAML subtree.
     *
     * @param node    operation-owned source node
     * @param type    complete requested Java type
     * @param context current operation context
     * @return the converted value, possibly null
     */
    @org.jetbrains.annotations.Nullable T deserialize(YamlElement node, Type type, DeserializationContext context);
}

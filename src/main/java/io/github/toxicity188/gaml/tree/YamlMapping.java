/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.tree;

import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Ordered mapping. entries() exposes a structurally unmodifiable live view with live children.
 *
 * @since 1.0.0
 */
public final class YamlMapping extends YamlElement implements Iterable<Map.Entry<String, YamlElement>> {
    /**
     * Creates a mapping with independent copies of the supplied nodes in order.
     *
     * @param entries string keys and non-null nodes in iteration order
     * @return a new mutable mapping
     * @throws NullPointerException if any input is null
     *
     * @since 1.0.0
     */
    public static YamlMapping of(Map<String, ? extends YamlElement> entries) {
        var mapping = new YamlMapping();
        entries.forEach((key, node) -> mapping.put(key, node.deepCopy()));
        return mapping;
    }

    private final Map<String, YamlElement> values = new LinkedHashMap<>();
    private final Map<String, YamlElement> view = Collections.unmodifiableMap(values);
    private final Map<String, YamlComments> comments = new HashMap<>();

    /**
     * Provides read-only structural access in insertion order.
     *
     * @return a live unmodifiable mapping with mutable children
     *
     * @since 1.0.0
     */
    public Map<String, YamlElement> entries() {
        return view;
    }

    /**
     * Iterates live entries in encounter order. Removal through the iterator is unsupported.
     *
     * @return a structurally unmodifiable iterator
     *
     * @since 1.0.0
     */
    public Iterator<Map.Entry<String, YamlElement>> iterator() {
        return view.entrySet().iterator();
    }

    /**
     * Counts the immediate children.
     *
     * @return the current child count
     *
     * @since 1.0.0
     */
    public int size() {
        return values.size();
    }

    /**
     * Tests membership in the current container.
     *
     * @param key literal mapping key
     * @return whether the requested element or key exists
     *
     * @since 1.0.0
     */
    public boolean contains(String key) {
        return values.containsKey(key);
    }

    /**
     * Looks up a live child. Explicit YAML null is represented by YamlNull.
     *
     * @param key literal mapping key
     * @return the child or null if absent
     *
     * @since 1.0.0
     */
    public @Nullable YamlElement get(String key) {
        return values.get(key);
    }

    /**
     * Adopts a child and detaches the previous child. Cycles and shared parents fail.
     *
     * @param key   literal mapping key
     * @param value child or comment snapshot to attach
     * @return the previous child or null if absent
     * @throws IllegalArgumentException if insertion would violate single ownership
     *
     * @since 1.0.0
     */
    public @Nullable YamlElement put(String key, YamlElement value) {
        Objects.requireNonNull(key);
        Objects.requireNonNull(value);
        if (values.get(key) == value) return value;
        attach(value);
        var old = values.put(key, value);
        detach(old);
        return old;
    }

    /**
     * Detaches a child and discards its key metadata.
     *
     * @param key literal mapping key
     * @return the previous child or null if absent
     *
     * @since 1.0.0
     */
    public @Nullable YamlElement remove(String key) {
        comments.remove(key);
        var old = values.remove(key);
        detach(old);
        return old;
    }

    /**
     * Accesses or replaces presentation metadata on the specified key.
     *
     * @param key literal mapping key
     * @return the immutable key comment lines
     *
     * @since 1.0.0
     */
    public YamlComments keyComments(String key) {
        return comments.getOrDefault(key, YamlComments.EMPTY);
    }

    /**
     * Accesses or replaces presentation metadata on the specified key.
     *
     * @param key   literal mapping key
     * @param value child or comment snapshot to attach
     *
     * @since 1.0.0
     */
    public void keyComments(String key, YamlComments value) {
        if (!contains(key)) throw new NoSuchElementException(key);
        comments.put(key, Objects.requireNonNull(value));
    }

    /**
     * Copies this subtree and all presentation metadata.
     *
     * @return an independent mutable subtree
     *
     * @since 1.0.0
     */
    public YamlMapping deepCopy() {
        var copy = metadata(new YamlMapping());
        values.forEach((key, value) -> copy.put(key, value.deepCopy()));
        copy.comments.putAll(comments);
        return copy;
    }
}

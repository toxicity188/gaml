/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.tree;

import java.util.*;

/**
 * Ordered sequence with live children and a structurally unmodifiable live list view.
 *
 * @since 1.0.0
 */
public final class YamlSequence extends YamlElement implements Iterable<YamlElement> {
    /**
     * Creates a sequence with independent copies of the supplied nodes in order.
     *
     * <pre>{@code
     * var sequence = YamlSequence.of(new YamlScalar("east"), new YamlScalar("west"));
     * }</pre>
     *
     * @param elements non-null nodes in sequence order
     * @return a new mutable sequence
     * @throws NullPointerException if any input is null
     *
     * @since 1.0.0
     */
    public static YamlSequence of(YamlElement... elements) {
        var sequence = new YamlSequence();
        for (var element : elements) sequence.add(element.deepCopy());
        return sequence;
    }

    private final List<YamlElement> values = new ArrayList<>();
    private final List<YamlElement> view = Collections.unmodifiableList(values);

    /**
     * Provides structurally unmodifiable access to the sequence.
     *
     * <pre>{@code
     * List<YamlElement> view = sequence.elements();
     * }</pre>
     *
     * @return a live ordered view with mutable children
     *
     * @since 1.0.0
     */
    public List<YamlElement> elements() {
        return view;
    }

    /**
     * Iterates live entries in encounter order. Removal through the iterator is unsupported.
     *
     * <pre>{@code
     * for (var child : sequence) {
     *     System.out.println(child.asScalar().asString());
     * }
     * }</pre>
     *
     * @return a structurally unmodifiable iterator
     *
     * @since 1.0.0
     */
    public Iterator<YamlElement> iterator() {
        return view.iterator();
    }

    /**
     * Counts the immediate children.
     *
     * <pre>{@code
     * int count = sequence.size();
     * }</pre>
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
     * <pre>{@code
     * boolean stillPresent = sequence.contains(sequence.get(0));
     * }</pre>
     *
     * @param value element being examined or attached
     * @return whether the requested element or key exists
     *
     * @since 1.0.0
     */
    public boolean contains(YamlElement value) {
        return values.contains(value);
    }

    /**
     * Looks up a live child at a zero-based index.
     *
     * <pre>{@code
     * String first = sequence.get(0).asScalar().asString();
     * }</pre>
     *
     * @param index zero-based position
     * @return the live child
     * @throws IndexOutOfBoundsException if the index is outside the sequence
     *
     * @since 1.0.0
     */
    public YamlElement get(int index) {
        return values.get(index);
    }

    /**
     * Appends and adopts a child.
     *
     * <pre>{@code
     * sequence.add(new YamlScalar("east"));
     * }</pre>
     *
     * @param value element being examined or attached
     * @throws IllegalArgumentException if the child already has a parent or creates a cycle
     *
     * @since 1.0.0
     */
    public void add(YamlElement value) {
        attach(value);
        values.add(value);
    }

    /**
     * Replaces a child, returning ownership of the previous child.
     *
     * <pre>{@code
     * sequence.set(0, new YamlScalar("west"));
     * }</pre>
     *
     * @param index zero-based position
     * @param value element being examined or attached
     * @return the previous child
     * @throws IllegalArgumentException if the new child already has a parent or creates a cycle
     *
     * @since 1.0.0
     */
    public YamlElement set(int index, YamlElement value) {
        var old = get(index);
        if (old != value) {
            attach(value);
            values.set(index, value);
            detach(old);
        }
        return old;
    }

    /**
     * Detaches a child and shifts later indices down by one.
     *
     * <pre>{@code
     * YamlElement previous = sequence.remove(0);
     * }</pre>
     *
     * @param index zero-based position
     * @return the detached child
     *
     * @since 1.0.0
     */
    public YamlElement remove(int index) {
        var old = values.remove(index);
        detach(old);
        return old;
    }

    /**
     * Copies this subtree and all presentation metadata.
     *
     * <pre>{@code
     * var edited = sequence.deepCopy();
     * edited.add(new YamlScalar("north"));
     * }</pre>
     *
     * @return an independent mutable subtree
     *
     * @since 1.0.0
     */
    public YamlSequence deepCopy() {
        var copy = metadata(new YamlSequence());
        for (var value : values) copy.add(value.deepCopy());
        return copy;
    }
}

/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.tree;

import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Mutable node with one container parent. Remove a child before attaching it elsewhere.
 *
 * @since 1.0.0
 */
public abstract sealed class YamlElement permits YamlMapping, YamlSequence, YamlScalar, YamlNull {
    private @Nullable YamlElement parent;
    private YamlComments comments = YamlComments.EMPTY;
    private String style = "";
    private int line, column;

    /**
     * Checks whether this node is a mapping.
     *
     * @return true if this node is a mapping
     *
     * @since 1.0.0
     */
    public final boolean isMapping() {
        return this instanceof YamlMapping;
    }

    /**
     * Checks whether this node is a sequence.
     *
     * @return true if this node is a sequence
     *
     * @since 1.0.0
     */
    public final boolean isSequence() {
        return this instanceof YamlSequence;
    }

    /**
     * Checks whether this node is a scalar.
     *
     * @return true if this node is a scalar
     *
     * @since 1.0.0
     */
    public final boolean isScalar() {
        return this instanceof YamlScalar;
    }

    /**
     * Checks whether this node is a null.
     *
     * @return true if this node is a null
     *
     * @since 1.0.0
     */
    public final boolean isNull() {
        return this instanceof YamlNull;
    }

    /**
     * Returns this live mapping.
     *
     * @return this node
     * @throws IllegalStateException if this node is not a mapping
     *
     * @since 1.0.0
     */
    public final YamlMapping asMapping() {
        if (this instanceof YamlMapping node) return node;
        throw new IllegalStateException("Expected mapping, found " + getClass().getSimpleName());
    }

    /**
     * Returns this live sequence.
     *
     * @return this node
     * @throws IllegalStateException if this node is not a sequence
     *
     * @since 1.0.0
     */
    public final YamlSequence asSequence() {
        if (this instanceof YamlSequence node) return node;
        throw new IllegalStateException("Expected sequence, found " + getClass().getSimpleName());
    }

    /**
     * Returns this live scalar.
     *
     * @return this node
     * @throws IllegalStateException if this node is not a scalar
     *
     * @since 1.0.0
     */
    public final YamlScalar asScalar() {
        if (this instanceof YamlScalar node) return node;
        throw new IllegalStateException("Expected scalar, found " + getClass().getSimpleName());
    }

    /**
     * Reads or replaces the immutable comment snapshot associated with this node.
     *
     * @return the current comment snapshot
     *
     * @since 1.0.0
     */
    public final YamlComments comments() {
        return comments;
    }

    /**
     * Reads or replaces the immutable comment snapshot associated with this node.
     *
     * @param value new metadata
     *
     * @since 1.0.0
     */
    public final void comments(YamlComments value) {
        comments = Objects.requireNonNull(value);
    }

    /**
     * Reads or replaces the presentation style name; an empty name uses the codec default.
     *
     * @return the current style name
     *
     * @since 1.0.0
     */
    public final String style() {
        return style;
    }

    /**
     * Reads or replaces the presentation style name; an empty name uses the codec default.
     *
     * @param value new metadata
     *
     * @since 1.0.0
     */
    public final void style(String value) {
        style = Objects.requireNonNull(value);
    }

    /**
     * Returns the original one-based source line, or zero when unknown.
     *
     * @return the source line
     *
     * @since 1.0.0
     */
    public final int line() {
        return line;
    }

    /**
     * Returns the original one-based source column, or zero when unknown.
     *
     * @return the source column
     *
     * @since 1.0.0
     */
    public final int column() {
        return column;
    }

    /**
     * Records the original source position. Zero denotes an unknown coordinate.
     *
     * @param line   one-based source line or zero
     * @param column one-based source column or zero
     *
     * @since 1.0.0
     */
    public final void location(int line, int column) {
        this.line = line;
        this.column = column;
    }

    final void attach(YamlElement child) {
        Objects.requireNonNull(child);
        if (child.parent != null) throw new IllegalArgumentException("Child already has a parent");
        for (var ancestor = this; ancestor != null; ancestor = ancestor.parent)
            if (ancestor == child) throw new IllegalArgumentException("Cyclic tree");
        child.parent = this;
    }

    final void detach(@Nullable YamlElement child) {
        if (child != null) child.parent = null;
    }

    final <T extends YamlElement> T metadata(T target) {
        target.comments(comments);
        target.style(style);
        target.location(line, column);
        return target;
    }

    /**
     * @return an independent subtree including presentation metadata
     *
     * @since 1.0.0
     */
    public abstract YamlElement deepCopy();
}

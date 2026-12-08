/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.tree;

import java.util.List;

/**
 * Immutable comment lines, excluding the hash. A newline marker represents a blank line.
 *
 * @param before block comment lines before the node
 * @param inline inline comment lines
 * @param after  comment lines after the node
 *
 * @since 1.0.0
 */
public record YamlComments(List<String> before, List<String> inline, List<String> after) {
    /**
     * Shared immutable empty comment snapshot.
     *
     * @since 1.0.0
     */
    public static final YamlComments EMPTY = new YamlComments(List.of(), List.of(), List.of());

    /**
     * Snapshots each list. Each item contains a single line or the newline marker.
     *
     * <pre>{@code
     * var comments = new YamlComments(List.of(" User port"), List.of(), List.of());
     * root.keyComments("port", comments);
     * }</pre>
     *
     * @param before block comment lines before the node
     * @param inline inline comment lines
     * @param after  comment lines after the node
     *
     * @since 1.0.0
     */
    public YamlComments {
        before = lines(before);
        inline = lines(inline);
        after = lines(after);
    }

    private static List<String> lines(List<String> input) {
        var copy = List.copyOf(input);
        for (var line : copy) {
            if (!line.equals("\n") && (line.indexOf('\r') >= 0 || line.indexOf('\n') >= 0))
                throw new IllegalArgumentException("Expected one comment line per item");
        }
        return copy;
    }
}

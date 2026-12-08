/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.config;

import java.util.*;

/**
 * Immutable path of literal String keys and nonnegative Integer indices. Empty text denotes the root.
 *
 * @param segments ordered string keys and nonnegative integer indices
 *
 * @since 1.0.0
 */
public record YamlPath(List<Object> segments) {
    /**
     * Copies and validates literal keys and nonnegative integer indices.
     *
     * <pre>{@code
     * var path = new YamlPath(List.of("servers", 0, "host"));
     * }</pre>
     *
     * @param segments ordered string keys and nonnegative integer indices
     *
     * @since 1.0.0
     */
    public YamlPath {
        segments = List.copyOf(segments);
        for (var part : segments)
            if (!(part instanceof String) && !(part instanceof Integer i && i >= 0))
                throw new IllegalArgumentException("Invalid path segment");
    }

    /**
     * Creates a path from literal keys, including empty keys.
     *
     * <pre>{@code
     * var permission = YamlPath.of("permissions", "plugin.admin");
     * }</pre>
     *
     * @param keys literal mapping keys
     * @return the immutable path
     *
     * @since 1.0.0
     */
    public static YamlPath of(String... keys) {
        return new YamlPath(List.copyOf(Arrays.asList(keys)));
    }

    /**
     * Appends one literal mapping key.
     *
     * <pre>{@code
     * var path = YamlPath.of("server").child("host");
     * }</pre>
     *
     * @param key literal mapping key
     * @return a new path
     *
     * @since 1.0.0
     */
    public YamlPath child(String key) {
        return append(key);
    }

    /**
     * Appends a nonnegative sequence index.
     *
     * <pre>{@code
     * var path = YamlPath.of("servers").index(0);
     * }</pre>
     *
     * @param index zero-based position
     * @return a new path
     * @throws IllegalArgumentException if the index is negative
     *
     * @since 1.0.0
     */
    public YamlPath index(int index) {
        return append(index);
    }

    private YamlPath append(Object part) {
        var parts = new ArrayList<>(segments);
        parts.add(part);
        return new YamlPath(parts);
    }

    /**
     * Checks structural prefix equality.
     *
     * <pre>{@code
     * assert YamlPath.parse("servers[0].host").startsWith(YamlPath.of("servers"));
     * }</pre>
     *
     * @param prefix prefix to compare
     * @return true when the prefix matches the leading segments
     *
     * @since 1.0.0
     */
    public boolean startsWith(YamlPath prefix) {
        int size = prefix.segments.size();
        return size <= segments.size() && segments.subList(0, size).equals(prefix.segments);
    }

    /**
     * Parses escaped keys and bracketed nonnegative indices. Empty text denotes the root.
     *
     * <pre>{@code
     * var host = YamlPath.parse("servers[0].host");
     * var permission = YamlPath.parse("permissions.plugin\\.admin");
     * }</pre>
     *
     * @param text dot-and-bracket path syntax
     * @return the immutable path
     * @throws IllegalArgumentException if the syntax or index is invalid
     *
     * @since 1.0.0
     */
    public static YamlPath parse(String text) {
        var parts = new ArrayList<>();
        for (int i = 0; i < text.length(); ) {
            if (text.charAt(i) == '[') {
                int end = text.indexOf(']', ++i);
                if (end < i || !text.substring(i, end).matches("[0-9]+")) throw invalid();
                parts.add(Integer.parseInt(text.substring(i, end)));
                i = end + 1;
            } else {
                var key = new StringBuilder();
                while (i < text.length() && text.charAt(i) != '.' && text.charAt(i) != '[') {
                    char c = text.charAt(i++);
                    if (c == ']') throw invalid();
                    if (c == '\\') {
                        if (i == text.length() || ".[]\\".indexOf(c = text.charAt(i++)) < 0) throw invalid();
                    }
                    key.append(c);
                }
                if (key.isEmpty()) throw invalid();
                parts.add(key.toString());
            }
            if (i == text.length() || text.charAt(i) == '[') continue;
            if (text.charAt(i++) != '.' || i == text.length() || text.charAt(i) == '[') throw invalid();
        }
        return new YamlPath(parts);
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException("Malformed YAML path");
    }
}

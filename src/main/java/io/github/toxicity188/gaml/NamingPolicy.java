/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml;

import java.util.Locale;

/**
 * Naming convention for properties without an explicit serialized name.
 *
 * @since 1.0.0
 */
public enum NamingPolicy {
    /**
     * Keeps Java property names.
     *
     * @since 1.0.0
     */
    IDENTITY,
    /**
     * Separates words with dashes.
     *
     * @since 1.0.0
     */
    LOWER_CASE_WITH_DASHES,
    /**
     * Separates words with underscores.
     *
     * @since 1.0.0
     */
    LOWER_CASE_WITH_UNDERSCORES;

    /**
     * Applies this convention to a Java property name.
     *
     * <pre>{@code
     * String key = NamingPolicy.LOWER_CASE_WITH_DASHES.translate("listenPort");
     * assert key.equals("listen-port");
     * }</pre>
     *
     * @param name Java property name
     * @return the serialized property name
     *
     * @since 1.0.0
     */
    public String translate(String name) {
        if (this == IDENTITY) return name;
        return name.replaceAll("(?<=[a-z0-9])(?=[A-Z])", this == LOWER_CASE_WITH_DASHES ? "-" : "_").toLowerCase(Locale.ROOT);
    }
}

package io.github.toxicity188.gaml;

import java.util.Locale;

/**
 * Naming convention for properties without an explicit serialized name.
 */
public enum NamingPolicy {
    /**
     * Keeps Java property names.
     */
    IDENTITY,
    /**
     * Separates words with dashes.
     */
    LOWER_CASE_WITH_DASHES,
    /**
     * Separates words with underscores.
     */
    LOWER_CASE_WITH_UNDERSCORES;

    /**
     * Applies this convention to a Java property name.
     *
     * @param name Java property name
     * @return the serialized property name
     */
    public String translate(String name) {
        if (this == IDENTITY) return name;
        return name.replaceAll("(?<=[a-z0-9])(?=[A-Z])", this == LOWER_CASE_WITH_DASHES ? "-" : "_").toLowerCase(Locale.ROOT);
    }
}

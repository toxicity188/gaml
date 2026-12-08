/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.annotation;

import java.lang.annotation.*;

/**
 * Declares serializedname metadata for reflective binding.
 *
 * @since 1.0.0
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.METHOD, ElementType.RECORD_COMPONENT})
public @interface SerializedName {
    /**
     * <pre>{@code
     * record Listener(@SerializedName("listen-port") int port) {}
     * }</pre>
     *
     * @return primary serialized property name
     *
     * @since 1.0.0
     */
    String value();

    /**
     * <pre>{@code
     * record Listener(@SerializedName(value = "listen-port", alternate = {"port"}) int port) {}
     * }</pre>
     *
     * @return alternate names accepted during reading
     *
     * @since 1.0.0
     */
    String[] alternate() default {};
}

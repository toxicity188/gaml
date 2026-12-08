/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.annotation;

import java.lang.annotation.*;

/**
 * Declares yaml comment metadata for reflective binding.
 *
 * @since 1.0.0
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.METHOD, ElementType.RECORD_COMPONENT})
public @interface YamlComment {
    /**
     * <pre>{@code
     * record Server(@YamlComment(" Server port") int port) {}
     * }</pre>
     *
     * @return block comment lines to emit before this property
     *
     * @since 1.0.0
     */
    String[] value();
}

/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.annotation;

import java.lang.annotation.*;

/**
 * Declares yaml adapter metadata for reflective binding.
 *
 * @since 1.0.0
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.METHOD, ElementType.RECORD_COMPONENT})
public @interface YamlAdapter {
    /**
     * <pre>{@code
     * record Entry(@YamlAdapter(Upper.class) String code, String label) {}
     * }</pre>
     *
     * @return property-local adapter class with an accessible no-argument constructor
     *
     * @since 1.0.0
     */
    Class<? extends io.github.toxicity188.gaml.adapter.TypeAdapter<?>> value();
}

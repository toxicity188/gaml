/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.adapter;

import java.lang.reflect.Constructor;
import org.jetbrains.annotations.Nullable;

/**
 * Language-specific constructor metadata consumed by a shared reflective adapter.
 * Implementations must support concurrent invocations.
 * @param <T> constructed value type
 * @since 1.0.0
 */
public interface ConstructorBinding<T> {
    /**
     * <pre>{@code
     * Constructor<?> target = binding.constructor();
     * }</pre>
     *
     * @return JVM constructor declaring the argument types and annotations
     */
    Constructor<?> constructor();

    /**
     * <pre>{@code
     * String property = binding.parameterName(0);
     * }</pre>
     *
     * @param index JVM parameter index
     * @return corresponding source property name
     */
    String parameterName(int index);

    /**
     * <pre>{@code
     * boolean hasDefault = binding.optional(0);
     * }</pre>
     *
     * @param index JVM parameter index
     * @return whether omission invokes a language default
     */
    boolean optional(int index);

    /**
     * <pre>{@code
     * Boolean acceptsNull = binding.nullable("description");
     * }</pre>
     *
     * @param property source property name
     * @return whether the property accepts null, or null when unspecified
     */
    @Nullable Boolean nullable(String property);

    /**
     * Invokes the constructor with operation-local arguments.
     *
     * <pre>{@code
     * // Supply arguments in JVM parameter order, marking explicit null as present.
     * T value = binding.construct(new Object[]{null}, new boolean[]{true});
     * }</pre>
     *
     * @param arguments converted values in JVM parameter order
     * @param present true for supplied arguments, including explicit null
     * @return constructed value
     * @throws ReflectiveOperationException if constructor invocation fails
     */
    T construct(@Nullable Object[] arguments, boolean[] present) throws ReflectiveOperationException;
}

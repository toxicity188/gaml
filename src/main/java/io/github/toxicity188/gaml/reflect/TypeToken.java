/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.reflect;

import io.leangen.geantyref.*;

import java.lang.reflect.*;
import java.util.*;

/**
 * Structural type key. Capture concrete arguments with an anonymous subclass.
 *
 * @since 1.0.0
 */
public class TypeToken<T> {
    private final Type type;

    /**
     * Captures the concrete type argument supplied by the subclass.
     *
     * <pre>{@code
     * var type = new TypeToken<List<String>>() {};
     * }</pre>
     *
     * @since 1.0.0
     */
    protected TypeToken() {
        Type exact;
        try {
            exact = GenericTypeReflector.getExactSuperType(getClass(), TypeToken.class);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Cannot resolve captured type", e);
        }
        if (!(exact instanceof ParameterizedType p)) throw new IllegalArgumentException("Missing type argument");
        type = p.getActualTypeArguments()[0];
        validate(type);
    }

    private TypeToken(Type type) {
        this.type = Objects.requireNonNull(type);
        validate(type);
    }

    private static void validate(Type type) {
        if (type instanceof TypeVariable<?>) throw new IllegalArgumentException("Unresolved type variable " + type);
        if (type instanceof ParameterizedType p) {
            if (p.getOwnerType() != null) validate(p.getOwnerType());
            for (var arg : p.getActualTypeArguments()) validate(arg);
        }
        if (type instanceof GenericArrayType a) validate(a.getGenericComponentType());
        if (type instanceof WildcardType w) {
            for (var t : w.getLowerBounds()) validate(t);
            for (var t : w.getUpperBounds()) validate(t);
        }
    }

    /**
     * Creates a structural token for a concrete type.
     *
     * <pre>{@code
     * TypeToken<String> type = TypeToken.get(String.class);
     * }</pre>
     *
     * @param <T>  bound Java type
     * @param type concrete Java type
     * @return the type token
     * @throws IllegalArgumentException if the type contains unresolved variables
     *
     * @since 1.0.0
     */
    public static <T> TypeToken<T> get(Class<T> type) {
        return new TypeToken<>(type);
    }

    /**
     * Creates a structural token for a concrete type.
     *
     * <pre>{@code
     * Type type = new TypeToken<List<String>>() {}.getType();
     * TypeToken<?> token = TypeToken.get(type);
     * }</pre>
     *
     * @param type concrete Java type
     * @return the type token
     * @throws IllegalArgumentException if the type contains unresolved variables
     *
     * @since 1.0.0
     */
    public static TypeToken<?> get(Type type) {
        return new TypeToken<>(type);
    }

    /**
     * Validates generic arity and bounds and builds a parameterized type. Non-static members requiring an owner are unsupported.
     *
     * <pre>{@code
     * var type = TypeToken.getParameterized(List.class, String.class);
     * assert type.equals(new TypeToken<List<String>>() {});
     * }</pre>
     *
     * @param raw       generic raw class
     * @param arguments ordered type arguments
     * @return the parameterized token
     * @throws IllegalArgumentException if the arguments or owner are invalid
     *
     * @since 1.0.0
     */
    public static TypeToken<?> getParameterized(Class<?> raw, Type... arguments) {
        if (raw.isMemberClass() && !Modifier.isStatic(raw.getModifiers()))
            throw new IllegalArgumentException("Owner type required");
        if (raw.getTypeParameters().length != arguments.length) throw new IllegalArgumentException("Wrong type arity");
        return get(TypeFactory.parameterizedClass(raw, arguments));
    }

    /**
     * Returns the full type used for binding and cache identity.
     *
     * <pre>{@code
     * Type type = new TypeToken<List<String>>() {}.getType();
     * }</pre>
     *
     * @return the captured Java type
     *
     * @since 1.0.0
     */
    public final Type getType() {
        return type;
    }

    /**
     * Erases the full type to its raw class.
     *
     * <pre>{@code
     * assert new TypeToken<List<String>>() {}.getRawType() == List.class;
     * }</pre>
     *
     * @return the raw class
     *
     * @since 1.0.0
     */
    public final Class<?> getRawType() {
        return GenericTypeReflector.erase(type);
    }

    public final boolean equals(Object other) {
        return other instanceof TypeToken<?> t && type.equals(t.type);
    }

    public final int hashCode() {
        return type.hashCode();
    }

    /**
     * <pre>{@code
     * String description = new TypeToken<List<String>>() {}.toString();
     * }</pre>
     *
     * @return the Java type name used in diagnostics
     *
     * @since 1.0.0
     */
    public final String toString() {
        return type.getTypeName();
    }
}

/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml;

import org.jetbrains.annotations.Nullable;

import io.github.toxicity188.gaml.adapter.*;
import io.github.toxicity188.gaml.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.*;

/**
 * Mutable builder. Each create() snapshots options and registrations.
 *
 * @since 1.0.0
 */
public final class GamlBuilder {
    boolean nulls, strictUnknown, coerce;
    NamingPolicy naming = NamingPolicy.IDENTITY;
    final List<Registration> registrations = new ArrayList<>();

    record Registration(int priority, @Nullable Type type, Object adapter) {
    }

    /**
     * Creates a builder with strict scalar conversions and identity property naming.
     *
     * @since 1.0.0
     */
    public GamlBuilder() {
    }

    GamlBuilder(GamlBuilder source) {
        nulls = source.nulls;
        strictUnknown = source.strictUnknown;
        coerce = source.coerce;
        naming = source.naming;
        registrations.addAll(source.registrations);
    }

    /**
     * Includes null properties on object writes.
     *
     * @return this builder
     *
     * @since 1.0.0
     */
    public GamlBuilder serializeNulls() {
        nulls = true;
        return this;
    }

    /**
     * Rejects unrecognized input properties.
     *
     * @return this builder
     *
     * @since 1.0.0
     */
    public GamlBuilder failOnUnknownProperties() {
        strictUnknown = true;
        return this;
    }

    /**
     * Allows explicit scalar conversions during reading.
     *
     * @return this builder
     *
     * @since 1.0.0
     */
    public GamlBuilder coerceScalars() {
        coerce = true;
        return this;
    }

    /**
     * Selects the property naming policy.
     *
     * @param value property naming policy
     * @return this builder
     *
     * @since 1.0.0
     */
    public GamlBuilder namingPolicy(NamingPolicy value) {
        naming = Objects.requireNonNull(value);
        return this;
    }

    /**
     * Registers an exact adapter or a one-direction converter.
     *
     * @param type    complete target type or hierarchy root
     * @param adapter thread-safe adapter or directional converter
     * @return this builder
     *
     * @since 1.0.0
     */
    public GamlBuilder registerTypeAdapter(Type type, Object adapter) {
        return register(0, type, adapter);
    }

    /**
     * Registers an exact adapter or a one-direction converter.
     *
     * @param type    complete target type or hierarchy root
     * @param adapter thread-safe adapter or directional converter
     * @return this builder
     *
     * @since 1.0.0
     */
    public GamlBuilder registerTypeAdapter(TypeToken<?> type, Object adapter) {
        return registerTypeAdapter(type.getType(), adapter);
    }

    /**
     * Registers a converter for a class and its subtypes.
     *
     * @param type    complete target type or hierarchy root
     * @param adapter thread-safe adapter or directional converter
     * @return this builder
     *
     * @since 1.0.0
     */
    public GamlBuilder registerTypeHierarchyAdapter(Class<?> type, Object adapter) {
        return register(1, type, adapter);
    }

    /**
     * Appends a factory. The last applicable factory wins.
     *
     * @param factory thread-safe adapter factory
     * @return this builder
     *
     * @since 1.0.0
     */
    public GamlBuilder registerTypeAdapterFactory(TypeAdapterFactory factory) {
        Objects.requireNonNull(factory);
        registrations.removeIf(r -> r.priority() == 2 && r.adapter() == factory);
        registrations.add(new Registration(2, null, factory));
        return this;
    }

    private GamlBuilder register(int priority, @Nullable Type type, Object adapter) {
        if (!(adapter instanceof TypeAdapter<?> || adapter instanceof YamlSerializer<?> || adapter instanceof YamlDeserializer<?>))
            throw new IllegalArgumentException("Expected adapter, serializer or deserializer");
        registrations.add(new Registration(priority, Objects.requireNonNull(type), adapter));
        return this;
    }

    /**
     * Snapshots binding options and registrations.
     *
     * @return a reusable independent binding configuration
     *
     * @since 1.0.0
     */
    public Gaml create() {
        return new Gaml(this);
    }
}

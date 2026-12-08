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
     * <pre>{@code
     * var builder = new GamlBuilder();
     * }</pre>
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
     * Includes all null properties on object writes, including those optional on input.
     *
     * <pre>{@code
     * var gaml = new GamlBuilder().serializeNulls().create();
     * }</pre>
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
     * <pre>{@code
     * var strict = new GamlBuilder().failOnUnknownProperties().create();
     * }</pre>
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
     * <pre>{@code
     * var gaml = new GamlBuilder().coerceScalars().create();
     * int port = gaml.fromYaml("'8080'", int.class);
     * }</pre>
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
     * <pre>{@code
     * var gaml = new GamlBuilder().namingPolicy(NamingPolicy.LOWER_CASE_WITH_DASHES).create();
     * }</pre>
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
     * <pre>{@code
     * Type type = TypeToken.getParameterized(List.class, String.class).getType();
     * builder.registerTypeAdapter(type, new StringListCodec());
     * }</pre>
     *
     * @param type    complete target type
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
     * <pre>{@code
     * var type = TypeToken.getParameterized(List.class, String.class);
     * builder.registerTypeAdapter(type, new StringListCodec());
     * }</pre>
     *
     * @param type    complete target type
     * @param adapter thread-safe adapter or directional converter
     * @return this builder
     *
     * @since 1.0.0
     */
    public GamlBuilder registerTypeAdapter(TypeToken<?> type, Object adapter) {
        return registerTypeAdapter(type.getType(), adapter);
    }

    /**
     * Registers an exact adapter.
     *
     * <pre>{@code
     * // HostCodec implements TypeAdapter<Host>.
     * builder.registerTypeAdapter(Host.class, new HostCodec());
     * }</pre>
     *
     * @param <T> target value type
     * @param type target class
     * @param adapter thread-safe adapter
     * @return this builder
     *
     * @since 1.0.0
     */
    public <T> GamlBuilder registerTypeAdapter(Class<T> type, TypeAdapter<T> adapter) {
        return register(0, type, adapter);
    }

    /**
     * Registers an exact adapter.
     *
     * <pre>{@code
     * var type = new TypeToken<List<String>>() {};
     * builder.registerTypeAdapter(type, new StringListCodec());
     * }</pre>
     *
     * @param <T> target value type
     * @param type complete target type
     * @param adapter thread-safe adapter
     * @return this builder
     *
     * @since 1.0.0
     */
    public <T> GamlBuilder registerTypeAdapter(TypeToken<T> type, TypeAdapter<T> adapter) {
        return register(0, type.getType(), adapter);
    }

    /**
     * Registers an exact serializer.
     *
     * <pre>{@code
     * builder.registerSerializer(Integer.class,
     *         (port, type, ctx) -> new YamlScalar("port-" + port));
     * }</pre>
     *
     * @param <T> target value type
     * @param type target class
     * @param serializer thread-safe serializer
     * @return this builder
     *
     * @since 1.0.0
     */
    public <T> GamlBuilder registerSerializer(Class<T> type, YamlSerializer<T> serializer) {
        return register(0, type, serializer);
    }

    /**
     * Registers an exact serializer.
     *
     * <pre>{@code
     * var type = new TypeToken<List<String>>() {};
     * builder.registerSerializer(type,
     *         (hosts, declared, ctx) -> new YamlScalar(String.join(",", hosts)));
     * }</pre>
     *
     * @param <T> target value type
     * @param type complete target type
     * @param serializer thread-safe serializer
     * @return this builder
     *
     * @since 1.0.0
     */
    public <T> GamlBuilder registerSerializer(TypeToken<T> type, YamlSerializer<T> serializer) {
        return register(0, type.getType(), serializer);
    }

    /**
     * Registers an exact deserializer.
     *
     * <pre>{@code
     * builder.registerDeserializer(Integer.class,
     *         (node, type, ctx) -> node.asScalar().asInt());
     * }</pre>
     *
     * @param <T> target value type
     * @param type target class
     * @param deserializer thread-safe deserializer
     * @return this builder
     *
     * @since 1.0.0
     */
    public <T> GamlBuilder registerDeserializer(Class<T> type, YamlDeserializer<T> deserializer) {
        return register(0, type, deserializer);
    }

    /**
     * Registers an exact deserializer.
     *
     * <pre>{@code
     * var type = new TypeToken<List<String>>() {};
     * builder.registerDeserializer(type,
     *         (node, declared, ctx) -> List.of(node.asScalar().asString()));
     * }</pre>
     *
     * @param <T> target value type
     * @param type complete target type
     * @param deserializer thread-safe deserializer
     * @return this builder
     *
     * @since 1.0.0
     */
    public <T> GamlBuilder registerDeserializer(TypeToken<T> type, YamlDeserializer<T> deserializer) {
        return register(0, type.getType(), deserializer);
    }

    /**
     * Registers a converter for a class and its subtypes.
     *
     * <pre>{@code
     * YamlSerializer<Number> serializer = (value, type, ctx) -> new YamlScalar(value);
     * builder.registerTypeHierarchyAdapter(Number.class, serializer);
     * }</pre>
     *
     * @param type    hierarchy root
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
     * <pre>{@code
     * // factory can call gaml.getDelegateAdapter(this, type) during lookup.
     * var custom = new GamlBuilder().registerTypeAdapterFactory(factory).create();
     * }</pre>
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
     * <pre>{@code
     * var gaml = new GamlBuilder().failOnUnknownProperties().create();
     * }</pre>
     *
     * @return a reusable independent binding configuration
     *
     * @since 1.0.0
     */
    public Gaml create() {
        return new Gaml(this);
    }
}

/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml;

import org.jetbrains.annotations.Nullable;
import io.github.toxicity188.gaml.adapter.*;
import io.github.toxicity188.gaml.exception.*;
import io.github.toxicity188.gaml.reflect.TypeToken;
import io.github.toxicity188.gaml.tree.*;
import io.github.toxicity188.gaml.internal.yaml.YamlCodec;
import io.github.toxicity188.gaml.internal.bind.BindingContext;
import io.github.toxicity188.gaml.internal.bind.Builtins;

import java.lang.reflect.*;
import java.io.*;
import java.util.*;

/**
 * Reusable immutable binding configuration. Thread safety requires thread-safe registered adapters.
 *
 * @since 1.0.0
 */
public final class Gaml {
    private final GamlBuilder settings;
    private final List<GamlBuilder.Registration> registrations;
    private final Map<TypeToken<?>, TypeAdapter<?>> cache = new HashMap<>();
    private final Map<TypeToken<?>, Deferred<?>> resolving = new LinkedHashMap<>();

    /**
     * Creates a binding configuration with the same defaults as a new builder.
     *
     * <pre>{@code
     * var gaml = new Gaml();
     * }</pre>
     *
     * @since 1.0.0
     */
    public Gaml() {
        this(new GamlBuilder());
    }

    Gaml(GamlBuilder builder) {
        settings = new GamlBuilder(builder);
        var ordered = new ArrayList<>(settings.registrations);
        Collections.reverse(ordered);
        ordered.sort(Comparator.comparingInt(GamlBuilder.Registration::priority));
        registrations = List.copyOf(ordered);
    }

    /**
     * Copies settings and registrations into an independent builder.
     *
     * <pre>{@code
     * var strict = gaml.newBuilder().failOnUnknownProperties().create();
     * }</pre>
     *
     * @return the new builder
     *
     * @since 1.0.0
     */
    public GamlBuilder newBuilder() {
        return new GamlBuilder(settings);
    }

    /**
     * Parses one YAML document. Caller-owned readers remain open.
     *
     * <pre>{@code
     * var doc = gaml.parse("port: 8080");
     * }</pre>
     *
     * @param yaml single-document YAML input
     * @return a new document with a mutable root
     * @throws YamlParseException if input violates the supported YAML subset or limits
     *
     * @since 1.0.0
     */
    public YamlDocument parse(String yaml) {
        return YamlCodec.parse(yaml);
    }

    /**
     * Parses one YAML document. Caller-owned readers remain open.
     *
     * <pre>{@code
     * var doc = gaml.parse(new StringReader("port: 8080"));
     * }</pre>
     *
     * @param reader caller-owned character source
     * @return a new document with a mutable root
     * @throws IOException        if reading or writing fails
     * @throws YamlParseException if input violates the supported YAML subset or limits
     *
     * @since 1.0.0
     */
    public YamlDocument parse(Reader reader) throws IOException {
        var text = new StringBuilder();
        var buffer = new char[8192];
        for (int n; (n = reader.read(buffer)) != -1; ) {
            if (text.length() + n > YamlCodec.LIMIT) throw new YamlParseException("Document exceeds character limit");
            text.append(buffer, 0, n);
        }
        return parse(text.toString());
    }

    /**
     * Emits the document or subtree including supported comments.
     *
     * <pre>{@code
     * String yaml = gaml.emit(gaml.parse("# server\nport: 8080"));
     * }</pre>
     *
     * @param doc document to emit
     * @return the YAML text
     *
     * @since 1.0.0
     */
    public String emit(YamlDocument doc) {
        return YamlCodec.emit(doc);
    }

    /**
     * Emits the document or subtree including supported comments.
     *
     * <pre>{@code
     * String yaml = gaml.emit(new YamlScalar("ready"));
     * }</pre>
     *
     * @param root live subtree to emit
     * @return the YAML text
     *
     * @since 1.0.0
     */
    public String emit(YamlElement root) {
        return emit(new YamlDocument(root));
    }

    /**
     * Writes YAML with the runtime type or the explicitly supplied type. Caller-owned writers remain open.
     *
     * <pre>{@code
     * String yaml = gaml.toYaml(List.of("east", "west"));
     * }</pre>
     *
     * @param value Java value, possibly null
     * @return the emitted YAML text
     * @throws YamlBindingException if binding fails
     *
     * @since 1.0.0
     */
    public String toYaml(@Nullable Object value) {
        return emit(toYamlTree(value));
    }

    /**
     * Writes YAML with the runtime type or the explicitly supplied type. Caller-owned writers remain open.
     *
     * <pre>{@code
     * Type type = TypeToken.getParameterized(List.class, String.class).getType();
     * String yaml = gaml.toYaml(List.of("east"), type);
     * }</pre>
     *
     * @param value Java value, possibly null
     * @param type  complete declared Java type
     * @return the emitted YAML text
     * @throws YamlBindingException if binding fails
     *
     * @since 1.0.0
     */
    public String toYaml(@Nullable Object value, Type type) {
        return emit(toYamlTree(value, type));
    }

    /**
     * Writes YAML with the runtime type or the explicitly supplied type. Caller-owned writers remain open.
     *
     * <pre>{@code
     * var type = new TypeToken<List<String>>() {};
     * String yaml = gaml.toYaml(List.of("east"), type);
     * }</pre>
     *
     * @param value Java value, possibly null
     * @param type  complete declared Java type
     * @return the emitted YAML text
     * @throws YamlBindingException if binding fails
     *
     * @since 1.0.0
     */
    public String toYaml(@Nullable Object value, TypeToken<?> type) {
        return toYaml(value, type.getType());
    }

    /**
     * Writes YAML with the runtime type or the explicitly supplied type. Caller-owned writers remain open.
     *
     * <pre>{@code
     * var writer = new StringWriter();
     * gaml.toYaml(List.of("east"), writer);
     * }</pre>
     *
     * @param value  Java value, possibly null
     * @param writer caller-owned character destination
     * @throws IOException          if reading or writing fails
     * @throws YamlBindingException if binding fails
     *
     * @since 1.0.0
     */
    public void toYaml(@Nullable Object value, Writer writer) throws IOException {
        writer.write(toYaml(value));
    }

    /**
     * Writes YAML with the runtime type or the explicitly supplied type. Caller-owned writers remain open.
     *
     * <pre>{@code
     * var writer = new StringWriter();
     * Type type = TypeToken.getParameterized(List.class, String.class).getType();
     * gaml.toYaml(List.of("east"), type, writer);
     * }</pre>
     *
     * @param value  Java value, possibly null
     * @param type   complete declared Java type
     * @param writer caller-owned character destination
     * @throws IOException          if reading or writing fails
     * @throws YamlBindingException if binding fails
     *
     * @since 1.0.0
     */
    public void toYaml(@Nullable Object value, Type type, Writer writer) throws IOException {
        writer.write(toYaml(value, type));
    }

    /**
     * Writes YAML with the runtime type or the explicitly supplied type. Caller-owned writers remain open.
     *
     * <pre>{@code
     * var writer = new StringWriter();
     * var type = new TypeToken<List<String>>() {};
     * gaml.toYaml(List.of("east"), type, writer);
     * }</pre>
     *
     * @param value  Java value, possibly null
     * @param type   complete declared Java type
     * @param writer caller-owned character destination
     * @throws IOException          if reading or writing fails
     * @throws YamlBindingException if binding fails
     *
     * @since 1.0.0
     */
    public void toYaml(@Nullable Object value, TypeToken<?> type, Writer writer) throws IOException {
        toYaml(value, type.getType(), writer);
    }

    /**
     * Serializes a value directly to a detached mutable subtree.
     *
     * <pre>{@code
     * var tree = gaml.toYamlTree(Map.of("port", 8080)).asMapping();
     * }</pre>
     *
     * @param value Java value, possibly null
     * @return the new subtree, including an explicit node for null
     * @throws YamlBindingException if binding fails
     *
     * @since 1.0.0
     */
    public YamlElement toYamlTree(@Nullable Object value) {
        return toYamlTree(value, value == null ? Object.class : value.getClass());
    }

    /**
     * Serializes a value directly to a detached mutable subtree.
     *
     * <pre>{@code
     * var type = new TypeToken<List<String>>() {};
     * var tree = gaml.toYamlTree(List.of("east"), type).asSequence();
     * }</pre>
     *
     * @param value Java value, possibly null
     * @param type  complete declared Java type
     * @return the new subtree, including an explicit node for null
     * @throws YamlBindingException if binding fails
     *
     * @since 1.0.0
     */
    public YamlElement toYamlTree(@Nullable Object value, TypeToken<?> type) {
        return toYamlTree(value, type.getType());
    }

    /**
     * Serializes a value directly to a detached mutable subtree.
     *
     * <pre>{@code
     * Type type = TypeToken.getParameterized(List.class, String.class).getType();
     * var tree = gaml.toYamlTree(List.of("east"), type).asSequence();
     * }</pre>
     *
     * @param value Java value, possibly null
     * @param type  complete declared Java type
     * @return the new subtree, including an explicit node for null
     * @throws YamlBindingException if binding fails
     *
     * @since 1.0.0
     */
    public YamlElement toYamlTree(@Nullable Object value, Type type) {
        return new Operation("$", new IdentityHashMap<>()).serialize(value, type, "");
    }

    /**
     * Binds a detached tree using the complete requested type. For a reflective Type the caller must match the inferred return type.
     *
     * <pre>{@code
     * record Server(String host, int port) {}
     * Server server = gaml.fromYaml("host: localhost\nport: 8080", Server.class);
     * }</pre>
     *
     * @param <T>  bound Java type
     * @param yaml single-document YAML input
     * @param type complete declared Java type
     * @return the detached Java value, possibly null for a nullable type
     * @throws YamlBindingException if the node cannot be bound
     *
     * @since 1.0.0
     */
    public <T> @Nullable T fromYaml(String yaml, Class<T> type) {
        return fromYamlTree(parse(yaml).root(), type);
    }

    /**
     * Binds a detached tree using the complete requested type. For a reflective Type the caller must match the inferred return type.
     *
     * <pre>{@code
     * var type = new TypeToken<List<String>>() {};
     * List<String> hosts = gaml.fromYaml("[east, west]", type);
     * }</pre>
     *
     * @param <T>  bound Java type
     * @param yaml single-document YAML input
     * @param type complete declared Java type
     * @return the detached Java value, possibly null for a nullable type
     * @throws YamlBindingException if the node cannot be bound
     *
     * @since 1.0.0
     */
    public <T> @Nullable T fromYaml(String yaml, TypeToken<T> type) {
        return fromYamlTree(parse(yaml).root(), type);
    }

    /**
     * Binds a detached tree using the complete requested type. For a reflective Type the caller must match the inferred return type.
     *
     * <pre>{@code
     * Type type = TypeToken.getParameterized(List.class, String.class).getType();
     * List<String> hosts = gaml.fromYaml("[east, west]", type);
     * }</pre>
     *
     * @param <T>  bound Java type
     * @param yaml single-document YAML input
     * @param type complete declared Java type
     * @return the detached Java value, possibly null for a nullable type
     * @throws YamlBindingException if the node cannot be bound
     *
     * @since 1.0.0
     */
    public <T> @Nullable T fromYaml(String yaml, Type type) {
        return fromYamlTree(parse(yaml).root(), type);
    }

    /**
     * Binds a detached tree using the complete requested type. For a reflective Type the caller must match the inferred return type.
     *
     * <pre>{@code
     * var reader = new StringReader("8080");
     * Integer port = gaml.fromYaml(reader, Integer.class);
     * }</pre>
     *
     * @param <T>  bound Java type
     * @param yaml single-document YAML input
     * @param type complete declared Java type
     * @return the detached Java value, possibly null for a nullable type
     * @throws IOException          if reading or writing fails
     * @throws YamlBindingException if the node cannot be bound
     *
     * @since 1.0.0
     */
    public <T> @Nullable T fromYaml(Reader yaml, Class<T> type) throws IOException {
        return fromYamlTree(parse(yaml).root(), type);
    }

    /**
     * Binds a detached tree using the complete requested type. For a reflective Type the caller must match the inferred return type.
     *
     * <pre>{@code
     * var reader = new StringReader("[east, west]");
     * List<String> hosts = gaml.fromYaml(reader, new TypeToken<List<String>>() {});
     * }</pre>
     *
     * @param <T>  bound Java type
     * @param yaml single-document YAML input
     * @param type complete declared Java type
     * @return the detached Java value, possibly null for a nullable type
     * @throws IOException          if reading or writing fails
     * @throws YamlBindingException if the node cannot be bound
     *
     * @since 1.0.0
     */
    public <T> @Nullable T fromYaml(Reader yaml, TypeToken<T> type) throws IOException {
        return fromYamlTree(parse(yaml).root(), type);
    }

    /**
     * Binds a detached tree using the complete requested type. For a reflective Type the caller must match the inferred return type.
     *
     * <pre>{@code
     * var reader = new StringReader("[east, west]");
     * Type type = TypeToken.getParameterized(List.class, String.class).getType();
     * List<String> hosts = gaml.fromYaml(reader, type);
     * }</pre>
     *
     * @param <T>  bound Java type
     * @param yaml single-document YAML input
     * @param type complete declared Java type
     * @return the detached Java value, possibly null for a nullable type
     * @throws IOException          if reading or writing fails
     * @throws YamlBindingException if the node cannot be bound
     *
     * @since 1.0.0
     */
    public <T> @Nullable T fromYaml(Reader yaml, Type type) throws IOException {
        return fromYamlTree(parse(yaml).root(), type);
    }

    /**
     * Binds a detached tree using the complete requested type. For a reflective Type the caller must match the inferred return type.
     *
     * <pre>{@code
     * String host = gaml.fromYamlTree(new YamlScalar("localhost"), String.class);
     * }</pre>
     *
     * @param <T>  bound Java type
     * @param node source subtree, which remains unchanged
     * @param type complete declared Java type
     * @return the detached Java value, possibly null for a nullable type
     * @throws YamlBindingException if the node cannot be bound
     *
     * @since 1.0.0
     */
    public <T> @Nullable T fromYamlTree(YamlElement node, Class<T> type) {
        return fromYamlTree(node, (Type) type);
    }

    /**
     * Binds a detached tree using the complete requested type. For a reflective Type the caller must match the inferred return type.
     *
     * <pre>{@code
     * var node = YamlSequence.of(new YamlScalar("east"));
     * List<String> hosts = gaml.fromYamlTree(node, new TypeToken<List<String>>() {});
     * }</pre>
     *
     * @param <T>  bound Java type
     * @param node source subtree, which remains unchanged
     * @param type complete declared Java type
     * @return the detached Java value, possibly null for a nullable type
     * @throws YamlBindingException if the node cannot be bound
     *
     * @since 1.0.0
     */
    public <T> @Nullable T fromYamlTree(YamlElement node, TypeToken<T> type) {
        return fromYamlTree(node, type.getType());
    }

    /**
     * Binds a detached tree using the complete requested type. For a reflective Type the caller must match the inferred return type.
     *
     * <pre>{@code
     * var node = YamlSequence.of(new YamlScalar("east"));
     * Type type = TypeToken.getParameterized(List.class, String.class).getType();
     * List<String> hosts = gaml.fromYamlTree(node, type);
     * }</pre>
     *
     * @param <T>  bound Java type
     * @param node source subtree, which remains unchanged
     * @param type complete declared Java type
     * @return the detached Java value, possibly null for a nullable type
     * @throws YamlBindingException if the node cannot be bound
     *
     * @since 1.0.0
     */
    public <T> @Nullable T fromYamlTree(YamlElement node, Type type) {
        return new Operation("$", new IdentityHashMap<>()).deserialize(node.deepCopy(), type, "");
    }

    /**
     * Resolves an adapter by full type and caches successful resolution.
     *
     * <pre>{@code
     * TypeAdapter<String> adapter = gaml.getAdapter(String.class);
     * }</pre>
     *
     * @param <T>  bound Java type
     * @param type complete declared Java type
     * @return the shared adapter
     * @throws YamlBindingException if reflective binding is unavailable
     *
     * @since 1.0.0
     */
    public <T> TypeAdapter<T> getAdapter(Class<T> type) {
        return getAdapter(TypeToken.get(type));
    }

    /**
     * Resolves an adapter by full type and caches successful resolution.
     *
     * <pre>{@code
     * var type = new TypeToken<List<String>>() {};
     * TypeAdapter<List<String>> adapter = gaml.getAdapter(type);
     * }</pre>
     *
     * @param <T>  requested Java type
     * @param type complete declared Java type
     * @return the shared adapter
     * @throws YamlBindingException if reflective binding is unavailable
     *
     * @since 1.0.0
     */
    @SuppressWarnings("unchecked")
    public synchronized <T> TypeAdapter<T> getAdapter(TypeToken<T> type) {
        var cached = cache.get(type);
        if (cached != null) return (TypeAdapter<T>) cached;
        var pending = resolving.get(type);
        if (pending != null) return (Deferred<T>) pending;
        boolean outer = resolving.isEmpty();
        var placeholder = new Deferred<T>();
        resolving.put(type, placeholder);
        try {
            placeholder.target = lookup(type, 0);
            if (outer) resolving.forEach((k, v) -> cache.put(k, v.resolved()));
            return placeholder.resolved();
        } catch (RuntimeException | Error e) {
            boolean discard = false;
            for (var it = resolving.keySet().iterator(); it.hasNext(); ) {
                var key = it.next();
                discard |= key.equals(type);
                if (discard) it.remove();
            }
            throw e;
        } finally {
            if (outer) resolving.clear();
        }
    }

    /**
     * Resolves the next applicable adapter after the specified registered factory.
     *
     * <pre>{@code
     * // Inside a registered TypeAdapterFactory.create implementation:
     * TypeAdapter<T> next = gaml.getDelegateAdapter(this, type);
     * }</pre>
     *
     * @param <T>  bound Java type
     * @param skip registered factory to skip
     * @param type complete declared Java type
     * @return the delegated adapter
     * @throws IllegalArgumentException if the factory is unregistered
     *
     * @since 1.0.0
     */
    public <T> TypeAdapter<T> getDelegateAdapter(TypeAdapterFactory skip, TypeToken<T> type) {
        for (int i = 0; i < registrations.size(); i++)
            if (registrations.get(i).adapter() == skip) return lookup(type, i + 1);
        throw new IllegalArgumentException("Factory is not registered");
    }

    private <T> TypeAdapter<T> lookup(TypeToken<T> type, int start) {
        return lookup(type, start, false);
    }

    private static final TypeAdapter<Object> DEFAULT_NULL = new TypeAdapter<>() {
        public @Nullable Object read(YamlElement node, DeserializationContext context) {
            return null;
        }

        public YamlElement write(@Nullable Object value, SerializationContext context) {
            return new YamlNull();
        }
    };

    private synchronized <T> TypeAdapter<?> operationAdapter(TypeToken<T> type, boolean isNull) {
        if (!isNull) return getAdapter(type);
        var existing = cache.get(type);
        return existing != null ? existing : lookup(type, 0, true);
    }

    @SuppressWarnings("unchecked")
    private <T> TypeAdapter<T> lookup(TypeToken<T> type, int start, boolean isNull) {
        for (int i = start; i < registrations.size(); i++) {
            var r = registrations.get(i);
            if (r.priority() == 0 && !type.getType().equals(r.type()) ||
                    r.priority() == 1 && !((Class<?>) Objects.requireNonNull(r.type())).isAssignableFrom(type.getRawType())) continue;
            if (r.adapter() instanceof TypeAdapterFactory factory) {
                var result = factory.create(this, type);
                if (result != null) return result;
            } else if (r.adapter() instanceof TypeAdapter<?> adapter) return (TypeAdapter<T>) adapter;
            else {
                int next = i + 1;
                return new TypeAdapter<>() {
                    private volatile @Nullable TypeAdapter<T> delegate;

                    public boolean readsNull() {
                        return !(r.adapter() instanceof YamlDeserializer<?>) && delegate().readsNull();
                    }

                    public boolean writesNull() {
                        return !(r.adapter() instanceof YamlSerializer<?>) && delegate().writesNull();
                    }

                    private TypeAdapter<T> delegate() {
                        var d = delegate;
                        if (d == null) delegate = d = lookup(type, next, isNull);
                        return d;
                    }

                    public YamlElement write(@Nullable T value, SerializationContext context) {
                        return r.adapter() instanceof YamlSerializer<?> s ? ((YamlSerializer<T>) s).serialize(value, type.getType(), context)
                                : delegate().write(value, context);
                    }

                    public @Nullable T read(YamlElement node, DeserializationContext context) {
                        return r.adapter() instanceof YamlDeserializer<?> d ? ((YamlDeserializer<T>) d).deserialize(node, type.getType(), context)
                                : delegate().read(node, context);
                    }
                };
            }
        }
        if (isNull && !YamlElement.class.isAssignableFrom(type.getRawType())) return (TypeAdapter<T>) DEFAULT_NULL;
        return (TypeAdapter<T>) Builtins.create(this, type, settings.naming, settings.nulls, settings.strictUnknown, settings.coerce);
    }

    private static final class Deferred<T> implements TypeAdapter<T> {
        @Nullable TypeAdapter<T> target;

        TypeAdapter<T> resolved() {
            return Objects.requireNonNull(target, "Adapter resolution is incomplete");
        }

        public @Nullable T read(YamlElement n, DeserializationContext c) {
            return resolved().read(n, c);
        }

        public YamlElement write(@Nullable T v, SerializationContext c) {
            return resolved().write(v, c);
        }

        public boolean handlesNull() {
            return resolved().handlesNull();
        }

        public boolean readsNull() {
            return resolved().readsNull();
        }

        public boolean writesNull() {
            return resolved().writesNull();
        }
    }

    private static final class ReadFailure extends YamlBindingException {
        ReadFailure(Type type, String path, YamlElement node, RuntimeException failure) {
            super("Expected " + type.getTypeName() + " at " + path + ", found " + node.getClass().getSimpleName()
                            + (node.line() == 0 ? "" : " (" + node.line() + ":" + node.column() + ")")
                            + (failure instanceof YamlBindingException ? ". " + failure.getMessage() : ""),
                    failure instanceof YamlBindingException && failure.getCause() != null ? failure.getCause() : failure);
        }
    }

    private final class Operation implements BindingContext {
        private final String path;
        private final IdentityHashMap<Object, Boolean> active;

        Operation(String path, IdentityHashMap<Object, Boolean> active) {
            this.path = path;
            this.active = active;
        }

        public String path() {
            return path;
        }

        private Operation child(String child) {
            return child.isEmpty() ? this : at(child);
        }

        public Operation at(Object segment) {
            var next = segment instanceof Integer index ? path + "[" + index + "]"
                    : BindingContext.member(path, (String) segment);
            return new Operation(next, active);
        }

        public YamlElement serialize(@Nullable Object value, Type type, String name) {
            return serialize(value, type, name, null);
        }

        @SuppressWarnings("unchecked")
        public YamlElement serialize(@Nullable Object value, Type type, String name, @Nullable TypeAdapter<?> local) {
            var c = child(name);
            if (value != null && active.put(value, true) != null) throw new YamlBindingException("Cycle at " + c.path);
            try {
                var token = TypeToken.get(type);
                var raw = token.getRawType();
                if (raw.isPrimitive()) raw = java.lang.invoke.MethodType.methodType(raw).wrap().returnType();
                if (value != null && !raw.isInstance(value))
                    throw new YamlBindingException("Expected " + type + " at " + c.path + ", found " + value.getClass().getTypeName());
                var adapter = (TypeAdapter<Object>) (local == null ? operationAdapter(token, value == null) : local);
                if (value == null && !adapter.writesNull()) return new YamlNull();
                return Objects.requireNonNull(adapter.write(value, c), "Adapter returned null node");
            } catch (YamlBindingException e) {
                throw e;
            } catch (RuntimeException e) {
                throw new YamlBindingException("Cannot write " + type + " at " + c.path, e);
            } finally {
                if (value != null) active.remove(value);
            }
        }

        public <T> @Nullable T deserialize(YamlElement node, Type type, String name) {
            return deserialize(node, type, name, null);
        }

        @SuppressWarnings("unchecked")
        public <T> @Nullable T deserialize(YamlElement node, Type type, String name, @Nullable TypeAdapter<?> local) {
            var c = child(name);
            try {
                var token = TypeToken.get(type);
                var adapter = (TypeAdapter<T>) (local == null ? operationAdapter(token, node instanceof YamlNull) : local);
                if (node instanceof YamlNull && token.getRawType().isPrimitive())
                    throw new IllegalArgumentException("Null primitive");
                if (node instanceof YamlNull && !adapter.readsNull()) {
                    return null;
                }
                return adapter.read(node, c);
            } catch (ReadFailure e) {
                throw e;
            } catch (RuntimeException e) {
                throw new ReadFailure(type, c.path, node, e);
            }
        }
    }

    /**
     * Creates a reflective adapter with language-specific defaults and nullability.
     *
     * <pre>{@code
     * // Inside a factory that supplies constructor metadata for the requested type:
     * return gaml.constructorAdapter(type, binding);
     * }</pre>
     *
     * @param <T> bound value type
     * @param type complete requested type
     * @param binding constructor metadata for that type
     * @return reflective adapter using this instance's property binding settings
     * @since 1.0.0
     */
    public <T> TypeAdapter<T> constructorAdapter(TypeToken<T> type, ConstructorBinding<T> binding) {
        return Builtins.constructorAdapter(type, settings.naming, settings.nulls, settings.strictUnknown, binding);
    }
}

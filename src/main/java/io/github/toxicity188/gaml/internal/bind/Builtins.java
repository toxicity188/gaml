/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.internal.bind;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import io.github.toxicity188.gaml.*;
import io.github.toxicity188.gaml.adapter.*;
import io.github.toxicity188.gaml.reflect.TypeToken;
import io.github.toxicity188.gaml.tree.*;
import io.leangen.geantyref.GenericTypeReflector;

import java.lang.reflect.*;
import java.math.*;
import java.util.*;

/**
 * Built-in adapters resolve child types against exact declared supertypes.
 *
 * @since 1.0.0
 */
public final class Builtins {
    private Builtins() {
    }

    @SuppressWarnings("unchecked")
    public static <T> TypeAdapter<T> constructorAdapter(TypeToken<T> type, NamingPolicy naming, boolean nulls,
                                                        boolean strict, ConstructorBinding<T> binding) {
        return (TypeAdapter<T>) new ObjectAdapter(type.getType(), type.getRawType(), naming, nulls, strict, binding);
    }

    private interface Writer {
        YamlElement write(Object value, SerializationContext context);
    }

    private interface Reader {
        @Nullable Object read(YamlElement node, DeserializationContext context);
    }

    private static TypeAdapter<Object> adapter(Writer w, Reader r) {
        return new TypeAdapter<>() {
            public @NotNull YamlElement write(@Nullable Object v, @NotNull SerializationContext c) {
                return w.write(Objects.requireNonNull(v), c);
            }

            public @Nullable Object read(@NotNull YamlElement n, @NotNull DeserializationContext c) {
                return r.read(n, c);
            }
        };
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static TypeAdapter<?> create(Gaml gaml, TypeToken<?> token, NamingPolicy naming, boolean nulls, boolean strict, boolean coerce) {
        var type = token.getType();
        var raw = token.getRawType();
        if (type instanceof WildcardType w) {
            if (w.getLowerBounds().length != 0)
                throw new IllegalArgumentException("Lower bounded wildcard needs an adapter");
            return gaml.getAdapter(TypeToken.get(w.getUpperBounds()[0]));
        }
        if (YamlElement.class.isAssignableFrom(raw)) return new TypeAdapter<YamlElement>() {
            public boolean handlesNull() {
                return true;
            }

            public @NotNull YamlElement write(@Nullable YamlElement v, @NotNull SerializationContext c) {
                return v == null ? new YamlNull() : ((YamlElement) raw.cast(v)).deepCopy();
            }

            public YamlElement read(@NotNull YamlElement n, @NotNull DeserializationContext c) {
                return ((YamlElement) raw.cast(n)).deepCopy();
            }
        };
        if (raw == Object.class) return adapter((v, c) -> v.getClass() == Object.class ? new YamlMapping()
                : ((TypeAdapter) gaml.getAdapter(v.getClass())).write(v, c), (n, c) -> {
            if (n instanceof YamlScalar s) return s.value();
            if (n instanceof YamlMapping) return gaml.getAdapter(Map.class).read(n, c);
            return gaml.getAdapter(List.class).read(n, c);
        });
        if (raw.getSuperclass() != null && raw.getSuperclass().isEnum())
            return gaml.getAdapter(raw.getSuperclass());
        if (raw.isEnum() || raw.isPrimitive() || raw == Boolean.class || raw == String.class ||
                raw == Character.class || Number.class.isAssignableFrom(raw)) {
            return adapter((v, c) -> {
                if (v instanceof Boolean b) return new YamlScalar(b);
                if (v instanceof Number number) return new YamlScalar(number);
                if (v instanceof Enum<?> e) return new YamlScalar(e.name());
                return new YamlScalar(v.toString());
            }, (n, c) -> convert(((YamlScalar) n).value(), raw, coerce));
        }
        if (raw.isArray() || Collection.class.isAssignableFrom(raw)) {
            boolean array = raw.isArray();
            var component = array ? GenericTypeReflector.getArrayComponentType(type) : argument(type, Collection.class, 0);
            return adapter((v, c) -> {
                var result = new YamlSequence();
                if (array) for (int i = 0; i < Array.getLength(v); i++)
                    result.add(BindingContext.write(c, Array.get(v, i), component, i, null));
                else for (var child : (Collection<?>) v)
                    result.add(BindingContext.write(c, child, component, result.size(), null));
                return result;
            }, (n, c) -> {
                var list = (YamlSequence) n;
                Object result = array ? Array.newInstance(GenericTypeReflector.erase(component), list.size())
                        : container(raw, Set.class.isAssignableFrom(raw) ? LinkedHashSet.class : ArrayList.class);
                for (int i = 0; i < list.size(); i++) {
                    Object value = BindingContext.read(c, list.get(i), component, i, null);
                    if (array) Array.set(result, i, value);
                    else ((Collection) result).add(value);
                }
                return result;
            });
        }
        if (Map.class.isAssignableFrom(raw)) {
            var key = GenericTypeReflector.erase(argument(type, Map.class, 0));
            var value = argument(type, Map.class, 1);
            return adapter((v, c) -> {
                var result = new YamlMapping();
                for (var e : ((Map<?, ?>) v).entrySet()) {
                    var k = Objects.requireNonNull(e.getKey(), "Null map key");
                    if (key != Object.class) key.cast(k);
                    var name = keyName(k);
                    if (result.contains(name)) throw new IllegalArgumentException("Map key collision");
                    result.put(name, BindingContext.write(c, e.getValue(), value, name, null));
                }
                return result;
            }, (n, c) -> {
                var result = (Map) container(raw, LinkedHashMap.class);
                for (var e : (YamlMapping) n) {
                    var name = e.getKey();
                    var k = key == Object.class || key == String.class ? name : convert(name, key, true);
                    keyName(k);
                    if (result.containsKey(k)) throw new IllegalArgumentException("Map key collision");
                    result.put(k, BindingContext.read(c, e.getValue(), value, name, null));
                }
                return result;
            });
        }
        return new ObjectAdapter(type, raw, naming, nulls, strict, null);
    }

    private static String keyName(Object key) {
        if (key instanceof Enum<?> e) return e.name();
        if (key instanceof String || key instanceof Integer || key instanceof Long || key instanceof Short
                || key instanceof Byte || key instanceof BigInteger) return key.toString();
        throw new IllegalArgumentException("Unsupported map key type");
    }

    private static Type argument(Type type, Class<?> base, int index) {
        var exact = GenericTypeReflector.getExactSuperType(type, base);
        return exact instanceof ParameterizedType p ? p.getActualTypeArguments()[index] : Object.class;
    }

    private static Object container(Class<?> raw, Class<?> fallback) {
        try {
            var target = raw.isAssignableFrom(fallback) ? fallback : raw;
            var constructor = target.getDeclaredConstructor();
            if (!constructor.trySetAccessible()) throw new IllegalAccessException("Inaccessible constructor");
            return constructor.newInstance();
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Register an adapter for " + raw, e);
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static Object convert(Object value, Class<?> raw, boolean coerce) {
        if (raw.isInstance(value)) return value;
        if (raw == String.class && coerce) return value.toString();
        if (value instanceof String s) {
            if (raw.isEnum()) return Enum.valueOf((Class) raw, s);
            if ((raw == char.class || raw == Character.class) && s.length() == 1) return s.charAt(0);
            if (!coerce) throw new IllegalArgumentException("Expected matching scalar kind");
            if ((raw == Boolean.class || raw == boolean.class) && (s.equals("true") || s.equals("false")))
                return Boolean.valueOf(s);
            value = new BigDecimal(s);
        }
        if (raw == boolean.class && value instanceof Boolean) return value;
        if (value instanceof Number n) {
            var scalar = new YamlScalar(n);
            if (raw == BigDecimal.class) return scalar.asBigDecimal();
            if (raw == BigInteger.class) return scalar.asBigInteger();
            if (raw == byte.class || raw == Byte.class) return scalar.asBigDecimal().byteValueExact();
            if (raw == short.class || raw == Short.class) return scalar.asBigDecimal().shortValueExact();
            if (raw == int.class || raw == Integer.class) return scalar.asInt();
            if (raw == long.class || raw == Long.class) return scalar.asLong();
            var d = scalar.asBigDecimal();
            if ((raw == float.class || raw == Float.class) && Float.isFinite(d.floatValue())) return d.floatValue();
            if ((raw == double.class || raw == Double.class) && Double.isFinite(d.doubleValue()))
                return d.doubleValue();
        }
        throw new IllegalArgumentException("Incompatible scalar for " + raw.getTypeName());
    }
}

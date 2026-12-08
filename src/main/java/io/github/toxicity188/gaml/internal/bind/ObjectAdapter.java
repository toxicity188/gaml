/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.internal.bind;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import io.github.toxicity188.gaml.NamingPolicy;
import io.github.toxicity188.gaml.adapter.*;
import io.github.toxicity188.gaml.annotation.*;
import io.github.toxicity188.gaml.exception.YamlBindingException;
import io.github.toxicity188.gaml.tree.*;
import io.leangen.geantyref.GenericTypeReflector;

import java.lang.reflect.*;
import java.lang.annotation.Annotation;
import java.util.*;

/**
 * Per-type reflection plan. Invocation state is local to each operation.
 *
 * @since 1.0.0
 */
final class ObjectAdapter implements TypeAdapter<Object> {
    private record Property(Field field, @Nullable Method accessor, Type type, String name, List<String> aliases, int argument,
                            boolean nullable, boolean nonnull, @Nullable TypeAdapter<?> adapter, YamlComments comments) {
    }

    private final List<Property> properties = new ArrayList<>();
    private final Map<String, Property> inputs = new HashMap<>();
    private final Constructor<?> constructor;
    private final ConstructorBinding<?> binding;
    private final boolean nulls, strict;

    ObjectAdapter(Type type, Class<?> raw, NamingPolicy naming, boolean nulls, boolean strict, @Nullable ConstructorBinding<?> binding) {
        this.binding = binding;
        this.nulls = nulls;
        this.strict = strict;
        if (raw.isInterface() || Modifier.isAbstract(raw.getModifiers()) || raw.isMemberClass() && !Modifier.isStatic(raw.getModifiers()))
            throw invalid("Register an adapter for " + raw);
        var fields = new LinkedHashMap<String, Field>();
        for (var cls = raw; cls != null && cls != Object.class; cls = cls.getSuperclass()) {
            for (var f : cls.getDeclaredFields()) {
                int flags = f.getModifiers();
                if (Modifier.isStatic(flags) || Modifier.isTransient(flags) || f.isSynthetic() || (binding == null && f.isAnnotationPresent(YamlIgnore.class)))
                    continue;
                if (fields.putIfAbsent(f.getName(), f) != null) throw invalid("Hidden field " + f.getName());
            }
        }
        var accessors = new HashMap<String, Method>();
        var components = new HashMap<String, RecordComponent>();
        if (raw.isRecord())
            for (var component : raw.getRecordComponents()) components.put(component.getName(), component);
        var methods = raw.isRecord() ? Map.<String, Method>of() : annotatedMethods(raw);
        var wireNames = new HashMap<>(fields);
        for (var f : fields.values()) {
            var getter = annotatedGetter(methods, f);
            if (getter != null) accessors.put(f.getName(), getter);
            var name = annotation(getter == null ? List.of(f) : List.of(f, getter), SerializedName.class);
            if (name != null) wireNames.put(name.value(), f);
        }
        constructor = binding == null ? select(raw, fields, wireNames) : binding.constructor();
        if (constructor.getDeclaringClass() != raw) throw invalid("Constructor does not belong to " + raw);
        access(constructor);
        var parameters = constructor.getParameters();
        var arguments = GenericTypeReflector.getExactParameterTypes(constructor, type);
        var positions = new HashMap<Field, Integer>();
        for (int i = 0; i < parameters.length; i++) {
            var field = binding == null ? match(parameters[i], fields, wireNames) : fields.get(binding.parameterName(i));
            if (field == null || positions.put(field, i) != null)
                throw invalid("Constructor parameter has no unique readable property");
        }
        for (var f : fields.values()) {
            var metadata = new ArrayList<AnnotatedElement>();
            metadata.add(f);
            Method accessor = accessors.get(f.getName());
            Type propertyType = GenericTypeReflector.getExactFieldType(f, type);
            if (raw.isRecord()) {
                var component = components.get(f.getName());
                accessor = component.getAccessor();
                metadata.add(component);
            } else access(f);
            if (accessor != null) {
                metadata.add(accessor);
                access(accessor);
                var returned = GenericTypeReflector.getExactReturnType(accessor, type);
                if (!propertyType.equals(returned)) throw invalid("Accessor type differs for " + f.getName());
            }
            int pos = positions.getOrDefault(f, -1);
            if (pos >= 0) {
                metadata.add(parameters[pos]);
                if (!propertyType.equals(arguments[pos]) && (binding == null || !GenericTypeReflector.isSuperType(arguments[pos], propertyType)))
                    throw invalid("Constructor type differs for " + f.getName());
            }
            if (metadata.stream().anyMatch(m -> m.isAnnotationPresent(YamlIgnore.class))) {
                if (pos >= 0 && (binding == null || !binding.optional(pos))) throw invalid("Ignored constructor parameter " + f.getName());
                continue;
            }
            var serialized = annotation(metadata, SerializedName.class);
            var name = serialized == null ? naming.translate(f.getName()) : serialized.value();
            var aliases = serialized == null ? List.<String>of() : List.of(serialized.alternate());
            var adapter = annotation(metadata, YamlAdapter.class);
            var comment = annotation(metadata, YamlComment.class);
            boolean nullable = annotation(metadata, YamlNullable.class) != null;
            boolean nonnull = annotation(metadata, YamlNonNull.class) != null || f.getType().isPrimitive();
            if (binding != null) {
                var acceptsNull = binding.nullable(f.getName());
                nullable |= Boolean.TRUE.equals(acceptsNull);
                nonnull |= Boolean.FALSE.equals(acceptsNull);
            }
            if (nullable && nonnull) throw invalid("Conflicting nullability for " + name);
            var property = new Property(f, accessor, propertyType, name, aliases, pos, nullable, nonnull,
                    adapter == null ? null : local(adapter), comment == null ? YamlComments.EMPTY :
                    new YamlComments(Arrays.stream(comment.value()).map(s -> " " + s).toList(), List.of(), List.of()));
            properties.add(property);
            register(name, property);
            for (var alias : aliases) register(alias, property);
        }
    }

    private static Map<String, Method> annotatedMethods(Class<?> raw) {
        var methods = new HashMap<String, Method>();
        for (var cls = raw; cls != Object.class; cls = cls.getSuperclass()) {
            for (var method : cls.getDeclaredMethods()) {
                if (method.getParameterCount() == 0 && !method.isSynthetic() && !Modifier.isStatic(method.getModifiers())
                        && Arrays.stream(method.getDeclaredAnnotations()).anyMatch(a ->
                        a.annotationType().getPackageName().equals(SerializedName.class.getPackageName())))
                    methods.putIfAbsent(method.getName(), method);
            }
        }
        return methods;
    }

    private static @Nullable Method annotatedGetter(Map<String, Method> methods, Field field) {
        if (methods.isEmpty()) return null;
        var name = field.getName();
        var suffix = Character.toUpperCase(name.charAt(0)) + name.substring(1);
        var names = new ArrayList<>(List.of(name, "get" + suffix));
        if (field.getType() == boolean.class || field.getType() == Boolean.class) names.add("is" + suffix);
        Method selected = null;
        for (var candidate : names) {
            var method = methods.get(candidate);
            if (method == null) continue;
            if (selected != null) throw invalid("Multiple annotated accessors for " + field);
            selected = method;
        }
        return selected;
    }

    private static Constructor<?> select(Class<?> raw, Map<String, Field> fields, Map<String, Field> wireNames) {
        var all = Arrays.stream(raw.getDeclaredConstructors()).filter(c -> !c.isSynthetic()).toList();
        var annotated = all.stream().filter(c -> c.isAnnotationPresent(YamlConstructor.class)).toList();
        if (annotated.size() == 1) return annotated.get(0);
        if (!annotated.isEmpty()) throw invalid("Multiple annotated constructors for " + raw);
        try {
            if (raw.isRecord())
                return raw.getDeclaredConstructor(Arrays.stream(raw.getRecordComponents()).map(RecordComponent::getType).toArray(Class<?>[]::new));
            var named = all.stream().filter(c -> c.getParameterCount() > 0 && Arrays.stream(c.getParameters()).allMatch(p -> match(p, fields, wireNames) != null)).toList();
            if (named.size() == 1) return named.get(0);
            if (named.size() > 1) throw invalid("Ambiguous constructors for " + raw);
            return raw.getDeclaredConstructor();
        } catch (NoSuchMethodException e) {
            throw new YamlBindingException("Use -parameters, @SerializedName or a custom adapter for " + raw, e);
        }
    }

    private static @Nullable Field match(Parameter p, Map<String, Field> fields, Map<String, Field> wireNames) {
        if (p.isNamePresent() && fields.containsKey(p.getName())) return fields.get(p.getName());
        var name = p.getAnnotation(SerializedName.class);
        return name == null ? null : wireNames.get(name.value());
    }

    private static <A extends Annotation> @Nullable A annotation(List<AnnotatedElement> elements, Class<A> type) {
        A result = null;
        for (var element : elements) {
            var a = element.getAnnotation(type);
            if (a == null) continue;
            if (result != null && !result.equals(a)) throw invalid("Conflicting " + type.getSimpleName());
            result = a;
        }
        return result;
    }

    private static TypeAdapter<?> local(YamlAdapter annotation) {
        try {
            var c = annotation.value().getDeclaredConstructor();
            access(c);
            return c.newInstance();
        } catch (ReflectiveOperationException e) {
            throw new YamlBindingException("Cannot construct property adapter", e);
        }
    }

    private void register(String name, Property property) {
        if (inputs.putIfAbsent(name, property) != null) throw invalid("Conflicting input name " + name);
    }

    private static void access(AccessibleObject object) {
        if (!object.trySetAccessible())
            throw invalid("Open the declaring package or register an adapter for " + object);
    }

    private static YamlBindingException invalid(String message) {
        return new YamlBindingException(message);
    }

    public @NotNull YamlElement write(@Nullable Object value, @NotNull SerializationContext c) {
        var map = new YamlMapping();
        for (var p : properties) {
            try {
                var v = p.accessor == null ? p.field.get(value) : p.accessor.invoke(value);
                if (v == null && !nulls && (p.argument < 0 || (p.nullable && (binding == null || !binding.optional(p.argument))) || p.nonnull)) continue;
                map.put(p.name, BindingContext.write(c, v, p.type, p.name, p.adapter));
                map.keyComments(p.name, p.comments);
            } catch (ReflectiveOperationException e) {
                throw failure(c.path(), e);
            }
        }
        return map;
    }

    public Object read(@NotNull YamlElement node, @NotNull DeserializationContext c) {
        var map = (YamlMapping) node;
        var args = new Object[constructor.getParameterCount()];
        var present = new boolean[args.length];
        var values = new LinkedHashMap<Property, Object>();
        for (var e : map) {
            var p = inputs.get(e.getKey());
            if (p == null) {
                if (strict) throw invalid("Unknown property at " + BindingContext.member(c.path(), e.getKey()));
                continue;
            }
            if (values.containsKey(p)) throw invalid("Multiple names for " + BindingContext.member(c.path(), p.name));
            if (p.nonnull && e.getValue() instanceof YamlNull)
                throw invalid("Null property at " + BindingContext.member(c.path(), p.name));
            if (p.argument < 0 && Modifier.isFinal(p.field.getModifiers()))
                throw invalid("Cannot assign final field " + p.field);
            Object v = BindingContext.read(c, e.getValue(), p.type, e.getKey(), p.adapter);
            values.put(p, v);
            if (p.argument >= 0) {
                args[p.argument] = v;
                present[p.argument] = true;
            }
        }
        for (var p : properties)
            if (p.argument >= 0 && !p.nullable && !present[p.argument] && (binding == null || !binding.optional(p.argument)))
                throw invalid("Missing required property " + BindingContext.member(c.path(), p.name));
        try {
            var result = binding == null ? constructor.newInstance(args) : binding.construct(args, present);
            for (var entry : values.entrySet())
                if (entry.getKey().argument < 0) entry.getKey().field.set(result, entry.getValue());
            return result;
        } catch (ReflectiveOperationException e) {
            throw failure(c.path(), e);
        }
    }

    private static YamlBindingException failure(String path, ReflectiveOperationException e) {
        return new YamlBindingException("Property or constructor invocation failed at " + path,
                e instanceof InvocationTargetException target ? target.getTargetException() : e);
    }
}

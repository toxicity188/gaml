/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.kotlin

import io.github.toxicity188.gaml.Gaml
import io.github.toxicity188.gaml.adapter.*
import io.github.toxicity188.gaml.annotation.YamlConstructor
import io.github.toxicity188.gaml.exception.YamlBindingException
import io.github.toxicity188.gaml.reflect.TypeToken
import java.lang.reflect.Modifier
import kotlin.reflect.full.*
import kotlin.reflect.jvm.*

/**
 * Binds Kotlin classes using their primary constructor or a unique constructor marked with
 * `@YamlConstructor`. Omitted optional arguments use Kotlin defaults. Explicit YAML null
 * remains a supplied argument. Property conversion uses the core reflective adapter.
 *
 * Register with [kotlinSupport] when configuring a Java builder directly.
 */
class KotlinTypeAdapterFactory : TypeAdapterFactory {
    /**
     * Creates a constructor adapter for [type] using the settings of [gaml].
     * Returns null to continue adapter lookup for types outside this factory's scope.
     *
     * ```kotlin
     * val binder = GamlBuilder().registerTypeAdapterFactory(KotlinTypeAdapterFactory()).create()
     * val server = binder.fromYaml<Server>("host: localhost")
     * ```
     *
     * @throws YamlBindingException for unsupported constructor shapes or conflicting annotations
     */
    override fun <T> create(gaml: Gaml, type: TypeToken<T>): TypeAdapter<T>? {
        val raw = type.rawType
        if (!raw.isAnnotationPresent(Metadata::class.java) || raw.isEnum || raw.isInterface ||
            Modifier.isAbstract(raw.modifiers) || Collection::class.java.isAssignableFrom(raw) ||
            Map::class.java.isAssignableFrom(raw)) return null
        val klass = raw.kotlin
        if (klass.isInner || klass.isValue || klass.objectInstance != null)
            throw YamlBindingException("Register a custom adapter for ${raw.name}")
        val marked = klass.constructors.filter { it.hasAnnotation<YamlConstructor>() }
        if (marked.size > 1) throw YamlBindingException("Multiple annotated constructors for ${raw.name}")
        val constructor = marked.singleOrNull() ?: klass.primaryConstructor ?: return null
        val javaConstructor = constructor.javaConstructor ?: return null
        val parameters = constructor.parameters
        val properties = klass.memberProperties.associateBy { it.name }
        constructor.isAccessible = true
        return gaml.constructorAdapter(type, object : ConstructorBinding<T> {
            override fun constructor() = javaConstructor
            override fun parameterName(index: Int) = requireNotNull(parameters[index].name)
            override fun optional(index: Int) = parameters[index].isOptional
            override fun nullable(property: String): Boolean? {
                val propertyType = properties[property]?.returnType ?: return null
                if (!propertyType.isMarkedNullable && propertyType.classifier is kotlin.reflect.KTypeParameter) return null
                return propertyType.isMarkedNullable
            }

            @Suppress("UNCHECKED_CAST")
            override fun construct(arguments: Array<Any?>, present: BooleanArray): T =
                constructor.callBy(buildMap {
                    for ([index, parameter] in parameters.withIndex()) {
                        if (present[index] || !parameter.isOptional) put(parameter, arguments[index])
                    }
                }) as T
        })
    }
}

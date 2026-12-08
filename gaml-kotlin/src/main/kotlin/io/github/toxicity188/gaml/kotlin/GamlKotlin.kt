/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

@file:JvmName("GamlKotlin")

package io.github.toxicity188.gaml.kotlin

import io.github.toxicity188.gaml.*
import io.github.toxicity188.gaml.adapter.*
import io.github.toxicity188.gaml.config.*
import io.github.toxicity188.gaml.reflect.TypeToken
import io.github.toxicity188.gaml.tree.*
import java.io.IOException
import java.io.Reader
import java.nio.file.Path
import kotlin.reflect.javaType
import kotlin.reflect.typeOf

/**
 * Captures the JVM type of [T] for core overloads that accept a [TypeToken].
 * Generic arguments are retained.
 * Kotlin nullability inside generic arguments is erased.
 */
@OptIn(ExperimentalStdlibApi::class)
@Suppress("UNCHECKED_CAST")
inline fun <reified T> typeToken(): TypeToken<T> = TypeToken.get(typeOf<T>().javaType) as TypeToken<T>

/**
 * Parses [yaml] and binds its root to [T], including generic arguments.
 * A YAML null can produce a null result.
 */
inline fun <reified T> Gaml.fromYaml(yaml: String): T? = fromYaml(yaml, typeToken<T>())

/**
 * Reads one document from [yaml] and binds its root to [T].
 * The caller retains ownership of the reader.
 */
inline fun <reified T> Gaml.fromYaml(yaml: Reader): T? = fromYaml(yaml, typeToken<T>())

/**
 * Binds [node] to [T] through this binder's adapters.
 * The result is detached from the input tree.
 */
inline fun <reified T> Gaml.fromYamlTree(node: YamlElement): T? = fromYamlTree(node, typeToken<T>())

/**
 * Binds the configuration root to [T].
 * Mutating the returned value does not update the configuration.
 */
inline fun <reified T> YamlConfig.read(): T? = read(typeToken<T>())

/**
 * Binds the value at [path] to [T].
 * A missing path returns null.
 * Specify the type argument explicitly to select this extension over the node-returning Java member.
 */
inline fun <reified T> YamlConfig.get(path: String): T? = get(path, typeToken<T>())

/**
 * Binds the value at the segments of [path] to [T].
 * A missing path returns null.
 * Invalid traversal and conversion errors propagate.
 */
inline fun <reified T> YamlConfig.get(path: YamlPath): T? = get(path, typeToken<T>())

/**
 * Registers [KotlinTypeAdapterFactory] and returns this builder.
 * Exact type adapters retain precedence.
 */
fun GamlBuilder.kotlinSupport(): GamlBuilder = registerTypeAdapterFactory(KotlinTypeAdapterFactory())

/**
 * Creates a builder, enables Kotlin constructor binding, and applies [configure] before building a [Gaml] instance.
 */
fun gaml(configure: GamlBuilder.() -> Unit = {}): Gaml = GamlBuilder().kotlinSupport().apply(configure).create()

/**
 * Opens the configuration at [path] after applying [configure].
 * The receiver starts with a Kotlin-enabled binder, which the block can replace.
 * @throws IOException if loading or automatic persistence fails
 */
@Throws(IOException::class)
fun yamlConfig(path: Path, configure: YamlConfigBuilder.() -> Unit = {}): YamlConfig =
    YamlConfig.builder(path).gaml(gaml()).apply(configure).build()

/**
 * Returns a new mutable [YamlMapping] populated by [configure] in insertion order.
 * Entries follow the core tree ownership rules.
 */
fun yamlMapping(configure: YamlMapping.() -> Unit): YamlMapping = YamlMapping().apply(configure)

/**
 * Returns a new mutable [YamlSequence] containing the elements added by [configure], in order.
 */
fun yamlSequence(configure: YamlSequence.() -> Unit): YamlSequence = YamlSequence().apply(configure)

/**
 * Registers [adapter] for the exact JVM type of [T] and returns this builder.
 */
inline fun <reified T> GamlBuilder.registerTypeAdapter(adapter: TypeAdapter<T>): GamlBuilder =
    registerTypeAdapter(typeToken<T>(), adapter)

/**
 * Registers [serializer] for writes of the exact JVM type of [T].
 * Reads delegate to the next applicable adapter.
 */
inline fun <reified T> GamlBuilder.registerSerializer(serializer: YamlSerializer<T>): GamlBuilder =
    registerSerializer(typeToken<T>(), serializer)

/**
 * Registers [deserializer] for reads of the exact JVM type of [T].
 * Writes delegate to the next applicable adapter.
 */
inline fun <reified T> GamlBuilder.registerDeserializer(deserializer: YamlDeserializer<T>): GamlBuilder =
    registerDeserializer(typeToken<T>(), deserializer)

/**
 * Serializes [value] as [T] using the current operation's path and cycle tracking.
 * Supply [child] to identify the child in diagnostics.
 */
inline fun <reified T> SerializationContext.serialize(value: T, child: String = ""): YamlElement =
    serialize(value, typeToken<T>().type, child)

/**
 * Deserializes [node] as [T] using the current operation's adapters.
 * Supply [child] to identify the child in diagnostics.
 */
inline fun <reified T> DeserializationContext.deserialize(node: YamlElement, child: String = ""): T? =
    deserialize(node, typeToken<T>().type, child)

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
 *
 * ```kotlin
 * val type = typeToken<List<String>>()
 * ```
 */
@OptIn(ExperimentalStdlibApi::class)
@Suppress("UNCHECKED_CAST")
inline fun <reified T> typeToken(): TypeToken<T> = TypeToken.get(typeOf<T>().javaType) as TypeToken<T>

/**
 * Parses [yaml] and binds its root to [T], including generic arguments.
 * A YAML null can produce a null result.
 *
 * ```kotlin
 * val hosts = binder.fromYaml<List<String>>("[east, west]")
 * ```
 */
inline fun <reified T> Gaml.fromYaml(yaml: String): T? = fromYaml(yaml, typeToken<T>())

/**
 * Reads one document from [yaml] and binds its root to [T].
 * The caller retains ownership of the reader.
 *
 * ```kotlin
 * val hosts = "[east, west]".reader().use { binder.fromYaml<List<String>>(it) }
 * ```
 */
inline fun <reified T> Gaml.fromYaml(yaml: Reader): T? = fromYaml(yaml, typeToken<T>())

/**
 * Binds [node] to [T] through this binder's adapters.
 * The result is detached from the input tree.
 *
 * ```kotlin
 * val host = binder.fromYamlTree<String>(YamlScalar("localhost"))
 * ```
 */
inline fun <reified T> Gaml.fromYamlTree(node: YamlElement): T? = fromYamlTree(node, typeToken<T>())

/**
 * Binds the configuration root to [T].
 * Mutating the returned value does not update the configuration.
 *
 * ```kotlin
 * val settings = config.read<Settings>()
 * ```
 */
inline fun <reified T> YamlConfig.read(): T? = read(typeToken<T>())

/**
 * Binds the value at [path] to [T].
 * A missing path returns null.
 * Specify the type argument explicitly to select this extension over the node-returning Java member.
 *
 * ```kotlin
 * val server = config.get<Server>("server")
 * ```
 */
inline fun <reified T> YamlConfig.get(path: String): T? = get(path, typeToken<T>())

/**
 * Binds the value at the segments of [path] to [T].
 * A missing path returns null.
 * Invalid traversal and conversion errors propagate.
 *
 * ```kotlin
 * val allowed = config.get<Boolean>(YamlPath.of("permissions", "plugin.admin"))
 * ```
 */
inline fun <reified T> YamlConfig.get(path: YamlPath): T? = get(path, typeToken<T>())

/**
 * Registers [KotlinTypeAdapterFactory] and returns this builder.
 * Exact type adapters retain precedence.
 *
 * ```kotlin
 * val binder = GamlBuilder().kotlinSupport().create()
 * ```
 */
fun GamlBuilder.kotlinSupport(): GamlBuilder = registerTypeAdapterFactory(KotlinTypeAdapterFactory())

/**
 * Creates a builder, enables Kotlin constructor binding, and applies [configure] before building a [Gaml] instance.
 *
 * ```kotlin
 * val binder = gaml { failOnUnknownProperties() }
 * ```
 */
fun gaml(configure: GamlBuilder.() -> Unit = {}): Gaml = GamlBuilder().kotlinSupport().apply(configure).create()

/**
 * Opens the configuration at [path] after applying [configure].
 * The receiver starts with a Kotlin-enabled binder, which the block can replace.
 *
 * ```kotlin
 * val config = yamlConfig(path) { createIfMissing(true) }
 * ```
 *
 * @throws IOException if loading or automatic persistence fails
 */
@Throws(IOException::class)
fun yamlConfig(path: Path, configure: YamlConfigBuilder.() -> Unit = {}): YamlConfig =
    YamlConfig.builder(path).gaml(gaml()).apply(configure).build()

/**
 * Returns a new mutable [YamlMapping] populated by [configure] in insertion order.
 * Entries follow the core tree ownership rules.
 *
 * ```kotlin
 * yamlMapping { put("host", YamlScalar("localhost")) }
 * ```
 */
fun yamlMapping(configure: YamlMapping.() -> Unit): YamlMapping = YamlMapping().apply(configure)

/**
 * Returns a new mutable [YamlSequence] containing the elements added by [configure], in order.
 *
 * ```kotlin
 * yamlSequence { add(YamlScalar("east")) }
 * ```
 */
fun yamlSequence(configure: YamlSequence.() -> Unit): YamlSequence = YamlSequence().apply(configure)

/**
 * Registers [adapter] for the exact JVM type of [T] and returns this builder.
 *
 * ```kotlin
 * val binder = gaml { registerTypeAdapter<Host>(hostCodec) }
 * ```
 */
inline fun <reified T> GamlBuilder.registerTypeAdapter(adapter: TypeAdapter<T>): GamlBuilder =
    registerTypeAdapter(typeToken<T>(), adapter)

/**
 * Registers [serializer] for writes of the exact JVM type of [T].
 * Reads delegate to the next applicable adapter.
 *
 * ```kotlin
 * val binder = gaml { registerSerializer<Int> { port, _, _ -> YamlScalar("port-$port") } }
 * ```
 */
inline fun <reified T> GamlBuilder.registerSerializer(serializer: YamlSerializer<T>): GamlBuilder =
    registerSerializer(typeToken<T>(), serializer)

/**
 * Registers [deserializer] for reads of the exact JVM type of [T].
 * Writes delegate to the next applicable adapter.
 *
 * ```kotlin
 * val binder = gaml { registerDeserializer<Int> { node, _, _ -> node.asScalar().asInt() } }
 * ```
 */
inline fun <reified T> GamlBuilder.registerDeserializer(deserializer: YamlDeserializer<T>): GamlBuilder =
    registerDeserializer(typeToken<T>(), deserializer)

/**
 * Serializes [value] as [T] using the current operation's path and cycle tracking.
 * Supply [child] to identify the child in diagnostics.
 *
 * ```kotlin
 * val hostNode = context.serialize("localhost", "host")
 * ```
 */
inline fun <reified T> SerializationContext.serialize(value: T, child: String = ""): YamlElement =
    serialize(value, typeToken<T>().type, child)

/**
 * Deserializes [node] as [T] using the current operation's adapters.
 * Supply [child] to identify the child in diagnostics.
 *
 * ```kotlin
 * val host = context.deserialize<String>(hostNode, "host")
 * ```
 */
inline fun <reified T> DeserializationContext.deserialize(node: YamlElement, child: String = ""): T? =
    deserialize(node, typeToken<T>().type, child)

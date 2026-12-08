# Kotlin/JVM

Use Java 17 and add the Kotlin artifact at the same version as core.

```kotlin
dependencies {
    implementation("io.github.toxicity188.gaml:gaml-kotlin:1.0.1")
}
```

Import `io.github.toxicity188.gaml.kotlin.*`. The module depends on core, Kotlin stdlib and kotlin-reflect. Core alone needs neither Kotlin dependency.

```kotlin
data class Server(val host: String, val port: Int = 8080)
val binder = gaml { }
val servers = binder.fromYaml<List<Server>>("[{host: localhost}]")
val config = yamlConfig(path) { autoUpdate(true) }
val server = config.get<Server>("server")
```

Both builders enable Kotlin constructor support before applying the receiver block. An explicit type argument selects typed config access. Plain `config.get("server")` selects the Java member returning a live node. Typed reads return nullable detached values. Use `typeToken<T>()` with core overloads that take an explicit type. `read<T>()` binds the config root.

`yamlMapping { put("servers", yamlSequence { add(YamlScalar("localhost")) }) }` builds ordinary core nodes. Register exact types with `registerTypeAdapter<T>`, `registerSerializer<T>` or `registerDeserializer<T>`. Within callbacks use `context.serialize<T>(value, child)` or `context.deserialize<T>(node, child)` to preserve operation paths and cycle checks.

Constructor binding calls the primary constructor (or a unique annotated constructor) with Kotlin reflection. Missing optional arguments use Kotlin defaults. Explicit null is distinct from omission. A missing nullable parameter without a default receives null. Property metadata uses JVM fields, getter methods and constructor parameters. Use explicit annotation targets such as `@param:SerializedName` or `@get:SerializedName`. Body properties use the core field binding rules.

Java callers can use `GamlKotlin.kotlinSupport(new GamlBuilder()).create()` and ordinary class or TypeToken overloads. Inner classes, singleton objects, value classes and automatic sealed-subtype selection require custom adapters. JVM type tokens retain generic arguments but erase Kotlin nullability inside collections and generic substitutions.

## Generated API reference

Run `./gradlew :gaml-kotlin:dokkaGeneratePublicationHtml` and open
`gaml-kotlin/build/dokka/html/index.html` for the public Kotlin API.
Run `./gradlew :gaml-kotlin:dokkaJavadocJar` to build the same HTML, navigation and
assets into `gaml-kotlin/build/libs/gaml-kotlin-<version>-javadoc.jar`.
Maven Publish attaches this archive to the Kotlin publication with classifier `javadoc`.
Both tasks run locally without publishing.

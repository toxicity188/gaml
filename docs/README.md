# gaml API guide

Start with the task you need to perform. All examples target Java 17 and the public packages under `io.github.toxicity188.gaml`.

| Task | Guide |
|---|---|
| Use Kotlin extensions, DSLs and constructor defaults | [Kotlin/JVM](kotlin.md) |
| Parse YAML, access typed nodes and scalars, edit comments, and copy nodes | [Documents and trees](tree.md) |
| Bind values, collections and generic records, configure names and nulls | [Java binding](binding.md) |
| Supply a scalar codec, override one property, delegate from a factory | [Custom adapters](adapters.md) |
| Load a file, address literal keys and indices, read and replace values | [Configuration access](config.md) |
| Reconcile defaults, interpret changes, upgrade versions and rename keys | [Updates and migrations](updates.md) |
| Save, reload, back up files and handle failures | [Persistence and errors](persistence.md) |

For a complete upgrade from a user file to a typed object and back to disk, see the [executable README example](../README.md#example). For exact overloads, annotations and checked exceptions, run `./gradlew javadoc` and open `build/docs/javadoc/index.html`.

## Running the examples

Each Java block is an independent method body. Use a method declared with `throws Exception`, enable assertions with `java -ea`, and put the default gaml JAR on the classpath. For examples using `dir`, supply a fresh, existing temporary directory. The shared setup is:

```java
Gaml gaml = new Gaml();
Path dir = Files.createTempDirectory("gaml-example");
```

Import the gaml root package and the subpackages used in the example: `tree`, `reflect`, `annotation`, `adapter`, `config`, `config.update` and `exception`. Standard-library examples use `java.util.*`, `java.io.*`, `java.nio.file.*` and `java.nio.charset.StandardCharsets`. All file contents are UTF-8. Temp files and directories belong to the calling application.

Use a shared `Gaml` for binding when its registered adapters are thread-safe. Use `new GamlBuilder()` to register adapters or change binding options. A builder snapshots its settings on `create()`. Documents, live tree nodes and configs are mutable and require external synchronization when shared.

## Distribution

The default `io.github.toxicity188.gaml:gaml` artifact embeds SnakeYAML Engine under `io.github.toxicity188.gaml.internal.snakeyaml` and GeAnTyRef under `io.github.toxicity188.gaml.internal.geantyref`. Both packages are private implementation details. The POM and Gradle Module Metadata omit the bundled libraries. Their upstream license files are in `META-INF/licenses/` inside the binary.

For the Kotlin API reference, run `./gradlew :gaml-kotlin:dokkaGeneratePublicationHtml`.
The Kotlin publication includes these pages in its `javadoc` classifier. See the
[Kotlin guide](kotlin.md#generated-api-reference) for the local HTML and archive paths.

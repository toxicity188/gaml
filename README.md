# gaml

Kotlin/JVM users can add the optional [gaml-kotlin module](docs/kotlin.md) for typed extensions and constructor defaults.

See the [API usage guide](docs/README.md) for feature-by-feature examples, failure cases, and ownership contracts.

gaml binds Java 17 values and manages configuration files on the same mutable, comment-aware YAML 1.2 tree. The single Gradle Java library uses SnakeYAML Engine for parsing and emission and GeAnTyRef for generic reflection.

The gaml JAR bundles SnakeYAML Engine 3.2 and GeAnTyRef 2.0.1 in private packages. Add only gaml to the runtime classpath. Public type signatures use Java and gaml types. JetBrains annotations 26.1.0 describe API nullability at compile time. Runtime property nullability for binding uses gaml's declaration annotations.

## Example

The following method upgrades an existing user file from version 1, reads nested generic records using a custom scalar adapter, changes one subtree, and saves it. The caller supplies a writable directory. Run the example through `./gradlew test --tests '*ReadmeTest'`.

```java
record Host(String name) {}
record Server(Host host, int port) {}
record Settings(Map<String, List<Server>> servers) {}

static Settings example(Path directory) throws IOException {
    var gaml = new GamlBuilder()
            .registerSerializer(Host.class, (host, type, context) -> new YamlScalar(host.name()))
            .registerDeserializer(Host.class, (node, type, context) -> new Host(node.asScalar().asString()))
            .create();
    var path = directory.resolve("config.yml");
    Files.writeString(path, "version: 1\nlegacy: [{host: example.org, port: 9090}]\n");
    var template = "version: 2\nservers: {primary: []}\n";
    try (var defaults = new ByteArrayInputStream(template.getBytes(StandardCharsets.UTF_8))) {
        var config = YamlConfig.builder(path).gaml(gaml).defaults(defaults)
                .versionPath("version").migration(1, 2, c -> c.move("legacy", "servers.primary"))
                .autoUpdate(true).autoSave(true).backup(true).build();
        var settings = config.read(Settings.class);
        config.set("servers.primary[0]", new Server(new Host("localhost"), 8080));
        config.save();
        return settings;
    }
}
```

## Binding

`new Gaml()` uses default binding settings. `GamlBuilder.create()` snapshots registrations and options. Share a `Gaml` across threads when its custom adapters are thread-safe. Use `newBuilder()` to fork its configuration. A `TypeToken` identifies the complete generic type.

```java
var gaml = new Gaml();
var type = new TypeToken<List<Server>>() {};
var servers = gaml.fromYaml(yaml, type);
YamlElement tree = gaml.toYamlTree(servers, type);
var detached = gaml.fromYamlTree(tree, type);
String output = gaml.toYaml(detached, type);
```

An explicit type selects its adapter. Untyped writes and declared Object values use runtime types. Untyped reads produce ordered maps, lists, exact numbers, strings, booleans and null. Raw collections use Object semantics. Map keys support strings, integral values and enum names. Fractional integral values, overflow, non-finite numbers, unresolved variables and lower-bounded wildcard reads fail. Use a concrete upper bound or an exact adapter for wildcard reads. The parameterized type factory does not accept nonstatic members requiring an owner.

Register exact adapters, hierarchy adapters, factories, serializers or deserializers on the builder. A property-level `@YamlAdapter` takes priority, followed by exact type, hierarchy, factory, built-ins and reflection. The most recent registration wins within each category. A one-direction registration delegates the opposite direction. Factories can call `getDelegateAdapter(this, type)`. Contexts belong to one operation. Pass child values through the context to preserve path and cycle tracking. Binding errors use paths such as `$.servers[0].port` and `$.permissions["plugin.admin"]`.

Constructor selection uses `@YamlConstructor`, the record canonical constructor, a unique matching named constructor, then a no-argument constructor. Compile ordinary classes with `-parameters` or supply `@SerializedName`. Records use their accessors. Static, transient, synthetic and ignored fields are excluded. Final fields must be constructor-bound for reading. Open inaccessible JPMS packages or register an adapter.

By default, missing constructor arguments fail, explicit null is allowed for reference parameters, and missing writable fields retain initializers. Use runtime `@YamlNullable` for optional parameters and `@YamlNonNull` to reject explicit null. A null reference property is written by default when its constructor parameter requires presence and accepts explicit null. Use `serializeNulls()` to include other null object properties. Null collection entries and map values are retained. Unknown properties are ignored unless `failOnUnknownProperties()` is enabled. Scalar coercion is opt-in through `coerceScalars()`.

## Tree and paths

`parse` returns a document with a live root. `emit` accepts documents or elements. Caller-owned readers and writers stay open. Missing mapping keys return Java null. An explicit YAML null is a fresh `YamlNull`. Containers reject Java null, cycles and shared parents. Remove a child to reparent it, or call `deepCopy()`. Container views and iterators reflect changes and reject structural mutation.

Comments contain text after the hash, including any space. A newline marker represents a blank line. Key comments belong to mapping entries. The parser retains node source coordinates when available. Single-document input is limited to 3,000,000 UTF-16 units, depth 100, 50 collection aliases, and 100,000 expanded nodes including keys. Unsupported tags, complex keys, merge keys, duplicate normalized keys and cyclic aliases fail. Acyclic aliases expand into independent nodes. Comments and source styles are presentation metadata. Emission may normalize whitespace, quoting, key style and anchors.

Use `YamlPath.parse("servers[0].host")` for indices. Backslash escapes a dot, bracket or backslash. Empty text denotes the root. Use `YamlPath.of("")` for an empty literal key or `YamlPath.of("permissions", "plugin.admin")` for a key containing a dot. Typed lookups return null for missing paths. Primitive getters require a present value. A fallback applies only to a missing path. Out-of-range indices and traversal through scalars fail. Setting a path can create mapping ancestors. Sparse sequences and root removal are rejected. Replacing a subtree discards its previous descendants and node comments.

## Configuration and persistence

Defaults are consumed synchronously and snapshotted. The caller retains stream ownership. A missing file requires defaults or `createIfMissing(true)`. A malformed existing file fails. Automatic update, saving and backups are opt-in. Explicit `update()` operates in memory. `save()` writes UTF-8 to a sibling temporary file, optionally copies the previous file to a unique sibling ending in `.bak`, and requires atomic replacement. The target directory must exist. Reload publishes a candidate only after parsing, updating and any automatic save succeed. Held live references can then refer to the old document. Synchronize mutable config access externally.

Unversioned updates reconcile on each call. A version path requires a nonnegative 32-bit integer in defaults. A missing user version starts at zero. Equal versions skip reconciliation and downgrades fail. Migrations run in ascending order on a detached candidate. Missing migration steps are skipped. Callback exceptions preserve the previous document. Restrict callbacks to document mutation, since external side effects cannot be rolled back.

The default policy adds missing values, keeps user scalars, explicit nulls, sequences and unknown keys, warns on mismatches, replaces matching comments, and puts default keys first. Customize `UpdatePolicy` to change missing, unknown, comment, mismatch, null and ordering behavior or ignore whole paths. A repeated unchanged update produces an empty change list. External writers and crash durability are outside the persistence contract.

## Build

Run `./gradlew clean test check build javadoc` (on Windows, use `gradlew.bat`). Java compilation targets release 17. Shadow builds the default binary at `build/libs/gaml-<version>.jar`.

## Releases

The Maven coordinates are `io.github.toxicity188.gaml:gaml`. Set
`project_version` in `gradle.properties` and publish a GitHub Release with
the same tag, for example `1.0.0`. The release workflow builds and tests the
tag before publishing signed shaded binary, sources, and Javadoc JARs to Maven
Central and GitHub Packages.

Configure `MAVEN_CENTRAL_USERNAME`, `MAVEN_CENTRAL_PASSWORD`, `SIGNING_KEY`
(an ASCII-armored PGP private key), and `SIGNING_PASSWORD` as GitHub Actions
secrets. The Maven Central account needs access to the
`io.github.toxicity188.gaml` namespace or its verified parent namespace.
GitHub Packages uses the workflow's `GITHUB_TOKEN`.

## License

gaml is licensed under the [MIT License](LICENSE.md). The binary carries the upstream Apache 2.0 license files for [SnakeYAML Engine](licenses/snakeyaml-engine-LICENSE.txt) and [GeAnTyRef](licenses/geantyref-LICENSE.txt) under `META-INF/licenses/`.

Generate the Kotlin API reference with `./gradlew :gaml-kotlin:dokkaGeneratePublicationHtml`.
The Kotlin artifact ships Dokka HTML in its `javadoc` classifier. See the [Kotlin guide](docs/kotlin.md#generated-api-reference).

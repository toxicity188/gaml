# gaml

gaml is a JVM library for YAML 1.2 data binding and configuration management. Both APIs use the same mutable tree, which preserves comments when you edit a configuration.

## Java version

Requires Java 17 or newer.

## Dependencies

Use these Gradle Kotlin DSL coordinates when version 1.0.1 is available on Maven Central.

```kotlin
repositories {
    mavenCentral()
}

dependencies {
    implementation("io.github.toxicity188.gaml:gaml:1.0.1")
    // Kotlin/JVM projects can use the following dependency, which includes core:
    // implementation("io.github.toxicity188.gaml:gaml-kotlin:1.0.1")
}
```

## Modules

- `gaml` provides Java binding, the YAML tree, and configuration management.
- `gaml-kotlin` adds typed Kotlin extensions, tree builders, and support for Kotlin constructor defaults. See the [Kotlin/JVM guide](docs/kotlin.md).

## Features

- **Data binding.** Read and write Java records, classes, collections, and nested generic types using `TypeToken`. Customize conversion with adapters. See [Java binding](docs/binding.md) and [custom adapters](docs/adapters.md).
- **Comment-aware YAML tree.** Parse, inspect, edit, and emit YAML while preserving supported comments. See [documents and trees](docs/tree.md).
- **Configuration access.** Read typed values, address literal keys and sequence indices, and replace individual subtrees. See [configuration access](docs/config.md).
- **Updates and persistence.** Merge defaults, migrate versioned files, and save with atomic replacement and optional backups. See [updates and migrations](docs/updates.md) and [persistence](docs/persistence.md).

## Example

This example upgrades a version 1 configuration, binds nested records with a custom scalar adapter, then updates one subtree and saves the file. Supply an existing writable directory.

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

Use a `TypeToken` to retain the element type when binding a generic collection.

```java
var gaml = new Gaml();
var type = new TypeToken<List<Server>>() {};
var servers = gaml.fromYaml(yaml, type);
YamlElement tree = gaml.toYamlTree(servers, type);
var detached = gaml.fromYamlTree(tree, type);
String output = gaml.toYaml(detached, type);
```

The [API guide](docs/README.md) lists more examples by task.

## License

gaml is licensed under the [MIT License](LICENSE.md).

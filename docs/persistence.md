# Persistence and errors

| Operation | Memory and disk effects |
|---|---|
| `build()` | Loads a mapping or initializes from defaults or explicit creation. With automatic saving disabled a newly created config exists only in memory. |
| `set`, `remove`, `update()` | Change memory. Call `save()` to persist an explicit edit or update. |
| `reload()` | Reads and validates a candidate, applies configured automatic updates, and publishes the candidate after any required automatic save succeeds. Reacquire live nodes after success. Unsaved edits may be replaced. |
| `save()` | Emits UTF-8 to a sibling temporary file, optionally backs up the existing target, and requests atomic replacement. The directory must already exist. |

## Back up a file before replacement

```java
var file = dir.resolve("settings.yml");
Files.writeString(file, "port: 8080\n");
var config = YamlConfig.builder(file).backup(true).build();
config.set("port", 9090);
assert Files.readString(file).contains("8080");
config.save();
assert Files.readString(file).contains("9090");
try (var siblings = Files.list(dir)) {
    var backup = siblings.filter(p -> p.getFileName().toString().endsWith(".bak"))
            .findFirst().orElseThrow();
    assert Files.readString(backup).contains("8080");
}
```

Backups have unique sibling names and contain the previous file. Automatic reconciliation that produces no changes avoids an automatic rewrite. A failed replacement may leave a successfully created backup. The writer cleans up its temporary file. A filesystem without atomic replacement support raises an I/O failure. External concurrent writers and crash durability are outside the persistence contract.

## Recover from a malformed external edit

```java
var file = dir.resolve("reload.yml");
Files.writeString(file, "port: 8080\n");
var config = YamlConfig.builder(file).build();
var original = config.root();
Files.writeString(file, "[");
try {
    config.reload();
    throw new AssertionError("malformed YAML accepted");
} catch (YamlParseException expected) {
    assert config.root() == original && config.getInt("port") == 8080;
    assert Files.readString(file).equals("[");
}
```

The application can continue serving its previous in-memory config. Correct the external file before retrying reload. A failed migration also leaves the published root and version untouched. A callback that sends messages or writes other files is responsible for those external effects.

## Pick the exception boundary

| Failure | Exception | Example response |
|---|---|---|
| Invalid or unsupported YAML input | `YamlParseException` | Report the input location when available. Keep the last valid config. |
| Type mismatch, invalid alias selection, construction failure | `YamlBindingException` | Inspect the diagnostic path, expected type and cause. A constructor validation exception remains available as a cause. |
| Invalid configuration root, version, migration or reconciliation conflict | `ConfigUpdateException` | Report the affected path or migration edge and correct the source. |
| Missing file, read, backup or replacement failure | `IOException` or subclass | Handle the filesystem error at build, reload or save. |
| Malformed path, illegal node ownership, invalid migration registration | `IllegalArgumentException` | Correct the path, attachment or registration before retrying. |
| Invalid sequence index | `IndexOutOfBoundsException` | Check the sequence length before access. |

The three gaml-specific exception types extend `GamlException`. Filesystem failures retain checked I/O semantics. Do not dump a whole configuration to report a failed field. The [configuration examples](config.md) show how to distinguish a missing setting from an invalid present value.

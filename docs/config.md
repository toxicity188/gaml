# Configuration access

Start with `YamlConfig.builder(Path)`. Supply a `Gaml` instance when the config needs your binding settings. A config requires one mapping document.

| Starting condition | Result of build |
|---|---|
| Valid existing file | Loads its contents. Optional automatic reconciliation runs against supplied defaults. |
| Missing file with defaults | Initializes an independently owned copy of the template. |
| Missing file without defaults | Fails unless `createIfMissing(true)` enables an empty mapping. |
| Existing malformed YAML or non-mapping root | Fails. The existing file remains the source of the error. |

`defaults(InputStream)` reads the UTF-8 template synchronously. The caller closes the stream and may close it before `build()`. Config retains a defaults snapshot for reloads. A null defaults stream indicates a missing resource and fails.

## Load, bind, replace and save

```java
record Server(String host, int port) {}
var path = dir.resolve("app.yml");
var builder = YamlConfig.builder(path).gaml(gaml);
try (var in = new ByteArrayInputStream(
        "server: {host: localhost, port: 8080}\n".getBytes(StandardCharsets.UTF_8))) {
    builder.defaults(in);
}
var config = builder.build();
assert !Files.exists(path);
var old = config.get("server", Server.class);
config.set("server", new Server(old.host(), 9090));
assert old.port() == 8080;
assert config.getInt("server.port") == 9090;
config.save();
assert Files.exists(path);
```

`root()` and untyped `get(path)` return live nodes. `read(Class/TypeToken)` binds the entire root. Typed `get(path, Class/TypeToken)` binds one subtree and returns a detached result. For example, use `config.get("hosts", new TypeToken<List<String>>() {})` for a list. `set` replaces the whole subtree, including its previous unknown fields and node comments. `set(path, null)` stores an explicit null. Typed operations share the [binding rules](binding.md) for null properties. Binding error paths start at the root of the bound value, which may be a subtree selected by `get`. `remove(path)` detaches and returns the previous node, or null for a missing mapping key.

## Address keys and indices

```java
var config = YamlConfig.builder(dir.resolve("paths.yml")).createIfMissing(true).build();
var permission = YamlPath.of("permissions", "plugin.admin");
config.set(permission, true);
assert config.getBoolean("permissions.plugin\\.admin");
config.set(YamlPath.of(""), "literal empty key");
assert config.get(YamlPath.of(""), String.class).equals("literal empty key");
config.set("servers", List.of("east", "west"));
assert config.get(YamlPath.of("servers").index(1), String.class).equals("west");
assert YamlPath.parse("servers[1]").startsWith(YamlPath.of("servers"));
assert config.get(YamlPath.parse("")) == config.root();
```

| Path | Meaning |
|---|---|
| `servers[0].host` | First sequence element, then its mapping key. |
| `YamlPath.of("a.b").child("c")` | Two literal keys. The first includes a dot. |
| `YamlPath.of("")` | One empty literal key. |
| `YamlPath.of()` or `YamlPath.parse("")` | Root. Replacement requires a mapping. Removing the root fails. |

Backslash escapes a dot, either bracket or another backslash in parsed text. Java string literals require an additional level of escaping. Paths are immutable. Malformed syntax or a negative index fails. An out-of-range index fails on read or write. Setting a path creates missing mapping ancestors. It cannot cross a scalar or create a sparse sequence.

## Distinguish missing, null and malformed values

```java
var config = YamlConfig.builder(dir.resolve("values.yml")).createIfMissing(true).build();
config.set("message", null);
assert config.contains("message") && config.get("message") instanceof YamlNull;
assert config.getString("message", "hello") == null;
assert config.getString("absent", "hello").equals("hello");
config.set("port", "wrong");
try {
    config.getInt("port", 8080);
    throw new AssertionError("malformed value used fallback");
} catch (YamlBindingException expected) {
    // Report the invalid setting to the caller.
}
```

Use `getString`, `getInt`, `getLong`, `getDouble` or `getBoolean` for scalar reads. Primitive getters without a fallback require a present value. Fallback overloads exist for `get(String, Class, fallback)`, `getString` and `getInt`. They apply only to missing paths. Use [updates](updates.md) for defaults reconciliation and [persistence](persistence.md) for disk write boundaries.

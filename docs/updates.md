# Updates and migrations

Use `config.update()` for explicit, in-memory reconciliation against the saved defaults snapshot. Use `autoUpdate(true)` to reconcile on build and reload. `autoSave(true)` persists automatic creation and changed automatic updates. An explicit `update()` still needs `save()` to persist it.

## Add missing defaults while preserving user values

```java
var file = dir.resolve("service.yml");
Files.writeString(file, "port: 9090\nlegacy: true\nworkers: [east]\n");
var template = "port: 8080\nworkers: [west]\ntimeout: 30\n";
try (var in = new ByteArrayInputStream(template.getBytes(StandardCharsets.UTF_8))) {
    var config = YamlConfig.builder(file).defaults(in).build();
    var result = config.update();
    assert result.changed() && result.previousVersion().isEmpty();
    assert result.changes().stream().anyMatch(c -> c.type() == ConfigChange.Type.ADDED
            && c.path().equals(YamlPath.of("timeout")));
    assert config.getInt("port") == 9090 && config.getBoolean("legacy");
    assert config.getString("workers[0]").equals("east");
    assert !config.update().changed();
    assert !Files.readString(file).contains("timeout");
    config.save();
}
```

## Choose a reconciliation policy

Pass an immutable `UpdatePolicy` to `updatePolicy(policy)`. The constructor arguments below follow declaration order.

| Option | Default | Alternatives and effect |
|---|---|---|
| Missing | ADD | IGNORE leaves absent keys missing. ADD deep-copies defaults. |
| Unknown | KEEP | REMOVE drops user keys absent from defaults outside protected paths. |
| Comments | REPLACE | KEEP retains user comments. MERGE combines unique lines deterministically. REPLACE also clears stale comments. |
| Mismatch | KEEP | KEEP preserves the value and reports a warning. REPLACE takes the default subtree. FAIL aborts the update. |
| Nulls | KEEP | USE_DEFAULT replaces an explicit user null with a non-null default. |
| Order | DEFAULTS_FIRST | PRESERVE_USER retains existing order. Default order puts known keys first, then unknown keys in user order. |
| Ignored paths | Empty set | Protects complete user-owned subtrees. A version path cannot be inside an ignored subtree. |

```java
var policy = new UpdatePolicy(
        UpdatePolicy.Missing.ADD, UpdatePolicy.Unknown.KEEP, UpdatePolicy.Comments.MERGE,
        UpdatePolicy.Mismatch.FAIL, UpdatePolicy.Nulls.KEEP, UpdatePolicy.Order.PRESERVE_USER,
        Set.of(YamlPath.of("plugins")));
var file = dir.resolve("policy.yml");
Files.writeString(file, "plugins: {private: 1}\nport: [8080]\n");
try (var in = new ByteArrayInputStream("plugins: {}\nport: 8080".getBytes(StandardCharsets.UTF_8))) {
    var config = YamlConfig.builder(file).defaults(in).updatePolicy(policy).build();
    var original = config.root();
    try {
        config.update();
        throw new AssertionError("expected a mismatched port");
    } catch (ConfigUpdateException expected) {
        assert config.root() == original && config.getInt("plugins.private") == 1;
    }
}
```

Missing values are handled first, then explicit nulls, then kind mismatches. Matching mappings merge recursively. Matching scalar values and whole user sequences are retained. Comments and ordering follow their policies. Sequence elements are never reconciled by index. Read `warnings()` even when `changed()` is false. A preserved mismatch can produce a warning without a change.

## Upgrade a versioned config

```java
var file = dir.resolve("versions.yml");
Files.writeString(file, "version: 1\n# user note\nport: 9090\n");
var template = "version: 3\nserver: {port: 8080}\n";
try (var in = new ByteArrayInputStream(template.getBytes(StandardCharsets.UTF_8))) {
    var config = YamlConfig.builder(file).defaults(in).versionPath("version")
            .migration(1, 2, ctx -> {
                if (ctx.contains("port")) ctx.move("port", "server.port");
            }).build();
    var result = config.update();
    assert result.previousVersion().getAsInt() == 1;
    assert result.currentVersion().getAsInt() == 3;
    assert config.getInt("server.port") == 9090 && !config.contains("port");
    assert result.changes().stream().anyMatch(c -> c.type() == ConfigChange.Type.MOVED
            && c.destination().equals(YamlPath.parse("server.port")));
    assert !config.update().changed();
}
```

Defaults must provide a nonnegative 32-bit integer at the protected version path. A missing user version counts as zero. Equal versions skip automatic changes. A newer user version or malformed version fails. Without a version path, each update reconciles.

Register each edge once with `to == from + 1`. Registered edges run in ascending order within the required range. Absent edges are no-ops, as in the jump from 2 to 3 above. `MigrationContext` exposes `fromVersion()`, `toVersion()`, `contains`, detached `get`, `set`, `remove` and `move`. A move transfers the value and key comments; later comment reconciliation may replace matching comments. An occupied destination, a move into the source subtree or a write that would affect the protected version fails. Keep callback side effects inside the candidate document so failure can discard the work.

`UpdateResult` carries optional previous/current versions and immutable change and warning lists. Change types are ADDED, REMOVED, REPLACED, MOVED, COMMENT_UPDATED and REORDERED. Each change has a path; MOVED also provides its destination. Each warning has a path and message. For direct tree reconciliation, `ConfigUpdater.reconcile(candidate, defaults, policy, version, migrations)` expects an exclusively owned, detached candidate; discard that candidate on failure. Use `YamlConfig.update()` to manage this transaction for a live config.

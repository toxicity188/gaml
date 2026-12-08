# Documents and trees

Use `gaml.parse(String)` or `parse(Reader)` to obtain a `YamlDocument`. Its live `root()` can be a mapping, sequence, scalar or explicit null. Empty input binds to a null document. A configuration file requires a mapping root. `emit(document)` and `emit(element)` serialize presentation metadata as well as values.

## Inspect and edit without binding

```java
var document = gaml.parse("labels: ['true', '001']\nport: null\n");
var root = (YamlMapping) document.root();
var labels = (YamlSequence) root.get("labels");
assert ((YamlScalar) labels.get(0)).value().equals("true");
assert root.get("port") instanceof YamlNull;
assert root.get("missing") == null;

var live = root.entries();
root.put("enabled", new YamlScalar(true));
assert live.containsKey("enabled");
labels.set(1, new YamlScalar("002"));
labels.add(new YamlScalar("ready"));
var copy = document.deepCopy();
root.remove("labels");
assert ((YamlMapping) copy.root()).contains("labels");
```

| Node | Operations and contract |
|---|---|
| `YamlMapping` | String keys, insertion order. `put` returns the detached previous node or Java null. `get`, `contains`, `remove`, `size`, `entries` and iteration operate on the current mapping. |
| `YamlSequence` | Zero-based `get`, `set`, `remove`, plus `add`, `contains`, `size`, `elements` and iteration. An invalid index throws `IndexOutOfBoundsException`. |
| `YamlScalar` | Immutable payload from `value()`: String, Boolean, BigInteger or BigDecimal. Use a quoted string to retain an ambiguous spelling. |
| `YamlNull` | A mutable node representing explicit YAML null. Insert `new YamlNull()` for this value. Java null is invalid in a container. |

Container views are structurally unmodifiable and live. Their child nodes remain editable. A node may belong to only one container. Remove it before moving it, or use `deepCopy()` for an independent child. Inserting an ancestor or an already attached child throws `IllegalArgumentException`.

## Write and recover comments

```java
var root = new YamlMapping();
root.put("port", new YamlScalar(8080));
root.keyComments("port", new YamlComments(List.of(" HTTP listener"), List.of(), List.of()));
root.get("port").comments(new YamlComments(List.of(), List.of(" local"), List.of()));
var text = gaml.emit(root);
assert text.contains("# HTTP listener") && text.contains("# local");
var restored = (YamlMapping) gaml.parse(text).root();
assert restored.keyComments("port").before().equals(List.of(" HTTP listener"));
assert restored.get("port").comments().inline().equals(List.of(" local"));
```

`YamlComments(before, inline, after)` snapshots all three lists. Text starts immediately after the hash. A single newline string represents a blank line. Replace node comments through `comments(value)` and mapping-key comments through `keyComments(key, value)` on an existing key. Document header and footer metadata live on the root. `line()` and `column()` return one-based source positions, or zero when unknown. `style()` records presentation style. Emission can normalize whitespace, quoting and key style.

## Input acceptance

The codec accepts one YAML 1.2 Core document with scalar keys representable by the mapping model. Ordinary acyclic aliases expand into independent nodes. Duplicate normalized keys, merge keys, complex keys, unsupported tags, recursive aliases and non-finite numbers raise `YamlParseException`. Limits are 3,000,000 UTF-16 units, depth 100, 50 collection aliases and 100,000 expanded nodes including keys.

```java
try {
    gaml.parse("port: 8080\nport: 9090");
    throw new AssertionError("duplicate key accepted");
} catch (YamlParseException expected) {
    // Reject this document before using any configuration values.
}
```

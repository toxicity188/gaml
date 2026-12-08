# Java binding

| Entry point | Choose it when |
|---|---|
| `fromYaml(String/Reader, type)`, `toYaml(value[, type])` | Reading or producing YAML text. Writer overloads write to caller-owned writers. Binding leaves caller-owned readers and writers open. |
| `toYamlTree(value[, type])`, `fromYamlTree(node, type)` | Editing, inspecting or binding an existing subtree. The resulting tree or Java value is detached. |
| `new Gaml()` | Using the same default settings as `new GamlBuilder().create()`. |
| `newBuilder()` | Deriving a configuration from a reusable `Gaml`. Call `create()` to apply changes to a new instance. |

Use `Class<T>` for concrete classes and `TypeToken<T>` for parameterized types. A reflective `Type` overload requires the caller to match the inferred result type. Explicit types select the adapter. Writes without an explicit type use the runtime class.

## Nested containers and runtime type arguments

```java
record Endpoint(String host, int port) {}
var type = new TypeToken<Map<String, List<Endpoint>>>() {};
var routes = gaml.fromYaml("public: [{host: localhost, port: 8080}]", type);
assert routes.get("public").get(0).port() == 8080;
assert gaml.fromYamlTree(gaml.toYamlTree(routes, type), type).equals(routes);

var runtimeType = TypeToken.getParameterized(List.class, Endpoint.class);
assert runtimeType.equals(new TypeToken<List<Endpoint>>() {});
assert runtimeType.getRawType() == List.class;
```

Inherited type arguments, generic constructor parameters and generic arrays are resolved against the full requested type. Upper-bounded wildcards use their upper bound. Unresolved variables cannot identify a type token. Lower-bounded wildcards require an explicit adapter for typed reads. The simple parameterized factory validates bounds and arity and excludes non-static members that need an owner.

| Java target | YAML shape and conversion |
|---|---|
| String, char, boolean, numeric primitives/wrappers, BigInteger, BigDecimal, enum | Scalar. A char needs one character. Enum names are case-sensitive. Numeric overflow and fractional-to-integral conversion fail. |
| Arrays, List, Collection, Set | Sequence. Lists retain order and duplicates. Sets retain the first occurrence. Concrete container targets need supported construction. |
| Map | Mapping. String, integral and enum keys use reversible text representations. Null keys, unsupported key types and collisions fail. |
| Object or raw collection elements | Ordered maps, lists, scalar values and Java null. Use a token for typed elements. |
| Tree variant | Detached node of the requested kind, including explicit tree null. |

```java
assert gaml.fromYaml("[2, 2, 5]", new TypeToken<Set<Integer>>() {})
        .equals(new LinkedHashSet<>(List.of(2, 5)));
assert Arrays.equals(gaml.fromYaml("[2, 5]", int[].class), new int[]{2, 5});
assert gaml.fromYaml("{'12': ready}", new TypeToken<Map<Integer, String>>() {}).get(12).equals("ready");
assert gaml.newBuilder().coerceScalars().create().fromYaml("'12'", int.class) == 12;
```

## Property names, constructor selection and validation

```java
record Listener(@SerializedName(value = "listen-port", alternate = {"port"}) int port,
                @YamlNullable String description) {
    Listener {
        if (port < 1) throw new IllegalArgumentException("port must be positive");
    }
}
var listener = gaml.fromYaml("port: 8080", Listener.class);
assert listener.description() == null;
var output = gaml.toYamlTree(listener).asMapping();
assert output.contains("listen-port") && !output.contains("port");
try {
    gaml.fromYaml("port: 0", Listener.class);
    throw new AssertionError("invalid listener accepted");
} catch (YamlBindingException expected) {
    assert expected.getCause() instanceof IllegalArgumentException;
}
```

Binding uses one `@YamlConstructor`, otherwise the canonical record constructor, a unique matching named constructor, or a no-arg constructor plus writable fields. Compile ordinary constructor-bound classes with `-parameters` or annotate parameters with explicit names. Record accessors and constructors run. Constructor-bound fields are never rewritten. Ambiguous constructors, inaccessible members or a required write to a final field fail.

| Annotation or setting | Effect |
|---|---|
| `@SerializedName` | Primary name writes. Primary or one alternate reads. Conflicting names or two aliases for the same input property fail. |
| `namingPolicy(...)` | Select IDENTITY, LOWER_CASE_WITH_DASHES or LOWER_CASE_WITH_UNDERSCORES. An explicit name wins. |
| `@YamlIgnore`, `@YamlComment` | Exclude a member, or emit block comments on its mapping key. Static, transient and synthetic fields are excluded. |
| `@YamlAdapter` | Use the specified adapter for this property. See [custom adapters](adapters.md). |
| `failOnUnknownProperties()` | Reject extra input properties. By default they are ignored on object reads. |

## Missing, explicit null and omitted output

| Target | Missing input | Explicit YAML null |
|---|---|---|
| Ordinary reference constructor parameter | Fails | Java null |
| `@YamlNullable` constructor parameter | Java null | Java null |
| Primitive or `@YamlNonNull` constructor parameter | Fails | Fails |
| Writable field on no-arg object | Keeps its initializer | Assigns null to a nullable reference; primitive/non-null fails |

By default, a null object property is written when its constructor parameter requires presence and accepts explicit null. The binding omits other null object properties unless `serializeNulls()` is enabled. Map values, sequence entries and explicit tree nodes preserve null.

```java
record Label(String text) {}
var original = new Label(null);
var yaml = gaml.toYaml(original);
assert gaml.parse(yaml).root().asMapping().get("text").isNull();
assert original.equals(gaml.fromYaml(yaml, Label.class));
```

## Error paths

Binding diagnostics use `$` for the operation root and paths such as `$.server.port`, `$.servers[0].port` and `$.permissions["plugin.admin"]`. Keys with special characters, empty keys and numeric keys use quoted brackets. Sequence indices use unquoted brackets.

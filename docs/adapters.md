# Custom adapters

Register adapters on `GamlBuilder` before calling `create()`. Share only thread-safe adapters across threads. An adapter receives a context for the current operation. Use its child conversion methods when a nested value needs another adapter.

## Encode a domain value as a scalar

```java
record Host(String name) {}
class HostCodec implements TypeAdapter<Host> {
    public YamlElement write(Host host, SerializationContext context) {
        return new YamlScalar(host.name());
    }
    public Host read(YamlElement node, DeserializationContext context) {
        if (node instanceof YamlScalar scalar && scalar.value() instanceof String name)
            return new Host(name);
        throw new YamlBindingException("Expected host name at " + context.path());
    }
}
var custom = gaml.newBuilder().registerTypeAdapter(Host.class, new HostCodec()).create();
assert custom.fromYaml("localhost", Host.class).equals(new Host("localhost"));
assert custom.toYaml(new Host("localhost")).trim().equals("localhost");
```

`write` must return a real node. Java null normally becomes `YamlNull` without calling `write`. Reading an explicit null normally produces Java null for a reference. Override `handlesNull()` for both directions, or `readsNull()` and `writesNull()` separately. Primitive reads reject explicit null.

## Override one property

```java
class Upper implements TypeAdapter<String> {
    public YamlElement write(String value, SerializationContext context) {
        return new YamlScalar(value.toUpperCase(Locale.ROOT));
    }
    public String read(YamlElement node, DeserializationContext context) {
        return (String) ((YamlScalar) node).value();
    }
}
record Entry(@YamlAdapter(Upper.class) String code, String label) {}
var tree = (YamlMapping) gaml.toYamlTree(new Entry("eu", "west"));
assert ((YamlScalar) tree.get("code")).value().equals("EU");
assert ((YamlScalar) tree.get("label")).value().equals("west");
```

The annotation takes an adapter class with an accessible no-argument constructor. Use exact registration for a whole type, including a parameterized `TypeToken<T>`. The typed `registerTypeAdapter(Class<T>, TypeAdapter<T>)` and `registerTypeAdapter(TypeToken<T>, TypeAdapter<T>)` overloads match the adapter to the target at compile time. The legacy `Object` overloads remain available, so a call with a mismatched adapter type can still resolve to a legacy overload. Use `registerTypeHierarchyAdapter(base, adapter)` for a base type and its subtypes.

## Change one direction

```java
var custom = gaml.newBuilder()
        .registerSerializer(Integer.class, (value, type, ctx) -> new YamlScalar("port-" + value))
        .create();
assert custom.toYaml(8080).trim().equals("port-8080");
assert custom.fromYaml("42", Integer.class) == 42;
```

A `YamlSerializer<T>` customizes writing. A `YamlDeserializer<T>` customizes reading. The other direction delegates to the next applicable adapter. Use `registerSerializer` and `registerDeserializer` with a class or type token to register a lambda directly. To round-trip a new wire format, register both directions.

```java
var type = new TypeToken<List<String>>() {};
var custom = gaml.newBuilder()
        .registerDeserializer(type, (node, declaredType, ctx) -> List.of(node.asScalar().asString()))
        .create();
assert custom.fromYaml("ready", type).equals(List.of("ready"));
assert custom.toYamlTree(List.of("ready"), type).isSequence();
```

## Wrap an existing adapter in a factory

```java
var calls = new java.util.concurrent.atomic.AtomicInteger();
var factory = new TypeAdapterFactory() {
    public <T> TypeAdapter<T> create(Gaml owner, TypeToken<T> type) {
        if (type.getRawType() != String.class) return null;
        var next = owner.getDelegateAdapter(this, type);
        return new TypeAdapter<T>() {
            public YamlElement write(T value, SerializationContext ctx) {
                calls.incrementAndGet();
                return next.write(value, ctx);
            }
            public T read(YamlElement node, DeserializationContext ctx) {
                return next.read(node, ctx);
            }
        };
    }
};
var custom = gaml.newBuilder().registerTypeAdapterFactory(factory).create();
assert custom.toYaml("hello").trim().equals("hello");
assert calls.get() == 1;
```

Selection order is property override, exact type, hierarchy, user factory, built-in, then reflection. Within a category the last applicable registration wins. A factory returns Java null to decline. `getDelegateAdapter(this, type)` starts after the registered factory. `getAdapter(type)` starts from the beginning and exposes the shared adapter.

For a nested field, call `ctx.serialize(value, declaredType, "field")` or `ctx.deserialize(node, declaredType, "field")` to preserve the diagnostic path and operation-local tracking. Pass a literal child key, including any dots. An empty child name keeps the current path. Recursive types are supported. A cyclic Java object graph fails on write. The same configured adapters apply to typed configuration reads and writes when supplied through `YamlConfig.builder(path).gaml(custom)`.

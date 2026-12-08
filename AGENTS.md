# AGENTS.md — gaml

## 1. Mission and scope

Build `gaml`, a standalone JVM YAML library with Gson-like data binding and BoostedYAML-like configuration management. Both features must operate on the same comment-aware YAML tree. Do not implement one feature by serializing and reparsing the other.

This document defines the target architecture and behavioral contracts, not a claim that these APIs already exist. Inspect the repository, existing build, nested AGENTS.md files, public contracts and tests before modifying anything. Preserve existing user changes and report conflicts with this specification rather than silently breaking compatibility.

References (design inspiration, not source code to copy):
- https://github.com/google/gson
- https://github.com/dejvokep/boosted-yaml
- https://github.com/leangen/geantyref
- https://github.com/snakeyaml/snakeyaml-engine

## 2. Build and engineering conventions

- Java 17 minimum for a new project; Java library, Gradle Kotlin DSL, Gradle Wrapper, Maven Central, JUnit Jupiter. Preserve an existing compatible toolchain and package namespace. If absent, use `io.github.toxicity188.gaml` provisionally; do not publish under unconfirmed coordinates.
- Start with one Java module (`gaml`). The optional `gaml-kotlin` module supplies Kotlin/JVM extensions and constructor support; do not require Kotlin or kotlin-reflect in core.
- Use SnakeYAML Engine for YAML 1.2 parsing/emission and GeAnTyRef for generic reflection. Pin verified stable versions compatible with the target JDK. No snapshots, dynamic versions, Gson or BoostedYAML runtime dependency. Follow existing annotation conventions; otherwise choose one documented nullability scheme.
- Declare bundled libraries in Gradle's `embedded` configuration. Shadow relocates SnakeYAML Engine to `io.github.toxicity188.gaml.internal.snakeyaml` and GeAnTyRef to `io.github.toxicity188.gaml.internal.geantyref`. Keep the shaded JAR as the default binary, preserve upstream license notices, leave minimization disabled, and keep bundled dependencies out of the published POM and Gradle Module Metadata.
- Public APIs must not expose SnakeYAML or GeAnTyRef classes. Use standard Java types and gaml-owned abstractions. Do not copy third-party implementations; respect licenses.
- Use records for simple value aggregates, sealed interfaces where the variant set is intentionally closed, `var` for clear local types, final state where appropriate. Prefer small cohesive classes over speculative abstraction. Document nullability, ownership, mutability, exceptions and thread-safety in English Javadoc. Use English identifiers and error messages.
- Trace actual call paths before changes. Reuse existing utilities. Do not catch and silently discard errors; retain causes. Never add Unsafe, arbitrary class loading from YAML, or reflective writes to final fields. Do not alter unrelated files, commit, push, or publish without authorization.

## 3. Package layout

The following tree is relative to the existing base package (or the provisional namespace above). Types are target responsibilities; avoid empty placeholders and unnecessary public classes.

```text
<base package>
├── Gaml.java
├── GamlBuilder.java
├── tree/
│   ├── YamlElement.java
│   ├── YamlMapping.java
│   ├── YamlSequence.java
│   ├── YamlScalar.java
│   ├── YamlNull.java
│   ├── YamlComments.java
│   └── YamlDocument.java
├── config/
│   ├── YamlConfig.java
│   ├── YamlConfigBuilder.java
│   ├── YamlPath.java
│   └── update/
│       ├── ConfigUpdater.java
│       ├── UpdatePolicy.java
│       ├── UpdateResult.java
│       ├── ConfigChange.java
│       ├── UpdateWarning.java
│       ├── ConfigMigration.java
│       └── MigrationContext.java
├── annotation/
│   ├── SerializedName.java
│   ├── YamlConstructor.java
│   ├── YamlIgnore.java
│   ├── YamlComment.java
│   └── YamlAdapter.java
├── reflect/TypeToken.java
├── adapter/
│   ├── TypeAdapter.java
│   ├── TypeAdapterFactory.java
│   ├── YamlSerializer.java
│   ├── YamlDeserializer.java
│   ├── SerializationContext.java
│   └── DeserializationContext.java
├── exception/
│   ├── GamlException.java
│   ├── YamlParseException.java
│   ├── YamlBindingException.java
│   └── ConfigUpdateException.java
└── internal/
    ├── yaml/       # SnakeYAML node bridge, parser, emitter
    ├── reflect/    # GeAnTyRef integration, property and constructor plans
    ├── bind/       # adapter registry, built-in and reflective adapters
    └── config/     # merge engine, file persistence
```

Dependencies flow from public facades to tree and internal implementations. The tree must not depend on config or binding. Config may call Gaml for typed access. Only the YAML bridge knows SnakeYAML nodes. Only reflection/binding internals and the private implementation of TypeToken know GeAnTyRef. Avoid public implementation classes when package-private is sufficient.

## 4. YAML tree and codec

- `YamlElement` variants: mapping, sequence, scalar, explicit null. `YamlDocument` owns root and document-level comments/metadata. Binding accepts any root; config requires a mapping root. Reject multiple documents and unsupported tags or complex mapping keys rather than silently losing information.
- Mapping uses insertion-ordered string keys; sequence uses ordered elements. Missing lookup returns Java null; explicit YAML null is `YamlNull`. Reject Java null in tree mutation. `YamlNull` is not a global mutable singleton. Scalars distinguish string, boolean, integer, decimal and supported special float values; use exact numeric representations where required and reject unsupported/non-finite values explicitly if not implemented.
- Mutable mapping/sequence with `get`, `put`/`add`, `remove`, `contains`, `size`, iteration, `deepCopy`. Exposed views are structurally unmodifiable, live views, not immutable snapshots; prevent mutation through entries/iterators. Returned child nodes are live. Copies independently preserve comments and metadata. Define insertion ownership: reject cycles and shared parents or copy on insertion; document and test the chosen rule. Never allow a mutable node to leak between defaults and user config.
- `YamlComments` stores before/inline/after comment lines with defensive copies. Support documented comment mutation/replacement on elements. Preserve mapping key/entry comments separately where needed, as well as document comments, blank lines and scalar/collection style where supported. Do not promise byte-identical round trips or original anchor identity.
- Use SnakeYAML Engine compose/serialize (node-level or equivalent verified APIs) with comment processing enabled, not plain Map load/dump for comment-preserving paths. Test actual comment attachment and emission against the pinned version. Preserve meaningful quoting (e.g. string `true`, `null`, `001`) on output. Keep source locations where available.
- YAML 1.2 Core Schema, single document, safe tag allowlist, duplicate key rejection (including collisions after normalization), bounded document length, depth, alias expansion and total expanded nodes. Reject cyclic aliases and object graphs; allow ordinary acyclic repeated references without treating them as cycles. Reject unsupported merge keys/tags explicitly; document limitations. Empty document policy: treat as explicit null for binding and reject as invalid config unless a documented explicit initialization policy applies. Invalid existing files are never silently reset.

## 5. Public data-binding API

`Gaml` is reusable and immutable in configuration after construction. `GamlBuilder` builds independent snapshots. Provide at least:

```java
var gaml = new Gaml();
String yaml = gaml.toYaml(value);
String typedYaml = gaml.toYaml(value, type);
var data = gaml.fromYaml(yaml, ServerConfig.class);
var list = gaml.fromYaml(yaml, new TypeToken<List<ServerConfig>>() {});
var tree = gaml.toYamlTree(value);
var restored = gaml.fromYamlTree(tree, ServerConfig.class);
```

Provide String, Reader/Writer, Class<T>, TypeToken<T> and Type overloads where applicable; prefer typed tokens for type safety. Untyped `Type` overloads must document unchecked inference. Caller-owned Reader/Writer/stream are not closed by binding; internally opened resources are closed. `newBuilder()` copies settings and registrations, not mutable caches. Provide explicit parse/emit operations for raw YAML trees and documents using the same bridge. `fromYamlTree` does not mutate input; binding results are detached. Use no string round-trip between tree and object.

## 6. Generic reflection — mandatory GeAnTyRef integration

Use `io.leangen.geantyref:geantyref`. Upstream README documents 2.0.0; master pom inspected during design was 2.0.2-SNAPSHOT (compiler release 9). Confirm a published stable version and its actual API before pinning; do not infer the latest release from master. Sources:
- https://github.com/leangen/geantyref/blob/master/README.md
- https://github.com/leangen/geantyref/blob/master/src/main/java/io/leangen/geantyref/GenericTypeReflector.java
- https://github.com/leangen/geantyref/blob/master/src/main/java/io/leangen/geantyref/TypeToken.java
- https://github.com/leangen/geantyref/blob/master/src/main/java/io/leangen/geantyref/TypeFactory.java

Use these APIs rather than reimplementing generic substitution:

| Task | API |
|---|---|
| Raw type | `GenericTypeReflector.erase(Type)` |
| Inherited field | `getExactFieldType(Field, Type)` |
| Constructor parameters | `getExactParameterTypes(Executable, Type)` |
| Record accessor | `getExactReturnType(Method, Type)` |
| Collection/Map type arguments | `getExactSuperType(Type, Class<?>)` / `getTypeParameter(...)` |
| Array component | `getArrayComponentType(Type)` |
| Exact variable resolution | `resolveExactType(Type, Type)` |
| Dynamic parameterized types | `TypeFactory.parameterizedClass(Class<?>, Type...)` |
| Annotated types if needed | AnnotatedType overloads, `toCanonical`, structural `equals`/`hashCode` |

Keep a gaml-owned `reflect.TypeToken<T>` with anonymous-subclass capture, `getType()`, `getRawType()`, `get(Class<T>)`, `get(Type)`, `getParameterized(Class<?>, Type...)`, structural equality/hashCode. Implement capture through a verified GeAnTyRef supertype lookup or composition; do not expose it as a public superclass or assume its own TypeToken has `getParameterized`. Do not implement a second generic substitution engine. Validate type arity and bounds; document that non-static member types requiring an owner are unsupported by the simple factory.

Resolve against the full requested type, never only the erased class. E.g. `Container<List<String>>` must resolve constructor T to `List<String>`; `Child extends Parent<Integer>` resolves inherited T to Integer. Derive collection arguments from the exact Collection/Map supertype, not necessarily from the concrete class's own parameter list. Support nested types, generic arrays, inherited bindings and upper-bounded wildcards with a concrete usable bound; reject unresolved type variables and lower-bounded wildcards for typed deserialization unless an explicit adapter handles them. Raw collections may use documented Object semantics, not silently claim typed guarantees. Reject generic-method captures such as `new TypeToken<T>() {}` when T is unresolved.

Cache adapters and reflection plans by full structural Type; if type-use annotations affect adapter behavior, include normalized annotation metadata in the key. Do not rely on identity or Type.toString. Declaration-level annotations are property metadata, not global adapter state. GeAnTyRef resolves types only: constructor selection, nullability semantics and value conversion remain gaml responsibilities.

## 7. Object binding contracts

Constructor selection (after custom adapters): exactly one `@YamlConstructor`; otherwise record canonical constructor; otherwise unambiguous constructor with resolvable parameter names and corresponding readable properties; otherwise no-arg plus writable fields. If candidates are ambiguous, require explicit annotation. Never select by largest arity or guess by field order. Exclude synthetic constructors. For ordinary Java constructor binding use `-parameters` or explicit names; validate correspondence between serialization properties and constructor arguments. Record accessor and canonical constructor must actually be invoked. Do not overwrite constructor-bound fields afterwards. Do not write final fields. Unsupported interfaces, abstract classes, non-static inner classes, inaccessible JPMS members require a custom adapter; include actionable errors. Preserve invocation target cause.

- `@SerializedName(value, alternate)` supports field, parameter, record component and accessor. Primary name writes, aliases read only. Validate conflicts in merged property metadata and across properties; reject input with multiple aliases for the same property. Match record annotations without double-counting compiler propagation.
- Naming policy: identity, lower-case-with-dashes, lower-case-with-underscores; explicit name wins. Exclude static, transient, synthetic and `@YamlIgnore` members. Do not silently omit required constructor args. `@YamlComment` emits before-comments from an object; it does not imply existing document comments survive replacement.
- Missing required constructor parameter fails; explicitly nullable missing parameter receives null. Unannotated reference parameters are required to be present but accept explicit null unless non-null is declared. Primitive/non-null explicit null fails. Missing no-arg writable field retains initializer. Unknown object properties ignored by default; configurable failure. Strict type conversion by default; optional explicit coercion. Reject fractional-to-integral conversion, overflow, invalid enum names and unsupported scalar kinds. Never conflate missing with null.
- Write null object properties by default when the corresponding constructor parameter requires presence and accepts explicit null. Omit other null object properties unless `serializeNulls()` is enabled. Preserve null sequence entries, map values and explicit tree nodes. `toYaml(null)` emits a YAML null document.
- Built-ins: String, char, boolean, primitive/wrapper numbers, BigInteger, BigDecimal, enum, primitive/object arrays, Collection/List, Set, Map, Object and tree variants. Object uses ordered maps, lists, scalar values and null. Default mutable implementations: ArrayList, LinkedHashSet, LinkedHashMap. Sets remove duplicates in encounter order. Concrete collection classes need supported construction and correct element types; fail rather than returning a nonassignable class.
- Mapping keys are strings in the tree. Typed Map supports String, integral and Enum keys via explicit reversible codecs; reject null, complex keys and collisions after conversion. Do not call arbitrary `toString()` for Map keys. Reject unsupported polymorphic reads unless an adapter is registered. Define declared-vs-runtime type behavior: explicit type selects its adapter; no explicit type uses runtime class, and Object may delegate to runtime type for writing; no automatic class tags.

## 8. Adapter architecture

Tree-based `TypeAdapter<T>` with `write(T, SerializationContext): YamlElement` and `read(YamlElement, DeserializationContext): T`. `YamlSerializer<T>` / `YamlDeserializer<T>` accept value/node, Type and context. `TypeAdapterFactory.create(Gaml, TypeToken<T>)` returns null when not applicable. Context supports recursive child conversion with type and path; use operation-local path/cycle tracking. Null handling is centralized and consistent; default bypasses custom adapter for null unless explicitly opted in. Adapters must return a real node, never Java null as serialized output.

Builder supports exact type registrations, hierarchy registrations, factories and separate serializer/deserializer registrations. Priority: property `@YamlAdapter`, exact type, hierarchy, user factory, built-in, reflection. Last registration wins within a category; a one-direction registration delegates the other direction to the next applicable adapter. Provide `getAdapter` and `getDelegateAdapter` with explicit skip-past behavior and no self-recursion. All built-ins use the same internal resolution pipeline. Property-specific adapters must not contaminate the global type cache.

Use thread-safe adapter publication, in-progress placeholders scoped to resolution for recursive types, and cleanup on failure. Never publish half-initialized adapters. Test mutual recursion and concurrent resolution. Gaml thread safety assumes thread-safe user adapters; contexts, mutable tree and YamlConfig are not shared across concurrent operations without caller synchronization.

## 9. Configuration API

```java
var config = YamlConfig.builder(path)
    .gaml(gaml)
    .defaults(defaultStream)
    .versionPath("config-version")
    .autoUpdate(true)
    .autoSave(true)
    .backup(true)
    .build();
var data = config.read(PluginConfig.class);
var server = config.get("server", ServerConfig.class);
config.set("server", new ServerConfig("localhost", 9090));
config.save();
```

- Provide root, contains, get, set, remove, read, update, reload, save, typed Class/TypeToken access, String path convenience overloads and common typed getters. Typed getters reuse Gaml adapters. Default value overloads apply only to missing paths, not malformed values or explicit null. Define missing typed lookup consistently (return null for nullable generic get; required primitive getter fails). `set` replaces whole subtree; document that existing comments/unknown fields at that subtree can be lost. `read` returns a detached object; no automatic write-through. No implicit replacement of scalar ancestors while setting nested paths.
- `YamlPath` immutable segment list, structural equality. Support `parse("servers[0].host")`, literal `of("permissions", "plugin.admin")`, `child`, `index`. Define escaping for `.`, `[`, `]`, backslash, and empty literal keys; reject malformed paths and negative/out-of-range indices. Read of a missing segment differs from traversal through an incompatible type. Create missing mapping parents on set; do not synthesize sparse sequences. Document root path and prohibit root removal.
- Defaults are loaded once into a privately owned snapshot; missing resource fails clearly. Builder input stream ownership: caller retains ownership, consume synchronously when supplied or document exactly when consumed; never retain a stream for reload. Reload uses the stored defaults. If no existing file and defaults supplied, initialize from defaults; otherwise missing file fails unless explicit creation requested. Existing malformed files fail. `build`/reload/save/update IO contracts must be consistent (`IOException` for filesystem failures).

## 10. Update and migration contracts

Default policy:

| Condition | Action |
|---|---|
| Missing key | Deep-copy default node |
| Existing scalar or explicit null | Preserve user value |
| Both mappings | Recursively merge |
| Sequences | Preserve user sequence as a whole |
| Unknown user key | Preserve |
| Structural/type mismatch | Preserve and report warning |
| Comments on matching entries | Replace with default comments, including removal of stale comments |
| Unknown/preserved descendants | Retain user comments; no index-based sequence comment merge |
| Key ordering | Defaults-first, then unknown keys in user order |

Provide UpdatePolicy enums for missing ADD/IGNORE, unknown KEEP/REMOVE, comments REPLACE/KEEP/MERGE, mismatch KEEP/REPLACE/FAIL, null KEEP/USE_DEFAULT, order DEFAULTS_FIRST/PRESERVE_USER. Document policy precedence: missing first, then explicit null, then structural/scalar-kind mismatch, then recursive mapping merge or value retention, then comments and ordering. Unknown removal and value replacement are opt-in only. Comment MERGE deduplicates deterministically; repeated merges must be idempotent. Preserve document/header/footer comments according to the same policy. Use optional ignored paths for user-owned subtrees (skip all automatic merge/comment/order changes inside them); version path cannot be ignored.

Versioning is optional: with no versionPath, merge on each explicit/automatic update; with versionPath, require a nonnegative integral version in defaults, missing user version means 0, malformed user version fails. Same version skips update, newer user version rejects downgrade. Version path is fixed and protected from general merge/migration writes/removal; no conflicting ancestor deletion. Use int with range checks. Optionally offer explicit same-version reconciliation later; do not silently change version gate behavior.

Migration registration `migration(from, to, ConfigMigration)` with consecutive integer steps (`to == from + 1`), one registration per edge. Execute ascending registered steps within current→target range; absent steps are no-ops. Reject invalid/duplicate registrations. Iterate registered steps rather than billions of empty versions. MigrationContext provides get/set/move/remove/contains and fromVersion/toVersion. Move transfers value and comments; destination conflict fails by default, no accidental overwrite or moving into own descendant. All migrations operate on a detached working document. Failure discards work, preserves original cause and version. External callback side effects are not rollbackable; document restriction to document mutation. Write target version only after successful migrations, merge and validation.

`UpdateResult` exposes previous/current version (explicitly represent absent versions), immutable change/warning snapshots, and `changed()` reflecting actual semantic, comment or order changes. `ConfigChange` identifies type and path, with source/destination for moves. Types include ADDED, REMOVED, REPLACED, MOVED, COMMENT_UPDATED, REORDERED. Repeated update with same inputs must yield no changes/no unnecessary writes. Preserve values when defaults change; do not infer that a user value was unchanged without historical baseline.

## 11. Persistence and transaction boundaries

- `update()` is in-memory only; autoUpdate runs on initial load and reload, autoSave controls persistence of automatic creation/update. `save()` is explicit. If autoSave is disabled, a new config may exist only in memory until save. Document root replacement invalidates previously held live references.
- Build candidate document and validate before publication. For auto-save, write candidate to disk before swapping in-memory root. On parse/migration/serialization/backup/write failure retain existing state and file whenever guaranteed by filesystem semantics. Do not update version in original document before success.
- Write UTF-8 temp file in target directory, close resources, optionally backup existing file before replacement, then use ATOMIC_MOVE with replace where supported. Default fail safely if atomic replacement is unsupported; any non-atomic fallback must be explicit and documented. Clean temporary files in finally. Do not advertise crash durability or rollback of external writes unless implemented and tested. Avoid unnecessary writes for unchanged automatic updates. Backups must not overwrite the target; define naming and collision behavior. External concurrent writers are out of scope unless explicit locking is implemented.

## 12. Exceptions and diagnostics

`GamlException` base with `YamlParseException`, `YamlBindingException`, `ConfigUpdateException`; specialize type mismatch, construction, version and migration failures when useful. IOExceptions retain IO semantics. Include YAML path, expected Java Type, actual node kind, source line/column if known, and original cause. Avoid dumping whole configs or secrets in logs/error messages. Never recover by silently resetting invalid data. Use bounded, informative diagnostics for recursive structures and JPMS failures.

## 13. Verification requirements

Use real JUnit tests, not mocks of the entire binding pipeline. Add regression tests for every fixed defect. At minimum:

- YAML: root scalar/null/sequence/mapping, quoted ambiguous strings, numeric precision, key ordering, all supported comments including key comments and blank lines; parse→emit→parse semantic and comment equality. Unsupported constructs fail explicitly. Test actual engine node bridge.
- Tree: missing vs explicit null, ownership, cycle rejection, deep copy isolation, live view and Map.Entry mutation protection, path escaping/index/type mismatch.
- Reflection: record canonical constructor validation, constructor invocation, no-arg initializers, aliases/conflicts, final fields not rewritten, inherited fields, missing parameter metadata, ambiguous constructor, inaccessible members.
- Generics: Map<String,String>, nested Map<String,List<Record>>, Container<String> vs Container<Integer> cache isolation, inherited T, generic constructor parameter, concrete collection subtype whose own generic parameter layout differs from Collection, generic arrays, wildcard policy and unresolved type failure. Dynamic TypeToken equality across independently created tokens.
- Adapters: priority, single-direction delegation, getDelegateAdapter, field-local overrides, custom adapters in typed config access, recursive and mutually recursive types, failed lookup cleanup, concurrent Gaml reuse, object-cycle failure.
- Config: missing file/defaults, nested additions, unknown retention, null preservation, mismatch policies, unchanged user sequence, comment replacement/removal, order, ignored paths, same/newer/missing/malformed versions, migrations across gaps, move collisions, idempotency.
- Persistence: temp directories; malformed file, failed migration, backup and IO failure leave previous memory/file intact when guaranteed; simulate atomic move unsupported; no automatic rewrite when unchanged. Verify stream ownership and cleanup.
- Security: duplicate keys, arbitrary class tags, excessive depth/size/alias expansion, cyclic YAML, invalid map key collision, numeric overflow. Exercise parser and object binding separately.
- Integration: README sample must compile and run against actual public APIs. Demonstrate loading defaults, upgrading user config, binding a record with nested generics and custom adapter, changing a subtree and saving.

Use `./gradlew test`, `./gradlew check`, `./gradlew build` (Windows equivalent if needed); use existing repository tasks if different. Run targeted tests during each phase and full suite at the end. Verify Java 17 compatibility using toolchain/release. Record exact commands and outcomes; do not claim tests passed when skipped, unavailable or failing. Do not weaken tests to conceal defects.

## 14. Implementation order and completion criteria

1. Inspect repository/build and establish baseline; initialize only missing project infrastructure. Validate dependency resolution and pinned APIs.
2. Implement YAML tree, codec, path and comment tests.
3. Implement config loading, updating, migrations and safe persistence. Typed access may be completed with binding in next phase; avoid duplicate conversion code.
4. Implement TypeToken and GeAnTyRef reflection integration, adapter pipeline, scalar/collection adapters, record and ordinary class binding, then typed config access.
5. Complete custom adapters, annotations, error handling and integration tests. Add README and Javadoc. Keep each phase buildable; add internal plumbing before publishing incomplete public methods.
6. Review dependency boundaries, security limits, resource ownership, thread safety and tests. Deliver working code, not merely a scaffold, plan, TODO or placeholder.

Required for initial Java release: all core tree/config/binding behaviors above, tests and usage documentation. Optional follow-up (not required unless explicitly requested): streaming adapters; complex YAML keys; multi-document streams; anchor identity/byte-exact formatting; publishing automation. Do not claim full Kotlin data-class default/nullability support from Java reflection alone.

Final report: summarize changes by component, public API examples, dependency versions and rationale, exact verification commands/results, deviations from this document, known limitations and unresolved blockers. Distinguish verified facts from assumptions. Never claim completion of unimplemented optional or required features.

## Kotlin API documentation

Keep English KDoc on public Kotlin declarations. Generate the public reference with
`./gradlew :gaml-kotlin:dokkaGeneratePublicationHtml`. The Kotlin Maven publication
uses Vanniktech's `JavadocJar.Dokka` with that task. Inspect the classifier archive
built by `:gaml-kotlin:dokkaJavadocJar` when changing documentation or packaging.
The root Java publication uses its existing Javadoc task.

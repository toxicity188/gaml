# projectmem - gaml

_Last updated: 2026-12-08_

## Project purpose
gaml binds Java 17 values and manages configuration files on the same mutable, comment-aware YAML 1.2 tree. The single Gradle Java library uses SnakeYAML Engine for parsing and emission and GeAnTyRef for generic reflection.

## Recent issues
- [DONE] #0019 Renovate PR #1 proposes changing the GitHub Actions JDK from Java 17 to Java 25. [renovate.json] (fixed)
- [DONE] #0018 Sandbox wrapper download for Gradle 9.9.3 fails with SocketException during build verification. [gradle/wrapper/gradle-wrapper.properties] (fixed)
- [DONE] #0017 Kotlin constructor variance made ObjectAdapter reject List<T> fields whose constructor accepts List<? extends T>. [src/main/java/io/github/toxicity188/gaml/internal/bind/ObjectAdapter.java] (fixed)
- [DONE] #0016 JAR audit found five SnakeYAML Engine 3.2 vendored escaper classes under org.snakeyaml.engine.external, outside the org.snakeyaml.engine.v2 relocation. [build.gradle.kts] (fixed)
- [DONE] #0015 Gradle 9.9.3 deprecates the Kotlin DSL configurations.creating delegate used for the embedded dependency configuration. [build.gradle.kts:25] (fixed)
- [DONE] #0014 Default reflective writes omit null constructor properties that are required on read. Binding diagnostics also join keys and indices with ambiguous dots. (fixed)
- [DONE] #0013 Publication audit found META-INF/LICENSE.md absent from Vanniktech's plainJavadocJar although the binary and sources JARs include it. [build.gradle.kts:44] (fixed)
- [DONE] #0012 IDEA found missing nullable contracts for tree ownership, adapter dispatch and optional config state [src/main/java/io/github/toxicity188/gaml] (fixed)
- [DONE] #0011 IntelliJ project inspection pass: first get_file_problems request timed out [gaml] (fixed)
- [DONE] #0010 Ordinary Java getter annotations did not participate in property names or aliases. (fixed)
- ...and 9 older fixed issues not shown (`pjm search`, or `get_issue(issue_id)` via MCP)

## Decisions
- Refactor: refactor: fix problem [src/main/java/io/github/toxicity188/gaml/Gaml.java]
- Use java-mesh's Yumi Licenser 4.0.0 and Vanniktech Maven Publish 0.37.0 for MIT headers and signed release publication. Preserve io.github.toxicity188.gaml:gaml and gate publishing on stable GitHub Release tags matching project_version. [build.gradle.kts:1]
- Use Shadow 9.6.1 to make the relocated binary the Java component's API and runtime artifact, preserving Vanniktech signing, sources, Javadoc, and compile-only annotations. Isolate bundled dependencies from published metadata.
- Use Dokka 2.3.0 HTML for the gaml-kotlin Maven javadoc classifier via Maven Publish 0.37.0 JavadocJar.Dokka. Verified all 76 generated files against the publication artifact on Gradle 9.9.3. [gaml-kotlin/build.gradle.kts]
- Use BetterModel v3 defaults for Gradle configuration cache, build cache, parallel execution, UTF-8 and Kotlin official style. Keep Kotlin daemon sizing at its default for the smaller gaml build. [gradle.properties]

## Notes
- New feature: feat: update API [src/main/java/io/github/toxicity188/gaml/Gaml.java]
- New feature: feat: apply Dokka [gaml-kotlin/src/main/kotlin/io/github/toxicity188/gaml/kotlin/GamlKotlin.kt]

## Key files
- `TreeTest.rejectsUnsupportedInputs`
- `ContractTest.validationAndFailedResolutionCleanup`
- `TreeTest.rootCommentsAndSeparatedDocumentHeaderSurvive`
- `ConfigTest.insertsMissingVersionInDefaultOrderAndKeepsKeyComments`
- `BindingTest.explicitWriteTypeRejectsAnIncompatibleValue`
- `ContractTest.oneDirectionRegistrationPreservesDelegatedNullHandling`
- `ContractTest.caughtNestedLookupFailureDiscardsItsDependentAdapters`
- `BindingTest.enumConstantBodyUsesItsDeclaredName`
- `BindingTest.ordinaryAccessorContributesSerializedNameAndAliases`
- `9.9.3`
- `src/main/java/io/github/toxicity188/gaml/Gaml.java`
- `src/main/java/io/github/toxicity188/gaml/GamlBuilder.java`
- `src/main/java/io/github/toxicity188/gaml/config/YamlConfig.java`
- `src/main/java/io/github/toxicity188/gaml/config/YamlConfigBuilder.java`
- `src/main/java/io/github/toxicity188/gaml/config/YamlPath.java`
- `src/main/java/io/github/toxicity188/gaml/config/update/ConfigUpdater.java`
- `src/main/java/io/github/toxicity188/gaml/internal/bind/Builtins.java`
- `src/main/java/io/github/toxicity188/gaml/internal/bind/ObjectAdapter.java`
- `src/main/java/io/github/toxicity188/gaml/internal/config/Paths.java`
- `src/main/java/io/github/toxicity188/gaml/tree/YamlElement.java`

## Open questions
- None logged yet.

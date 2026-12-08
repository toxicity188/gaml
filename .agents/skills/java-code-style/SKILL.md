---
name: java-code-style
description: Use when writing or reviewing Java implementations and public APIs, including construction, nullability, ownership, Javadoc versions, JUnit tests, Gradle packaging and release CI, IntelliJ IDEA inspections, and Conventional Commits.
---

# Java Code Style

Read the target repository's instructions and nearby code first. Follow its Java version, annotation conventions, build tools, and documentation language.

## Java Implementation and API Design

- Inspect the inputs callers actually have and how they use the API. Distinguish caller choices from internal setup. Prefer existing entry points and naming conventions. Expose implementation types and constructors only where callers need them.
- Consider a `record` for a group of values and `final` for a class that need not support inheritance. Use `var` when the initializer makes the type clear and the repository permits it.
- Use a constructor or an existing factory when there are few required values. Name different construction strategies or input meanings explicitly, as in `load(Path)` and `parse(String)`. Add overloads for different representations or optional arguments to the same operation, sharing conversion and validation. Consider a builder when combinations of optional arguments are hard to read at call sites.
- Define who can modify mutable arrays and collections passed into or returned from the API. If an API promises a snapshot, changes to the caller's input or to values returned by accessors must leave the snapshot intact. Document a live view's relationship to the underlying data.
- Define the outcome for missing input, an absent optional default, and malformed input separately. After a refactor, compile existing callers and verify return values, failure conditions, and data ownership.

## Nullability and Annotations

- Check the supertype, Javadoc, and implementation together. An overriding method must accept every input allowed by the parent contract and uphold its return guarantees.
- In repositories that use JetBrains annotations, apply `@NotNull` and `@Nullable` according to local conventions. Distinguish the array reference from its elements. For example, `byte @NotNull [] value` annotates the array reference. Distinguish an asynchronous operation from its completion value. `@NotNull CompletionStage<@Nullable Void>` always returns a stage whose successful result may be null.
- Use `@Contract` only for input/output relations and purity the implementation guarantees. Asynchronous calls can have side effects. Use `@UnmodifiableView` for a view callers cannot modify and that reflects changes to the underlying data.

## Public API Javadoc

- Describe caller-observable behavior in the first sentence. Document input constraints, how the API represents an absent result, ownership, mutability, and thread safety where the signature alone leaves them unclear.
- Use `@param` to explain an input's meaning and constraints. Document type parameters with `@param <T>` and record components on the record declaration. Use `@throws` for exceptions thrown during the call. Describe asynchronous failures in the returned operation's completion contract.
- When the repository tracks `@since`, use the release that introduced each API and preserve existing introduction versions. For a bulk audit, establish the baseline release and declaration scope before editing. In gaml's initial-release audit, the scope covered existing Javadoc blocks under `src/main/java` and the baseline was `1.0.0`. Add the tag only where absent, preserving existing text and tags. Explicitly document public declarations that need their own introduction version instead of relying on inherited text.
- Compile representative examples using only dependencies available to consumers. After a bulk edit, scan the scoped blocks again for missing or duplicate `@since` tags and run the Javadoc task (`./gradlew javadoc` or `gradlew.bat javadoc` on Windows) to validate tags and links. Report a blocked Javadoc build separately from the source audit.

## JUnit Tests

- Reproduce a defect with the smallest case that fails before the fix. Choose success, boundary, or failure cases that exercise the change through a public entry point. Name tests for the behavior and condition.
- With JUnit Jupiter, consider `@ParameterizedTest` when inputs vary and expected behavior stays the same. Use `assertThrows` around the call that should fail. Isolate files with `@TempDir` and set time limits on asynchronous results. Observe a completion signal instead of sleeping for a fixed interval.
- Run the affected module or test first. When changing a public contract or shared settings, verify affected consumer modules too. For behavior that depends on a deployment environment, verify the actual release artifact in that environment.

## Gradle Dependencies and Packaging

- Reuse the Gradle Wrapper, existing version management, and shared build settings. In a Java Library project, use `api` for dependencies exposed to consumer compilation and `implementation` for internal dependencies. Consider `compileOnly` when the runtime provides a dependency that consumers do not need for compilation. Consider `compileOnlyApi` when consumers need it at compile time and the runtime provides it.
- After a packaging change, use `jar tf` to check that the distribution JAR contains the required classes and metadata. Use the artifact produced by the release task for runtime verification. Check for duplicate copies of runtime-provided classes in the bundle.

### Publishing and GitHub Actions

- Reuse the project's release setup, coordinates, and Java baseline. For gaml's java-mesh-style setup, the reference versions are Yumi Licenser `dev.yumi.gradle.licenser` `4.0.0` for MIT headers and Vanniktech Maven Publish `com.vanniktech.maven.publish` `0.37.0` for signed publication. Include `LICENSE.md` in the binary, sources, and Javadoc JARs. Check each archive, including any Javadoc JAR the publishing plugin supplies.
- Run the Wrapper on pushes and pull requests using the project's supported JDK. In gaml, CI uses Temurin 17 and `bash gradlew build javadoc --stacktrace`. The build runs tests and checks the license headers. Give CI read access to repository contents.
- Keep publication in the workflow for published GitHub Releases. Skip prereleases, check out the exact release tag, verify that it matches the stable `project_version` in `gradle.properties`, and run the build before publishing. In gaml, `publishAndReleaseToMavenCentral` targets Maven Central and `publishAllPublicationsToGitHubPackagesRepository` targets GitHub Packages.
- Pass Central Portal token credentials through `MAVEN_CENTRAL_USERNAME` and `MAVEN_CENTRAL_PASSWORD`. Use a token authorized for the published namespace. Pass the ASCII-armored OpenPGP private key and passphrase through `SIGNING_KEY` and `SIGNING_PASSWORD`. Map the four secrets to Gradle project properties `mavenCentralUsername`, `mavenCentralPassword`, `signingInMemoryKey`, and `signingInMemoryKeyPassword`, respectively, using the `ORG_GRADLE_PROJECT_` environment variable prefix. For GitHub Packages, pass the workflow's `GITHUB_TOKEN` as `PACKAGES_API_TOKEN` in the gaml setup and grant the release workflow `packages: write`.
- Use `publishToMavenLocal` to inspect publication contents, the POM, and signatures before release. Use a temporary key for local signing verification when appropriate. Report local verification, remote task dry runs, and actual uploads as distinct results. Publish remotely only when authorized.

## IntelliJ IDEA Static Analysis

- Import or sync the Gradle project in IntelliJ IDEA with the repository's JDK and resolve dependencies before interpreting findings. Run the built-in `Inspect Code` action with the project's inspection profile and a scope that covers the requested code. For a project-wide audit, include production and test Java sources and Gradle scripts. Exclude generated output.
- Inspect each finding in context before applying a fix. For nullability warnings, trace callers, overrides, and actual null paths. Correct false guarantees at their source. In tests, assert that expected values are present before dereferencing them.
- Account for library entry points that consumers call and tests that exercise reflection or intentional class shapes. Check whether cleanup suggestions depend on a newer Java release. For example, Java 17 code can shut down an `ExecutorService` in `finally` even if an inspection suggests try-with-resources.
- Rerun the same inspection scope after changes. Report remaining findings with reasons, then run the relevant Gradle checks. For a project-wide cleanup, run `test check build`. If the Wrapper cannot download Gradle, use a matching cached distribution and dependencies when available. State which verification ran and which checks were blocked.

## Conventional Commits

- In repositories that use Conventional Commits, inspect the actual staged changes with `git diff --cached`. Use `<type>(<scope>): <summary>` with a lowercase type that reflects the intent. Add a scope when it identifies the affected area.
- Write a short imperative summary, such as `fix(parser): preserve empty values`. Use `fix` for a defect fix that includes a regression test. Explain the reason or migration steps in the body when needed. For an incompatible change, use `!` and a `BREAKING CHANGE:` footer that describes the impact and how to migrate.

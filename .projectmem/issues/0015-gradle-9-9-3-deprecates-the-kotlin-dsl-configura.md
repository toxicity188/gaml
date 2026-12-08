# #0015 Gradle 9.9.3 deprecates the Kotlin DSL configurations.creating delegate used for the embedded dependency configuration.

- 2026-12-08T11:08:59Z `issue`: Gradle 9.9.3 deprecates the Kotlin DSL configurations.creating delegate used for the embedded dependency configuration. [build.gradle.kts:25]
- 2026-12-08T11:11:09Z `attempt`: Replace the deprecated configuration delegate with configurations.create and dependency add calls. (worked)
- 2026-12-08T11:15:00Z `fix`: clean test check build javadoc and both Maven publication metadata tasks pass on Java 17 with Gradle 9.9.3 --warning-mode all and no deprecation warnings.

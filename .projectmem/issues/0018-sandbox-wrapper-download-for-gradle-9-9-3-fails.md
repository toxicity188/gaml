# #0018 Sandbox wrapper download for Gradle 9.9.3 fails with SocketException during build verification.

- 2026-12-08T14:26:36Z `issue`: Sandbox wrapper download for Gradle 9.9.3 fails with SocketException during build verification. [gradle/wrapper/gradle-wrapper.properties]
- 2026-12-08T14:34:09Z `attempt`: Used the existing Gradle 9.9.3 wrapper distribution and dependency cache via GRADLE_USER_HOME in an authorized offline build. Clean, test, check, build and docs succeeded. (worked)
- 2026-12-08T14:36:03Z `fix`: Verified with the cached Gradle 9.9.3 wrapper: clean build, tests, Javadoc and Dokka pass offline; a second identical build reuses the configuration cache.

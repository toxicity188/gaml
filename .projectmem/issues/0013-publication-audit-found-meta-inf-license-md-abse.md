# #0013 Publication audit found META-INF/LICENSE.md absent from Vanniktech's plainJavadocJar although the binary and sources JARs include it.

- 2026-12-08T10:02:58Z `issue`: Publication audit found META-INF/LICENSE.md absent from Vanniktech's plainJavadocJar although the binary and sources JARs include it. [build.gradle.kts:44]
- 2026-12-08T10:03:59Z `attempt`: Use the common org.gradle.jvm.tasks.Jar type to include the MIT license in Vanniktech's Javadoc archive. [build.gradle.kts:4] (worked)
- 2026-12-08T10:04:01Z `fix`: JDK 17 Gradle 9.9.3 publishToMavenLocal produced binary, sources and Javadoc JARs each containing META-INF/LICENSE.md. GPG verified all five publication signatures. [build.gradle.kts:46]

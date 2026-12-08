# #0016 JAR audit found five SnakeYAML Engine 3.2 vendored escaper classes under org.snakeyaml.engine.external, outside the org.snakeyaml.engine.v2 relocation.

- 2026-12-08T11:12:27Z `issue`: JAR audit found five SnakeYAML Engine 3.2 vendored escaper classes under org.snakeyaml.engine.external, outside the org.snakeyaml.engine.v2 relocation. [build.gradle.kts]
- 2026-12-08T11:12:38Z `attempt`: Add an explicit relocation for SnakeYAML Engine's vendored escaper package into the same internal namespace. (partial)
- 2026-12-08T11:14:56Z `fix`: Final JAR contains 224 relocated SnakeYAML Engine classes and 33 relocated GeAnTyRef classes. jar tf and Java 17 jdeps show no original class packages. README runs with the shaded JAR alone and through both metadata formats.

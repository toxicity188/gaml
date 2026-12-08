# Project Map - gaml

## Project purpose
gaml binds Java 17 values and manages configuration files on the same mutable, comment-aware YAML 1.2 tree. The single Gradle Java library uses SnakeYAML Engine for parsing and emission and GeAnTyRef for generic reflection.

## Stack
- Java 17, Gradle Kotlin DSL, JUnit Jupiter.
- SnakeYAML Engine 3.2 handles YAML 1.2 nodes and comments. GeAnTyRef 2.0.1 resolves generic reflection types.

## Structure
- `AGENTS.md` defines the library contracts. `README.md` contains the executable integration example.
- `tree` owns mutable nodes and presentation metadata. `internal.yaml` bridges them to the YAML engine.
- `Gaml`, `adapter`, `annotation`, `reflect`, and `internal.bind` implement typed tree conversion.
- `config`, `config.update`, and `internal.config` implement typed configuration access, migrations, reconciliation, and atomic file replacement.
- `src/test` verifies the public API, filesystem failure boundaries, and README example.

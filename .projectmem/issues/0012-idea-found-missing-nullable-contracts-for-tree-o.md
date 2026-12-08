# #0012 IDEA found missing nullable contracts for tree ownership, adapter dispatch and optional config state

- 2026-12-08T09:36:08Z `issue`: IDEA found missing nullable contracts for tree ownership, adapter dispatch and optional config state [src/main/java/io/github/toxicity188/gaml]
- 2026-12-08T09:41:11Z `attempt`: Aligned nullable contracts and validated required values at their use sites; tightened test assertions (partial)
- 2026-12-08T09:42:58Z `fix`: IDEA reinspection reported zero nullability warnings; Gradle 9.9.3 test/check/build passed offline with 35 tests on Java 17

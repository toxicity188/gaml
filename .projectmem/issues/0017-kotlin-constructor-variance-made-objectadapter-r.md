# #0017 Kotlin constructor variance made ObjectAdapter reject List<T> fields whose constructor accepts List<? extends T>.

- 2026-12-08T11:48:18Z `issue`: Kotlin constructor variance made ObjectAdapter reject List<T> fields whose constructor accepts List<? extends T>. [src/main/java/io/github/toxicity188/gaml/internal/bind/ObjectAdapter.java]
- 2026-12-08T11:48:33Z `attempt`: Use GeAnTyRef assignability for Kotlin constructor parameters while retaining exact matching for Java. (worked)
- 2026-12-08T11:48:55Z `fix`: KotlinBindingTest.nestedGenericAndAnnotatedBodyProperty passes on JVM 17, including Group<Map<String, Server>>.

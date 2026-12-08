/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml;

import io.github.toxicity188.gaml.adapter.*;
import io.github.toxicity188.gaml.annotation.*;
import io.github.toxicity188.gaml.config.*;
import io.github.toxicity188.gaml.config.update.*;
import io.github.toxicity188.gaml.exception.*;
import io.github.toxicity188.gaml.reflect.TypeToken;
import io.github.toxicity188.gaml.tree.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class ContractTest {
    static class Bounded<T extends Number> {
    }

    @Test
    void dynamicTokensValidateBoundsAndOwners() {
        assertEquals(new TypeToken<Bounded<Integer>>() {
        }, TypeToken.getParameterized(Bounded.class, Integer.class));
        assertThrows(IllegalArgumentException.class, () -> TypeToken.getParameterized(Bounded.class, String.class));
        assertThrows(IllegalArgumentException.class, () -> TypeToken.getParameterized(Bounded.class));
    }

    @Test
    void caughtNestedLookupFailureDiscardsItsDependentAdapters() {
        var lookups = new AtomicInteger();
        var factory = new TypeAdapterFactory() {
            public <T> @Nullable TypeAdapter<T> create(@NotNull Gaml g, @NotNull TypeToken<T> type) {
                if (type.getRawType() == Left.class) {
                    assertThrows(IllegalStateException.class, () -> g.getAdapter(Right.class));
                } else if (type.getRawType() == Right.class) {
                    g.getAdapter(String.class);
                    throw new IllegalStateException("nested resolution failed");
                } else if (type.getRawType() == String.class) {
                    lookups.incrementAndGet();
                    g.getAdapter(Right.class);
                }
                return null;
            }
        };
        var g = new GamlBuilder().registerTypeAdapterFactory(factory).create();
        g.getAdapter(Left.class);
        assertThrows(IllegalStateException.class, () -> g.getAdapter(String.class));
        assertEquals(2, lookups.get());
    }

    @TempDir
    Path directory;

    static class Constant implements TypeAdapter<String> {
        public @NotNull YamlElement write(@Nullable String v, @NotNull SerializationContext c) {
            return new YamlScalar("property");
        }

        public String read(@NotNull YamlElement v, @NotNull DeserializationContext c) {
            return "property";
        }
    }

    record Pair(@YamlAdapter(Constant.class) String local, String global) {
    }

    record Left(Right right) {
    }

    record Right(@YamlNullable Left left) {
    }

    record Names(@SerializedName(value = "x", alternate = "y") int a, @SerializedName("y") int b) {
    }

    static class Ambiguous {
        int a;
        int b;

        Ambiguous(int a) {
        }

        Ambiguous(int a, int b) {
        }
    }

    @Test
    void oneDirectionRegistrationPreservesDelegatedNullHandling() {
        var custom = new TypeAdapter<String>() {
            public boolean handlesNull() {
                return true;
            }

            public String read(@NotNull YamlElement value, @NotNull DeserializationContext context) {
                return value instanceof YamlNull ? "empty" : "present";
            }

            public @NotNull YamlElement write(@Nullable String value, @NotNull SerializationContext context) {
                return new YamlScalar("custom");
            }
        };
        var g = new GamlBuilder().registerTypeAdapter(String.class, custom)
                .registerTypeAdapter(String.class, (YamlSerializer<String>) (v, t, c) -> new YamlScalar(Objects.requireNonNull(v))).create();
        assertEquals("empty", g.fromYaml("null", String.class));
        assertInstanceOf(YamlNull.class, g.toYamlTree(null, String.class));
    }

    @Test
    void resolvesFactoriesOnceAndDelegatesPastFactory() {
        var count = new AtomicInteger();
        var factory = new TypeAdapterFactory() {
            public <T> @NotNull TypeAdapter<T> create(@NotNull Gaml g, @NotNull TypeToken<T> t) {
                if (t.getRawType() == Left.class) {
                    count.incrementAndGet();
                    g.getAdapter(Right.class);
                } else if (t.getRawType() == Right.class) g.getAdapter(Left.class);
                return g.getDelegateAdapter(this, t);
            }
        };
        var gaml = new GamlBuilder().registerTypeAdapterFactory(factory).create();
        assertEquals(new Left(new Right(null)), gaml.fromYaml("right: {}", Left.class));
        assertSame(gaml.getAdapter(Left.class), gaml.getAdapter(Left.class));
        assertEquals(1, count.get());
    }

    @Test
    void propertyExactHierarchyFactoryAndBuiltinPriority() {
        YamlDeserializer<String> hierarchy = (v, t, c) -> "hierarchy";
        YamlDeserializer<String> exact = (v, t, c) -> "exact";
        var builder = new GamlBuilder().registerTypeHierarchyAdapter(CharSequence.class, hierarchy);
        var first = builder.create();
        builder.registerTypeAdapter(String.class, exact);
        assertEquals("hierarchy", first.fromYaml("x", String.class));
        assertEquals(new Pair("property", "exact"), builder.create().fromYaml("{local: x, global: y}", Pair.class));
    }

    @Test
    void validationAndFailedResolutionCleanup() {
        var counter = new AtomicInteger();
        var gaml = new GamlBuilder().registerTypeAdapterFactory(new TypeAdapterFactory() {
            public <T> @Nullable TypeAdapter<T> create(@NotNull Gaml g, @NotNull TypeToken<T> t) {
                if (counter.getAndIncrement() == 0) throw new IllegalStateException("try again");
                return null;
            }
        }).create();
        assertThrows(IllegalStateException.class, () -> gaml.getAdapter(Integer.class));
        assertEquals(3, gaml.fromYaml("3", Integer.class));
        assertThrows(YamlBindingException.class, () -> gaml.fromYaml("{}", Names.class));
        assertThrows(YamlBindingException.class, () -> gaml.fromYaml("{}", Ambiguous.class));
        assertThrows(YamlBindingException.class, () -> gaml.fromYaml("{}", java.time.LocalDate.class));
        assertEquals(List.of(3), gaml.fromYaml("[3]", new TypeToken<List<? extends Integer>>() {
        }));
        assertThrows(YamlBindingException.class, () -> gaml.fromYaml("[3]", new TypeToken<List<? super Integer>>() {
        }));
        assertThrows(IllegalArgumentException.class, ContractTest::unresolved);
    }

    static <T> void unresolved() {
        new TypeToken<T>() {
        };
    }

    @Test
    void validatesVersionsAndPreventsConflictingMigration() throws IOException {
        var file = directory.resolve("version.yml");
        var builder = YamlConfig.builder(file).defaults(ConfigTest.defaults("meta: {v: 2}")).versionPath("meta.v").autoUpdate(true);
        for (var text : List.of("meta: {v: -1}", "meta: {v: 3}", "meta: {v: '2'}", "meta: {v: 2147483648}")) {
            Files.writeString(file, text);
            assertThrows(ConfigUpdateException.class, builder::build);
        }
        Files.writeString(file, "{}");
        builder.migration(0, 1, c -> c.remove("meta"));
        assertThrows(ConfigUpdateException.class, builder::build);
        assertThrows(IllegalArgumentException.class, () -> builder.migration(0, 1, c -> {
        }));
        assertEquals("{}", Files.readString(file));
    }

    @Test
    void snapshotsDefaultsAndHonorsIgnoredPaths() throws IOException {
        var file = directory.resolve("config.yml");
        var policy = new UpdatePolicy(UpdatePolicy.Missing.ADD, UpdatePolicy.Unknown.REMOVE, UpdatePolicy.Comments.MERGE,
                UpdatePolicy.Mismatch.REPLACE, UpdatePolicy.Nulls.USE_DEFAULT, UpdatePolicy.Order.DEFAULTS_FIRST, Set.of(YamlPath.of("keep")));
        var configBuilder = YamlConfig.builder(file).defaults(ConfigTest.defaults("keep: {a: 1}\nn: 1\nx: [1]")).updatePolicy(policy);
        Files.writeString(file, "keep: {b: 2}\nn: null\nx: different\nunknown: old");
        var config = configBuilder.build();
        assertTrue(config.update().changed());
        assertFalse(config.update().changed());
        assertEquals(2, config.getInt("keep.b"));
        assertFalse(config.contains("keep.a"));
        assertFalse(config.contains("unknown"));
        assertEquals(1, config.getInt("n"));
        assertEquals(1, config.getInt("x[0]"));
    }

    @Test
    void constructorWithoutParameterMetadataRequiresExplicitNames() throws Exception {
        var source = directory.resolve("External.java");
        Files.writeString(source, """
                public class External {
                    public final int value;
                    public External(int value) { this.value = value; }
                }
                """);
        assertEquals(0, javax.tools.ToolProvider.getSystemJavaCompiler().run(null, null, null, "--release", "17", source.toString()));
        try (var loader = new java.net.URLClassLoader(new java.net.URL[]{directory.toUri().toURL()})) {
            var type = loader.loadClass("External");
            var g = new GamlBuilder().create();
            assertThrows(YamlBindingException.class, () -> g.fromYaml("value: 42", type));
        }
    }

    @Test
    void streamsRemainCallerOwnedAndUnchangedAutoUpdateDoesNotWrite() throws IOException {
        var stream = new ByteArrayInputStream("v: 2".getBytes()) {
            public void close() {
                fail("Closed caller stream");
            }
        };
        var file = directory.resolve("config.yml");
        var config = YamlConfig.builder(file).defaults(stream).autoUpdate(true).autoSave(true).backup(true).build();
        var before = Files.getLastModifiedTime(file);
        config.reload();
        assertEquals(before, Files.getLastModifiedTime(file));
        try (var files = Files.list(directory)) {
            assertEquals(1, files.count());
        }
        var reader = new StringReader("1") {
            public void close() {
                fail("Closed reader");
            }
        };
        var writer = new StringWriter() {
            public void close() {
                fail("Closed writer");
            }
        };
        var gaml = new GamlBuilder().create();
        gaml.toYaml(gaml.fromYaml(reader, Integer.class), writer);
        assertEquals("1", writer.toString().trim());
    }
}

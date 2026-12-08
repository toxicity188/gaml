/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml;

import io.github.toxicity188.gaml.adapter.*;
import io.github.toxicity188.gaml.annotation.*;
import io.github.toxicity188.gaml.exception.YamlBindingException;
import io.github.toxicity188.gaml.reflect.TypeToken;
import io.github.toxicity188.gaml.tree.*;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class BindingTest {
    static class NamedAccessor {
        final int value;

        NamedAccessor(int value) {
            this.value = value;
        }

        @SerializedName(value = "number", alternate = "n")
        public int getValue() {
            return value;
        }
    }

    @Test
    void ordinaryAccessorContributesSerializedNameAndAliases() {
        var value = assertInstanceOf(NamedAccessor.class, gaml.fromYaml("n: 5", NamedAccessor.class));
        assertEquals(5, value.value);
        assertTrue(((YamlMapping) gaml.toYamlTree(value)).contains("number"));
    }

    enum Flavor {
        VANILLA {
            public String toString() {
                return "vanilla bean";
            }
        }
    }

    @Test
    void enumConstantBodyUsesItsDeclaredName() {
        assertEquals(Flavor.VANILLA, gaml.fromYaml(gaml.toYaml(Flavor.VANILLA), Flavor.class));
        assertEquals("VANILLA", gaml.toYaml(Flavor.VANILLA, Object.class).trim());
    }

    record Polymorphic(Runnable action) {
    }

    @Test
    void explicitNullDoesNotRequireAnImplementationClass() {
        assertEquals(new Polymorphic(null), gaml.fromYaml("action: null", Polymorphic.class));
        assertInstanceOf(YamlNull.class, gaml.toYamlTree(null, Runnable.class));
        assertThrows(YamlBindingException.class, () -> gaml.fromYaml("action: {}", Polymorphic.class));
    }

    final Gaml gaml = new GamlBuilder().create();

    record Box<T>(T value) {
    }

    record Port(@SerializedName(value = "port", alternate = {"p"}) int number) {
        Port {
            if (number < 0) throw new IllegalArgumentException("negative port");
        }
    }

    static class Parent<T> {
        T value;
    }

    static class Child extends Parent<Integer> {
    }

    static class Values<I, T> extends ArrayList<T> {
    }

    static class Node {
        List<Node> children;
    }

    static class Init {
        int number = 123;
    }

    record NullableInput(@YamlNullable String optional, @YamlNonNull String required, String present) {
    }

    static class Accessors {
        static int calls;
    }

    record Computed(int number) {
        public int number() {
            Accessors.calls++;
            return number;
        }
    }

    static class Constructed<T> {
        final T value;

        Constructed(T value) {
            this.value = Objects.requireNonNull(value);
        }
    }

    @Test
    void resolvesFullTypesAndInvokesConstructors() {
        var token = new TypeToken<Map<String, List<Box<Port>>>>() {
        };
        var bound = Objects.requireNonNull(gaml.fromYaml("x: [{value: {p: 5}}]", token));
        assertEquals(new Port(5), Objects.requireNonNull(bound.get("x")).get(0).value());
        assertEquals(bound, gaml.fromYaml(gaml.toYaml(bound, token), token));
        assertEquals(5, assertInstanceOf(Child.class, gaml.fromYaml("value: 5", Child.class)).value);
        assertEquals(List.of(1), Objects.requireNonNull(gaml.fromYaml("value: [1]", new TypeToken<Constructed<List<Integer>>>() {
        })).value);
        assertEquals(123, assertInstanceOf(Init.class, gaml.fromYaml("{}", Init.class)).number);
        assertEquals("negative port", assertThrows(YamlBindingException.class, () -> gaml.fromYaml("p: -1", Port.class)).getCause().getMessage());
        assertThrows(YamlBindingException.class, () -> gaml.fromYaml("{p: 1, port: 1}", Port.class));
        assertThrows(YamlBindingException.class, () -> gaml.fromYaml("{}", Port.class));
    }

    @Test
    void handlesContainersAndNumericBounds() {
        assertEquals(List.of(2), gaml.fromYaml("[2]", new TypeToken<Values<String, Integer>>() {
        }));
        assertArrayEquals(new int[]{2}, gaml.fromYaml("[2]", int[].class));
        assertEquals(Set.of(2), gaml.fromYaml("[2, 2]", new TypeToken<Set<Integer>>() {
        }));
        assertEquals(new TypeToken<List<Integer>>() {
        }, TypeToken.getParameterized(List.class, Integer.class));
        assertThrows(YamlBindingException.class, () -> gaml.fromYaml("2147483648", int.class));
        assertThrows(YamlBindingException.class, () -> gaml.fromYaml("1.2", int.class));
        assertThrows(YamlBindingException.class, () -> gaml.fromYaml("{'01': a, '1': b}", new TypeToken<Map<Integer, String>>() {
        }));
        assertEquals(List.of(new Box<>(1)), Arrays.asList(Objects.requireNonNull(gaml.fromYaml("[{value: 1}]", new TypeToken<Box<Integer>[]>() {
        }))));
    }

    @Test
    void explicitWriteTypeRejectsAnIncompatibleValue() {
        assertThrows(YamlBindingException.class, () -> gaml.toYaml(12, String.class));
        assertThrows(YamlBindingException.class, () -> gaml.toYaml(List.of(12), new TypeToken<List<String>>() {
        }));
    }

    @Test
    void delegatesMissingDirectionAndKeepsPropertyScope() {
        var custom = new GamlBuilder().registerTypeAdapter(Integer.class, (YamlSerializer<Integer>) (v, t, c) -> new YamlScalar("custom"))
                .create();
        assertEquals("custom", ((YamlScalar) custom.toYamlTree(7)).value());
        assertEquals(7, custom.fromYaml("7", Integer.class));
    }

    @Test
    void detectsCyclesAndSupportsConcurrentRecursion() throws Exception {
        var n = new Node();
        n.children = List.of(n);
        assertThrows(YamlBindingException.class, () -> gaml.toYaml(n));
        var pool = Executors.newFixedThreadPool(4);
        try {
            var tasks = new ArrayList<Future<Node>>();
            for (int i = 0; i < 16; i++)
                tasks.add(pool.submit(() -> gaml.fromYaml("children: [{children: []}]", Node.class)));
            for (var task : tasks) assertTrue(task.get(5, TimeUnit.SECONDS).children.get(0).children.isEmpty());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void distinguishesMissingNullAndNonNullAndInvokesRecordAccessor() {
        var value = assertInstanceOf(NullableInput.class, gaml.fromYaml("{required: x, present: null}", NullableInput.class));
        assertNull(value.optional());
        assertNull(value.present());
        assertThrows(YamlBindingException.class, () -> gaml.fromYaml("{required: null, present: x}", NullableInput.class));
        assertThrows(YamlBindingException.class, () -> gaml.fromYaml("{required: x}", NullableInput.class));
        assertFalse(((YamlMapping) gaml.toYamlTree(value)).contains("present"));
        assertInstanceOf(YamlNull.class, ((YamlMapping) gaml.newBuilder().serializeNulls().create().toYamlTree(value)).get("present"));
        int calls = Accessors.calls;
        gaml.toYaml(new Computed(3));
        assertEquals(calls + 1, Accessors.calls);
        assertEquals("null", gaml.toYaml(null).trim());
        assertNull(gaml.fromYaml("", Object.class));
    }
}

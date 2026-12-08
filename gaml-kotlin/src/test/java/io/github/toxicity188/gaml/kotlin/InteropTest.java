/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.kotlin;

import io.github.toxicity188.gaml.GamlBuilder;
import org.junit.jupiter.api.Test;

import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InteropTest {
    @Test void javaUsesKotlinDefaults() {
        var binder = GamlKotlin.kotlinSupport(new GamlBuilder()).create();
        var value = binder.fromYaml("host: example", KotlinBindingTest.Server.class);
        assertEquals(8080, Objects.requireNonNull(value).getPort());
    }
}

/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.kotlin

import io.github.toxicity188.gaml.Gaml
import io.github.toxicity188.gaml.exception.YamlBindingException
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class CoreBindingTest {
    data class Entry(val name: String, val count: Int = 3)

    @Test fun coreInvokesNamedConstructorButRequiresDefaultedArguments() {
        val core = Gaml()
        assertEquals(Entry("x", 4), core.fromYaml("name: x\ncount: 4", Entry::class.java))
        assertThrows(YamlBindingException::class.java) { core.fromYaml("name: x", Entry::class.java) }
    }
}

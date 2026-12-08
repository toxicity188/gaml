/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.kotlin

import io.github.toxicity188.gaml.annotation.SerializedName
import io.github.toxicity188.gaml.exception.YamlBindingException
import io.github.toxicity188.gaml.tree.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import java.nio.file.Files

class KotlinBindingTest {
    data class Server(@param:SerializedName("host-name", alternate = ["host"]) val name: String,
                      val port: Int = 8080, val label: String? = "default") {
        init { require(port > 0) }
    }
    class Group<T>(@get:SerializedName("entries") val items: List<T>) {
        @field:SerializedName("label") var title: String = "group"
    }

    data class Link(val name: String, var next: Link? = null,
                    @field:io.github.toxicity188.gaml.annotation.YamlIgnore val internal: Int = 42)

    @Test fun recursiveBindingTracksCyclesAndIgnoresOptionalProperty() {
        val binder = gaml { failOnUnknownProperties() }
        val link = requireNotNull(binder.fromYaml<Link>("name: x\nnext: {name: y}"))
        assertEquals("y", link.next?.name)
        assertFalse(binder.toYaml(link).contains("internal"))
        assertThrows(YamlBindingException::class.java) { binder.fromYaml<Link>("name: x\nextra: 1") }
        link.next = link
        assertThrows(YamlBindingException::class.java) { binder.toYaml(link) }
    }

    @Test fun defaultsNullAndInit() {
        val binder = gaml()
        assertEquals(Server("x"), binder.fromYaml<Server>("host: x"))
        val explicit = Server("x", label = null)
        assertEquals(explicit, binder.fromYaml<Server>(binder.toYaml(explicit)))
        for (input in listOf("{}", "host: null", "host: x\nport: 0", "host: x\nhost-name: y")) {
            assertThrows(YamlBindingException::class.java) { binder.fromYaml<Server>(input) }
        }
    }

    @Test fun nestedGenericAndAnnotatedBodyProperty() {
        val binder = gaml()
        val group = requireNotNull(binder.fromYaml<Group<Map<String, Server>>>("entries: [{main: {host: x}}]\nlabel: east"))
        assertEquals(Server("x"), group.items.single()["main"])
        assertEquals("east", group.title)
    }

    @Test fun customAdaptersAndTrees() {
        val binder = gaml {
            registerSerializer<Server> { value, _, context -> context.serialize<String>(requireNotNull(value).name, "name") }
            registerDeserializer<Server> { node, _, context -> Server(requireNotNull(context.deserialize<String>(node, "name"))) }
        }
        val tree = yamlMapping { put("hosts", yamlSequence { add(YamlScalar("x")) }) }
        assertEquals(mapOf("hosts" to listOf(Server("x"))), binder.fromYamlTree<Map<String, List<Server>>>(tree))
        assertEquals("x", (binder.toYamlTree(Server("x")) as YamlScalar).asString())
    }

    @Test fun configUpgrade(@TempDir dir: Path) {
        val path = dir.resolve("config.yml")
        Files.writeString(path, "host: x\nversion: 1")
        val config = yamlConfig(path) {
            defaults("version: 2\nport: 9000".byteInputStream())
            versionPath("version")
            autoUpdate(true)
        }
        assertEquals(2, config.get<Int>("version"))
        assertNull(config.get<String>("missing"))
        assertEquals(Server("x", 9000), config.read<Server>())
    }
}

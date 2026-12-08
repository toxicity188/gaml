/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.tools.ToolProvider;
import java.net.*;
import java.nio.file.*;

import static org.junit.jupiter.api.Assertions.*;

class ReadmeTest {
    @TempDir
    Path directory;

    @Test
    void compilesAndRunsPublishedExample() throws Exception {
        var readme = Files.readString(Path.of("README.md"));
        var block = readme.split("```java\\R", 2)[1].split("```", 2)[0];
        var source = directory.resolve("Example.java");
        Files.writeString(source, """
                import io.github.toxicity188.gaml.*;
                import io.github.toxicity188.gaml.tree.*;
                import io.github.toxicity188.gaml.config.*;
                import io.github.toxicity188.gaml.adapter.*;
                import java.util.*;
                import java.io.*;
                import java.nio.file.*;
                import java.nio.charset.StandardCharsets;
                public class Example {
                """ + block + """
                public static int run(Path dir) throws Exception {
                    return example(dir).servers().get("primary").get(0).port();
                }
                }
                """);
        var classes = Path.of(Gaml.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "--release", "17",
                "-classpath", classes.toString(), source.toString()));
        try (var loader = new URLClassLoader(new URL[]{directory.toUri().toURL()}, getClass().getClassLoader())) {
            assertEquals(9090, loader.loadClass("Example").getMethod("run", Path.class).invoke(null, directory));
        }
        assertTrue(Files.readString(directory.resolve("config.yml")).contains("8080"));
    }
}

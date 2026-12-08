/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml;

import io.github.toxicity188.gaml.internal.yaml.YamlCodec;
import io.github.toxicity188.gaml.tree.*;
import io.github.toxicity188.gaml.config.YamlPath;
import io.github.toxicity188.gaml.exception.YamlParseException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TreeTest {
    @Test
    void commentsAndTypesSurviveEmission() {
        var input = "# header\n\nkey: '001' # inline\nvalue: 123456789012345678901234567890\nn: null\n# footer\n";
        var doc = YamlCodec.parse(input);
        var text = YamlCodec.emit(doc);
        var map = (YamlMapping) YamlCodec.parse(text).root();
        assertEquals(doc.root().comments(), map.comments());
        assertEquals(((YamlMapping) doc.root()).keyComments("key"), map.keyComments("key"));
        assertTrue(text.contains("# inline"));
        assertTrue(text.contains("# footer"));
        assertEquals("001", assertInstanceOf(YamlScalar.class, map.get("key")).value());
        assertInstanceOf(YamlNull.class, map.get("n"));
        assertNull(map.get("missing"));
    }

    @Test
    void ownershipAndLiveViews() {
        var map = new YamlMapping();
        var entries = map.entries();
        var seq = new YamlSequence();
        map.put("x", seq);
        assertThrows(IllegalArgumentException.class, () -> seq.add(map));
        assertThrows(IllegalArgumentException.class, () -> map.put("y", seq));
        assertThrows(UnsupportedOperationException.class, () -> entries.entrySet().iterator().next().setValue(new YamlNull()));
        assertNotSame(seq, map.deepCopy().get("x"));
        assertEquals(YamlPath.of("a.b").index(0).child("c"), YamlPath.parse("a\\.b[0].c"));
    }

    @Test
    void rootCommentsAndSeparatedDocumentHeaderSurvive() {
        for (var input : new String[]{"# heading\n5 # scalar\n", "# heading\n[1, 2] # list\n",
                "# heading\n\n# first key\na: 1\n", "# heading\n"}) {
            var doc = YamlCodec.parse(input);
            var emitted = YamlCodec.emit(doc);
            assertTrue(emitted.contains("# heading"), emitted);
            assertTrue(doc.root().comments().before().contains(" heading"), emitted);
            if (input.contains("# scalar")) assertTrue(emitted.contains("# scalar"), emitted);
            if (input.contains("# list")) assertTrue(emitted.contains("# list"), emitted);
            if (input.contains("# first key"))
                assertTrue(((YamlMapping) doc.root()).keyComments("a").before().contains(" first key"));
        }
    }

    @Test
    void rejectsUnsupportedInputs() {
        for (var text : new String[]{"a: 1\na: 2", "&a [*a]", "!evil x", "---\na\n---\nb", "<<: {}",
                "[".repeat(101) + "]".repeat(101)})
            assertThrows(YamlParseException.class, () -> YamlCodec.parse(text), text);
    }

    @Test
    void finiteNumbersStringsAndRepeatedAliasesRoundTrip() {
        var doc = YamlCodec.parse("a: &shared ['true', 'null', '001', 1.0000000000000000001]\nb: *shared\n");
        var map = (YamlMapping) YamlCodec.parse(YamlCodec.emit(doc)).root();
        var first = assertInstanceOf(YamlSequence.class, map.get("a"));
        var second = assertInstanceOf(YamlSequence.class, map.get("b"));
        assertNotSame(first, second);
        assertEquals("true", ((YamlScalar) first.get(0)).value());
        assertEquals("null", ((YamlScalar) first.get(1)).value());
        assertEquals("001", ((YamlScalar) first.get(2)).value());
        assertEquals(new java.math.BigDecimal("1.0000000000000000001"), ((YamlScalar) second.get(3)).value());
    }

    @Test
    void enforcesConfiguredResourceLimits() {
        assertThrows(YamlParseException.class, () -> YamlCodec.parse("x".repeat(YamlCodec.LIMIT + 1)));
        assertThrows(YamlParseException.class, () -> YamlCodec.parse("base: &base []\nrefs: [" + "*base,".repeat(51) + "]"));
        assertThrows(YamlParseException.class, () -> YamlCodec.parse("[" + "1,".repeat(100_000) + "]"));
        assertThrows(YamlParseException.class, () -> YamlCodec.parse("{1: a, '1': b}"));
        assertThrows(YamlParseException.class, () -> YamlCodec.parse("? [a,b]\n: value"));
        assertThrows(YamlParseException.class, () -> YamlCodec.parse(".inf"));
    }
}

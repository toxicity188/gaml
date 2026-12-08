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

import java.math.BigDecimal;
import java.math.BigInteger;

import static org.junit.jupiter.api.Assertions.*;

class TreeTest {
    @Test
    void typedAccessAndFactoriesPreserveKindsAndOwnership() {
        var text = new YamlScalar("001");
        var source = YamlSequence.of(text, new YamlNull());
        var mapping = YamlMapping.of(java.util.Map.of("labels", source));
        var labels = mapping.get("labels").asSequence();
        assertTrue(mapping.isMapping());
        assertTrue(labels.isSequence());
        assertTrue(labels.get(0).isScalar());
        assertTrue(labels.get(1).isNull());
        assertSame(mapping, mapping.asMapping());
        assertNotSame(source, labels);
        assertNotSame(text, labels.get(0));
        assertEquals("001", labels.get(0).asScalar().asString());
        assertTrue(new YamlScalar(true).asBoolean());
        assertThrows(IllegalStateException.class, labels::asScalar);
        assertThrows(IllegalStateException.class, labels.get(1)::asMapping);
        assertThrows(IllegalStateException.class, text::asInt);
        assertThrows(IllegalStateException.class, text::asBoolean);
        assertThrows(IllegalStateException.class, new YamlScalar(1)::asString);
        source.remove(0);
        assertEquals(2, labels.size());
        assertThrows(IllegalArgumentException.class, () -> labels.add(mapping));
        assertThrows(IllegalArgumentException.class, () -> labels.add(labels.get(0)));
        assertThrows(NullPointerException.class, () -> YamlSequence.of(text, null));
    }

    @Test
    void scalarNumericAccessChecksRangeAndFraction() {
        var whole = new YamlScalar(new BigDecimal("42.0"));
        assertEquals(42, whole.asInt());
        assertEquals(42L, whole.asLong());
        assertEquals(42f, whole.asFloat());
        assertEquals(42d, whole.asDouble());
        assertEquals(BigInteger.valueOf(42), whole.asBigInteger());
        assertEquals(new BigDecimal("42.0"), whole.asBigDecimal());
        assertEquals(new BigDecimal("42"), new YamlScalar(42).asBigDecimal());
        assertEquals(Integer.MIN_VALUE, new YamlScalar(Integer.MIN_VALUE).asInt());
        assertEquals(Long.MAX_VALUE, new YamlScalar(Long.MAX_VALUE).asLong());
        assertThrows(ArithmeticException.class, new YamlScalar(2147483648L)::asInt);
        assertThrows(ArithmeticException.class, new YamlScalar(BigInteger.ONE.shiftLeft(63))::asLong);
        assertThrows(ArithmeticException.class, new YamlScalar(1.5)::asBigInteger);
        assertThrows(ArithmeticException.class, new YamlScalar(new BigDecimal("1e39"))::asFloat);
        assertThrows(ArithmeticException.class, new YamlScalar(new BigDecimal("1e309"))::asDouble);
        assertThrows(ArithmeticException.class, new YamlScalar(new BigDecimal("1e-50"))::asFloat);
        assertThrows(ArithmeticException.class, new YamlScalar(new BigDecimal("1e-330"))::asDouble);
    }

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

/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.internal.yaml;

import io.github.toxicity188.gaml.exception.YamlParseException;
import io.github.toxicity188.gaml.tree.*;
import org.snakeyaml.engine.v2.api.*;
import org.snakeyaml.engine.v2.api.lowlevel.*;
import org.snakeyaml.engine.v2.comments.*;
import org.snakeyaml.engine.v2.common.*;
import org.snakeyaml.engine.v2.nodes.*;
import org.snakeyaml.engine.v2.events.*;
import org.snakeyaml.engine.v2.schema.CoreSchema;
import org.snakeyaml.engine.v2.resolver.*;

import java.util.*;
import java.math.*;

/**
 * Single-document YAML 1.2 node bridge. Each invocation owns its parser and traversal state.
 *
 * @since 1.0.0
 */
public final class YamlCodec {
    public static final int LIMIT = 3_000_000;
    private static final CoreSchema SCHEMA = new CoreSchema() {
        @Override
        public ScalarResolver getScalarResolver() {
            return new CoreScalarResolver(false);
        }
    };
    private static final LoadSettings LOAD = LoadSettings.builder().setSchema(SCHEMA)
            .setParseComments(true).setCodePointLimit(LIMIT).setMaxAliasesForCollections(50).build();
    private static final DumpSettings DUMP = DumpSettings.builder().setSchema(new CoreSchema()).setDumpComments(true).build();
    private static final Set<String> TAGS = Set.of(Tag.STR.getValue(), Tag.INT.getValue(), Tag.FLOAT.getValue(),
            Tag.BOOL.getValue(), Tag.NULL.getValue(), Tag.SEQ.getValue(), Tag.MAP.getValue(), "!");

    private YamlCodec() {
    }

    public static YamlDocument parse(String input) {
        if (input.length() > LIMIT) throw new YamlParseException("Document exceeds character limit");
        try {
            int depth = 0;
            int documents = 0;
            int nodesSeen = 0;
            boolean rootComplete = false;
            var trailingInline = new ArrayList<String>();
            for (var event : new Parse(LOAD).parseString(input)) {
                if (event instanceof DocumentStartEvent && ++documents > 1)
                    throw new YamlParseException("Expected a single document");
                var tag = event instanceof ScalarEvent scalar ? scalar.getTag()
                        : event instanceof CollectionStartEvent start ? start.getTag() : Optional.<String>empty();
                if (tag.isPresent() && !TAGS.contains(tag.get())) throw new YamlParseException("Unsupported YAML tag");
                if ((event instanceof ScalarEvent || event instanceof CollectionStartEvent || event instanceof AliasEvent)
                        && ++nodesSeen > 100_000) throw new YamlParseException("Document exceeds node limit");
                if (event instanceof CollectionStartEvent && ++depth > 100)
                    throw new YamlParseException("Document exceeds depth limit");
                if (event instanceof CollectionEndEvent) depth--;
                if (depth == 0 && (event instanceof ScalarEvent || event instanceof CollectionEndEvent))
                    rootComplete = true;
                if (rootComplete && event instanceof CommentEvent comment && comment.getCommentType() == CommentType.IN_LINE)
                    trailingInline.add(comment.getValue());
            }
            var nodes = new Compose(LOAD).composeAllFromString(input).iterator();
            var root = nodes.hasNext() ? new Decoder().read(nodes.next(), 0) : new YamlNull();
            if (!trailingInline.isEmpty())
                root.comments(new YamlComments(root.comments().before(), trailingInline, root.comments().after()));
            if (root instanceof YamlMapping map && map.size() > 0) {
                var first = map.iterator().next().getKey();
                var entry = map.keyComments(first);
                int split = entry.before().lastIndexOf("\n") + 1;
                if (split > 0) {
                    map.comments(new YamlComments(entry.before().subList(0, split), map.comments().inline(), map.comments().after()));
                    map.keyComments(first, new YamlComments(entry.before().subList(split, entry.before().size()), entry.inline(), entry.after()));
                }
            }
            return new YamlDocument(root);
        } catch (YamlParseException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new YamlParseException("Invalid YAML document", e);
        }
    }

    private static final class Decoder {
        private final Set<Node> active = Collections.newSetFromMap(new IdentityHashMap<>());
        private int count;

        YamlElement read(Node node, int depth) {
            if (++count > 100_000 || depth > 100 || !active.add(node))
                throw error(node, "Cyclic or oversized YAML document");
            YamlElement result;
            if (node instanceof ScalarNode scalar) {
                try {
                    result = scalar(scalar);
                } catch (NumberFormatException e) {
                    throw new YamlParseException(error(node, "Invalid or unsupported numeric scalar").getMessage(), e);
                }
                result.style(scalar.getScalarStyle().name());
            } else if (node instanceof MappingNode mapping && node.getTag().equals(Tag.MAP)) {
                var map = new YamlMapping();
                for (var entry : mapping.getValue()) {
                    if (!(entry.getKeyNode() instanceof ScalarNode key))
                        throw error(node, "Complex mapping key");
                    var keyValue = read(key, depth + 1);
                    if (!(keyValue instanceof YamlScalar text) || key.isPlain() && key.getValue().equals("<<"))
                        throw error(key, "Unsupported mapping key");
                    var name = text.value().toString();
                    if (map.contains(name)) throw error(key, "Duplicate mapping key");
                    map.put(name, read(entry.getValueNode(), depth + 1));
                    map.keyComments(name, keyValue.comments());
                }
                result = map;
                map.style(mapping.getFlowStyle().name());
            } else if (node instanceof SequenceNode sequence && node.getTag().equals(Tag.SEQ)) {
                var list = new YamlSequence();
                for (var child : sequence.getValue()) list.add(read(child, depth + 1));
                result = list;
                list.style(sequence.getFlowStyle().name());
            } else if (node.getTag().equals(Tag.COMMENT)) result = new YamlNull();
            else throw error(node, "Unsupported YAML tag");
            result.comments(new YamlComments(lines(node.getBlockComments()), lines(node.getInLineComments()), lines(node.getEndComments())));
            node.getStartMark().ifPresent(m -> result.location(m.getLine() + 1, m.getColumn() + 1));
            active.remove(node);
            return result;
        }
    }

    private static YamlParseException error(Node node, String text) {
        return new YamlParseException(text + node.getStartMark().map(m -> " at " + (m.getLine() + 1) + ":" + (m.getColumn() + 1)).orElse(""));
    }

    private static YamlElement scalar(ScalarNode node) {
        var tag = node.getTag();
        var value = node.getValue();
        if (tag.equals(Tag.STR)) return new YamlScalar(value);
        if (tag.equals(Tag.NULL) && (value.isEmpty() || value.equals("~") || value.equalsIgnoreCase("null")))
            return new YamlNull();
        if (tag.equals(Tag.BOOL) && (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false")))
            return new YamlScalar(Boolean.parseBoolean(value));
        if (tag.equals(Tag.INT)) {
            if (value.startsWith("0x")) return new YamlScalar(new BigInteger(value.substring(2), 16));
            if (value.startsWith("0o")) return new YamlScalar(new BigInteger(value.substring(2), 8));
            return new YamlScalar(new BigInteger(value));
        }
        if (tag.equals(Tag.FLOAT)) return new YamlScalar(new BigDecimal(value));
        throw error(node, "Unsupported scalar tag or value");
    }

    private static List<String> lines(List<CommentLine> comments) {
        return comments == null ? List.of() : comments.stream().map(c -> c.getCommentType() == CommentType.BLANK_LINE ? "\n" : c.getValue()).toList();
    }

    private static List<CommentLine> lines(List<String> lines, CommentType type) {
        return lines.stream().map(s -> new CommentLine(Optional.empty(), Optional.empty(), s.equals("\n") ? "" : s,
                s.equals("\n") ? CommentType.BLANK_LINE : type)).toList();
    }

    private static void comments(Node node, YamlComments comments) {
        node.setBlockComments(lines(comments.before(), CommentType.BLOCK));
        node.setInLineComments(lines(comments.inline(), CommentType.IN_LINE));
        node.setEndComments(lines(comments.after(), CommentType.BLOCK));
    }

    public static String emit(YamlDocument document) {
        try {
            return emitRoot(document);
        } catch (RuntimeException e) {
            throw new YamlParseException("Cannot emit YAML document", e);
        }
    }

    private static String emitRoot(YamlDocument document) {
        var output = new StringBuilder();
        var metadata = document.root().comments();
        var root = encode(document.root());
        if (!metadata.inline().isEmpty() && document.root() instanceof YamlScalar scalar
                && scalar.value() instanceof String text && text.contains("\n"))
            root = new ScalarNode(Tag.STR, text, ScalarStyle.DOUBLE_QUOTED);
        comments(root, YamlComments.EMPTY);
        for (var line : metadata.before()) blockLine(output, line);
        new Dump(DUMP).dumpNode(root, new StreamDataWriter() {
            public void write(String value) {
                output.append(value);
            }

            public void write(String value, int offset, int length) {
                output.append(value, offset, offset + length);
            }
        });
        if (!metadata.inline().isEmpty()) {
            int end = output.length();
            if (end > 0 && output.charAt(end - 1) == '\n') output.setLength(end - 1);
            output.append(" #").append(metadata.inline().get(0)).append('\n');
            metadata.inline().stream().skip(1).forEach(line -> blockLine(output, line));
        }
        for (var line : metadata.after()) blockLine(output, line);
        return output.toString();
    }

    private static void blockLine(StringBuilder output, String line) {
        if (!line.equals("\n")) output.append('#').append(line);
        output.append('\n');
    }

    private static Node encode(YamlElement element) {
        Node result;
        if (element instanceof YamlMapping mapping) {
            var entries = new ArrayList<NodeTuple>();
            for (var entry : mapping) {
                var key = new ScalarNode(Tag.STR, entry.getKey(), entry.getKey().equals("<<") ? ScalarStyle.SINGLE_QUOTED : ScalarStyle.PLAIN);
                comments(key, mapping.keyComments(entry.getKey()));
                entries.add(new NodeTuple(key, encode(entry.getValue())));
            }
            result = new MappingNode(Tag.MAP, entries, flow(element));
        } else if (element instanceof YamlSequence sequence) {
            result = new SequenceNode(Tag.SEQ, sequence.elements().stream().map(YamlCodec::encode).toList(), flow(element));
        } else if (element instanceof YamlScalar scalar) {
            var v = scalar.value();
            var tag = v instanceof String ? Tag.STR : v instanceof Boolean ? Tag.BOOL : v instanceof BigInteger ? Tag.INT : Tag.FLOAT;
            result = new ScalarNode(tag, v.toString(), element.style().isEmpty() ? ScalarStyle.PLAIN : ScalarStyle.valueOf(element.style()));
        } else result = new ScalarNode(Tag.NULL, "null", ScalarStyle.PLAIN);
        comments(result, element.comments());
        return result;
    }

    private static FlowStyle flow(YamlElement element) {
        return element.style().isEmpty() ? FlowStyle.BLOCK : FlowStyle.valueOf(element.style());
    }
}

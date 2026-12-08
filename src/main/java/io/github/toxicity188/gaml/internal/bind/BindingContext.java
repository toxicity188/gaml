/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.internal.bind;

import io.github.toxicity188.gaml.adapter.*;
import io.github.toxicity188.gaml.tree.YamlElement;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Type;
import java.util.regex.Pattern;

public interface BindingContext extends SerializationContext, DeserializationContext {
    BindingContext at(Object segment);

    static YamlElement write(SerializationContext context, @Nullable Object value, Type type,
                             Object segment, @Nullable TypeAdapter<?> adapter) {
        if (context instanceof BindingContext binding)
            return binding.at(segment).serialize(value, type, "", adapter);
        return adapter == null ? context.serialize(value, type, segment.toString())
                : context.serialize(value, type, segment.toString(), adapter);
    }

    static <T> @Nullable T read(DeserializationContext context, YamlElement node, Type type,
                                Object segment, @Nullable TypeAdapter<?> adapter) {
        if (context instanceof BindingContext binding)
            return binding.at(segment).deserialize(node, type, "", adapter);
        return adapter == null ? context.deserialize(node, type, segment.toString())
                : context.deserialize(node, type, segment.toString(), adapter);
    }

    static String member(String path, String key) {
        if (Identifier.PATTERN.matcher(key).matches()) return path + "." + key;
        var result = new StringBuilder(path).append("[\"");
        for (int i = 0; i < key.length(); i++) {
            char character = key.charAt(i);
            if (character == '"' || character == '\\') result.append('\\');
            if (Character.isISOControl(character)) result.append(String.format("\\u%04x", (int) character));
            else result.append(character);
        }
        return result.append("\"]").toString();
    }

    final class Identifier {
        private static final Pattern PATTERN = Pattern.compile("[A-Za-z_][A-Za-z0-9_-]*");

        private Identifier() {
        }
    }
}

package io.github.toxicity188.gaml.internal.config;

import io.github.toxicity188.gaml.config.YamlPath;
import io.github.toxicity188.gaml.exception.ConfigUpdateException;
import io.github.toxicity188.gaml.tree.*;

import java.util.*;

public final class Paths {
    private Paths() {
    }

    private static YamlElement next(YamlElement node, Object segment, YamlPath path) {
        if (node instanceof YamlMapping m && segment instanceof String s) return m.get(s);
        if (node instanceof YamlSequence list && segment instanceof Integer i) return list.get(i);
        throw new ConfigUpdateException("Incompatible path " + path);
    }

    public static YamlElement get(YamlMapping root, YamlPath path) {
        YamlElement node = root;
        for (var part : path.segments()) {
            if (node == null) return null;
            node = next(node, part, path);
        }
        return node;
    }

    public static YamlElement change(YamlMapping root, YamlPath path, YamlElement value) {
        var parts = path.segments();
        if (parts.isEmpty()) throw new ConfigUpdateException("Cannot change root through path");
        YamlElement parent = root;
        for (int i = 0; i < parts.size() - 1; i++) {
            var part = parts.get(i);
            var child = next(parent, part, path);
            if (child == null) {
                if (value == null) return null;
                if (parts.subList(i + 1, parts.size()).stream().anyMatch(Integer.class::isInstance))
                    throw new ConfigUpdateException("Cannot synthesize sequence at " + path);
                child = new YamlMapping();
                ((YamlMapping) parent).put((String) part, child);
            }
            parent = child;
        }
        var last = parts.get(parts.size() - 1);
        if (last instanceof String key && parent instanceof YamlMapping m)
            return value == null ? m.remove(key) : m.put(key, value);
        if (last instanceof Integer index && parent instanceof YamlSequence s)
            return value == null ? s.remove(index) : s.set(index, value);
        throw new ConfigUpdateException("Incompatible path " + path);
    }

    public static YamlMapping keyParent(YamlMapping root, YamlPath path) {
        var parts = path.segments();
        if (parts.isEmpty() || !(parts.get(parts.size() - 1) instanceof String)) return null;
        return (YamlMapping) get(root, new YamlPath(parts.subList(0, parts.size() - 1)));
    }
}

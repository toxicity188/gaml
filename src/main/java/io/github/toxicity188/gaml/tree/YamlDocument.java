/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.tree;

import java.util.Objects;

/**
 * Owns a live root. Root comments include document header and footer where attached by the codec.
 *
 * @param root live document root, including document header and footer metadata
 *
 * @since 1.0.0
 */
public record YamlDocument(YamlElement root) {
    /**
     * Retains the supplied live root.
     *
     * <pre>{@code
     * var doc = new YamlDocument(new YamlScalar("ready"));
     * }</pre>
     *
     * @param root live document root, including document header and footer metadata
     *
     * @since 1.0.0
     */
    public YamlDocument {
        Objects.requireNonNull(root);
    }

    /**
     * <pre>{@code
     * var editable = gaml.parse("port: 8080").deepCopy();
     * editable.root().asMapping().put("port", new YamlScalar(9090));
     * }</pre>
     *
     * @return an independent document including its root and presentation metadata
     *
     * @since 1.0.0
     */
    public YamlDocument deepCopy() {
        return new YamlDocument(root.deepCopy());
    }
}

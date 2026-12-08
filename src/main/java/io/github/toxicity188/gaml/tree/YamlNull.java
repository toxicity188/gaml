/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.tree;

/**
 * Explicit YAML null with independent presentation metadata.
 *
 * @since 1.0.0
 */
public final class YamlNull extends YamlElement {
    /**
     * {@inheritDoc}
     *
     * <pre>{@code
     * YamlNull detached = new YamlNull().deepCopy();
     * }</pre>
     */
    @Override
    public YamlNull deepCopy() {
        return metadata(new YamlNull());
    }
}

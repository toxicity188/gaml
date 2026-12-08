package io.github.toxicity188.gaml.tree;

import java.util.Objects;

/**
 * Owns a live root. Root comments include document header and footer where attached by the codec.
 *
 * @param root live document root, including document header and footer metadata
 */
public record YamlDocument(YamlElement root) {
    /**
     * Retains the supplied live root.
     *
     * @param root live document root, including document header and footer metadata
     */
    public YamlDocument {
        Objects.requireNonNull(root);
    }

    /**
     * @return an independent document including its root and presentation metadata
     */
    public YamlDocument deepCopy() {
        return new YamlDocument(root.deepCopy());
    }
}

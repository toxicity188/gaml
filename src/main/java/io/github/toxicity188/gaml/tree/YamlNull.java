package io.github.toxicity188.gaml.tree;

/**
 * Explicit YAML null with independent presentation metadata.
 */
public final class YamlNull extends YamlElement {
    public YamlNull deepCopy() {
        return metadata(new YamlNull());
    }
}

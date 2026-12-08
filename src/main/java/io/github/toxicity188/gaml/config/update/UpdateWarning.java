package io.github.toxicity188.gaml.config.update;

import io.github.toxicity188.gaml.config.YamlPath;

/**
 * Describes a preserved mismatch.
 *
 * @param path    path of the preserved value
 * @param message reason for the warning
 */
public record UpdateWarning(YamlPath path, String message) {
}

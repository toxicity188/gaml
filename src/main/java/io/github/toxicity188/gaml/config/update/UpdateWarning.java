/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.config.update;

import io.github.toxicity188.gaml.config.YamlPath;

/**
 * Describes a preserved mismatch.
 *
 * <pre>{@code
 * for (var warning : result.warnings()) {
 *     System.out.println(warning.path() + ": " + warning.message());
 * }
 * }</pre>
 *
 * @param path    path of the preserved value
 * @param message reason for the warning
 *
 * @since 1.0.0
 */
public record UpdateWarning(YamlPath path, String message) {
}

/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.exception;

/**
 * Reports a ConfigUpdate failure.
 *
 * @since 1.0.0
 */
public class ConfigUpdateException extends GamlException {
    /**
     * Creates an exception retaining the supplied diagnostic and any underlying cause.
     *
     * <pre>{@code
     * throw new ConfigUpdateException("Invalid server setting");
     * }</pre>
     *
     * @param message bounded diagnostic message
     *
     * @since 1.0.0
     */
    public ConfigUpdateException(String message) {
        super(message);
    }

    /**
     * Creates an exception retaining the supplied diagnostic and any underlying cause.
     *
     * <pre>{@code
     * throw new ConfigUpdateException("Invalid server setting", cause);
     * }</pre>
     *
     * @param message bounded diagnostic message
     * @param cause   underlying failure
     *
     * @since 1.0.0
     */
    public ConfigUpdateException(String message, Throwable cause) {
        super(message, cause);
    }
}

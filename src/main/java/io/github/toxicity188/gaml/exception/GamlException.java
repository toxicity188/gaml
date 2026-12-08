/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.exception;

/**
 * Reports a library failure.
 *
 * @since 1.0.0
 */
public class GamlException extends RuntimeException {
    /**
     * Creates an exception retaining the supplied diagnostic and any underlying cause.
     *
     * <pre>{@code
     * throw new GamlException("Invalid server setting");
     * }</pre>
     *
     * @param message bounded diagnostic message
     *
     * @since 1.0.0
     */
    public GamlException(String message) {
        super(message);
    }

    /**
     * Creates an exception retaining the supplied diagnostic and any underlying cause.
     *
     * <pre>{@code
     * throw new GamlException("Invalid server setting", cause);
     * }</pre>
     *
     * @param message bounded diagnostic message
     * @param cause   underlying failure
     *
     * @since 1.0.0
     */
    public GamlException(String message, Throwable cause) {
        super(message, cause);
    }
}

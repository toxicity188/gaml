package io.github.toxicity188.gaml.exception;

/**
 * Reports a library failure.
 */
public class GamlException extends RuntimeException {
    /**
     * Creates an exception retaining the supplied diagnostic and any underlying cause.
     *
     * @param message bounded diagnostic message
     */
    public GamlException(String message) {
        super(message);
    }

    /**
     * Creates an exception retaining the supplied diagnostic and any underlying cause.
     *
     * @param message bounded diagnostic message
     * @param cause   underlying failure
     */
    public GamlException(String message, Throwable cause) {
        super(message, cause);
    }
}

package io.github.toxicity188.gaml.exception;

/**
 * Reports a ConfigUpdate failure.
 */
public class ConfigUpdateException extends GamlException {
    /**
     * Creates an exception retaining the supplied diagnostic and any underlying cause.
     *
     * @param message bounded diagnostic message
     */
    public ConfigUpdateException(String message) {
        super(message);
    }

    /**
     * Creates an exception retaining the supplied diagnostic and any underlying cause.
     *
     * @param message bounded diagnostic message
     * @param cause   underlying failure
     */
    public ConfigUpdateException(String message, Throwable cause) {
        super(message, cause);
    }
}

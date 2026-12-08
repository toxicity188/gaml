package io.github.toxicity188.gaml.exception;

/**
 * Reports a YamlBinding failure.
 */
public class YamlBindingException extends GamlException {
    /**
     * Creates an exception retaining the supplied diagnostic and any underlying cause.
     *
     * @param message bounded diagnostic message
     */
    public YamlBindingException(String message) {
        super(message);
    }

    /**
     * Creates an exception retaining the supplied diagnostic and any underlying cause.
     *
     * @param message bounded diagnostic message
     * @param cause   underlying failure
     */
    public YamlBindingException(String message, Throwable cause) {
        super(message, cause);
    }
}

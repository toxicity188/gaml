package io.github.toxicity188.gaml.exception;

/**
 * Reports a YamlParse failure.
 */
public class YamlParseException extends GamlException {
    /**
     * Creates an exception retaining the supplied diagnostic and any underlying cause.
     *
     * @param message bounded diagnostic message
     */
    public YamlParseException(String message) {
        super(message);
    }

    /**
     * Creates an exception retaining the supplied diagnostic and any underlying cause.
     *
     * @param message bounded diagnostic message
     * @param cause   underlying failure
     */
    public YamlParseException(String message, Throwable cause) {
        super(message, cause);
    }
}

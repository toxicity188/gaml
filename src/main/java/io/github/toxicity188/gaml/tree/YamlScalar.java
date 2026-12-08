/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.tree;

import java.math.*;
import java.util.Objects;

/**
 * Exact scalar with an immutable String, Boolean, BigInteger or BigDecimal payload.
 *
 * @since 1.0.0
 */
public final class YamlScalar extends YamlElement {
    private final Object value;

    /**
     * Creates a scalar with an immutable payload. Numeric inputs must be supported finite values.
     *
     * @param value scalar payload
     *
     * @since 1.0.0
     */
    public YamlScalar(String value) {
        this.value = Objects.requireNonNull(value);
    }

    /**
     * Creates a scalar with an immutable payload. Numeric inputs must be supported finite values.
     *
     * @param value scalar payload
     *
     * @since 1.0.0
     */
    public YamlScalar(boolean value) {
        this.value = value;
    }

    /**
     * Creates a scalar with an immutable payload. Numeric inputs must be supported finite values.
     *
     * @param value scalar payload
     *
     * @since 1.0.0
     */
    public YamlScalar(Number value) {
        Objects.requireNonNull(value);
        if (value instanceof BigInteger || value instanceof BigDecimal) this.value = value;
        else if (value instanceof Float || value instanceof Double) this.value = new BigDecimal(value.toString());
        else if (value instanceof Byte || value instanceof Short || value instanceof Integer || value instanceof Long)
            this.value = BigInteger.valueOf(value.longValue());
        else throw new IllegalArgumentException("Unsupported number type");
    }

    /**
     * Returns the immutable scalar payload.
     *
     * @return a String, Boolean, BigInteger or BigDecimal
     *
     * @since 1.0.0
     */
    public Object value() {
        return value;
    }

    public YamlScalar deepCopy() {
        return metadata(value instanceof String s ? new YamlScalar(s) : value instanceof Boolean b
                ? new YamlScalar(b) : new YamlScalar((Number) value));
    }
}

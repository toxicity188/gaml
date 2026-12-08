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
     * <pre>{@code
     * var host = new YamlScalar("localhost");
     * }</pre>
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
     * <pre>{@code
     * var enabled = new YamlScalar(true);
     * }</pre>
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
     * <pre>{@code
     * var port = new YamlScalar(8080);
     * }</pre>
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
     * <pre>{@code
     * Object value = new YamlScalar("ready").value();
     * }</pre>
     *
     * @return a String, Boolean, BigInteger or BigDecimal
     *
     * @since 1.0.0
     */
    public Object value() {
        return value;
    }

    /**
     * Returns the scalar value as String.
     *
     * <pre>{@code
     * String host = new YamlScalar("localhost").asString();
     * }</pre>
     *
     * @return the exact value
     * @throws IllegalStateException if this is not a string scalar
     *
     * @since 1.0.0
     */
    public String asString() {
        if (value instanceof String text) return text;
        throw new IllegalStateException("Expected a string scalar");
    }

    /**
     * Returns the scalar value as boolean.
     *
     * <pre>{@code
     * boolean enabled = new YamlScalar(true).asBoolean();
     * }</pre>
     *
     * @return the exact value
     * @throws IllegalStateException if this is not a boolean scalar
     *
     * @since 1.0.0
     */
    public boolean asBoolean() {
        if (value instanceof Boolean flag) return flag;
        throw new IllegalStateException("Expected a boolean scalar");
    }

    /**
     * Returns the scalar value as int.
     *
     * <pre>{@code
     * int port = new YamlScalar(8080).asInt();
     * }</pre>
     *
     * @return the exact value
     * @throws IllegalStateException if this is not a numeric scalar
     * @throws ArithmeticException if the value is fractional or outside the 32-bit range
     *
     * @since 1.0.0
     */
    public int asInt() {
        return asBigDecimal().intValueExact();
    }

    /**
     * Returns the scalar value as long.
     *
     * <pre>{@code
     * long timeout = new YamlScalar(3000).asLong();
     * }</pre>
     *
     * @return the exact value
     * @throws IllegalStateException if this is not a numeric scalar
     * @throws ArithmeticException if the value is fractional or outside the 64-bit range
     *
     * @since 1.0.0
     */
    public long asLong() {
        return asBigDecimal().longValueExact();
    }

    /**
     * Returns the scalar value as float.
     *
     * <pre>{@code
     * float ratio = new YamlScalar(new BigDecimal("0.5")).asFloat();
     * }</pre>
     *
     * @return the rounded numeric value
     * @throws IllegalStateException if this is not a numeric scalar
     * @throws ArithmeticException if the value is rounded to infinity or a nonzero value rounds to zero
     *
     * @since 1.0.0
     */
    public float asFloat() {
        var number = asBigDecimal();
        float result = number.floatValue();
        if (!Float.isFinite(result) || (result == 0 && number.signum() != 0))
            throw new ArithmeticException("Numeric value out of float range");
        return result;
    }

    /**
     * Returns the scalar value as double.
     *
     * <pre>{@code
     * double ratio = new YamlScalar(new BigDecimal("0.5")).asDouble();
     * }</pre>
     *
     * @return the rounded numeric value
     * @throws IllegalStateException if this is not a numeric scalar
     * @throws ArithmeticException if the value is rounded to infinity or a nonzero value rounds to zero
     *
     * @since 1.0.0
     */
    public double asDouble() {
        var number = asBigDecimal();
        double result = number.doubleValue();
        if (!Double.isFinite(result) || (result == 0 && number.signum() != 0))
            throw new ArithmeticException("Numeric value out of double range");
        return result;
    }

    /**
     * Returns the scalar value as BigInteger.
     *
     * <pre>{@code
     * BigInteger value = gaml.parse("9223372036854775808").root().asScalar().asBigInteger();
     * }</pre>
     *
     * @return the exact value
     * @throws IllegalStateException if this is not a numeric scalar
     * @throws ArithmeticException if the value is fractional
     *
     * @since 1.0.0
     */
    public BigInteger asBigInteger() {
        return value instanceof BigInteger integer ? integer : asBigDecimal().toBigIntegerExact();
    }

    /**
     * Returns the scalar value as BigDecimal.
     *
     * <pre>{@code
     * BigDecimal ratio = gaml.parse("0.125").root().asScalar().asBigDecimal();
     * }</pre>
     *
     * @return the exact value
     * @throws IllegalStateException if this is not a numeric scalar
     *
     * @since 1.0.0
     */
    public BigDecimal asBigDecimal() {
        if (value instanceof BigDecimal decimal) return decimal;
        if (value instanceof BigInteger integer) return new BigDecimal(integer);
        throw new IllegalStateException("Expected a numeric scalar");
    }

    public YamlScalar deepCopy() {
        return metadata(value instanceof String s ? new YamlScalar(s) : value instanceof Boolean b
                ? new YamlScalar(b) : new YamlScalar((Number) value));
    }
}

/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.adapter;

import io.github.toxicity188.gaml.Gaml;
import io.github.toxicity188.gaml.reflect.TypeToken;

/**
 * Returns an adapter for a supported type, or null to continue lookup.
 *
 * @since 1.0.0
 */
public interface TypeAdapterFactory {
    /**
     * Selects an adapter for the complete requested type.
     *
     * <pre>{@code
     * // Inside create, use the next adapter for supported types:
     * return type.getRawType() == String.class ? gaml.getDelegateAdapter(this, type) : null;
     * }</pre>
     *
     * @param <T>  requested Java type
     * @param gaml owning binding configuration
     * @param type complete requested Java type
     * @return the selected adapter, or null to continue resolution
     *
     * @since 1.0.0
     */
    <T> @org.jetbrains.annotations.Nullable TypeAdapter<T> create(Gaml gaml, TypeToken<T> type);
}

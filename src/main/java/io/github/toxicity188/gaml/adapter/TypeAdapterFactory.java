package io.github.toxicity188.gaml.adapter;

import io.github.toxicity188.gaml.Gaml;
import io.github.toxicity188.gaml.reflect.TypeToken;

/**
 * Returns an adapter for a supported type, or null to continue lookup.
 */
public interface TypeAdapterFactory {
    /**
     * Selects an adapter for the complete requested type.
     *
     * @param <T>  requested Java type
     * @param gaml owning binding configuration
     * @param type complete requested Java type
     * @return the selected adapter, or null to continue resolution
     */
    <T> @org.jetbrains.annotations.Nullable TypeAdapter<T> create(Gaml gaml, TypeToken<T> type);
}

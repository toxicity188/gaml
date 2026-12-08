package io.github.toxicity188.gaml.annotation;

import java.lang.annotation.*;

/**
 * Declares yaml adapter metadata for reflective binding.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.METHOD, ElementType.RECORD_COMPONENT})
public @interface YamlAdapter {
    /**
     * @return property-local adapter class with an accessible no-argument constructor
     */
    Class<? extends io.github.toxicity188.gaml.adapter.TypeAdapter<?>> value();
}

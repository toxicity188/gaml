package io.github.toxicity188.gaml.annotation;

import java.lang.annotation.*;

/**
 * Declares yaml nullable metadata for reflective binding.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.METHOD, ElementType.RECORD_COMPONENT})
public @interface YamlNullable {
}

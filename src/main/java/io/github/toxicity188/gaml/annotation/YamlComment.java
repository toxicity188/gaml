package io.github.toxicity188.gaml.annotation;

import java.lang.annotation.*;

/**
 * Declares yaml comment metadata for reflective binding.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.METHOD, ElementType.RECORD_COMPONENT})
public @interface YamlComment {
    /**
     * @return block comment lines to emit before this property
     */
    String[] value();
}

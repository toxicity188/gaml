package io.github.toxicity188.gaml.annotation;

import java.lang.annotation.*;

/**
 * Declares serializedname metadata for reflective binding.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.METHOD, ElementType.RECORD_COMPONENT})
public @interface SerializedName {
    /**
     * @return primary serialized property name
     */
    String value();

    /**
     * @return alternate names accepted during reading
     */
    String[] alternate() default {};
}

package io.github.toxicity188.gaml.annotation;

import java.lang.annotation.*;

/**
 * Declares yaml constructor metadata for reflective binding.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.CONSTRUCTOR})
public @interface YamlConstructor {
}

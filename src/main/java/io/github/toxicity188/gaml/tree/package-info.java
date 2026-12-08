/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

/**
 * Mutable, comment-aware YAML tree nodes. Children and roots are live. Containers have one parent and require caller synchronization. Unless explicitly marked nullable, reference arguments and results must be non-null.
 *
 * @since 1.0.0
 */
@org.jetbrains.annotations.NotNullByDefault
package io.github.toxicity188.gaml.tree;

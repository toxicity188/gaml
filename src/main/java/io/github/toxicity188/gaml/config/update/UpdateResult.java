/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.config.update;

import java.util.*;

/**
 * Immutable report. Versions are absent for unversioned documents.
 *
 * @param previousVersion source version, absent for unversioned documents
 * @param currentVersion  target version, absent for unversioned documents
 * @param changes         value, presentation or ordering changes
 * @param warnings        preserved mismatches
 *
 * @since 1.0.0
 */
public record UpdateResult(OptionalInt previousVersion, OptionalInt currentVersion,
                           List<ConfigChange> changes, List<UpdateWarning> warnings) {
    /**
     * Copies the change and warning lists.
     *
     * @param previousVersion source version, absent for unversioned documents
     * @param currentVersion  target version, absent for unversioned documents
     * @param changes         value, presentation or ordering changes
     * @param warnings        preserved mismatches
     *
     * @since 1.0.0
     */
    public UpdateResult {
        changes = List.copyOf(changes);
        warnings = List.copyOf(warnings);
    }

    /**
     * @return true when a value, comment or key order changed
     *
     * @since 1.0.0
     */
    public boolean changed() {
        return !changes.isEmpty();
    }
}

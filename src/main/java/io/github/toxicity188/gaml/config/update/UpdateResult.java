package io.github.toxicity188.gaml.config.update;

import java.util.*;

/**
 * Immutable report. Versions are absent for unversioned documents.
 *
 * @param previousVersion source version, absent for unversioned documents
 * @param currentVersion  target version, absent for unversioned documents
 * @param changes         value, presentation or ordering changes
 * @param warnings        preserved mismatches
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
     */
    public UpdateResult {
        changes = List.copyOf(changes);
        warnings = List.copyOf(warnings);
    }

    /**
     * @return true when a value, comment or key order changed
     */
    public boolean changed() {
        return !changes.isEmpty();
    }
}

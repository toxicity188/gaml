package io.github.toxicity188.gaml.config.update;

/**
 * Changes a detached working document. External side effects cannot be rolled back.
 */
@FunctionalInterface
public interface ConfigMigration {
    /**
     * Changes the detached working document within one migration edge.
     *
     * @param context current operation context
     * @throws Exception if the migration cannot complete; its document changes are discarded
     */
    void migrate(MigrationContext context) throws Exception;
}

/*
 * This source file is part of gaml.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE.md file for the full license text.
 */

package io.github.toxicity188.gaml.config.update;

/**
 * Changes a detached working document. External side effects cannot be rolled back.
 *
 * @since 1.0.0
 */
@FunctionalInterface
public interface ConfigMigration {
    /**
     * Changes the detached working document within one migration edge.
     *
     * <pre>{@code
     * ConfigMigration renamePort = ctx -> {
     *     if (ctx.contains("port")) ctx.move("port", "server.port");
     * };
     * }</pre>
     *
     * @param context current operation context
     * @throws Exception if the migration cannot complete; its document changes are discarded
     *
     * @since 1.0.0
     */
    void migrate(MigrationContext context) throws Exception;
}

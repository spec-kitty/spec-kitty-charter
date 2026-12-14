package ai.speckitty.charter.packs.domain;

import java.util.Objects;

/**
 * A finding of a pack's load, or of a read of the pack, that stops neither. The detail names pack-relative paths only.
 *
 * @param code what was found
 * @param detail a sentence for the reader; it names pack-relative paths only
 */
public record Diagnostic(Code code, String detail) {

    /**
     * Diagnostic codes; part of the contract ({@code DiagnosticCode}). The {@link #token()} is the snake_case
     * wire spelling.
     */
    public enum Code {
        /**
         * The pack has no {@code pack.yaml}, or its {@code pack.yaml} declares no {@code pack_level}; the configured
         * level is used.
         */
        PACK_LEVEL_MISSING("pack_level_missing"),
        /** Legacy text in a slot of an unversioned pack descriptor (ADR-0066; reserved for #424). */
        PROMPT_SLOT_NOT_EMPTY("prompt_slot_not_empty"),
        /**
         * A file of the registered tree that is not pack content (an exclusion names it, or it is Markdown nothing
         * models): the registration does not hold it, and says so (#451).
         */
        FILE_NOT_HELD("file_not_held"),
        /**
         * A graph document of the pack cannot be read, so the pack item read serves no node (provenance, tags) for the
         * artifact: the document may hold the first declaration of its URN. The detail names the documents by
         * pack-relative path (operator ruling of 2026-12-13).
         */
        NODE_ATTRIBUTION_INDETERMINATE("node_attribution_indeterminate");

        private final String token;

        Code(String token) {
            this.token = token;
        }

        /**
         * The wire spelling of the code.
         *
         * @return the snake_case token, for example {@code pack_level_missing}
         */
        public String token() {
            return token;
        }
    }

    /**
     * Checks that both fields are present.
     *
     * @param code what was found
     * @param detail a sentence for the reader
     */
    public Diagnostic {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(detail, "detail");
    }
}

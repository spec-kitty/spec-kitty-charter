package ai.speckitty.charter.packs.infra.storage;

import ai.speckitty.charter.kernel.domain.guidance.Guidance;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The persistence shape of a procedure: a flat mirror of the fields of a sanitized {@code *.procedure.yaml}, not the
 * domain entity. Its record equality is the round-trip fidelity assertion: lists are order- and duplicate-sensitive,
 * and an absent optional differs from a present one.
 *
 * @param id the procedure's {@code id}
 * @param schemaVersion the {@code schema_version}
 * @param title the {@code title}
 * @param description the {@code description}
 * @param entryCondition the {@code entry_condition}
 * @param exitCondition the {@code exit_condition}
 * @param steps the {@code steps}, in authored order
 * @param notes the {@code notes}, when stated
 * @param guidance the {@code applicability} and {@code considerations}
 */
record ProcedureDso(
        String id,
        String schemaVersion,
        String title,
        String description,
        String entryCondition,
        String exitCondition,
        List<Step> steps,
        Optional<String> notes,
        Guidance guidance) {

    /**
     * Checks that the required fields are present and copies the lists.
     *
     * @param id the id
     * @param schemaVersion the schema version
     * @param title the title
     * @param description the description
     * @param entryCondition the entry condition
     * @param exitCondition the exit condition
     * @param steps the steps
     * @param notes the notes
     * @param guidance the {@code applicability} and {@code considerations}
     */
    ProcedureDso {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(schemaVersion, "schemaVersion");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(description, "description");
        Objects.requireNonNull(entryCondition, "entryCondition");
        Objects.requireNonNull(exitCondition, "exitCondition");
        Objects.requireNonNull(notes, "notes");
        steps = List.copyOf(steps);
        Objects.requireNonNull(guidance, "guidance");
    }

    /**
     * One step of a procedure.
     *
     * @param title the step's {@code title}
     * @param description the step's {@code description}, when stated
     * @param role the step's {@code role}, when stated
     * @param onSuccess the step's {@code on_success}, when stated
     * @param onFailure the step's {@code on_failure}, when stated
     */
    record Step(
            String title,
            Optional<String> description,
            Optional<String> role,
            Optional<String> onSuccess,
            Optional<String> onFailure) {
        /**
         * Checks that every component is present.
         *
         * @param title the title
         * @param description the description
         * @param role the role
         * @param onSuccess the on-success text
         * @param onFailure the on-failure text
         */
        Step {
            Objects.requireNonNull(title, "title");
            Objects.requireNonNull(description, "description");
            Objects.requireNonNull(role, "role");
            Objects.requireNonNull(onSuccess, "onSuccess");
            Objects.requireNonNull(onFailure, "onFailure");
        }
    }
}

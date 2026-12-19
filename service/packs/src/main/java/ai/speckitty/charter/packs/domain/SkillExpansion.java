package ai.speckitty.charter.packs.domain;

import ai.speckitty.charter.kernel.validation.Constraints;
import ai.speckitty.charter.kernel.validation.ModularRuleset;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The invocation a wrapper-form {@link Skill} stands for: exactly one of a command of the instrument that consumes the
 * skill (optionally naming that instrument) or a program, with the invocation's arguments.
 *
 * <p>The charter describes the invocation and does not execute it. Tokenising, substituting placeholders, executing,
 * choosing the executing instrument and any trust gate are the consumer's, and the charter keeps no list of
 * instruments, commands or programs (#807). Every value is kept as the file writes it.
 *
 * @param consumerCommand the {@code consumer_command}: a command of the consuming instrument, when written
 * @param instrument the {@code instrument} that command belongs to, when the author names it
 * @param program the {@code program}, any program, when written
 * @param arguments the {@code arguments}, in authored order, each an opaque item; empty when the file writes none
 */
public record SkillExpansion(
        Optional<String> consumerCommand,
        Optional<String> instrument,
        Optional<String> program,
        List<String> arguments) {

    private static final ModularRuleset<Fields> RULES = ModularRuleset.<Fields>emptyRules()
            .must(Constraints.of(
                    "A skill expansion needs exactly one of consumer_command or program.",
                    fields -> fields.consumerCommand.isPresent() != fields.program.isPresent()))
            .must(Constraints.of(
                    "A skill expansion names an instrument only beside its consumer_command.",
                    fields -> fields.instrument.isEmpty() || fields.consumerCommand.isPresent()))
            .must(Constraints.of(
                    "A skill expansion's consumer_command, instrument and program are not blank when written.",
                    fields -> fields.consumerCommand.filter(String::isBlank).isEmpty()
                            && fields.instrument.filter(String::isBlank).isEmpty()
                            && fields.program.filter(String::isBlank).isEmpty()));

    /**
     * Checks the fields.
     *
     * @param consumerCommand the consumer command, possibly empty
     * @param instrument the instrument, possibly empty
     * @param program the program, possibly empty
     * @param arguments the arguments, possibly empty, no item null
     * @throws ai.speckitty.charter.kernel.validation.ConstraintBreachException when neither or both of consumer command
     *     and program are written, an instrument is written beside a program, or a written name is blank
     */
    public SkillExpansion {
        Objects.requireNonNull(consumerCommand, "consumerCommand");
        Objects.requireNonNull(instrument, "instrument");
        Objects.requireNonNull(program, "program");
        arguments = List.copyOf(Objects.requireNonNull(arguments, "arguments"));
        RULES.guard(new Fields(consumerCommand, instrument, program));
    }

    /** The fields the rules read, before the record is assigned. */
    private record Fields(Optional<String> consumerCommand, Optional<String> instrument, Optional<String> program) {}
}

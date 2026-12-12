package ai.speckitty.charter.packs.infra.api;

import ai.speckitty.charter.api.model.ExplicitAllowances;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.guidance.Allowances;
import ai.speckitty.charter.kernel.domain.guidance.ApplicabilityCondition;
import ai.speckitty.charter.kernel.domain.guidance.Consideration;
import ai.speckitty.charter.kernel.domain.guidance.Considerations;
import ai.speckitty.charter.kernel.domain.guidance.FacetReference;
import ai.speckitty.charter.kernel.domain.guidance.Guidance;
import ai.speckitty.charter.packs.domain.Directive;
import ai.speckitty.charter.packs.domain.Styleguide;
import ai.speckitty.charter.packs.domain.Tactic;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;

/**
 * The contract form of what a tactic, directive or styleguide says about where it pertains and how to weigh it (I-1):
 * its applicability conditions, its considerations and a directive's three-state allowances, in both directions. A
 * registration that breaks a rule the schema cannot state is refused {@code 422 validation_failed}.
 */
public final class GuidanceDtos {

    private GuidanceDtos() {}

    /**
     * The contract's considerations of an artifact that carries them: a tactic, a directive or a styleguide (I-1). An
     * effective read serves them when it is asked {@code include=considerations}.
     *
     * @param artifact the winning entity
     * @return its considerations; empty for any other kind
     */
    public static Optional<ai.speckitty.charter.api.model.Considerations> considerationsOf(CharterArtifact artifact) {
        return switch (artifact) {
            case Tactic tactic -> Optional.of(considerations(tactic.guidance().considerations()));
            case Directive directive ->
                Optional.of(considerations(directive.guidance().considerations()));
            case Styleguide styleguide ->
                Optional.of(considerations(styleguide.guidance().considerations()));
            default -> Optional.empty();
        };
    }

    /**
     * The contract's allowances of a directive.
     *
     * @param artifact the winning entity
     * @return its allowances; empty for any other kind
     */
    public static Optional<ExplicitAllowances> allowancesOf(CharterArtifact artifact) {
        return artifact instanceof Directive directive
                ? Optional.of(allowances(directive.allowances()))
                : Optional.empty();
    }

    /** The sections of the contract's considerations, each with its getter and setter. */
    private record Wire(
            Considerations.Section section,
            Function<
                            ai.speckitty.charter.api.model.Considerations,
                            @Nullable List<ai.speckitty.charter.api.model.Consideration>>
                    get,
            BiConsumer<
                            ai.speckitty.charter.api.model.Considerations,
                            List<ai.speckitty.charter.api.model.Consideration>>
                    set) {}

    private static final List<Wire> SECTIONS = List.of(
            new Wire(
                    Considerations.Section.IMPORTANCE,
                    ai.speckitty.charter.api.model.Considerations::getImportance,
                    ai.speckitty.charter.api.model.Considerations::setImportance),
            new Wire(
                    Considerations.Section.ENABLING_FORCES,
                    ai.speckitty.charter.api.model.Considerations::getEnablingForces,
                    ai.speckitty.charter.api.model.Considerations::setEnablingForces),
            new Wire(
                    Considerations.Section.RESISTING_FORCES,
                    ai.speckitty.charter.api.model.Considerations::getResistingForces,
                    ai.speckitty.charter.api.model.Considerations::setResistingForces),
            new Wire(
                    Considerations.Section.CONTRAINDICATIONS,
                    ai.speckitty.charter.api.model.Considerations::getContraindications,
                    ai.speckitty.charter.api.model.Considerations::setContraindications),
            new Wire(
                    Considerations.Section.BENEFITS,
                    ai.speckitty.charter.api.model.Considerations::getBenefits,
                    ai.speckitty.charter.api.model.Considerations::setBenefits),
            new Wire(
                    Considerations.Section.DISADVANTAGES,
                    ai.speckitty.charter.api.model.Considerations::getDisadvantages,
                    ai.speckitty.charter.api.model.Considerations::setDisadvantages),
            new Wire(
                    Considerations.Section.MITIGATIONS,
                    ai.speckitty.charter.api.model.Considerations::getMitigations,
                    ai.speckitty.charter.api.model.Considerations::setMitigations),
            new Wire(
                    Considerations.Section.RATIONALE,
                    ai.speckitty.charter.api.model.Considerations::getRationale,
                    ai.speckitty.charter.api.model.Considerations::setRationale),
            new Wire(
                    Considerations.Section.QUALIFICATIONS,
                    ai.speckitty.charter.api.model.Considerations::getQualifications,
                    ai.speckitty.charter.api.model.Considerations::setQualifications),
            new Wire(
                    Considerations.Section.ALTERNATIVES,
                    ai.speckitty.charter.api.model.Considerations::getAlternatives,
                    ai.speckitty.charter.api.model.Considerations::setAlternatives));

    // ---- domain -> contract -------------------------------------------------------------------------------------

    /**
     * The contract's conditions of an artifact, in authored order.
     *
     * @param guidance the artifact's guidance
     * @return its conditions
     */
    static List<ai.speckitty.charter.api.model.ApplicabilityCondition> applicability(Guidance guidance) {
        return guidance.applicability().stream()
                .map(condition -> new ai.speckitty.charter.api.model.ApplicabilityCondition(
                        condition.facet().written(),
                        ai.speckitty.charter.api.model.ApplicabilityCondition.ModeEnum.fromValue(
                                condition.mode().token()),
                        condition.values()))
                .toList();
    }

    /**
     * The contract's considerations of an artifact: each section it writes, the others null (unspecified).
     *
     * @param considerations the artifact's considerations
     * @return the contract's form
     */
    static ai.speckitty.charter.api.model.Considerations considerations(Considerations considerations) {
        ai.speckitty.charter.api.model.Considerations out = new ai.speckitty.charter.api.model.Considerations();
        for (Wire wire : SECTIONS) {
            if (considerations.sections().containsKey(wire.section())) {
                wire.set()
                        .accept(
                                out,
                                considerations.section(wire.section()).stream()
                                        .map(GuidanceDtos::entry)
                                        .toList());
            }
        }
        return out;
    }

    private static ai.speckitty.charter.api.model.Consideration entry(Consideration entry) {
        return new ai.speckitty.charter.api.model.Consideration(entry.text())
                .basis(entry.basis()
                        .map(basis -> ai.speckitty.charter.api.model.Consideration.BasisEnum.valueOf(basis.name()))
                        .orElse(null))
                .ref(entry.ref().orElse(null))
                .id(entry.id().orElse(null))
                .addresses(entry.addresses().isEmpty() ? null : entry.addresses())
                .artefact(entry.artefact().orElse(null));
    }

    /**
     * The contract's form of a directive's allowances in their state.
     *
     * @param allowances the directive's allowances
     * @return the contract's form
     */
    static ExplicitAllowances allowances(Allowances allowances) {
        return switch (allowances) {
            case Allowances.Specified specified ->
                new ExplicitAllowances(ExplicitAllowances.StateEnum.SPECIFIED, specified.allowances());
            case Allowances.NoneDeclared none ->
                new ExplicitAllowances(ExplicitAllowances.StateEnum.NONE_DECLARED, List.of())
                        .note(none.note().orElse(null))
                        .ref(none.ref().orElse(null));
            case Allowances.Unspecified unspecified ->
                new ExplicitAllowances(ExplicitAllowances.StateEnum.UNSPECIFIED, List.of());
        };
    }

    // ---- contract -> domain -------------------------------------------------------------------------------------

    /**
     * The guidance a registration writes; left-out members are empty.
     *
     * @param applicability the registration's conditions, when sent
     * @param considerations the registration's considerations, when sent
     * @return the guidance
     * @throws CharterRefusal {@code validation_failed} when a facet name is malformed
     */
    static Guidance guidance(
            @Nullable List<ai.speckitty.charter.api.model.ApplicabilityCondition> applicability,
            ai.speckitty.charter.api.model.@Nullable Considerations considerations) {
        List<ApplicabilityCondition> conditions = new ArrayList<>();
        List<ai.speckitty.charter.api.model.ApplicabilityCondition> written = OptionalLists.orEmpty(applicability);
        for (int i = 0; i < written.size(); i++) {
            ai.speckitty.charter.api.model.ApplicabilityCondition condition = written.get(i);
            try {
                conditions.add(new ApplicabilityCondition(
                        FacetReference.parse(condition.getFacet()),
                        ApplicabilityCondition.Mode.fromToken(
                                        condition.getMode().getValue())
                                .orElseThrow(),
                        items(condition.getValues(), "applicability[" + i + "].values")));
            } catch (IllegalArgumentException malformed) {
                throw new CharterRefusal(
                        RefusalCode.VALIDATION_FAILED, String.valueOf(malformed.getMessage()), malformed);
            }
        }
        return new Guidance(conditions, considerations == null ? Considerations.NONE : sections(considerations));
    }

    private static Considerations sections(ai.speckitty.charter.api.model.Considerations wire) {
        Map<Considerations.Section, List<Consideration>> sections = new EnumMap<>(Considerations.Section.class);
        for (Wire each : SECTIONS) {
            List<ai.speckitty.charter.api.model.Consideration> entries =
                    each.get().apply(wire);
            if (entries != null) {
                String where = "considerations." + each.section().token();
                List<ai.speckitty.charter.api.model.Consideration> checked = items(entries, where);
                List<Consideration> read = new ArrayList<>();
                for (int i = 0; i < checked.size(); i++) {
                    read.add(entry(checked.get(i), where + "[" + i + "]"));
                }
                sections.put(each.section(), read);
            }
        }
        return new Considerations(sections);
    }

    private static Consideration entry(ai.speckitty.charter.api.model.Consideration wire, String where) {
        return new Consideration(
                wire.getText(),
                Optional.ofNullable(wire.getBasis()).map(basis -> Consideration.Basis.valueOf(basis.name())),
                Optional.ofNullable(wire.getRef()),
                Optional.ofNullable(wire.getId()),
                items(wire.getAddresses(), where + ".addresses"),
                Optional.ofNullable(wire.getArtefact()));
    }

    /**
     * A directive registration's allowances; left out, they are unspecified.
     *
     * @param wire the registration's allowances, when sent
     * @return the allowances
     * @throws CharterRefusal {@code validation_failed} when the state and the members disagree
     */
    static Allowances allowances(@Nullable ExplicitAllowances wire) {
        if (wire == null) {
            return Allowances.UNSPECIFIED;
        }
        List<String> listed = items(wire.getAllowances(), "explicitAllowances.allowances");
        boolean noted = wire.getNote() != null || wire.getRef() != null;
        return switch (wire.getState()) {
            case SPECIFIED -> {
                if (listed.isEmpty() || noted) {
                    throw refused("specified allowances list at least one and carry no note or ref");
                }
                yield new Allowances.Specified(listed);
            }
            case NONE_DECLARED -> {
                if (!listed.isEmpty()) {
                    throw refused("allowances declared none list none");
                }
                yield new Allowances.NoneDeclared(
                        Optional.ofNullable(wire.getNote()), Optional.ofNullable(wire.getRef()));
            }
            case UNSPECIFIED -> {
                if (!listed.isEmpty() || noted) {
                    throw refused("unspecified allowances list none and carry no note or ref");
                }
                yield Allowances.UNSPECIFIED;
            }
        };
    }

    /**
     * A nested list of a registration, with no null item: the body guard checks only the top-level lists, so a null
     * here is refused the same way, naming the list and the item.
     */
    private static <T> List<T> items(@Nullable List<T> list, String where) {
        List<T> checked = OptionalLists.orEmpty(list);
        for (int i = 0; i < checked.size(); i++) {
            if (checked.get(i) == null) {
                throw new CharterRefusal(
                        RefusalCode.VALIDATION_FAILED,
                        "Item " + i + " of the " + where + " list is null; a list holds no null item.");
            }
        }
        return checked;
    }

    private static CharterRefusal refused(String rule) {
        return new CharterRefusal(RefusalCode.VALIDATION_FAILED, "explicitAllowances: " + rule + ".");
    }
}

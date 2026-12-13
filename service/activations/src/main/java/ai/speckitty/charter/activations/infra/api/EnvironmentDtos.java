package ai.speckitty.charter.activations.infra.api;

import ai.speckitty.charter.activations.domain.Applicability;
import ai.speckitty.charter.activations.domain.ArtifactRef;
import ai.speckitty.charter.activations.domain.StatedEnvironment;
import ai.speckitty.charter.api.model.ApplicabilityExpectation;
import ai.speckitty.charter.api.model.ApplicabilityFailure;
import ai.speckitty.charter.api.model.ApplicabilityOpen;
import ai.speckitty.charter.api.model.ApplicabilityPendingReplacement;
import ai.speckitty.charter.api.model.ApplicabilityReplacement;
import ai.speckitty.charter.api.model.Considerations;
import ai.speckitty.charter.api.model.EffectiveApplicability;
import ai.speckitty.charter.api.model.EnvironmentFact;
import ai.speckitty.charter.api.model.ExplicitAllowances;
import ai.speckitty.charter.api.model.InapplicableItem;
import ai.speckitty.charter.kernel.domain.guidance.Allowances;
import ai.speckitty.charter.kernel.domain.guidance.Consideration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import tools.jackson.databind.json.JsonMapper;

/** The wire form of a read's environment and of an item's applicability mark (I-1, D2, D3). */
final class EnvironmentDtos {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private EnvironmentDtos() {}

    /**
     * The wire form of an artifact's considerations, served on {@code include=considerations}: each section it
     * writes, the others null (unspecified). The same wire as the pack-scoped artifact read's.
     *
     * @param considerations the considerations
     * @return their wire form
     */
    static Considerations considerations(ai.speckitty.charter.kernel.domain.guidance.Considerations considerations) {
        Map<String, Object> sections = new LinkedHashMap<>();
        considerations
                .sections()
                .forEach((section, entries) -> sections.put(
                        camel(section.token()),
                        entries.stream().map(EnvironmentDtos::entry).toList()));
        return JSON.convertValue(sections, Considerations.class);
    }

    private static Map<String, Object> entry(Consideration entry) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("text", entry.text());
        entry.basis().ifPresent(basis -> out.put("basis", basis.name().toLowerCase(Locale.ROOT)));
        entry.ref().ifPresent(ref -> out.put("ref", ref));
        entry.id().ifPresent(id -> out.put("id", id));
        if (!entry.addresses().isEmpty()) {
            out.put("addresses", entry.addresses());
        }
        entry.artefact().ifPresent(artefact -> out.put("artefact", artefact));
        return out;
    }

    private static String camel(String token) {
        StringBuilder out = new StringBuilder();
        boolean upper = false;
        for (int i = 0; i < token.length(); i++) {
            char c = token.charAt(i);
            if (c == '_') {
                upper = true;
            } else {
                out.append(upper ? Character.toUpperCase(c) : c);
                upper = false;
            }
        }
        return out.toString();
    }

    /**
     * The wire form of a directive's allowances in their state.
     *
     * @param allowances the allowances
     * @return their wire form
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

    /**
     * The answer's {@code environment[]}.
     *
     * @param environment the read's environment
     * @return every fact, by facet
     */
    static List<EnvironmentFact> environment(StatedEnvironment environment) {
        return environment.facts().stream()
                .map(fact -> new EnvironmentFact(
                        fact.facet(),
                        List.copyOf(fact.values()),
                        EnvironmentFact.OriginEnum.fromValue(fact.origin().token()),
                        EnvironmentFact.ClassificationEnum.fromValue(
                                fact.classification().token())))
                .toList();
    }

    /**
     * The answer's {@code inapplicable[]}.
     *
     * @param inapplicable the items marked inapplicable
     * @return their wire form, in order
     */
    static List<InapplicableItem> inapplicable(List<ArtifactRef> inapplicable) {
        return inapplicable.stream()
                .map(ref -> new InapplicableItem(
                        InapplicableItem.KindEnum.fromValue(ref.kind().token()), ref.id()))
                .toList();
    }

    /**
     * An item's mark.
     *
     * @param mark the mark
     * @return its wire form
     */
    static EffectiveApplicability applicability(Applicability mark) {
        EffectiveApplicability wire = new EffectiveApplicability(
                EffectiveApplicability.OutcomeEnum.fromValue(mark.outcome().token()),
                mark.failed().stream()
                        .map(failed -> new ApplicabilityFailure(
                                failed.facet(),
                                new ApplicabilityExpectation(
                                        ApplicabilityExpectation.ModeEnum.fromValue(
                                                failed.expected().mode().token()),
                                        failed.expected().values()),
                                List.copyOf(failed.stated()),
                                ApplicabilityFailure.OriginEnum.fromValue(
                                        failed.origin().token())))
                        .toList(),
                open(mark.open()));
        mark.replacedBy()
                .map(overrider -> new ApplicabilityReplacement(
                        ApplicabilityReplacement.KindEnum.fromValue(
                                overrider.kind().token()),
                        overrider.id()))
                .ifPresent(wire::setReplacedBy);
        mark.replacementUndetermined()
                .map(pending -> new ApplicabilityPendingReplacement(
                        ApplicabilityPendingReplacement.KindEnum.fromValue(
                                pending.overrider().kind().token()),
                        pending.overrider().id(),
                        open(pending.open())))
                .ifPresent(wire::setReplacementUndetermined);
        return wire;
    }

    private static List<ApplicabilityOpen> open(List<Applicability.Open> open) {
        return open.stream()
                .map(each -> new ApplicabilityOpen(
                        each.facet(),
                        ApplicabilityOpen.ReasonEnum.fromValue(each.reason().token()),
                        each.values()))
                .toList();
    }
}

package ai.speckitty.charter.activations.infra.api;

import ai.speckitty.charter.activations.domain.Applicability;
import ai.speckitty.charter.activations.domain.ArtifactRef;
import ai.speckitty.charter.activations.domain.StatedEnvironment;
import ai.speckitty.charter.api.model.ApplicabilityExpectation;
import ai.speckitty.charter.api.model.ApplicabilityFailure;
import ai.speckitty.charter.api.model.ApplicabilityOpen;
import ai.speckitty.charter.api.model.EffectiveApplicability;
import ai.speckitty.charter.api.model.EnvironmentFact;
import ai.speckitty.charter.api.model.InapplicableItem;
import java.util.List;

/** The wire form of a read's environment and of an item's applicability mark (I-1, D2, D3). */
final class EnvironmentDtos {

    private EnvironmentDtos() {}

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
        return new EffectiveApplicability(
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
                mark.open().stream()
                        .map(open -> new ApplicabilityOpen(
                                open.facet(),
                                ApplicabilityOpen.ReasonEnum.fromValue(
                                        open.reason().token()),
                                open.values()))
                        .toList());
    }
}

package ai.speckitty.charter.profiles.infra.api;

import ai.speckitty.charter.api.model.ApplicabilityExpectation;
import ai.speckitty.charter.api.model.ApplicabilityFailure;
import ai.speckitty.charter.api.model.ApplicabilityOpen;
import ai.speckitty.charter.api.model.ApplicabilityPendingReplacement;
import ai.speckitty.charter.api.model.ApplicabilityReplacement;
import ai.speckitty.charter.api.model.EffectiveApplicability;
import ai.speckitty.charter.api.model.EnvironmentFact;
import ai.speckitty.charter.api.model.Link;
import ai.speckitty.charter.api.model.ProfileSelectionCandidate;
import ai.speckitty.charter.api.model.ProfileSelectionConsidered;
import ai.speckitty.charter.api.model.ProfileSelectionPin;
import ai.speckitty.charter.api.model.ProfileSelectionRead;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.profiles.application.ProfileSelectionService.Selection;
import ai.speckitty.charter.profiles.application.ProfileSelectionService.Subject;
import ai.speckitty.charter.profiles.domain.selection.Applicable;
import ai.speckitty.charter.profiles.domain.selection.ConditionMark;
import ai.speckitty.charter.profiles.domain.selection.Considered;
import ai.speckitty.charter.profiles.domain.selection.Fit;
import ai.speckitty.charter.profiles.domain.selection.Pick;
import ai.speckitty.charter.profiles.domain.selection.StatedFact;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriUtils;

/**
 * The wire form of a profile selection ({@code selectAgentProfile}, and {@code selectAgentProfileForStep}, whose role
 * is the step's and absent for a step that names none): the asked role, the environment it was asked in, each picked
 * profile with its pack, fit and mark, whether they tie, every profile considered, and the role's pin as a constraint
 * (I-1 A2). The links are built
 * under the base path the controllers are mapped under, the way {@link EffectiveProfileDtos} builds its own: the
 * answer's {@code self} is the request, with the {@code env} it stated and nothing else, and each candidate links
 * {@code effective-artifact}, its read under the activation.
 */
@Component
public class ProfileSelectionDtos {

    private static final String ACTIVATIONS = "activations";
    private static final String PROFILE = ArtifactKind.AGENT_PROFILE.token();
    private static final String SELECTION = "profile-selection";

    private final String basePath;

    /**
     * A mapper whose links start at the base path the controllers are mapped under.
     *
     * @param basePath the server prefix, for example {@code /api/v1}; a trailing {@code /} is ignored
     */
    @Autowired
    public ProfileSelectionDtos(@Value("${charter.api.base-path:/api/v1}") String basePath) {
        this.basePath = basePath.endsWith("/") ? basePath.substring(0, basePath.length() - 1) : basePath;
    }

    /**
     * The answer of a selection.
     *
     * @param selection what the application ring selected
     * @return the role, the environment, the candidates, the tie and the considered profiles
     */
    public ProfileSelectionRead read(Selection selection) {
        ProfileSelectionRead read = new ProfileSelectionRead(
                selection.environment().stream().map(ProfileSelectionDtos::fact).toList(),
                selection.picks().stream()
                        .map(pick -> candidate(pick, selection))
                        .toList(),
                selection.answer().considered().stream()
                        .map(considered -> considered(considered, selection.marks()))
                        .toList(),
                selection.tie(),
                Map.of("self", new Link(self(selection))));
        selection.subject().role().ifPresent(read::setRole);
        selection.pin().map(pin -> pin(pin, selection)).ifPresent(read::setPin);
        return read;
    }

    private ProfileSelectionPin pin(Considered pin, Selection selection) {
        ProfileSelectionPin wire =
                new ProfileSelectionPin(pin.profileId(), pin.pack(), effectiveArtifact(pin.profileId(), selection));
        ConditionMark mark = selection.marks().get(pin.profileId());
        if (mark != null) {
            wire.setApplicability(applicability(mark));
        }
        return wire;
    }

    private Map<String, Link> effectiveArtifact(String profileId, Selection selection) {
        Map<String, Link> links = new LinkedHashMap<>();
        links.put(
                "effective-artifact",
                new Link(href(ACTIVATIONS, selection.activationId(), "artifacts", PROFILE, profileId)));
        return links;
    }

    private ProfileSelectionCandidate candidate(Pick pick, Selection selection) {
        ProfileSelectionCandidate candidate = new ProfileSelectionCandidate(
                pick.profileId(), pick.pack(), fit(pick.fit()), effectiveArtifact(pick.profileId(), selection));
        ConditionMark mark = selection.marks().get(pick.profileId());
        if (mark != null) {
            candidate.setApplicability(applicability(mark));
        }
        return candidate;
    }

    private static EnvironmentFact fact(StatedFact fact) {
        return new EnvironmentFact(
                fact.facet(),
                fact.values(),
                EnvironmentFact.OriginEnum.fromValue(fact.origin()),
                EnvironmentFact.ClassificationEnum.fromValue(fact.classification()));
    }

    /** A mark's wire form, as the effective reads answer an item's. */
    static EffectiveApplicability applicability(ConditionMark mark) {
        EffectiveApplicability wire = new EffectiveApplicability(
                outcome(mark.outcome()),
                mark.failed().stream()
                        .map(failed -> new ApplicabilityFailure(
                                failed.facet(),
                                new ApplicabilityExpectation(
                                        ApplicabilityExpectation.ModeEnum.fromValue(failed.mode()), failed.expected()),
                                failed.stated(),
                                ApplicabilityFailure.OriginEnum.fromValue(failed.origin())))
                        .toList(),
                open(mark.open()));
        mark.replacedBy().map(ProfileSelectionDtos::replacement).ifPresent(wire::setReplacedBy);
        mark.replacementUndetermined()
                .map(pending -> new ApplicabilityPendingReplacement(
                        ApplicabilityPendingReplacement.KindEnum.fromValue(
                                pending.overrider().kind()),
                        pending.overrider().id(),
                        open(pending.open())))
                .ifPresent(wire::setReplacementUndetermined);
        return wire;
    }

    private static List<ApplicabilityOpen> open(List<ConditionMark.Open> open) {
        return open.stream()
                .map(condition -> new ApplicabilityOpen(
                        condition.facet(),
                        ApplicabilityOpen.ReasonEnum.fromValue(condition.reason()),
                        condition.values()))
                .toList();
    }

    private static ApplicabilityReplacement replacement(ConditionMark.Replacement overrider) {
        return new ApplicabilityReplacement(
                ApplicabilityReplacement.KindEnum.fromValue(overrider.kind()), overrider.id());
    }

    private static EffectiveApplicability.OutcomeEnum outcome(Applicable applicable) {
        return switch (applicable) {
            case APPLICABLE -> EffectiveApplicability.OutcomeEnum.APPLICABLE;
            case UNDETERMINED -> EffectiveApplicability.OutcomeEnum.UNDETERMINED;
            case INAPPLICABLE -> EffectiveApplicability.OutcomeEnum.INAPPLICABLE;
        };
    }

    private static ProfileSelectionConsidered considered(Considered considered, Map<String, ConditionMark> marks) {
        ProfileSelectionConsidered wire = new ProfileSelectionConsidered(
                considered.profileId(),
                considered.pack(),
                switch (considered.applicable()) {
                    case APPLICABLE -> ProfileSelectionConsidered.OutcomeEnum.APPLICABLE;
                    case UNDETERMINED -> ProfileSelectionConsidered.OutcomeEnum.UNDETERMINED;
                    case INAPPLICABLE -> ProfileSelectionConsidered.OutcomeEnum.INAPPLICABLE;
                },
                switch (considered.outcome()) {
                    case PICKED -> ProfileSelectionConsidered.SelectionEnum.PICKED;
                    case OUTRANKED -> ProfileSelectionConsidered.SelectionEnum.OUTRANKED;
                    case INAPPLICABLE -> ProfileSelectionConsidered.SelectionEnum.INAPPLICABLE;
                });
        ConditionMark mark = marks.get(considered.profileId());
        if (mark != null) {
            mark.replacedBy().map(ProfileSelectionDtos::replacement).ifPresent(wire::setReplacedBy);
        }
        return wire;
    }

    /** The wire token of a fit, by an exhaustive switch and never by name. */
    static ProfileSelectionCandidate.FitEnum fit(Fit fit) {
        return switch (fit) {
            case PRIMARY -> ProfileSelectionCandidate.FitEnum.PRIMARY;
            case ALT -> ProfileSelectionCandidate.FitEnum.ALT;
            case FALLBACK -> ProfileSelectionCandidate.FitEnum.FALLBACK;
        };
    }

    /**
     * The request: the role's path, or the step's, and the {@code env} it stated, one entry per facet in the order the
     * request first wrote it, each query value percent-encoded.
     */
    private String self(Selection selection) {
        List<String> query = new ArrayList<>();
        selection.env().forEach(entry -> query.add("env=" + encoded(entry)));
        String path = switch (selection.subject()) {
            case Subject.Role role -> href(ACTIVATIONS, selection.activationId(), "roles", role.name(), SELECTION);
            case Subject.Step step ->
                href(
                        ACTIVATIONS,
                        selection.activationId(),
                        "mission-types",
                        step.missionType(),
                        "actions",
                        step.action(),
                        SELECTION);
        };
        return query.isEmpty() ? path : path + "?" + String.join("&", query);
    }

    private static String encoded(String value) {
        return UriUtils.encodeQueryParam(value, StandardCharsets.UTF_8);
    }

    private String href(String... segments) {
        return basePath
                + Arrays.stream(segments)
                        .map(segment -> "/" + UriUtils.encodePathSegment(segment, StandardCharsets.UTF_8))
                        .collect(Collectors.joining());
    }
}

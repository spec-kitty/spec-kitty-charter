package ai.speckitty.charter.profiles.application;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.transport.EntityTags;
import ai.speckitty.charter.profiles.domain.selection.Candidates;
import ai.speckitty.charter.profiles.domain.selection.ConditionMark;
import ai.speckitty.charter.profiles.domain.selection.Considered;
import ai.speckitty.charter.profiles.domain.selection.Pick;
import ai.speckitty.charter.profiles.domain.selection.ProfileSelection;
import ai.speckitty.charter.profiles.domain.selection.SelectionAnswer;
import ai.speckitty.charter.profiles.domain.selection.StatedFact;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * {@code selectAgentProfile} (ruling D1 of slice G): which agent profile fills a role under an activation, and
 * {@code selectAgentProfileForStep} (FR-012): which fills the role one step names. The candidates, the pin and the
 * fallback in force come from {@link SelectionCandidates}, which refuses the activation, an unknown step and the
 * conflicts first; the selection is the domain's {@link ProfileSelection}, the same for both reads; this service refuses
 * a role nothing fills ({@code no_profile_matched}) and only then compares {@code If-None-Match}, so no refusal is a
 * {@code 304}.
 */
@Service
public final class ProfileSelectionService {

    private final SelectionCandidates source;

    /**
     * A service over the candidates port.
     *
     * @param source where the candidates of a role under an activation are read from
     */
    @Autowired
    public ProfileSelectionService(SelectionCandidates source) {
        this.source = Objects.requireNonNull(source, "source");
    }

    /**
     * Selects the profile that fills a role under an activation.
     *
     * @param activationId the activation's id, exactly as the request names it
     * @param role the asked role, never {@code generic}: the REST edge refuses it by pattern
     * @param env the request's {@code env} entries, verbatim
     * @param ifNoneMatch the {@code If-None-Match} header, verbatim; null when absent
     * @return the selection, or that the client holds the current representation
     * @throws CharterRefusal as the port refuses, then with {@code NO_PROFILE_MATCHED} when no profile in force fills the
     *     role, no fallback answers it, and the role is not pinned to a profile in force that takes it
     */
    public Outcome select(String activationId, String role, List<String> env, @Nullable String ifNoneMatch) {
        Objects.requireNonNull(activationId, "activationId");
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(env, "env");
        return answer(source.read(activationId, role, env), new Subject.Role(role), ifNoneMatch);
    }

    /**
     * Selects the profile of one step under an activation (FR-012): exactly what {@link #select} answers for the role the
     * step names. A step names a role and never a profile, and a substep never delegates to one, so the role is the only
     * source of the step's profile. A step that names no role is one any role may act on, so the fallback in force
     * answers it ({@link ProfileSelection#selectForAnyRole}).
     *
     * @param activationId the activation's id, exactly as the request names it
     * @param missionType the step's mission type
     * @param action the step
     * @param env the request's {@code env} entries, verbatim
     * @param ifNoneMatch the {@code If-None-Match} header, verbatim; null when absent
     * @return the selection, or that the client holds the current representation
     * @throws CharterRefusal as the port refuses, an unknown mission type or step included, then with
     *     {@code NO_PROFILE_MATCHED} as {@link #select} refuses, or for a step that names no role when no fallback is in
     *     force
     */
    public Outcome selectForStep(
            String activationId, String missionType, String action, List<String> env, @Nullable String ifNoneMatch) {
        Objects.requireNonNull(activationId, "activationId");
        Objects.requireNonNull(missionType, "missionType");
        Objects.requireNonNull(action, "action");
        Objects.requireNonNull(env, "env");
        SelectionCandidates.StepRead read = source.readForStep(activationId, missionType, action, env);
        return answer(read.read(), new Subject.Step(missionType, action, read.role()), ifNoneMatch);
    }

    /** The selection of the subject's role, or of any role, refused when nothing answers, then compared to the tag. */
    private static Outcome answer(SelectionCandidates.Read read, Subject subject, @Nullable String ifNoneMatch) {
        Optional<String> role = subject.role();
        SelectionAnswer answer = role.map(asked -> ProfileSelection.select(asked, read.candidates()))
                .orElseGet(() -> ProfileSelection.selectForAnyRole(read.candidates()));
        SelectionAnswer answered = switch (answer) {
            case SelectionAnswer.Matched found -> found;
            case SelectionAnswer.PinUnsuitable pin -> pin;
            case SelectionAnswer.NoMatch none ->
                throw new CharterRefusal(
                        RefusalCode.NO_PROFILE_MATCHED,
                        noMatch(read.activationId(), subject, why(none.reason(), read.candidates(), read.marks())));
        };
        if (EntityTags.noneMatch(ifNoneMatch, read.etag())) {
            return new Outcome.NotModified(read.etag());
        }
        return new Outcome.Found(
                new Selection(
                        read.activationId(),
                        subject,
                        read.env(),
                        read.environment(),
                        read.marks(),
                        read.candidates().pin().map(Candidates.Pin::profileId),
                        answered),
                read.sourceFingerprint(),
                read.etag());
    }

    private static String noMatch(String activationId, Subject subject, String why) {
        String under = "No agent profile in force under the activation " + activationId;
        return switch (subject) {
            case Subject.Role role -> under + " fills the role " + role.name() + ", and " + why;
            case Subject.Step step ->
                step.role()
                        .map(role -> under + " fills the role " + role + " of the step " + step.missionType() + "/"
                                + step.action() + ", and " + why)
                        .orElseGet(() -> under + " answers the step " + step.missionType() + "/" + step.action()
                                + ", which names no role, and " + why);
        };
    }

    // Words the domain's reason: naming a missing fallback for a role that never falls back would send the operator
    // to a fix that cannot help (ADR-0078 decision 4).
    private static String why(
            SelectionAnswer.NoMatch.Reason reason, Candidates candidates, Map<String, ConditionMark> marks) {
        return switch (reason) {
            case OPERATOR -> "the role operator never falls back.";
            case PINNED_TO_HUMAN ->
                "the role is pinned to the human-performed profile "
                        + candidates.pin().map(Candidates.Pin::profileId).orElseThrow()
                        + ", so it is served only by a human-performed profile and never falls back.";
            case NO_FALLBACK -> "no fallback profile is in force.";
            case FALLBACK_INAPPLICABLE -> {
                String fallback = candidates.fallback().orElseThrow().profileId();
                String replaced = Optional.ofNullable(marks.get(fallback))
                        .flatMap(ConditionMark::replacedBy)
                        .map(by -> ", replaced there by the " + by.kind() + " " + by.id())
                        .orElse("");
                yield "the fallback profile " + fallback + " is inapplicable in the stated environment" + replaced
                        + ", so it is not answered.";
            }
        };
    }

    /** What a selection was asked for: a role, or a step and the role it names. */
    public sealed interface Subject {

        /**
         * The role selection reads.
         *
         * @return the asked role, or the role the step names; empty for a step that names none
         */
        Optional<String> role();

        /**
         * A role, asked by name ({@code selectAgentProfile}).
         *
         * @param name the asked role
         */
        record Role(String name) implements Subject {

            /**
             * Checks the role.
             *
             * @param name the role
             */
            public Role {
                Objects.requireNonNull(name, "name");
            }

            @Override
            public Optional<String> role() {
                return Optional.of(name);
            }
        }

        /**
         * A step, asked by its mission type and id ({@code selectAgentProfileForStep}), with the role it names.
         *
         * @param missionType the step's mission type
         * @param action the step
         * @param role the role the step names; empty when it names none
         */
        record Step(String missionType, String action, Optional<String> role) implements Subject {

            /**
             * Checks the fields.
             *
             * @param missionType the mission type
             * @param action the step
             * @param role the step's role
             */
            public Step {
                Objects.requireNonNull(missionType, "missionType");
                Objects.requireNonNull(action, "action");
                Objects.requireNonNull(role, "role");
            }
        }
    }

    /**
     * The answer of a selection.
     *
     * @param activationId the activation's id
     * @param subject what the selection was asked for
     * @param env the request's {@code env}, one entry per facet, for the links that repeat the read
     * @param environment every fact of the environment the selection was asked in
     * @param marks the mark of each candidate and of the fallback that writes conditions, by profile id
     * @param pinned the id of the profile the role is pinned to, in force or not; empty without a pin
     * @param answer the picked profiles and whether they tie, or the unsuitable pin, and every profile considered
     */
    public record Selection(
            String activationId,
            Subject subject,
            List<String> env,
            List<StatedFact> environment,
            Map<String, ConditionMark> marks,
            Optional<String> pinned,
            SelectionAnswer answer) {

        /**
         * Checks and copies the fields.
         *
         * @param activationId the activation's id
         * @param subject what was asked
         * @param env the request's env
         * @param environment the stated environment
         * @param marks the marks, by profile id
         * @param pinned the pinned profile's id, or empty
         * @param answer the answer: a match or an unsuitable pin
         * @throws IllegalArgumentException when the answer is no match, or an unsuitable pin whose profile is not the
         *     pinned one
         */
        public Selection {
            Objects.requireNonNull(activationId, "activationId");
            Objects.requireNonNull(subject, "subject");
            env = List.copyOf(env);
            environment = List.copyOf(environment);
            marks = Map.copyOf(marks);
            Objects.requireNonNull(pinned, "pinned");
            Objects.requireNonNull(answer, "answer");
            if (answer instanceof SelectionAnswer.NoMatch) {
                throw new IllegalArgumentException("A selection answers a match or an unsuitable pin.");
            }
            if (answer instanceof SelectionAnswer.PinUnsuitable unsuitable
                    && !pinned.equals(Optional.of(unsuitable.pin().profileId()))) {
                throw new IllegalArgumentException("An unsuitable pin is the role's pinned profile.");
            }
        }

        /**
         * The answered profiles.
         *
         * @return the picks of a match; none for an unsuitable pin
         */
        public List<Pick> picks() {
            return answer instanceof SelectionAnswer.Matched matched ? matched.picks() : List.of();
        }

        /**
         * Whether more than one profile is answered.
         *
         * @return the tie of a match; {@code false} for an unsuitable pin
         */
        public boolean tie() {
            return answer instanceof SelectionAnswer.Matched matched && matched.tie();
        }

        /**
         * The role's pin as a constraint: the pinned profile when it is considered, that is in force and taking the
         * role.
         *
         * @return the considered pinned profile, or empty
         */
        public Optional<Considered> pin() {
            return pinned.flatMap(id -> answer.considered().stream()
                    .filter(profile -> profile.profileId().equals(id))
                    .findFirst());
        }
    }

    /** What a selection answers. */
    public sealed interface Outcome {

        /**
         * The client holds the current representation ({@code 304}).
         *
         * @param etag the current entity tag, unquoted
         */
        record NotModified(String etag) implements Outcome {

            /**
             * Checks the tag.
             *
             * @param etag the tag
             */
            public NotModified {
                Objects.requireNonNull(etag, "etag");
            }
        }

        /**
         * The current representation.
         *
         * @param selection the selection
         * @param sourceFingerprint the source fingerprint the read verified
         * @param etag its entity tag, unquoted
         */
        record Found(Selection selection, String sourceFingerprint, String etag) implements Outcome {

            /**
             * Checks the fields.
             *
             * @param selection the selection
             * @param sourceFingerprint the source fingerprint
             * @param etag the tag
             */
            public Found {
                Objects.requireNonNull(selection, "selection");
                Objects.requireNonNull(sourceFingerprint, "sourceFingerprint");
                Objects.requireNonNull(etag, "etag");
            }
        }
    }
}

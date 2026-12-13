package ai.speckitty.charter.artifacts.application;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackLevel;
import ai.speckitty.charter.kernel.domain.Urn;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * The port of the activation twins of the asset, skill and glossary reads, and of the activation's vocabulary reads
 * (ADR-0037 as amended 2026-11-09; research R1, R2 and R15 of slice A2, R6 and R7 of #106): what an activation names of
 * an asset, a skill or a glossary context, the winner of the layer merge and the source fingerprint of the read that
 * named it, in the edge's own words. The adapter is {@code artifacts.infra.activations}, the one place of the edge
 * that asks the activations slice; the application ring names no activations type. What the winner's pack stores (an
 * asset's descriptor and bytes, a skill's summary, a glossary context's terms) is the packs port's to read, against
 * that fingerprint.
 *
 * <p>Each read judges the activation, then whether a pack of its closure holds what it names, both before
 * {@code If-None-Match}; the refusals are the activations slice's, unchanged.
 */
public interface ActivationArtifacts {

    /**
     * The winners of one kind under an activation, in id order: {@code listEffectiveSkills},
     * {@code listEffectiveAssets} or {@code listEffectiveGlossaryContexts}.
     *
     * @param activationId the activation's id, exactly as the request names it
     * @param kind {@code skill}, {@code asset} or {@code glossary}
     * @param ifNoneMatch the {@code If-None-Match} header, verbatim; null when absent
     * @return the winners, or that the client holds the current representation
     * @throws CharterRefusal with {@code ACTIVATION_NOT_FOUND}, {@code PACK_UNREADABLE}, the code of a closure that
     *     cannot compose or merge, or {@code STALE_INPUT}
     */
    Outcome<Winners> winners(String activationId, ArtifactKind kind, @Nullable String ifNoneMatch);

    /**
     * The winner of one asset under an activation, under the tag of {@code getEffectiveAsset}.
     *
     * @param activationId the activation's id, exactly as the request names it
     * @param assetId the asset's id
     * @param ifNoneMatch the {@code If-None-Match} header, verbatim; null when absent
     * @return the winner, or that the client holds the current representation
     * @throws CharterRefusal as {@link #winners} does, and with {@code ARTIFACT_NOT_FOUND} when no pack of the closure
     *     holds the asset
     */
    Outcome<Winner> asset(String activationId, String assetId, @Nullable String ifNoneMatch);

    /**
     * The winner of one asset under an activation, under the tag of {@code getEffectiveAssetPayload}.
     *
     * @param activationId the activation's id, exactly as the request names it
     * @param assetId the asset's id
     * @param ifNoneMatch the {@code If-None-Match} header, verbatim; null when absent
     * @return the winner, or that the client holds the current representation
     * @throws CharterRefusal as {@link #asset} does
     */
    Outcome<Winner> assetPayload(String activationId, String assetId, @Nullable String ifNoneMatch);

    /**
     * The winner of one skill under an activation, whatever its state, with its facts and the skill as the winning
     * pack stores it, all of one verified read.
     *
     * @param activationId the activation's id, exactly as the request names it
     * @param skillId the skill's id
     * @param ifNoneMatch the {@code If-None-Match} header, verbatim; null when absent
     * @return the skill, or that the client holds the current representation
     * @throws CharterRefusal as {@link #winners} does, and with {@code ARTIFACT_NOT_FOUND} when no pack of the closure
     *     holds the skill
     */
    Outcome<SkillWinner> skill(String activationId, String skillId, @Nullable String ifNoneMatch);

    /**
     * The winner of one glossary context under an activation, whatever its state, with its facts and the context as the
     * winning pack stores it, all of one verified read, under the tag of {@code getEffectiveGlossaryContext}.
     *
     * @param activationId the activation's id, exactly as the request names it
     * @param contextId the context's id
     * @param ifNoneMatch the {@code If-None-Match} header, verbatim; null when absent
     * @return the context, or that the client holds the current representation
     * @throws CharterRefusal as {@link #winners} does, and with {@code ARTIFACT_NOT_FOUND} when no pack of the closure
     *     holds the context
     */
    Outcome<GlossaryWinner> glossary(String activationId, String contextId, @Nullable String ifNoneMatch);

    /**
     * The winner of the glossary context that holds one term under an activation, whatever its state, with its facts and
     * the context as the winning pack stores it, under the tag of {@code getEffectiveGlossaryTerm}. A term has no state
     * of its own: the facts are the context's.
     *
     * @param activationId the activation's id, exactly as the request names it
     * @param contextId the context's id
     * @param termId the term's id
     * @param ifNoneMatch the {@code If-None-Match} header, verbatim; null when absent
     * @return the context that holds the term, or that the client holds the current representation
     * @throws CharterRefusal as {@link #glossary} does, then with {@code ARTIFACT_NOT_FOUND} when the winning context
     *     does not hold the term
     */
    Outcome<GlossaryWinner> glossaryTerm(
            String activationId, String contextId, String termId, @Nullable String ifNoneMatch);

    /**
     * The glossary contexts in force under an activation (ADR-0076 decisions 1, 2 and 8), from one activation session,
     * under the tag of one vocabulary read: the winning copy of each context whose state is in force, in id order, with
     * the source fingerprint the winning packs are read against.
     *
     * @param activationId the activation's id, exactly as the request names it
     * @param vocabulary the vocabulary read whose tag the answer carries
     * @param ifNoneMatch the {@code If-None-Match} header, verbatim; null when absent
     * @return the contexts in force, or that the client holds the current representation
     * @throws CharterRefusal with {@code ACTIVATION_NOT_FOUND}, {@code PACK_UNREADABLE} or the code of a closure that
     *     cannot compose or merge, each judged before {@code If-None-Match}
     */
    Outcome<ContextsInForce> contextsInForce(
            String activationId, ContextsInForce.Vocabulary vocabulary, @Nullable String ifNoneMatch);

    /**
     * The winner of one artifact of any listed kind under an activation, whatever its state, with every artifact of a
     * listed kind the closure holds: the referrer of {@code listEffectiveArtifactReferences} (research R10). The winner
     * is the layer merge's, the one rule every effective read of one artifact names. It has no tag, as the references
     * read of a pack has none.
     *
     * @param activationId the activation's id, exactly as the request names it
     * @param kindToken the kind's token, as the request names it
     * @param artifactId the artifact's id
     * @return the winner and what the closure holds
     * @throws CharterRefusal with {@code ACTIVATION_NOT_FOUND}; then {@code KIND_NOT_FOUND} when the token names no
     *     listed kind; then {@code ARTIFACT_NOT_FOUND} when no pack of the closure holds the artifact; or with
     *     {@code PACK_UNREADABLE}, the code of a closure that cannot compose or merge, or {@code STALE_INPUT}
     */
    Referrer referrer(String activationId, String kindToken, String artifactId);

    /**
     * What a read under an activation answers.
     *
     * @param <T> the answer of a {@code 200}
     */
    sealed interface Outcome<T> {

        /**
         * The client holds the current representation ({@code 304}).
         *
         * @param etag the current entity tag, unquoted
         * @param <T> the answer of a {@code 200}
         */
        record NotModified<T>(String etag) implements Outcome<T> {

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
         * @param value the answer
         * @param etag its entity tag, unquoted
         * @param <T> the answer of a {@code 200}
         */
        record Found<T>(T value, String etag) implements Outcome<T> {

            /**
             * Checks the fields.
             *
             * @param value the answer
             * @param etag the tag
             */
            public Found {
                Objects.requireNonNull(value, "value");
                Objects.requireNonNull(etag, "etag");
            }
        }
    }

    /**
     * The activation a read answers under, and the read it answered from.
     *
     * @param activationId the activation's id
     * @param revision the activation's revision
     * @param governanceFingerprint the digest of the packs of the activation's closure
     * @param sourceFingerprint the whole-source fingerprint of the read, which a read of a winner's pack is checked
     *     against
     */
    record Scope(String activationId, String revision, String governanceFingerprint, String sourceFingerprint) {

        /**
         * Checks the fields.
         *
         * @param activationId the activation
         * @param revision the revision
         * @param governanceFingerprint the closure's digest
         * @param sourceFingerprint the source fingerprint
         */
        public Scope {
            Objects.requireNonNull(activationId, "activationId");
            Objects.requireNonNull(revision, "revision");
            Objects.requireNonNull(governanceFingerprint, "governanceFingerprint");
            Objects.requireNonNull(sourceFingerprint, "sourceFingerprint");
        }
    }

    /**
     * The version of an artifact the layer merge keeps: the pack and the level that hold it, and its policy.
     *
     * @param id the artifact's id
     * @param packId the configured identifier of the pack that holds the version in force
     * @param level that pack's level
     * @param policy the mutability level's token ({@code open}, {@code extendable} or {@code locked})
     */
    record Held(String id, PackIdentifier packId, PackLevel level, String policy) {

        /**
         * Checks the fields.
         *
         * @param id the id
         * @param packId the holding pack
         * @param level its level
         * @param policy the policy token
         */
        public Held {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(packId, "packId");
            Objects.requireNonNull(level, "level");
            Objects.requireNonNull(policy, "policy");
        }
    }

    /**
     * The winners of one kind.
     *
     * @param scope the activation and the read
     * @param winners the winners, by id
     */
    record Winners(Scope scope, List<Held> winners) {

        /**
         * Checks and copies the fields.
         *
         * @param scope the scope
         * @param winners the winners
         */
        public Winners {
            Objects.requireNonNull(scope, "scope");
            winners = List.copyOf(Objects.requireNonNull(winners, "winners"));
        }
    }

    /**
     * The winner of one artifact of a kind the activation does not resolve: no state.
     *
     * @param scope the activation and the read
     * @param winner the winner
     */
    record Winner(Scope scope, Held winner) {

        /**
         * Checks the fields.
         *
         * @param scope the scope
         * @param winner the winner
         */
        public Winner {
            Objects.requireNonNull(scope, "scope");
            Objects.requireNonNull(winner, "winner");
        }
    }

    /**
     * The words of the {@code suggests} edge that makes an artifact out of force a suggestion.
     *
     * @param when when the suggestion applies, as the edge states it
     * @param reason why, as the edge states it
     */
    record Words(Optional<String> when, Optional<String> reason) {

        /**
         * Checks the fields.
         *
         * @param when the when
         * @param reason the reason
         */
        public Words {
            Objects.requireNonNull(when, "when");
            Objects.requireNonNull(reason, "reason");
        }
    }

    /**
     * The facts the activation gives a winner of a kind it resolves, as the effective list gives them.
     *
     * @param held the winner
     * @param state the state's token
     * @param required whether a governing preset requires it or a pack locks it
     * @param reason the reason's token
     * @param satisfiedBy every override that satisfies its requirement, in the order the resolution gives; empty when
     *     none does
     * @param conditionallyOverriddenBy every artifact in force with applicability conditions that overrides it, in the
     *     same order; non-empty exactly for the reason {@code conditionally_overridden} (L22)
     * @param suggestion the words of the edge that suggests it, when it is a suggestion
     * @param provenance the provenance the holding pack's graph documents declare for its node; empty when none
     * @param tags the tags they declare for it, in written order; empty when none
     */
    record Facts(
            Held held,
            String state,
            boolean required,
            String reason,
            List<Urn> satisfiedBy,
            List<Urn> conditionallyOverriddenBy,
            Optional<Words> suggestion,
            Optional<String> provenance,
            List<String> tags) {

        /**
         * Checks the fields.
         *
         * @param held the winner
         * @param state the state
         * @param required the required flag
         * @param reason the reason
         * @param satisfiedBy the satisfying overrides
         * @param conditionallyOverriddenBy the overriders with conditions
         * @param suggestion the suggestion's words
         * @param provenance the node's provenance
         * @param tags the node's tags
         */
        public Facts {
            Objects.requireNonNull(held, "held");
            Objects.requireNonNull(state, "state");
            Objects.requireNonNull(reason, "reason");
            satisfiedBy = List.copyOf(Objects.requireNonNull(satisfiedBy, "satisfiedBy"));
            conditionallyOverriddenBy =
                    List.copyOf(Objects.requireNonNull(conditionallyOverriddenBy, "conditionallyOverriddenBy"));
            Objects.requireNonNull(suggestion, "suggestion");
            Objects.requireNonNull(provenance, "provenance");
            tags = List.copyOf(Objects.requireNonNull(tags, "tags"));
        }

        /**
         * The facts of a winner whose node declares nothing.
         *
         * @param held the winner
         * @param state the state
         * @param required the required flag
         * @param reason the reason
         * @param satisfiedBy the satisfying overrides
         * @param conditionallyOverriddenBy the overriders with conditions
         * @param suggestion the suggestion's words
         */
        public Facts(
                Held held,
                String state,
                boolean required,
                String reason,
                List<Urn> satisfiedBy,
                List<Urn> conditionallyOverriddenBy,
                Optional<Words> suggestion) {
            this(
                    held,
                    state,
                    required,
                    reason,
                    satisfiedBy,
                    conditionallyOverriddenBy,
                    suggestion,
                    Optional.empty(),
                    List.of());
        }
    }

    /**
     * The winner of one skill with its facts and the skill as the winning pack stores it.
     *
     * @param scope the activation and the read
     * @param facts the facts of the winner
     * @param skill the winning skill, a kernel artifact the packs port narrows
     */
    record SkillWinner(Scope scope, Facts facts, CharterArtifact skill) {

        /**
         * Checks the fields.
         *
         * @param scope the scope
         * @param facts the facts
         * @param skill the skill
         */
        public SkillWinner {
            Objects.requireNonNull(scope, "scope");
            Objects.requireNonNull(facts, "facts");
            Objects.requireNonNull(skill, "skill");
        }
    }

    /**
     * The winner of one glossary context with its facts and the context as the winning pack stores it.
     *
     * @param scope the activation and the read
     * @param facts the facts of the winner
     * @param context the winning context, a kernel artifact the packs port narrows
     */
    record GlossaryWinner(Scope scope, Facts facts, CharterArtifact context) {

        /**
         * Checks the fields.
         *
         * @param scope the scope
         * @param facts the facts
         * @param context the context
         */
        public GlossaryWinner {
            Objects.requireNonNull(scope, "scope");
            Objects.requireNonNull(facts, "facts");
            Objects.requireNonNull(context, "context");
        }
    }

    /**
     * The winner of one artifact of a listed kind, with what else the closure holds.
     *
     * @param scope the activation and the read
     * @param kind the winner's kind
     * @param winner the winner
     * @param held every artifact of a listed kind the closure holds, as the layer merge keeps it
     */
    record Referrer(Scope scope, ArtifactKind kind, Held winner, Set<Urn> held) {

        /**
         * Checks and copies the fields.
         *
         * @param scope the scope
         * @param kind the kind
         * @param winner the winner
         * @param held the held artifacts
         */
        public Referrer {
            Objects.requireNonNull(scope, "scope");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(winner, "winner");
            held = Set.copyOf(Objects.requireNonNull(held, "held"));
        }
    }
}

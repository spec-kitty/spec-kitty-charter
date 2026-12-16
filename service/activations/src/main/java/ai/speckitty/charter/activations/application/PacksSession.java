package ai.speckitty.charter.activations.application;

import ai.speckitty.charter.activations.domain.ActionContext;
import ai.speckitty.charter.activations.domain.Applicability;
import ai.speckitty.charter.activations.domain.ArtifactRef;
import ai.speckitty.charter.activations.domain.ClosureSnapshot;
import ai.speckitty.charter.activations.domain.Consultation;
import ai.speckitty.charter.activations.domain.EffectiveArtifactRead;
import ai.speckitty.charter.activations.domain.EffectivePrompt;
import ai.speckitty.charter.activations.domain.GraphSnapshot;
import ai.speckitty.charter.activations.domain.MergedSnapshot;
import ai.speckitty.charter.activations.domain.MergedSnapshot.InForceAnswer;
import ai.speckitty.charter.activations.domain.MergedSnapshot.InForceQuery;
import ai.speckitty.charter.activations.domain.ProfileResolution;
import ai.speckitty.charter.activations.domain.Reach;
import ai.speckitty.charter.activations.domain.ReachPlan;
import ai.speckitty.charter.activations.domain.TensionSnapshot;
import ai.speckitty.charter.activations.domain.WinningEntity;
import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CostTier;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * One verified read of an activation's closure, kept for the whole request (NFR-007): the snapshot the document rules
 * read and the walks the cascade rules plan all answer from the same view, so a write never mixes two states of the
 * packs. {@link AvailablePacks#session} opens it with one consistent read; nothing here reads the packs again.
 *
 * <p>A session whose snapshot is not {@linkplain ClosureSnapshot#resolved() resolved} holds no closure: its walks reach
 * nothing, and a write refuses it before it walks.
 */
public interface PacksSession {

    /**
     * What the closure holds, as the document rules read it.
     *
     * @return the snapshot of this session's read
     */
    ClosureSnapshot snapshot();

    /**
     * Walks the closure's edges as a plan asks.
     *
     * @param plan the walk the cascade rules planned
     * @return what the walk reached, stopped at, left behind a stop and passed through
     */
    Reach reach(ReachPlan plan);

    /**
     * The closure under the layer merge: the version of each artifact in force, its provenance and policy, the typed
     * edges among the winners and the layer overrides (FR-009 to FR-012). It answers from this session's read, so it
     * and {@link #inForce} never read the packs again (NFR-007); the merge is built on the first call.
     *
     * @return the merged closure, as values; empty for a session that holds no closure
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with every edge-index fault of the merge (#639):
     *     {@code override_not_permitted} when a layer override breaks the owner's level, {@code self_override} when an
     *     {@code overrides} edge resolves to its own source once re-pointed; or with {@code pack_sibling_conflict} when
     *     a sibling contest is not settled
     */
    MergedSnapshot merged();

    /**
     * What is in force under a document's request, over the merged closure (FR-013 to FR-016): one state and one reason
     * per winning artifact, and the rules that were not applied. The resolution is the packs slice's; this answers it
     * from the same read as {@link #merged}.
     *
     * @param query what the document selects, denies and filters
     * @return the states and the rules not applied; empty for a session that holds no closure
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #merged} does, with
     *     {@code pack_unreadable} for an {@code overrides} cycle among the artifacts in force, or with
     *     {@code prompt_slot_missing} when the request puts a step enhancement in force without its slot (C38): every
     *     composing read of an activation that does refuses, after the composition and merge codes (F6)
     */
    InForceAnswer inForce(InForceQuery query);

    /**
     * Refuses a document that would put a step enhancement in force whose slot the prompt in force of its step does not
     * declare (C38, FR-001). An activation write asks it explicitly for the document it is about to store, before it
     * stores it (squad A3), so the refusal never depends on a rule of the document reaching the in-force resolution. It
     * answers from this session's read and its in-force resolution.
     *
     * <p>It judges the slots alone: a closure whose merge refuses is not judged here, and the write keeps the answer its
     * own rules give it, while every composing read of the activation refuses with the merge's code. The default judges
     * nothing: a session that holds no closure puts nothing in force.
     *
     * @param query what the document selects, denies and filters
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with {@code prompt_slot_missing}
     */
    default void requireComposable(InForceQuery query) {}

    /**
     * The effective graph under a document's request (FR-018, rule E15): the nodes in force, the merged edges among them
     * and the layer overrides of those nodes. It answers from this session's read and its in-force resolution, so it
     * never reads the packs again nor resolves twice for one request (NFR-007).
     *
     * @param query what the document selects, denies and filters
     * @return the graph; empty for a session that holds no closure
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #inForce} does
     */
    GraphSnapshot graph(InForceQuery query);

    /**
     * The tensions in force under a document's request (ADR-0045 decisions 8 to 10): each pair whose two sides are in
     * force, resolved symmetrically through the layer merge, once, with its first writer's words and the artifacts in
     * force that reconcile both sides. It answers from this session's read, its merge and its in-force resolution, so
     * it resolves the closure no second time for one request (NFR-004).
     *
     * @param query what the document selects, denies and filters
     * @return the tensions in (source, target) order; empty for a session that holds no closure
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #inForce} does
     */
    List<TensionSnapshot> tensions(InForceQuery query);

    /**
     * What ADR-0018's walk reaches from one action's step over the artifacts in force under a document's request
     * (FR-019, rule E16). It answers from this session's read and its in-force resolution.
     *
     * @param missionType the mission type of the action
     * @param action the action
     * @param depth the number of {@code suggests} hops to follow, at least 0
     * @param query what the document selects, denies and filters
     * @return what the walk reached; nothing, and {@code missionTypeInForce} false, for a mission type not in force
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with {@code mission_type_not_found} or
     *     {@code action_not_found} when the merged closure holds no such mission type or action, whether or not the
     *     mission type is in force, or as {@link #inForce} does
     */
    ActionContext actionContext(String missionType, String action, int depth, InForceQuery query);

    /**
     * What a consultation lists under a document's request for the context it states, none of its dimensions required
     * (ADR-0088): the ownership rule of {@link #actionContext} with each part run only for a stated dimension, the stated
     * profile's part, and the project part always; with the artifacts in force it leaves out and the requirements of the
     * listing not adopted. It answers from this session's read and its in-force resolution.
     *
     * @param statement the stated mission type, action and profile
     * @param depth the number of {@code suggests} hops to follow, at least 0
     * @param query what the document selects, denies and filters
     * @return what the consultation lists and reports, each entry with the part that listed it
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with {@code mission_type_not_found},
     *     {@code action_not_found} or {@code artifact_not_found} for a stated name the merged closure does not hold, or as
     *     {@link #inForce} does
     */
    Consultation consultation(Consultation.Statement statement, int depth, InForceQuery query);

    /**
     * Judges the names a consultation states on the merged closure and walks nothing (ADR-0088): the refusals of
     * {@link #consultation}, without an in-force resolution, as {@link #requireAction} judges an action context's.
     *
     * @param statement the stated mission type, action and profile
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with {@code mission_type_not_found},
     *     {@code action_not_found} or {@code artifact_not_found}, or as the merge refuses
     */
    void requireConsultation(Consultation.Statement statement);

    /**
     * The winning copy of one artifact under a document's request (FR-007): the entity of the version the layer merge
     * keeps, read from the pack that holds it, with that pack and its level and, for an agent profile, the governance
     * its walk lists over the artifacts in force. It answers from this session's read and its in-force resolution; the
     * entity is read lazily and against the digest the session was verified at, so a change since is a refusal and never
     * a mix of two states.
     *
     * @param kind the artifact's kind
     * @param id the artifact's id, exactly as declared
     * @param depth the number of {@code suggests} hops of a profile's governance, at least 0; it changes nothing for
     *     any other kind
     * @param query what the document selects, denies and filters
     * @return the winner; empty when no pack of the closure holds the artifact, and for a session that holds no closure
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #inForce} does, with {@code pack_unreadable}
     *     when the winner's pack holds the artifact and cannot read it, and with {@code stale_input} when the packs
     *     changed since the session was verified
     */
    Optional<EffectiveArtifactRead> effectiveArtifact(ArtifactKind kind, String id, int depth, InForceQuery query);

    /**
     * The winning entities of several artifacts, in one batch (J5): what {@link #effectiveArtifact} answers as its
     * entity and, when the nodes are asked, its node for each, read with one load of each holding pack and one check of
     * the digest the session was verified at, so a read that serves many items their bodies or considerations pays per
     * pack, not per item. The graph documents of each holding pack are read once more for the nodes (the load keeps
     * none), and only when the nodes are asked: a read that serves considerations alone reads no graph document for
     * them.
     *
     * @param artifacts the artifacts
     * @param withNodes whether the node of each is read, which an inline body serves; when not, each entity carries
     *     {@link ai.speckitty.charter.activations.domain.ArtifactNodeFacts#NONE}
     * @return the entity and node of each artifact a pack of the closure holds; one it does not hold is left out, and a
     *     session that holds no closure answers none
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #effectiveArtifact} does
     */
    Map<ArtifactRef, WinningEntity> winningEntities(List<ArtifactRef> artifacts, boolean withNodes);

    /**
     * The effective agent profile under a document's request (R8, #102; rulings D5 to D7 of ADR-0078): the winner
     * merged with its in-force enhancers and folded under its in-force {@code specializes_from} ancestors, each merged
     * with its own, and the lineage chain. It answers from this session's read and its in-force resolution, as
     * {@link #effectiveArtifact} does.
     *
     * @param id the profile's id, exactly as declared
     * @param query what the document selects, denies and filters
     * @return the effective profile; empty when no pack of the closure holds it, and for a session that holds no closure
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #effectiveArtifact} does, and with
     *     {@code profile_enhancement_drops_field} when an in-force enhancement of a profile of the chain would drop part
     *     of it, naming the enhancing pack
     */
    Optional<ProfileResolution> profileResolution(String id, InForceQuery query);

    /**
     * Whether one artifact is in force under a document's request, from the in-force resolution alone, before the slot
     * check (C38) that {@link #inForce} runs: a read that refuses an artifact out of force (the effective prompt's
     * {@code mission_type_not_in_force}, research R10) judges it before the {@code 500} of a closure that does not
     * compose. The resolution is kept for the request, so a later {@link #inForce} of the same query resolves nothing
     * again.
     *
     * @param artifact the artifact
     * @param query what the document selects, denies and filters
     * @return whether the resolution puts the artifact in force; false for one the closure does not hold, and for a
     *     session that holds no closure
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #merged} does, or with
     *     {@code pack_unreadable} for an {@code overrides} cycle among the artifacts in force
     */
    boolean isInForce(ArtifactRef artifact, InForceQuery query);

    /**
     * The effective prompt of one step under a document's request (FR-003, FR-005; ADR-0066 decisions 4, 5 and 9;
     * research R8 as amended by operator ruling Q3): the stored prompt at the step's place ({@link #stepPlace}), every
     * slot it declares and the fragments of the step enhancements in force that fill each. It judges no name and no mission
     * type: the caller has run {@link #requireAction} and found the mission type in force ({@link #isInForce}). It
     * answers from this session's read and its in-force resolution, whose slot check it runs first, as {@link #inForce}
     * does; the prompt is read against the digest the session was verified at.
     *
     * @param missionType the mission type of the step
     * @param action the step
     * @param query what the document selects, denies and filters
     * @return the effective prompt; {@link EffectivePrompt#NONE} for a step with no prompt
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #inForce} does, with {@code pack_unreadable}
     *     when the pack of the prompt cannot read it, and with {@code stale_input} when the packs changed since the
     *     session was verified
     */
    EffectivePrompt prompt(String missionType, String action, InForceQuery query);

    /**
     * The winners of one kind under the layer merge, whatever the kind (research R2): the version of each artifact of
     * the kind the merge keeps, with the pack and level that hold it and its policy, and no state. It is how an
     * activation lists a kind the effective set does not resolve (an asset), which {@link #merged} leaves out, and the
     * winners of a kind it lists. It answers from this session's read, with no in-force resolution.
     *
     * @param kind the artifacts' kind
     * @return the winners, by id in code-point order; empty for a session that holds no closure
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #merged} does
     */
    List<EffectiveHeldWinner> heldWinners(ArtifactKind kind);

    /**
     * The winner of one artifact under the layer merge, whatever its kind, as {@link #heldWinners} lists it.
     *
     * @param kind the artifact's kind
     * @param id the artifact's id, exactly as declared
     * @return the winner; empty when no pack of the closure holds the artifact, and for a session that holds no closure
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #merged} does
     */
    Optional<EffectiveHeldWinner> heldWinner(ArtifactKind kind, String id);

    /**
     * Judges the names of an action context against the merged closure, and nothing else: no in-force resolution and no
     * walk. A read that answers {@code 304} calls it first, so an unknown name is a {@code 404} whatever
     * {@code If-None-Match} says.
     *
     * @param missionType the mission type of the action
     * @param action the action
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal with {@code mission_type_not_found} or
     *     {@code action_not_found} when the merged closure holds no such mission type or action, or as {@link #merged}
     *     does
     */
    void requireAction(String missionType, String action);

    /**
     * The place of one step on the merged closure (research R8, A7, DIV-243): the configured id of the pack whose version
     * of the mission type the step is read from. It is the winner of {@code mission_type:<missionType>} when that version
     * declares the step, else, for a step the closure holds, the merged winner of {@code action:<missionType>/<action>}
     * when its version declares the step. It judges no name and refuses nothing for an unknown one; it answers from this
     * session's read, the versions read against the digest the session was verified at, with no in-force resolution.
     *
     * @param missionType the mission type of the step
     * @param action the step
     * @return the configured id of the place's pack; empty when no version declares the step at either place, and for a
     *     session that holds no closure
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #merged} does, with {@code pack_unreadable}
     *     when the winner's pack cannot read the mission type, and with {@code stale_input} when the packs changed since
     *     the session was verified
     */
    Optional<String> stepPlace(String missionType, String action);

    /**
     * The applicability conditions an in-force artifact writes in the pack that holds the winning copy (I-1, C18), each
     * facet resolved to its qualified name in that pack. A condition whose facet the closure cannot resolve, which a
     * pack that passed registration never writes, is left out.
     *
     * @param artifact the artifact
     * @param packId the configured id of the pack that holds the winner
     * @return its conditions, in authored order; empty when it writes none, and for a session that holds no closure
     */
    List<Applicability.Condition> conditions(ArtifactRef artifact, String packId);

    /**
     * What a profile selection for one role chooses from under a document's request (ADR-0069 decision 4, rulings D2
     * and D3 of slice G): the agent profiles in force that enhance no agent profile, each with the entity its winning
     * pack stores, that pack, its pack's position in the closure and its longest in-force {@code specializes_from}
     * chain; the pin in force for the role and the fallback in force, as the closure's packs declare them. It answers
     * from this session's read and its in-force resolution, the entities read against the digest the session was
     * verified at. The default answers {@link ProfileCandidates#NONE}: a session that holds no closure puts nothing in
     * force.
     *
     * @param role the asked role; empty for a step that names none, which no pack can pin
     * @param query what the document selects, denies and filters
     * @return the candidates, the pin and the fallback; a conflict is answered, not refused, so the caller orders the
     *     refusals
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #inForce} does, with {@code pack_unreadable}
     *     when a winner's pack cannot read a profile, and with {@code stale_input} when the packs changed since the
     *     session was verified
     */
    default ProfileCandidates profileCandidates(Optional<String> role, InForceQuery query) {
        return ProfileCandidates.NONE;
    }

    /**
     * The role one step names at its place ({@link #stepPlace}; ADR-0032 decision 1): the role the version of the
     * mission type at the step's place gives the step. It judges no name: the caller has run {@link #requireAction} and
     * found the step's place. It answers from this session's read, the version read against the digest the session was
     * verified at. The default answers none: a session that holds no closure holds no step.
     *
     * @param missionType the mission type of the step
     * @param action the step
     * @return the step's role; empty when the step names none, or no version at either place declares the step
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #stepPlace} does
     */
    default Optional<String> stepRole(String missionType, String action) {
        return Optional.empty();
    }

    /**
     * The model tier one step declares at its place (ADR-0080 decision 13), read as {@link #stepRole} reads the role.
     * The default answers none: a session that holds no closure holds no step.
     *
     * @param missionType the mission type of the step
     * @param action the step
     * @return the step's tier; empty when the step declares none, or no version at either place declares the step
     * @throws ai.speckitty.charter.kernel.domain.CharterRefusal as {@link #stepPlace} does
     */
    default Optional<CostTier> stepModelTier(String missionType, String action) {
        return Optional.empty();
    }
}

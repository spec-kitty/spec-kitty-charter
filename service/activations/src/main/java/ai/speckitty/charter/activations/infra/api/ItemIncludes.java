package ai.speckitty.charter.activations.infra.api;

import ai.speckitty.charter.activations.domain.Include;
import ai.speckitty.charter.activations.domain.WinningEntity;
import ai.speckitty.charter.api.model.Artifact;
import ai.speckitty.charter.api.model.Considerations;
import ai.speckitty.charter.api.model.ExplicitAllowances;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.web.ArtifactBodies;
import ai.speckitty.charter.web.ArtifactNodes;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import org.jspecify.annotations.Nullable;

/**
 * What an effective item carries beyond its default body (I-1, J5), the one rule of the list, the item and the context
 * reads: on {@code include=considerations}, a guided entity's considerations and a directive's allowances; on
 * {@code include=body}, the envelope the item's {@code artifact} link answers, mapped by the packs slice's own mapper
 * behind {@link ArtifactBodies}. The three wire items are distinct generated types, so each read hands its setters.
 */
final class ItemIncludes {

    private final ArtifactBodies bodies;

    /**
     * The includes over the bodies the pack-scoped item read answers.
     *
     * @param bodies the bodies
     */
    ItemIncludes(ArtifactBodies bodies) {
        this.bodies = Objects.requireNonNull(bodies, "bodies");
    }

    /**
     * Sets on one wire item what the read asks of it.
     *
     * @param asked what the read asks ({@code include})
     * @param packId the pack the item's {@code artifact} link names
     * @param won the item's winning entity and the node its holding pack declares for it, when the read fetched them
     *     for an include; null when it did not
     * @param item the wire item's setters
     */
    void serve(Set<Include> asked, String packId, @Nullable WinningEntity won, Setters item) {
        if (won == null) {
            return;
        }
        CharterArtifact entity = won.artifact();
        if (asked.contains(Include.CONSIDERATIONS)) {
            entity.writtenGuidance()
                    .map(guidance -> EnvironmentDtos.considerations(guidance.considerations()))
                    .ifPresent(item.considerations());
            entity.writtenAllowances().map(EnvironmentDtos::allowances).ifPresent(item.allowances());
        }
        if (asked.contains(Include.BODY)) {
            // The node the application ring read with the entity: the body is what getPackArtifact answers, and the
            // mapper reads no pack.
            bodies.body(
                            packId,
                            entity,
                            ArtifactNodes.wire(
                                    won.node().provenance(), won.node().tags()))
                    .ifPresent(item.body());
        }
    }

    /**
     * The setters of one wire item.
     *
     * @param considerations sets its considerations
     * @param allowances sets its explicit allowances
     * @param body sets its body
     */
    record Setters(
            Consumer<Considerations> considerations,
            Consumer<ExplicitAllowances> allowances,
            Consumer<Artifact> body) {}
}

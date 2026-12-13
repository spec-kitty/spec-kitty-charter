package ai.speckitty.charter.activations.domain;

import ai.speckitty.charter.kernel.domain.CharterArtifact;
import java.util.Objects;

/**
 * The entity of the version of an artifact in force and the node its holding pack declares for it, read together in one
 * session read: what an effective read's {@code include} serves an item from (J5), so an inline body's {@code node}
 * comes from the state of the packs the read was verified at.
 *
 * @param artifact the entity, as the pack that holds the version in force stores it
 * @param node what that pack's graph documents declare for its node
 */
public record WinningEntity(CharterArtifact artifact, ArtifactNodeFacts node) {

    /**
     * Requires both.
     *
     * @param artifact the entity
     * @param node its node
     */
    public WinningEntity {
        Objects.requireNonNull(artifact, "artifact");
        Objects.requireNonNull(node, "node");
    }
}

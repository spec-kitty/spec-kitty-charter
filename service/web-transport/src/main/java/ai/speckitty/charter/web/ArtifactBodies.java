package ai.speckitty.charter.web;

import ai.speckitty.charter.api.model.Artifact;
import ai.speckitty.charter.api.model.ArtifactNode;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * The body of an artifact as the pack-scoped item read answers it, for an inbound adapter that serves it inline (J5:
 * an effective read's {@code include=body}). The packs slice's inbound adapter implements it with the very mapper of
 * its {@code getPackArtifact}, so the inline body and the read are one JSON; a slice that serves an effective read
 * names this port, never the packs adapter (the activations slice names the packs slice only from its own
 * {@code infra.packs} adapter). It sits in the shared web transport because the port names a contract type and both
 * sides are inbound adapters; it names the kernel's {@link CharterArtifact} and no slice.
 */
@FunctionalInterface
public interface ArtifactBodies {

    /**
     * The envelope {@code GET /packs/{packId}/artifacts/{kind}/{artifactId}} answers for the entity, read from the pack
     * that holds it.
     *
     * @param packId the pack as the item's {@code artifact} link names it, which the envelope's links name too
     * @param entity the artifact as that pack stores it
     * @param node the envelope's {@code node}, what that pack's graph documents declare for the entity's node, as the
     *     caller's application ring read it with the entity ({@link ArtifactNodes#wire}); null when it declares neither
     *     field. The mapper reads no pack: it sets what it is given
     * @return the envelope, with its links; empty for a kind the templated item read does not answer
     */
    Optional<Artifact> body(String packId, CharterArtifact entity, @Nullable ArtifactNode node);
}

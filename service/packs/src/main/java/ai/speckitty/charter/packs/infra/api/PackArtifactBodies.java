package ai.speckitty.charter.packs.infra.api;

import ai.speckitty.charter.api.model.Artifact;
import ai.speckitty.charter.api.model.ArtifactNode;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.packs.application.GuideFormat;
import ai.speckitty.charter.web.ArtifactBodies;
import java.util.Objects;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * The body {@code getPackArtifact} answers for an entity, for the effective reads that serve it inline (J5,
 * {@code include=body}): the same mapper as {@link ArtifactController#getPackArtifact}, with the same links,
 * {@code self} and {@code collection} of the pack that holds the entity, and the node the effective read read with the
 * entity, inside its own verified read. It maps and reads no pack.
 */
@Component
public class PackArtifactBodies implements ArtifactBodies {

    private final Hypermedia links;
    private final GuideFormat guides;

    /**
     * The bodies, linked under the base path the pack routes are mapped under.
     *
     * @param links the link builder of the pack routes
     * @param guides the guide format a toolguide's guide is written in
     */
    @Autowired
    PackArtifactBodies(Hypermedia links, GuideFormat guides) {
        this.links = Objects.requireNonNull(links, "links");
        this.guides = Objects.requireNonNull(guides, "guides");
    }

    @Override
    public Optional<Artifact> body(String packId, CharterArtifact entity, @Nullable ArtifactNode node) {
        String kind = entity.kind().token();
        return ArtifactDtos.artifact(entity, guides, ArtifactDtos.itemLinks(kind, packId, entity.localId(), links))
                .map(body -> body.node(node));
    }
}

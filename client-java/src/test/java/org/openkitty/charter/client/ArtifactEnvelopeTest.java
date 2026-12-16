package org.openkitty.charter.client;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import org.junit.jupiter.api.Test;
import org.openkitty.charter.client.model.Artifact;
import org.openkitty.charter.client.model.ToolguideRegistration;

/**
 * The artifact envelope and the toolguide registration decode into their declared members, which stay out of the
 * additional properties; a member a later minor adds is still kept there. The contract's {@code oneOf} only says which
 * member is present, and without the build's normalizer rule the generator listed none of the members in
 * {@code openapiFields}, so each was also copied into the additional properties.
 */
class ArtifactEnvelopeTest {

    /** The answer of getPackArtifact for DIRECTIVE_001 of the example built-in pack, as the service gives it. */
    private static final String DIRECTIVE = """
            {"kind": "directive", "id": "DIRECTIVE_001", "packId": "built-in", "_links": {"self": {"href": "/api/v1/packs/built-in/artifacts/directive/DIRECTIVE_001"}, "collection": {"href": "/api/v1/packs/built-in/artifacts?kind=directive"}}, "directive": {"id": "DIRECTIVE_001", "schemaVersion": "1.0", "title": "Architectural Integrity Standard", "intent": "System designs must maintain clear separation of concerns and well-defined component boundaries so that each part of the system is independently understandable, testable, and replaceable without cascading changes.\n", "enforcement": "required", "scope": "Applies to all design proposals, implementation plans, and architectural decision records that introduce or modify component boundaries, module interfaces, or cross-cutting concerns.\n", "integrityRules": ["Components must not share mutable state across boundaries without an explicit, documented protocol.", "Circular dependencies between components are not permitted unless the cycle is intentional, bounded, and justified in an ADR.", "Boundary violations discovered during review must be resolved before merge, not deferred to a follow-up task."], "validationCriteria": ["Each component has a single clearly stated responsibility.", "Reviewers can verify that no new circular dependencies have been introduced.", "Cross-boundary interactions are mediated by explicit interfaces or contracts, not by direct access to internals."], "explicitAllowances": {"state": "unspecified", "allowances": [], "note": null, "ref": null}, "applicability": [], "considerations": {"alternatives": null, "benefits": null, "contraindications": null, "disadvantages": null, "enablingForces": null, "importance": null, "mitigations": null, "qualifications": null, "rationale": null, "resistingForces": null}}%s}""";

    @Test
    void theDeclaredMembersDecodeAndAreNotCopiedIntoTheAdditionalProperties() throws IOException {
        Artifact artifact = Artifact.fromJson(DIRECTIVE.formatted(""));

        assertThat(artifact.getDirective().getTitle()).isEqualTo("Architectural Integrity Standard");
        assertThat(artifact.getLinks()).containsKey("self");
        assertThat(artifact.getAdditionalProperties()).isNullOrEmpty();
    }

    @Test
    void aMemberALaterMinorAddsIsStillKept() throws IOException {
        Artifact artifact = Artifact.fromJson(DIRECTIVE.formatted(", \"addedLater\": \"x\""));

        assertThat(artifact.getDirective().getId()).isEqualTo("DIRECTIVE_001");
        assertThat(artifact.getAdditionalProperties()).containsOnlyKeys("addedLater");
    }

    @Test
    void aToolguideRegistrationKeepsItsDeclaredMembersOutOfTheAdditionalProperties() throws IOException {
        ToolguideRegistration registration = ToolguideRegistration.fromJson("""
                {"schemaVersion": "1.0", "tool": "git", "title": "How to use git", "summary": "Git basics.",
                 "guide": "Use git."}""");

        assertThat(registration.getTool()).isEqualTo("git");
        assertThat(registration.getAdditionalProperties()).isNullOrEmpty();
    }
}

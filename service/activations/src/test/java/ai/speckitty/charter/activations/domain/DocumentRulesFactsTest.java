package ai.speckitty.charter.activations.domain;

import static ai.speckitty.charter.activations.domain.ClosureSnapshots.snapshot;
import static org.assertj.core.api.Assertions.assertThat;

import ai.speckitty.charter.activations.domain.MergedSnapshot.InForceAnswer;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RefusalViolation;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The established facts of an activation document at write (I-1 spec §2, §8.1): each facet the closure resolves is
 * stored by its qualified name, a fact it cannot resolve is refused at its pointer, and a stored fact the closure
 * stopped declaring never refuses a write that leaves it as it is.
 */
class DocumentRulesFactsTest {

    private static final List<PackRef> FOUNDATION = List.of(PackRef.of(new PackIdentifier("foundation")));

    private static final InForceFacts NO_OVERRIDES = query -> InForceAnswer.empty();

    private static final ClosureSnapshot CLOSURE = snapshot()
            .pack("foundation", "1.0.0")
            .facets(new FacetIndex(List.of(new FacetIndex.Facet(
                    "foundation::medium", true, List.of("human-facing-text", "source-code"), Set.of()))))
            .build();

    @Test
    void aBareFacetIsStoredQualifiedAndTheRevisionCoversIt() {
        ActivationDocument.Built built = DocumentRules.normalize(
                ActivationDocument.builder()
                        .packs(FOUNDATION)
                        .fact("medium", List.of("source-code", "human-facing-text"))
                        .build(),
                CLOSURE);

        assertThat(DocumentRules.check(built, CLOSURE, NO_OVERRIDES)).isEmpty();
        assertThat(built.document().facts()).containsOnlyKeys("foundation::medium");
        assertThat(built.document().toString())
                .contains(
                        "\"environment\":{\"facts\":[{\"facet\":\"foundation::medium\",\"values\":[\"human-facing-text\",\"source-code\"]}]}");
        assertThat(built.document().revision())
                .isNotEqualTo(ActivationDocument.builder()
                        .packs(FOUNDATION)
                        .build()
                        .document()
                        .revision());
    }

    @Test
    void aFactTheClosureCannotResolveIsRefusedAtItsPointer() {
        ActivationDocument.Built built = DocumentRules.normalize(
                ActivationDocument.builder()
                        .packs(FOUNDATION)
                        .fact("medium", List.of("pdf"))
                        .fact("tone", List.of("formal"))
                        .build(),
                CLOSURE);

        assertThat(DocumentRules.check(built, CLOSURE, NO_OVERRIDES)).hasValueSatisfying(refusal -> {
            assertThat(refusal.code()).isEqualTo(RefusalCode.ACTIVATION_INVALID);
            assertThat(refusal.violations())
                    .extracting(RefusalViolation::pointer, RefusalViolation::code)
                    .containsExactlyInAnyOrder(
                            org.assertj.core.groups.Tuple.tuple("/environment/facts", StatedEnvironment.VALUE_UNKNOWN),
                            org.assertj.core.groups.Tuple.tuple("/environment/facts", StatedEnvironment.FACET_UNKNOWN));
        });
    }

    @Test
    void aStaleStoredFactNeverRefusesAWriteThatKeepsIt() {
        ActivationDocument stored = ActivationDocument.builder()
                .packs(FOUNDATION)
                .fact("gone::facet", List.of("x"))
                .build()
                .document();
        ActivationDocument after = stored.withSelected(ai.speckitty.charter.kernel.domain.ArtifactKind.DIRECTIVE, "D1");

        assertThat(DocumentRules.checkWrite(stored, stored, CLOSURE, NO_OVERRIDES))
                .isEmpty();
        assertThat(after.facts()).as("a per-artifact write keeps the facts").containsOnlyKeys("gone::facet");
    }
}

package ai.speckitty.charter.packs.application;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackQualifiedReference;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Judges a registered relationship's {@code to} by the compose's one rule for which pack a reference means
 * ({@link CompositeComponentResolver.Composed#holder}), the rule the offering and the reference reads apply to what a
 * pack writes, so a registration cannot write an edge that the next read of the offering would refuse. The compose is
 * the source pack's own {@code depends_on} and {@code parent_pack} closure (ruling B3-1, #704), the closure its
 * references resolve over: a pack outside it never refuses the write.
 */
@Service
public final class ComposedRelationshipTargetCheck implements RelationshipTargetCheck {

    private final OfferingReadService offerings;

    /**
     * A check over the source pack's closure.
     *
     * @param offerings the offering read that resolves the closure
     */
    @Autowired
    public ComposedRelationshipTargetCheck(OfferingReadService offerings) {
        this.offerings = Objects.requireNonNull(offerings, "offerings");
    }

    @Override
    public void require(PackIdentifier source, PackQualifiedReference target) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(target, "target");
        CompositeComponentResolver.holderIn(offerings.composed(List.of(source)), target, source);
    }
}

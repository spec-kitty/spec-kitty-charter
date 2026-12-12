package ai.speckitty.charter.packs.domain.rules;

import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RefusalPack;
import ai.speckitty.charter.kernel.domain.RefusalViolation;
import ai.speckitty.charter.packs.domain.ClosureFault;
import ai.speckitty.charter.packs.domain.PackCompositionFacts;
import ai.speckitty.charter.packs.domain.PackCompositionResolver.PackUnderResolution;
import ai.speckitty.charter.packs.domain.PackGraph;
import ai.speckitty.charter.packs.domain.PackOrigins;
import ai.speckitty.charter.packs.domain.facets.FacetCatalog;
import ai.speckitty.charter.packs.domain.facets.FacetsDocument;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * The facet rules of a composed closure (I-1, D5): the {@link FacetCatalog} of the closure's packs, and each member's
 * faults in it. It is judged per compose (ruling C-1, E8): a value conflict refuses the closure that holds both packs,
 * never a pack on its own and never an offering-wide read. Extension references follow Charter's reference rule and its
 * codes ({@code pack_reference_unqualified}, {@code pack_reference_pack_missing}, {@code pack_reference_artifact_missing});
 * the facet faults of {@link FacetCatalog.Fault} are {@code validation_failed} with a violation of their own code at
 * {@code facets.yaml}.
 */
public final class FacetRules {

    /** The rule name a facet fault carries. */
    public static final String RULE = "facets";

    /** The pointer a facet fault's violation carries: the file, since the catalogue keeps no position in it. */
    static final String FILE = "facets.yaml";

    private FacetRules() {}

    /**
     * The facet catalogue of a closure.
     *
     * @param closure the composed closure
     * @param factsOf each member's composition facts
     * @return the catalogue of the members' facets
     */
    public static FacetCatalog catalogOf(
            List<PackUnderResolution> closure, Function<PackUnderResolution, PackCompositionFacts> factsOf) {
        Objects.requireNonNull(closure, "closure");
        Objects.requireNonNull(factsOf, "factsOf");
        Map<PackIdentifier, FacetsDocument> documents = new LinkedHashMap<>();
        Map<String, PackIdentifier> byUlid = new LinkedHashMap<>();
        Map<String, PackDescriptor> descriptors = new LinkedHashMap<>();
        for (PackUnderResolution member : closure) {
            documents.putIfAbsent(
                    member.configured().id(), factsOf.apply(member).facets());
            byUlid.putIfAbsent(member.descriptor().packId(), member.configured().id());
            descriptors.putIfAbsent(member.descriptor().packId(), member.descriptor());
        }
        Map<PackIdentifier, String> ulidOf = new LinkedHashMap<>();
        byUlid.forEach((ulid, pack) -> ulidOf.putIfAbsent(pack, ulid));
        Function<PackIdentifier, Set<PackIdentifier>> reach = pack -> {
            Set<PackIdentifier> out = new LinkedHashSet<>();
            out.add(pack);
            Optional.ofNullable(ulidOf.get(pack))
                    .map(ulid -> PackGraph.dependsOnClosure(ulid, id -> Optional.ofNullable(descriptors.get(id))))
                    .orElse(Set.of())
                    .forEach(ulid -> Optional.ofNullable(byUlid.get(ulid)).ifPresent(out::add));
            return out;
        };
        return FacetCatalog.compose(documents, reach);
    }

    /**
     * One member's facet faults in its closure's catalogue: the faults whose {@code facets.yaml} it holds.
     *
     * @param catalog the closure's catalogue
     * @param closure the composed closure
     * @param member the member judged
     * @return its faults, in the catalogue's order
     */
    public static List<ClosureFault> faultsOf(
            FacetCatalog catalog, List<PackUnderResolution> closure, PackUnderResolution member) {
        Objects.requireNonNull(catalog, "catalog");
        Objects.requireNonNull(closure, "closure");
        Objects.requireNonNull(member, "member");
        Map<PackIdentifier, RefusalPack> named = new LinkedHashMap<>();
        closure.forEach(pack -> named.putIfAbsent(pack.configured().id(), refusalPack(pack)));
        return catalog.faults().stream()
                .filter(fault -> fault.pack().equals(member.configured().id()))
                .map(fault -> toFault(fault, named))
                .toList();
    }

    private static ClosureFault toFault(FacetCatalog.Fault fault, Map<PackIdentifier, RefusalPack> named) {
        List<RefusalPack> packs = new java.util.ArrayList<>();
        Optional.ofNullable(named.get(fault.pack())).ifPresent(packs::add);
        fault.others().forEach(other -> Optional.ofNullable(named.get(other)).ifPresent(packs::add));
        String detail = "pack " + fault.pack().value() + ": " + fault.detail();
        Optional<RefusalCode> reference = referenceCode(fault.code());
        if (reference.isPresent()) {
            return ClosureFault.of(PackOrigins.firstOf(packs), RULE, reference.get(), detail, packs);
        }
        return ClosureFault.of(
                PackOrigins.firstOf(packs),
                RULE,
                RefusalCode.VALIDATION_FAILED,
                detail,
                packs,
                List.of(new RefusalViolation(FILE, fault.code(), fault.detail())));
    }

    private static Optional<RefusalCode> referenceCode(String code) {
        if (FacetCatalog.Fault.REFERENCE_UNQUALIFIED.equals(code)) {
            return Optional.of(RefusalCode.PACK_REFERENCE_UNQUALIFIED);
        }
        if (FacetCatalog.Fault.REFERENCE_PACK_MISSING.equals(code)) {
            return Optional.of(RefusalCode.PACK_REFERENCE_PACK_MISSING);
        }
        if (FacetCatalog.Fault.REFERENCE_MISSING.equals(code)) {
            return Optional.of(RefusalCode.PACK_REFERENCE_ARTIFACT_MISSING);
        }
        return Optional.empty();
    }

    private static RefusalPack refusalPack(PackUnderResolution pack) {
        return new RefusalPack(
                pack.descriptorId(), pack.configured().id(), pack.descriptor().name());
    }
}

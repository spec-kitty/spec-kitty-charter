package ai.speckitty.charter.packs.domain.rules;

import ai.speckitty.charter.kernel.domain.PackDescriptor;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.RefusalPack;
import ai.speckitty.charter.kernel.domain.RefusalViolation;
import ai.speckitty.charter.kernel.domain.guidance.ApplicabilityCondition;
import ai.speckitty.charter.packs.domain.ClosureFault;
import ai.speckitty.charter.packs.domain.PackCompositionFacts;
import ai.speckitty.charter.packs.domain.PackCompositionResolver.PackUnderResolution;
import ai.speckitty.charter.packs.domain.PackGraph;
import ai.speckitty.charter.packs.domain.PackOrigins;
import ai.speckitty.charter.packs.domain.facets.FacetCardinality;
import ai.speckitty.charter.packs.domain.facets.FacetCatalog;
import ai.speckitty.charter.packs.domain.facets.FacetId;
import ai.speckitty.charter.packs.domain.facets.FacetUse;
import ai.speckitty.charter.packs.domain.facets.FacetsDocument;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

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

    /** A condition names a facet no pack of the closure declares. */
    public static final String FACET_UNKNOWN = "applicability_facet_unknown";

    /** A condition names a value its facet does not hold in the closure. */
    public static final String VALUE_UNKNOWN = "applicability_value_unknown";

    /** The conditions on one facet can never all hold together. */
    public static final String UNSATISFIABLE = "applicability_condition_unsatisfiable";

    /** A condition names a {@code value-scoping} facet. */
    public static final String NOT_APPLICABLE_USE = "applicability_facet_not_applicable_use";

    /**
     * One member's applicability faults (I-1 spec §1.2, §1.3, §4): each held artifact's conditions judged against the
     * closure's catalogue, a bare facet name meaning the member's own facet. A name another pack holds bare, or a pack
     * outside the member's closure, is the reference rule's fault; every other is {@code validation_failed} with a
     * violation of its own code, pointing at the artifact.
     *
     * @param catalog the closure's catalogue
     * @param closure the composed closure
     * @param member the member judged
     * @param conditions the conditions each held artifact of the member writes, by bare URN text
     * @return its faults, by artifact in the facts' order, then by condition
     */
    public static List<ClosureFault> applicabilityFaultsOf(
            FacetCatalog catalog,
            List<PackUnderResolution> closure,
            PackUnderResolution member,
            Map<String, List<ApplicabilityCondition>> conditions) {
        Map<PackIdentifier, RefusalPack> named = new LinkedHashMap<>();
        closure.forEach(pack -> named.putIfAbsent(pack.configured().id(), refusalPack(pack)));
        PackIdentifier pack = member.configured().id();
        List<RefusalPack> packs = Optional.ofNullable(named.get(pack)).stream().toList();
        List<ClosureFault> faults = new ArrayList<>();
        conditions.forEach((artifact, written) -> {
            Map<FacetId, List<ApplicabilityCondition>> byFacet = new LinkedHashMap<>();
            for (ApplicabilityCondition condition : written) {
                String shown = artifact + " names facet '" + condition.facet().written() + "'";
                switch (catalog.resolveInContent(pack, condition.facet())) {
                    case FacetCatalog.Resolution.Found found -> {
                        FacetCatalog.Facet facet = catalog.facet(found.id()).orElseThrow();
                        judge(facet, condition, catalog.reachOf(pack))
                                .ifPresent(code -> faults.add(fault(
                                        packs,
                                        code,
                                        artifact,
                                        shown + ", " + wording(code, facet, condition, catalog.reachOf(pack)))));
                        byFacet.computeIfAbsent(found.id(), id -> new ArrayList<>())
                                .add(condition);
                    }
                    case FacetCatalog.Resolution.Unqualified unqualified ->
                        faults.add(ClosureFault.of(
                                PackOrigins.firstOf(packs),
                                RULE,
                                RefusalCode.PACK_REFERENCE_UNQUALIFIED,
                                "pack " + pack.value() + ": " + shown + ", which only another pack declares; write it "
                                        + "<pack>::<id>",
                                packs));
                    case FacetCatalog.Resolution.PackMissing missing ->
                        faults.add(ClosureFault.of(
                                PackOrigins.firstOf(packs),
                                RULE,
                                RefusalCode.PACK_REFERENCE_PACK_MISSING,
                                "pack " + pack.value() + ": " + shown
                                        + ", whose pack is outside its depends_on closure",
                                packs));
                    case FacetCatalog.Resolution.Unknown unknown ->
                        faults.add(fault(
                                packs, FACET_UNKNOWN, artifact, shown + ", which no pack of the closure declares"));
                    case FacetCatalog.Resolution.Ambiguous ambiguous ->
                        throw new IllegalStateException("content resolution is never ambiguous");
                }
            }
            byFacet.forEach((id, on) -> {
                FacetCatalog.Facet facet = catalog.facet(id).orElseThrow();
                if (!satisfiable(facet, on)) {
                    faults.add(fault(
                            packs,
                            UNSATISFIABLE,
                            artifact,
                            artifact + "'s conditions on facet " + id.qualified() + " can never all hold"));
                }
            });
        });
        return faults;
    }

    /**
     * The fault of one condition on a facet it resolves to, when it has one. A value counts only when a pack the writer
     * reaches gave it: a value another pack of the compose adds is not the writer's to name, or the same pack would
     * pass in one composition and fail in another.
     */
    private static Optional<String> judge(
            FacetCatalog.Facet facet, ApplicabilityCondition condition, Set<PackIdentifier> reach) {
        if (facet.declaration().use() == FacetUse.VALUE_SCOPING) {
            return Optional.of(NOT_APPLICABLE_USE);
        }
        if (!condition.values().stream().allMatch(value -> reaches(facet, value, reach))) {
            return Optional.of(VALUE_UNKNOWN);
        }
        return Optional.empty();
    }

    private static boolean reaches(FacetCatalog.Facet facet, String value, Set<PackIdentifier> reach) {
        PackIdentifier contributor = facet.contributors().get(value);
        return contributor != null && reach.contains(contributor);
    }

    private static String wording(
            String code, FacetCatalog.Facet facet, ApplicabilityCondition condition, Set<PackIdentifier> reach) {
        return switch (code) {
            case NOT_APPLICABLE_USE -> "a value-scoping facet, which no condition may name";
            default ->
                "whose values do not include "
                        + condition.values().stream()
                                .filter(value -> !reaches(facet, value, reach))
                                .map(value -> "'" + value + "'")
                                .collect(Collectors.joining(", "));
        };
    }

    /**
     * Whether some statement of the facet satisfies every condition on it: for a {@code one} facet, a single value in
     * every {@code any_of} and in no {@code none_of}; for a {@code many} facet, each {@code any_of} keeps a value no
     * {@code none_of} excludes. A condition with no values holds for no statement. A {@code none_of} that covers every
     * value the facet declares is deliberately not refused: a larger closure can extend the facet with a value it
     * leaves open.
     */
    static boolean satisfiable(FacetCatalog.Facet facet, List<ApplicabilityCondition> conditions) {
        Set<String> excluded = new HashSet<>();
        List<Set<String>> required = new ArrayList<>();
        for (ApplicabilityCondition condition : conditions) {
            if (condition.values().isEmpty()) {
                return false;
            }
            if (condition.mode() == ApplicabilityCondition.Mode.NONE_OF) {
                excluded.addAll(condition.values());
            } else {
                required.add(new HashSet<>(condition.values()));
            }
        }
        required.forEach(values -> values.removeAll(excluded));
        if (required.stream().anyMatch(Set::isEmpty)) {
            return false;
        }
        if (facet.declaration().cardinality() == FacetCardinality.ONE && !required.isEmpty()) {
            Set<String> common = new HashSet<>(required.getFirst());
            required.forEach(common::retainAll);
            return !common.isEmpty();
        }
        return true;
    }

    private static ClosureFault fault(List<RefusalPack> packs, String code, String artifact, String detail) {
        return ClosureFault.of(
                PackOrigins.firstOf(packs),
                RULE,
                RefusalCode.VALIDATION_FAILED,
                detail,
                packs,
                List.of(new RefusalViolation(artifact, code, detail)));
    }

    private static ClosureFault toFault(FacetCatalog.Fault fault, Map<PackIdentifier, RefusalPack> named) {
        List<RefusalPack> packs = new ArrayList<>();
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

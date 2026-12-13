package ai.speckitty.charter.packs.domain.facets;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.guidance.FacetReference;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;

/**
 * The facets of one compose (D5, I-1 spec §1.1 and §1.2): every facet the closure's packs declare, keyed by its identity
 * {@code <pack>::<id>}, with the values its declaration and the extensions of the closure give it, and the faults found
 * composing them. It is judged per compose: the closure an activation names, or a pack's own closure at registration.
 * A fault never refuses the compose of the packs it does not concern (ruling C-1, E8).
 *
 * <p>Composition does not depend on the order the packs are given in: extensions apply by pack id, and the faults are
 * sorted. A facet's values are its declared values in authored order, then each extending pack's values by pack id, in
 * the order that pack wrote them.
 */
public final class FacetCatalog {

    private final Map<FacetId, Facet> facets;
    private final List<Fault> faults;
    private final Function<PackIdentifier, Set<PackIdentifier>> closure;

    private FacetCatalog(
            Map<FacetId, Facet> facets, List<Fault> faults, Function<PackIdentifier, Set<PackIdentifier>> closure) {
        this.facets = facets;
        this.faults = faults;
        this.closure = closure;
    }

    /**
     * A catalogue with no facet: the catalogue of a compose whose packs declare none.
     *
     * @return the empty catalogue
     */
    public static FacetCatalog empty() {
        return new FacetCatalog(Map.of(), List.of(), pack -> Set.of(pack));
    }

    /**
     * Composes the facets of a closure.
     *
     * @param documents each pack of the closure with its {@code facets.yaml}, in any order
     * @param closure each pack's {@code depends_on} closure, transitive, the pack itself included
     * @return the catalogue, with every fault found
     */
    public static FacetCatalog compose(
            Map<PackIdentifier, FacetsDocument> documents, Function<PackIdentifier, Set<PackIdentifier>> closure) {
        Objects.requireNonNull(documents, "documents");
        Objects.requireNonNull(closure, "closure");
        Composition composition = new Composition(new TreeMap<>(byValue(documents)), closure);
        composition.declare();
        composition.extend();
        List<Fault> faults = new ArrayList<>(composition.faults);
        faults.sort(Fault.ORDER);
        Map<FacetId, Facet> facets = new LinkedHashMap<>();
        composition.declared.forEach((id, builder) -> facets.put(id, builder.build()));
        return new FacetCatalog(Map.copyOf(facets), List.copyOf(faults), closure);
    }

    private static Map<String, Map.Entry<PackIdentifier, FacetsDocument>> byValue(
            Map<PackIdentifier, FacetsDocument> documents) {
        Map<String, Map.Entry<PackIdentifier, FacetsDocument>> sorted = new TreeMap<>();
        documents.forEach((pack, document) -> sorted.put(pack.value(), Map.entry(pack, document)));
        return sorted;
    }

    /**
     * Every facet of the compose, in identity order.
     *
     * @return the facets
     */
    public List<Facet> facets() {
        return facets.values().stream().sorted(Comparator.comparing(Facet::id)).toList();
    }

    /**
     * The faults found composing the facets, sorted by pack, then code, then detail.
     *
     * @return the faults; empty when the facets compose
     */
    public List<Fault> faults() {
        return faults;
    }

    /**
     * The facet of an identity.
     *
     * @param id the identity
     * @return the facet, or empty when the compose declares none
     */
    public Optional<Facet> facet(FacetId id) {
        return Optional.ofNullable(facets.get(Objects.requireNonNull(id, "id")));
    }

    /**
     * Resolves a facet named in a request or an established fact (I-1 spec §1.2): a qualified name names exactly that
     * facet; a bare name names the one facet of that id in the compose, and is ambiguous when there are several.
     *
     * @param written the facet as written
     * @return the resolution
     */
    public Resolution resolveStated(FacetReference written) {
        Objects.requireNonNull(written, "written");
        if (written.pack().isPresent()) {
            FacetId id = new FacetId(written.pack().get(), written.id());
            return facets.containsKey(id) ? new Resolution.Found(id) : new Resolution.Unknown();
        }
        List<FacetId> candidates = candidates(written.id());
        return switch (candidates.size()) {
            case 0 -> new Resolution.Unknown();
            case 1 -> new Resolution.Found(candidates.getFirst());
            default -> new Resolution.Ambiguous(candidates);
        };
    }

    /**
     * Resolves a facet named in a pack's content (I-1 spec §1.2), by Charter's reference rule: a bare name means the
     * writing pack's own facet; another pack's facet is written {@code <pack>::<id>}, and that pack must be in the
     * writer's {@code depends_on} closure.
     *
     * @param pack the writing pack
     * @param written the facet as written
     * @return the resolution
     */
    public Resolution resolveInContent(PackIdentifier pack, FacetReference written) {
        Objects.requireNonNull(pack, "pack");
        Objects.requireNonNull(written, "written");
        return resolveFrom(pack, written, facets.keySet(), closure);
    }

    private static Resolution resolveFrom(
            PackIdentifier pack,
            FacetReference written,
            Set<FacetId> declared,
            Function<PackIdentifier, Set<PackIdentifier>> closure) {
        Set<PackIdentifier> reach = closure.apply(pack);
        if (written.pack().isPresent()) {
            PackIdentifier named = written.pack().get();
            if (!named.equals(pack) && !reach.contains(named)) {
                return new Resolution.PackMissing(named);
            }
            FacetId id = new FacetId(named, written.id());
            return declared.contains(id) ? new Resolution.Found(id) : new Resolution.Unknown();
        }
        FacetId own = new FacetId(pack, written.id());
        if (declared.contains(own)) {
            return new Resolution.Found(own);
        }
        List<FacetId> holders = declared.stream()
                .filter(id -> id.id().equals(written.id()) && reach.contains(id.pack()))
                .sorted()
                .toList();
        return holders.isEmpty() ? new Resolution.Unknown() : new Resolution.Unqualified(holders);
    }

    /**
     * The packs a pack's content reaches: itself and its {@code depends_on} closure.
     *
     * @param pack the writing pack
     * @return the packs whose facets and values it may name
     */
    public Set<PackIdentifier> reachOf(PackIdentifier pack) {
        return closure.apply(Objects.requireNonNull(pack, "pack"));
    }

    private List<FacetId> candidates(String id) {
        return facets.keySet().stream()
                .filter(facet -> facet.id().equals(id))
                .sorted()
                .toList();
    }

    /**
     * A facet of the compose.
     *
     * @param id its identity
     * @param declaration its declaration
     * @param values its values: the declared ones, then those the closure's extensions add
     * @param contributors the pack that gave each value, by value id
     * @param conflicted the value ids two packs of the compose add where neither depends on the other
     *     ({@code facet_value_conflict}): a statement naming one is ambiguous
     */
    public record Facet(
            FacetId id,
            FacetDeclaration declaration,
            List<FacetValue> values,
            Map<String, PackIdentifier> contributors,
            Set<String> conflicted) {

        /**
         * Copies the lists.
         *
         * @param id its identity
         * @param declaration its declaration
         * @param values its values
         * @param contributors the pack that gave each value
         * @param conflicted the conflicted value ids
         */
        public Facet {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(declaration, "declaration");
            values = List.copyOf(values);
            contributors = Map.copyOf(contributors);
            conflicted = Set.copyOf(conflicted);
        }

        /**
         * The value of an id.
         *
         * @param valueId the value id
         * @return the value, or empty when the facet has none of that id
         */
        public Optional<FacetValue> value(String valueId) {
            return values.stream().filter(value -> value.id().equals(valueId)).findFirst();
        }

        /**
         * The facet's value ids, in its value order.
         *
         * @return the ids
         */
        public List<String> valueIds() {
            return values.stream().map(FacetValue::id).toList();
        }
    }

    /** How a written facet name resolves. */
    public sealed interface Resolution {

        /**
         * It names one facet.
         *
         * @param id the facet
         */
        record Found(FacetId id) implements Resolution {}

        /**
         * A bare name that several facets of the compose share (a request or an established fact).
         *
         * @param candidates the facets it could mean, in identity order
         */
        record Ambiguous(List<FacetId> candidates) implements Resolution {}

        /**
         * A bare name in pack content that only other packs of the writer's closure declare
         * ({@code pack_reference_unqualified}).
         *
         * @param holders the facets it could mean, in identity order
         */
        record Unqualified(List<FacetId> holders) implements Resolution {}

        /**
         * A qualified name in pack content whose pack is outside the writer's closure ({@code pack_reference_pack_missing}).
         *
         * @param pack the named pack
         */
        record PackMissing(PackIdentifier pack) implements Resolution {}

        /** No facet of the compose has that name. */
        record Unknown() implements Resolution {}
    }

    /**
     * A fault found composing the facets.
     *
     * @param code the fault's code, as the wire spells it
     * @param pack the pack whose {@code facets.yaml} holds the fault
     * @param others the other packs the fault names, in id order (the other side of a value conflict)
     * @param detail what is wrong, in words
     */
    public record Fault(String code, PackIdentifier pack, List<PackIdentifier> others, String detail) {

        /**
         * A facet id declared twice in one pack, a value id written twice in one declaration or extension, an extension
         * of the pack's own facet, or one that adds a value its facet already has (I-1 spec §1.1 and §4).
         */
        public static final String EXTENSION_INVALID = "facet_extension_invalid";

        /** Two packs of the compose, neither depending on the other, add one value id to one facet. */
        public static final String VALUE_CONFLICT = "facet_value_conflict";

        /** The faults' order: by pack, then code, then detail. */
        static final Comparator<Fault> ORDER = Comparator.comparing(
                        (Fault fault) -> fault.pack().value())
                .thenComparing(Fault::code)
                .thenComparing(Fault::detail);

        /**
         * Checks the parts.
         *
         * @param code the code
         * @param pack the faulty pack
         * @param others the other packs named
         * @param detail what is wrong
         */
        public Fault {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(pack, "pack");
            others = others.stream()
                    .sorted(Comparator.comparing(PackIdentifier::value))
                    .toList();
            Objects.requireNonNull(detail, "detail");
        }

        /** The unqualified-reference code, as artifact references spell it. */
        public static final String REFERENCE_UNQUALIFIED = RefusalCode.PACK_REFERENCE_UNQUALIFIED.token();

        /** The out-of-closure reference code, as artifact references spell it. */
        public static final String REFERENCE_PACK_MISSING = RefusalCode.PACK_REFERENCE_PACK_MISSING.token();

        /** The missing-target reference code, as artifact references spell it. */
        public static final String REFERENCE_MISSING = RefusalCode.PACK_REFERENCE_ARTIFACT_MISSING.token();
    }

    /** The mutable state of one composition. */
    private static final class Composition {

        private final Map<String, Map.Entry<PackIdentifier, FacetsDocument>> documents;
        private final Function<PackIdentifier, Set<PackIdentifier>> closure;
        private final Map<FacetId, FacetBuilder> declared = new TreeMap<>();
        private final List<Fault> faults = new ArrayList<>();

        Composition(
                Map<String, Map.Entry<PackIdentifier, FacetsDocument>> documents,
                Function<PackIdentifier, Set<PackIdentifier>> closure) {
            this.documents = documents;
            this.closure = closure;
        }

        void declare() {
            documents.values().forEach(entry -> {
                PackIdentifier pack = entry.getKey();
                for (FacetDeclaration declaration : entry.getValue().facets()) {
                    FacetId id = new FacetId(pack, declaration.id());
                    if (declared.containsKey(id)) {
                        fault(
                                Fault.EXTENSION_INVALID,
                                pack,
                                "facets.yaml declares facet '" + declaration.id() + "' twice");
                        continue;
                    }
                    duplicateValues(pack, "facet '" + declaration.id() + "'", declaration.values());
                    FacetBuilder builder = new FacetBuilder(id, declaration);
                    declaration.values().forEach(value -> builder.add(value, pack));
                    declared.put(id, builder);
                }
            });
        }

        void extend() {
            Set<FacetId> names = Set.copyOf(declared.keySet());
            documents.values().forEach(entry -> {
                PackIdentifier pack = entry.getKey();
                for (FacetExtension extension : entry.getValue().extensions()) {
                    Optional<FacetId> target = target(pack, extension.facet(), names);
                    if (target.isEmpty()) {
                        continue;
                    }
                    duplicateValues(pack, "the extension of " + target.get(), extension.values());
                    FacetBuilder facet = Objects.requireNonNull(declared.get(target.get()), "facet");
                    for (FacetValue value : extension.values()) {
                        add(facet, value, pack);
                    }
                }
            });
        }

        private Optional<FacetId> target(PackIdentifier pack, FacetReference written, Set<FacetId> names) {
            String shown = "facets.yaml extends '" + written.written() + "'";
            if (written.pack().filter(pack::equals).isPresent()
                    || (written.pack().isEmpty() && names.contains(new FacetId(pack, written.id())))) {
                fault(
                        Fault.EXTENSION_INVALID,
                        pack,
                        shown + ", a facet the pack declares itself; add the values" + " to its declaration");
                return Optional.empty();
            }
            return switch (resolveFrom(pack, written, names, closure)) {
                case Resolution.Found found -> Optional.of(found.id());
                case Resolution.Unqualified unqualified -> {
                    fault(
                            Fault.REFERENCE_UNQUALIFIED,
                            pack,
                            shown + ", which only " + join(unqualified.holders()) + " declares; write it qualified");
                    yield Optional.empty();
                }
                case Resolution.PackMissing missing -> {
                    fault(
                            Fault.REFERENCE_PACK_MISSING,
                            pack,
                            shown + ", but pack '" + missing.pack().value() + "' is not in its depends_on closure");
                    yield Optional.empty();
                }
                case Resolution.Ambiguous ambiguous -> throw new IllegalStateException("content resolves no ambiguity");
                case Resolution.Unknown unknown -> {
                    fault(Fault.REFERENCE_MISSING, pack, shown + ", which no pack of its closure declares");
                    yield Optional.empty();
                }
            };
        }

        private void add(FacetBuilder facet, FacetValue value, PackIdentifier pack) {
            Optional<PackIdentifier> existing = facet.contributor(value.id());
            if (existing.isEmpty()) {
                facet.add(value, pack);
                return;
            }
            PackIdentifier other = existing.get();
            if (closure.apply(pack).contains(other) || closure.apply(other).contains(pack)) {
                PackIdentifier offender = closure.apply(pack).contains(other) ? pack : other;
                fault(
                        Fault.EXTENSION_INVALID,
                        offender,
                        "facets.yaml adds value '" + value.id() + "' to " + facet.id + ", which already has it");
                return;
            }
            facet.conflicted.add(value.id());
            faults.add(new Fault(
                    Fault.VALUE_CONFLICT,
                    pack,
                    List.of(other),
                    "facets.yaml adds value '" + value.id()
                            + "' to " + facet.id + ", which pack '" + other.value()
                            + "' also adds; neither depends on the"
                            + " other"));
        }

        private void duplicateValues(PackIdentifier pack, String where, List<FacetValue> values) {
            Set<String> seen = new HashSet<>();
            for (FacetValue value : values) {
                if (!seen.add(value.id())) {
                    fault(
                            Fault.EXTENSION_INVALID,
                            pack,
                            "facets.yaml writes value '" + value.id() + "' twice in " + where);
                }
            }
        }

        private void fault(String code, PackIdentifier pack, String detail) {
            faults.add(new Fault(code, pack, List.of(), detail));
        }

        private static String join(List<FacetId> ids) {
            return String.join(", ", ids.stream().map(FacetId::qualified).toList());
        }
    }

    /** One facet's values as the composition gathers them. */
    private static final class FacetBuilder {

        private final FacetId id;
        private final FacetDeclaration declaration;
        private final List<FacetValue> values = new ArrayList<>();
        private final Map<String, PackIdentifier> contributors = new LinkedHashMap<>();
        private final Set<String> conflicted = new HashSet<>();

        FacetBuilder(FacetId id, FacetDeclaration declaration) {
            this.id = id;
            this.declaration = declaration;
        }

        Optional<PackIdentifier> contributor(String valueId) {
            return Optional.ofNullable(contributors.get(valueId));
        }

        void add(FacetValue value, PackIdentifier pack) {
            if (contributors.putIfAbsent(value.id(), pack) == null) {
                values.add(value);
            }
        }

        Facet build() {
            return new Facet(id, declaration, values, contributors, conflicted);
        }
    }
}

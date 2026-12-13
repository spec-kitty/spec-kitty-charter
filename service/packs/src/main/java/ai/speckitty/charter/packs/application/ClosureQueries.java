package ai.speckitty.charter.packs.application;

import ai.speckitty.charter.kernel.domain.ArtifactKind;
import ai.speckitty.charter.kernel.domain.CharterArtifact;
import ai.speckitty.charter.kernel.domain.CharterRefusal;
import ai.speckitty.charter.kernel.domain.Fingerprint;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.kernel.domain.PackUlid;
import ai.speckitty.charter.kernel.domain.RefusalCode;
import ai.speckitty.charter.kernel.domain.Urn;
import ai.speckitty.charter.packs.domain.ConfiguredPack;
import ai.speckitty.charter.packs.domain.NodeAttribution;
import ai.speckitty.charter.packs.domain.Pack;
import ai.speckitty.charter.packs.domain.PackCatalogRepository;
import ai.speckitty.charter.packs.domain.PackCompanionFiles;
import ai.speckitty.charter.packs.domain.PackCompositionResolver.PackUnderResolution;
import ai.speckitty.charter.packs.domain.PackNodeRepository;
import ai.speckitty.charter.packs.domain.PackRepository;
import ai.speckitty.charter.packs.domain.Payload;
import ai.speckitty.charter.packs.domain.PerPackPolicy;
import ai.speckitty.charter.packs.domain.Preset;
import ai.speckitty.charter.packs.domain.ProfileEnhancementGateway;
import ai.speckitty.charter.packs.domain.RequiredFloor;
import ai.speckitty.charter.packs.domain.ScopedPolicies;
import ai.speckitty.charter.packs.domain.StepHolding;
import java.time.Duration;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Everything a caller may ask about the content of a composition closure, in one verified read (NFR-007): the closure
 * is composed once, inside one {@link ConsistentRead}, and every answer of the {@link ClosureView} is built from that
 * compose and the facts it was judged on. A pack change during the read answers {@code stale_input}; it never gives a
 * mixed answer. A closure that cannot compose refuses as the compose refuses, unchanged.
 */
@Service
public final class ClosureQueries {

    private static final String STALE = "The packs changed while the closure was read; read it again.";
    private static final String CLOSURE_DOMAIN = "charter-closure/v1";

    /** How many times a stale read is tried again (research R-lock); after that {@code stale_input} is the answer. */
    private static final int RETRIES = 3;

    /** The longest a retry waits for a running swap to end before it reads again. */
    private static final Duration SWAP_WAIT = Duration.ofMillis(250);

    private final OfferingReadService offering;
    private final PackCatalogRepository catalog;
    private final ConsistentRead read;
    private final Optional<Stores> stores;

    /**
     * The composes already verified, by roots, verified digest and configured packs (J5), when this instance remembers;
     * empty when it does not. The verified digest covers every configured pack's digested files and the project
     * configuration, and the configured packs name which packs are configured and at which level, which a pack with no
     * digested file does not move the digest for: a compose is a function of the three, so a remembered one is answered
     * only while all three are unchanged, and a changed pack composes afresh. A compose is remembered only after its
     * read is verified, never from inside the read.
     */
    private final Optional<Map<Remembered, Loaded>> memo;

    /** How many verified composes an instance remembers; the eldest is dropped first. */
    static final int MEMO_LIMIT = 8;

    /** What a compose is remembered under: the roots, the verified digest and the configured packs it was read with. */
    private record Remembered(List<PackIdentifier> roots, String fingerprint, List<ConfiguredPack> configured) {}

    /**
     * The ports a view reads a winner's entity and a step's stored prompt through, and the profile merge it composes an
     * effective agent profile with, when it has one.
     */
    private record Stores(
            PackRepository packs,
            PackCompanionFiles companions,
            Optional<ProfileEnhancementGateway> profiles,
            PackNodeRepository nodes) {}

    /**
     * Queries over the offering's compose, whose views read no winner entity.
     *
     * @param offering the service that composes a closure and maps it to the offering's shape
     * @param catalog the configured packs, the roots are checked against before the compose
     * @param read the verifier that digests the inputs before and after the read
     */
    public ClosureQueries(OfferingReadService offering, PackCatalogRepository catalog, ConsistentRead read) {
        this(offering, catalog, read, Optional.empty(), false);
    }

    /**
     * Queries over the offering's compose whose views also read the stored prompt of a step
     * ({@link ClosureView#effectivePrompt}), and compose no effective agent profile.
     *
     * @param offering the service that composes a closure and maps it to the offering's shape
     * @param catalog the configured packs, the roots are checked against before the compose
     * @param read the verifier that digests the inputs before and after the read
     * @param packs the port a view reads the entity of a winning artifact through ({@link ClosureView#effectiveArtifact})
     * @param companions the port a view reads the stored prompt of a step through
     * @param nodes the port a view reads the provenance and tags of a winner's node through
     */
    public ClosureQueries(
            OfferingReadService offering,
            PackCatalogRepository catalog,
            ConsistentRead read,
            PackRepository packs,
            PackCompanionFiles companions,
            PackNodeRepository nodes) {
        this(
                offering,
                catalog,
                read,
                packs,
                companions,
                Optional.empty(),
                Objects.requireNonNull(nodes, "nodes"),
                false);
    }

    /**
     * Queries whose views also compose the effective agent profile ({@link ClosureView#resolvedProfile}). These are the
     * deployed queries, and they remember a verified compose by its digest ({@link #MEMO_LIMIT} of them): give them a
     * {@link ConsistentRead} over the content digest of the packs, never a digest that stands still while the packs
     * change, or build a new instance per read.
     *
     * @param offering the service that composes a closure and maps it to the offering's shape
     * @param catalog the configured packs, the roots are checked against before the compose
     * @param read the verifier that digests the inputs before and after the read
     * @param packs the port a view reads the entity of a winning artifact through ({@link ClosureView#effectiveArtifact})
     * @param companions the port a view reads the stored prompt of a step through
     * @param profiles the profile enhancement merge and inheritance (rulings D5 to D7)
     * @param nodes the port a view reads the provenance and tags of a winner's node through
     *     ({@link ClosureView#effectiveArtifact})
     * @see #remembering
     */
    @Autowired
    public ClosureQueries(
            OfferingReadService offering,
            PackCatalogRepository catalog,
            ConsistentRead read,
            PackRepository packs,
            PackCompanionFiles companions,
            ProfileEnhancementGateway profiles,
            PackNodeRepository nodes) {
        this(
                offering,
                catalog,
                read,
                packs,
                companions,
                Optional.of(Objects.requireNonNull(profiles, "profiles")),
                Objects.requireNonNull(nodes, "nodes"),
                true);
    }

    /**
     * The queries that remember a verified compose, by name: the deployed shape (what Spring builds through the
     * {@link Autowired} constructor). The constructors without a profile merge never remember.
     *
     * @param offering the service that composes a closure and maps it to the offering's shape
     * @param catalog the configured packs, the roots are checked against before the compose
     * @param read the verifier that digests the inputs before and after the read
     * @param packs the port a view reads the entity of a winning artifact through
     * @param companions the port a view reads the stored prompt of a step through
     * @param profiles the profile enhancement merge and inheritance
     * @param nodes the port a view reads the provenance and tags of a winner's node through
     * @return queries that remember a verified compose by its digest
     */
    public static ClosureQueries remembering(
            OfferingReadService offering,
            PackCatalogRepository catalog,
            ConsistentRead read,
            PackRepository packs,
            PackCompanionFiles companions,
            ProfileEnhancementGateway profiles,
            PackNodeRepository nodes) {
        return new ClosureQueries(offering, catalog, read, packs, companions, profiles, nodes);
    }

    private ClosureQueries(
            OfferingReadService offering,
            PackCatalogRepository catalog,
            ConsistentRead read,
            PackRepository packs,
            PackCompanionFiles companions,
            Optional<ProfileEnhancementGateway> profiles,
            PackNodeRepository nodes,
            boolean remembers) {
        this(
                offering,
                catalog,
                read,
                Optional.of(new Stores(
                        Objects.requireNonNull(packs, "packs"),
                        Objects.requireNonNull(companions, "companions"),
                        profiles,
                        nodes)),
                remembers);
    }

    /**
     * Only the deployed queries remember (the {@link Autowired} constructor), whose digest is the content digest of
     * every input; queries over an overlay or a test double, whose digest may stand still while their packs change,
     * compose on every read.
     */
    private ClosureQueries(
            OfferingReadService offering,
            PackCatalogRepository catalog,
            ConsistentRead read,
            Optional<Stores> stores,
            boolean remembers) {
        this.offering = Objects.requireNonNull(offering, "offering");
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.read = Objects.requireNonNull(read, "read");
        this.stores = Objects.requireNonNull(stores, "stores");
        this.memo = remembers ? Optional.of(Collections.synchronizedMap(new Eldest())) : Optional.empty();
    }

    /** An access-ordered map that drops its eldest entry past {@link #MEMO_LIMIT}. */
    private static final class Eldest extends LinkedHashMap<Remembered, Loaded> {
        private static final long serialVersionUID = 1L;

        Eldest() {
            super(MEMO_LIMIT * 2, 0.75f, true);
        }

        @Override
        protected boolean removeEldestEntry(Map.Entry<Remembered, Loaded> eldest) {
            return size() > MEMO_LIMIT;
        }
    }

    /**
     * The closure of the roots: an activation names its root packs (ruling B3-4, #704).
     *
     * @param roots the configured identifiers the closure is rooted at
     * @return the closure's view, with the verified fingerprint
     * @throws CharterRefusal with a composition refusal when the closure cannot compose, {@code PACK_UNREADABLE} when an
     *     input of it cannot be read, or {@code STALE_INPUT} when the inputs changed during the read and three retries,
     *     each after the running swap ended, changed again
     * @throws UnknownRootException when a root names no configured pack, naming every such root; nothing is composed
     */
    public ClosureView snapshot(List<PackIdentifier> roots) {
        Objects.requireNonNull(roots, "roots");
        for (int retry = 0; ; retry++) {
            try {
                return snapshotOnce(roots);
            } catch (CharterRefusal refused) {
                if (refused.code() != RefusalCode.STALE_INPUT || retry >= RETRIES) {
                    throw refused;
                }
                read.awaitWrites(SWAP_WAIT);
            }
        }
    }

    /**
     * The closure of the roots composed inside a verified read the CALLER holds: the same compose and the same view as
     * {@link #snapshot}, with no {@link ConsistentRead} of its own and no retry. Call it in the supplier of a
     * {@link ConsistentRead#read}, whose two digests then judge the compose with whatever else the supplier read, and a
     * change is the caller's {@code stale_input}. The view's {@link ClosureView#fingerprint()} is the digest of the
     * closure's own packs, taken in this call; the caller's verified digest is the whole-source one.
     *
     * @param roots the configured identifiers the closure is rooted at
     * @return the closure's view
     * @throws CharterRefusal as {@link #snapshot} refuses, except that a stale input is the caller's to find
     * @throws UnknownRootException when a root names no configured pack
     */
    public ClosureView snapshotWithin(List<PackIdentifier> roots) {
        Objects.requireNonNull(roots, "roots");
        Loaded loaded = loaded(roots);
        return viewOf(loaded.composed(), loaded.closureFingerprint(), loaded.closureFingerprint());
    }

    /** One verified read of the closure. */
    private ClosureView snapshotOnce(List<PackIdentifier> roots) {
        if (memo.isEmpty()) {
            ConsistentRead.Verified<Loaded> verified = read.read(STALE, () -> loaded(roots));
            return viewOf(
                    verified.value().composed(),
                    verified.fingerprint(),
                    verified.value().closureFingerprint());
        }
        Map<Remembered, Loaded> remembered = memo.get();
        List<PackIdentifier> key = List.copyOf(roots);
        ConsistentRead.Verified<Attempt> verified = read.readAt(STALE, digest -> {
            List<ConfiguredPack> configured = List.copyOf(catalog.configured());
            Loaded known = remembered.get(new Remembered(key, digest, configured));
            if (known != null) {
                return new Attempt(known, configured, false);
            }
            Loaded fresh = loaded(roots);
            // A pack directory with no digested file (an empty one) can come and go without moving the digest: the
            // compose is remembered only when the configured packs it ran under are the ones the key names.
            boolean settled = configured.equals(List.copyOf(catalog.configured()));
            return new Attempt(fresh, configured, settled);
        });
        Attempt attempt = verified.value();
        if (attempt.remember()) {
            // Remembered only now: the second digest agreed, so the compose read the inputs this digest names.
            remembered.put(new Remembered(key, verified.fingerprint(), attempt.configured()), attempt.loaded());
        }
        return viewOf(
                attempt.loaded().composed(),
                verified.fingerprint(),
                attempt.loaded().closureFingerprint());
    }

    /**
     * One remembering read: the load, the configured packs it was read with, and whether to remember it once verified
     * (it composed afresh, and the configured packs held still while it did).
     */
    private record Attempt(Loaded loaded, List<ConfiguredPack> configured, boolean remember) {}

    /** What one load reads: the compose, and the digest of the closure's own packs taken inside the same verified read. */
    private record Loaded(OfferingReadService.ComposedClosure composed, String closureFingerprint) {}

    private Loaded loaded(List<PackIdentifier> roots) {
        OfferingReadService.ComposedClosure composed = composedOfKnownRoots(roots);
        return new Loaded(composed, closureFingerprint(composed.packs()));
    }

    /**
     * The digest of the packs IN the closure: each pack's configured id and level in closure order, then the digest of
     * each of those packs' files alone, in the same order. A configured pack outside the closure is not in it, so it
     * leaves the digest as it is. The closure order is the compose's (level, then pack id, dependencies first), never
     * the order the packs are configured in, and each pack's files are digested on their own in that order, so the
     * digest, and every effective read's tag over it, is the same however the packs are configured (NFR-001, NFR-004).
     */
    private String closureFingerprint(List<PackUnderResolution> packs) {
        Fingerprint digest = Fingerprint.sha256().add(CLOSURE_DOMAIN);
        packs.forEach(pack -> digest.add(pack.configured().id().value())
                .add(pack.configured().level().token()));
        packs.forEach(pack ->
                digest.add(read.fingerprintOf(List.of(pack.configured().id().value()))));
        return digest.value();
    }

    /** The compose of the roots, once every root is a configured pack (checked first, in the same verified read). */
    private OfferingReadService.ComposedClosure composedOfKnownRoots(List<PackIdentifier> roots) {
        Set<PackIdentifier> configured =
                catalog.configured().stream().map(ConfiguredPack::id).collect(Collectors.toSet());
        List<String> unknown = roots.stream()
                .filter(root -> !configured.contains(root))
                .map(PackIdentifier::value)
                .distinct()
                .toList();
        if (!unknown.isEmpty()) {
            throw new UnknownRootException(unknown);
        }
        return offering.composedWithFacts(roots);
    }

    private ClosureView viewOf(
            OfferingReadService.ComposedClosure composed, String fingerprint, String closureFingerprint) {
        List<PackUnderResolution> packs = composed.packs();
        Map<ArtifactKind, Set<String>> heldIds = new EnumMap<>(ArtifactKind.class);
        Map<Urn, PackUlid> holderOf = new LinkedHashMap<>();
        heldOf(packs, heldIds, holderOf);
        List<PackUlid> closurePackIds =
                packs.stream().map(PackUnderResolution::descriptorId).toList();
        List<ClosureView.HeldPreset> presets = winningPresets(composed);
        return new ClosureView(
                OfferingReadService.entriesOf(packs),
                heldIds,
                holderOf,
                RequiredFloor.of(byHolder(closurePackIds, presets), holderOf.keySet()),
                policyOf(composed),
                closurePackIds,
                presets,
                parentsOf(packs),
                fingerprint,
                EdgeIndex.of(packs, composed.facts()),
                new ClosureView.MergeInputs(packs, composed.facts(), winnerSource(packs, closureFingerprint)),
                closureFingerprint);
    }

    /**
     * Where a view reads the entity of a winner, and the stored prompt of a step, from: the pack store, each read checked
     * against the digest of the closure's own packs the view was verified at, so what a pack that moved since holds is
     * {@code stale_input} and never part of a mixed answer.
     */
    private ClosureView.WinnerSource winnerSource(List<PackUnderResolution> closure, String closureFingerprint) {
        if (stores.isEmpty()) {
            return ClosureView.WinnerSource.none();
        }
        PackRepository repository = stores.get().packs();
        PackCompanionFiles companions = stores.get().companions();
        Optional<ProfileEnhancementGateway> profiles = stores.get().profiles();
        PackNodeRepository nodes = stores.get().nodes();
        return new ClosureView.WinnerSource() {
            @Override
            public NodeAttribution node(PackIdentifier pack, Urn urn) {
                // Unchecked: the view reads the node before the winner's entity, whose check covers both.
                return nodes.node(pack, urn);
            }

            @Override
            public Optional<ProfileEnhancementGateway> profileMerge() {
                return profiles;
            }

            @Override
            public Optional<CharterArtifact> read(PackIdentifier pack, ArtifactKind kind, String id) {
                Optional<CharterArtifact> found = artifact(repository, pack, kind, id);
                checkUnchanged(closure, closureFingerprint);
                return found;
            }

            @Override
            public Map<Urn, ClosureView.WinningEntity> readAll(Map<Urn, PackIdentifier> holders, boolean withNodes) {
                Map<PackIdentifier, Pack> loaded = new HashMap<>();
                // The graph documents of each holding pack, read only when the nodes are asked, once per batch and
                // before the check below, so every node is of the state the check verifies. The load keeps no graph
                // document (a Pack holds no doctrine graph), so this is a second read of them.
                Map<PackIdentifier, Map<Urn, NodeAttribution>> declared = new HashMap<>();
                Map<Urn, ClosureView.WinningEntity> found = new LinkedHashMap<>();
                holders.forEach((urn, pack) -> urn.kind()
                        .artifactKind()
                        .flatMap(kind -> loaded.computeIfAbsent(pack, repository::load).artifacts(kind).stream()
                                .filter(artifact -> artifact.localId().equals(urn.id()))
                                .findFirst())
                        .ifPresent(artifact -> found.put(
                                urn,
                                new ClosureView.WinningEntity(
                                        artifact,
                                        withNodes
                                                ? declared.computeIfAbsent(pack, nodes::nodes)
                                                        .getOrDefault(urn, NodeAttribution.NONE)
                                                : NodeAttribution.NONE))));
                checkUnchanged(closure, closureFingerprint);
                return found;
            }

            @Override
            public Optional<Payload> stepPrompt(PackIdentifier pack, Urn step) {
                Optional<Payload> prompt = StepHolding.missionTypeOf(step)
                        .flatMap(missionType -> artifact(repository, pack, ArtifactKind.MISSION_TYPE, missionType.id())
                                .map(type -> companions.stepFiles(pack, type))
                                .map(files -> files.get(
                                        step.id().substring(missionType.id().length() + 1)))
                                .flatMap(PackCompanionFiles.StepFiles::prompt));
                checkUnchanged(closure, closureFingerprint);
                return prompt;
            }
        };
    }

    private static Optional<CharterArtifact> artifact(
            PackRepository repository, PackIdentifier pack, ArtifactKind kind, String id) {
        return repository.load(pack).artifacts(kind).stream()
                .filter(artifact -> artifact.localId().equals(id))
                .findFirst();
    }

    /** Refuses {@code stale_input} when the closure's own packs no longer digest as the view was verified at. */
    private void checkUnchanged(List<PackUnderResolution> closure, String closureFingerprint) {
        if (!closureFingerprint(closure).equals(closureFingerprint)) {
            throw new CharterRefusal(RefusalCode.STALE_INPUT, STALE);
        }
    }

    /** The held ids per kind, and the first holder of each URN in closure order. */
    private static void heldOf(
            List<PackUnderResolution> packs, Map<ArtifactKind, Set<String>> heldIds, Map<Urn, PackUlid> holderOf) {
        for (PackUnderResolution pack : packs) {
            for (String referable : pack.referableArtifacts()) {
                Urn.parse(referable).ifPresent(urn -> {
                    holderOf.putIfAbsent(urn, pack.descriptorId());
                    urn.kind()
                            .artifactKind()
                            .ifPresent(kind -> heldIds.computeIfAbsent(kind, ignored -> new LinkedHashSet<>())
                                    .add(urn.id()));
                });
            }
        }
    }

    /**
     * The closure's presets, each id once, de-duplicated once: when two packs hold one preset id, the last holder in
     * merge order wins (ADR-0053 d6). The compose has refused two packs of one level that hold one id unless one
     * extends the other, so the last holder is a pack of a nearer level or a child, which merges after its parent.
     * The list is in first-seen order of the ids.
     */
    private static List<ClosureView.HeldPreset> winningPresets(OfferingReadService.ComposedClosure composed) {
        Map<String, ClosureView.HeldPreset> byId = new LinkedHashMap<>();
        for (PackUnderResolution pack : composed.packs()) {
            for (Preset preset : composed.factsOf(pack).presets()) {
                byId.put(preset.id(), new ClosureView.HeldPreset(preset, pack.descriptorId()));
            }
        }
        return List.copyOf(byId.values());
    }

    /** The winning presets regrouped by holder, in closure order, as the floor reads them: only winners require. */
    private static List<Map.Entry<String, List<Preset>>> byHolder(
            List<PackUlid> closurePackIds, List<ClosureView.HeldPreset> presets) {
        return closurePackIds.stream()
                .map(packId -> Map.entry(
                        packId.value(),
                        presets.stream()
                                .filter(held -> held.descriptorPackId().equals(packId))
                                .map(ClosureView.HeldPreset::preset)
                                .toList()))
                .toList();
    }

    /** Each closure pack's {@code parent_pack}, by descriptor {@code pack_id}, from the descriptors already read. */
    private static Map<PackUlid, PackUlid> parentsOf(List<PackUnderResolution> packs) {
        Map<PackUlid, PackUlid> parents = new HashMap<>();
        packs.forEach(pack -> pack.descriptor()
                .parentPack()
                .ifPresent(parent -> parents.putIfAbsent(pack.descriptorId(), new PackUlid(parent))));
        return parents;
    }

    /**
     * The policy of each closure pack, by descriptor {@code pack_id}, from the facts the compose read, scoped to what
     * the pack and the packs it builds on hold (A15, {@link ScopedPolicies}).
     */
    private static PerPackPolicy policyOf(OfferingReadService.ComposedClosure composed) {
        return new PerPackPolicy(ScopedPolicies.of(
                composed.packs(), pack -> composed.factsOf(pack).policy()));
    }
}

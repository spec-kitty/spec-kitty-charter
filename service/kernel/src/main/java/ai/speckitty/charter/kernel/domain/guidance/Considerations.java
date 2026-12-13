package ai.speckitty.charter.kernel.domain.guidance;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * An artifact's actor-interpretable considerations (D7, I-1 spec §1.4), in ten optional sections that keep forces,
 * benefits, disadvantages, rationale, qualifications and alternatives apart. A section left out is unspecified; there is
 * no explicit "none". Charter never interprets them.
 *
 * @param sections the written sections, each with its statements in authored order
 */
public record Considerations(Map<Section, List<Consideration>> sections) {

    /** The considerations of an artifact that writes none. */
    public static final Considerations NONE = new Considerations(Map.of());

    /** A considerations section, in the order a pack writes them. */
    public enum Section {
        /** Why the practice matters. */
        IMPORTANCE("importance"),
        /** Influences that favour or facilitate the practice. */
        ENABLING_FORCES("enabling_forces"),
        /** Influences that hinder it or diminish its benefits. */
        RESISTING_FORCES("resisting_forces"),
        /**
         * The author's advice to avoid or adapt the practice in particular circumstances; never an adopter's
         * prohibition.
         */
        CONTRAINDICATIONS("contraindications"),
        /** What it is meant to bring. */
        BENEFITS("benefits"),
        /** What it costs or risks. */
        DISADVANTAGES("disadvantages"),
        /** What reduces a disadvantage or a resisting force. */
        MITIGATIONS("mitigations"),
        /** Why it is recommended. */
        RATIONALE("rationale"),
        /** What it does or does not claim. */
        QUALIFICATIONS("qualifications"),
        /** Other approaches to consider. */
        ALTERNATIVES("alternatives");

        private final String token;

        Section(String token) {
            this.token = token;
        }

        /**
         * The key as a pack writes it.
         *
         * @return the token
         */
        public String token() {
            return token;
        }

        /**
         * The section a pack's key names.
         *
         * @param token the key as written
         * @return the section, or empty for an unknown key
         */
        public static Optional<Section> fromToken(String token) {
            return Arrays.stream(values())
                    .filter(section -> section.token.equals(token))
                    .findFirst();
        }
    }

    /**
     * Copies the sections, dropping empty ones and keeping section order.
     *
     * @param sections the written sections
     */
    public Considerations {
        Map<Section, List<Consideration>> copy = new EnumMap<>(Section.class);
        Objects.requireNonNull(sections, "sections").forEach((section, entries) -> {
            if (!entries.isEmpty()) {
                copy.put(section, List.copyOf(entries));
            }
        });
        sections = java.util.Collections.unmodifiableMap(copy);
    }

    /**
     * Whether the artifact writes no consideration.
     *
     * @return {@code true} when every section is unspecified
     */
    public boolean isEmpty() {
        return sections.isEmpty();
    }

    /**
     * The statements of a section.
     *
     * @param section the section
     * @return its statements; empty when unspecified
     */
    public List<Consideration> section(Section section) {
        return sections.getOrDefault(section, List.of());
    }

    /**
     * The {@code addresses} ids that name no entry of the block ({@code considerations_reference_unknown}), in the
     * order they are written.
     *
     * @return the dangling ids
     */
    public List<String> danglingAddresses() {
        Set<String> ids = new LinkedHashSet<>();
        sections.values().forEach(entries -> entries.forEach(entry -> entry.id().ifPresent(ids::add)));
        List<String> out = new ArrayList<>();
        sections.values()
                .forEach(entries -> entries.forEach(entry -> entry.addresses().stream()
                        .filter(id -> !ids.contains(id))
                        .forEach(out::add)));
        return out;
    }
}

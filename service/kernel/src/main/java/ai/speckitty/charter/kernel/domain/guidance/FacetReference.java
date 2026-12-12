package ai.speckitty.charter.kernel.domain.guidance;

import ai.speckitty.charter.kernel.domain.IdentifierGrammar;
import ai.speckitty.charter.kernel.domain.PackIdentifier;
import java.util.Objects;
import java.util.Optional;

/**
 * A facet named as written: bare ({@code activity}) or pack-qualified ({@code foundation::activity}). In pack content a
 * bare name means the writing pack's own facet; in a request or an established fact it means the one facet of that id
 * in the closure (I-1 spec §1.2).
 *
 * @param pack the qualifying pack, when written
 * @param id the facet id
 */
public record FacetReference(Optional<PackIdentifier> pack, String id) {

    /** The qualifier separator, as artifact references write it. */
    public static final String SEPARATOR = "::";

    /** The longest facet id accepted. */
    public static final int MAX_ID_LENGTH = 64;

    /**
     * Checks the parts.
     *
     * @param pack the qualifying pack, when written
     * @param id the facet id
     * @throws IllegalArgumentException when the id is no facet id
     */
    public FacetReference {
        Objects.requireNonNull(pack, "pack");
        Objects.requireNonNull(id, "id");
        if (!isFacetId(id)) {
            throw new IllegalArgumentException(idRefusal(id));
        }
    }

    /**
     * Reads a written facet name.
     *
     * @param text {@code <id>} or {@code <pack>::<id>}
     * @return the reference
     * @throws IllegalArgumentException when the qualifier is no pack id or the id no facet id
     */
    public static FacetReference parse(String text) {
        Objects.requireNonNull(text, "text");
        int at = text.indexOf(SEPARATOR);
        if (at < 0) {
            return new FacetReference(Optional.empty(), text);
        }
        String pack = text.substring(0, at);
        if (!PackIdentifier.isPackId(pack)) {
            throw new IllegalArgumentException(
                    "A facet name '" + text + "' names its pack by a pack id. " + PackIdentifier.GRAMMAR_DETAIL);
        }
        return new FacetReference(Optional.of(new PackIdentifier(pack)), text.substring(at + SEPARATOR.length()));
    }

    /**
     * Whether a text is a facet id: a kebab slug of at most {@value #MAX_ID_LENGTH} characters.
     *
     * @param text the candidate
     * @return {@code true} when it is a facet id
     */
    public static boolean isFacetId(String text) {
        return IdentifierGrammar.isSlug(text) && text.length() <= MAX_ID_LENGTH;
    }

    /**
     * The refusal of a text that is no facet id.
     *
     * @param text the refused text
     * @return the refusal
     */
    public static String idRefusal(String text) {
        return "A facet id must be a kebab slug of at most " + MAX_ID_LENGTH + " characters, not '" + text + "'.";
    }

    /**
     * The name as written.
     *
     * @return {@code <id>} or {@code <pack>::<id>}
     */
    public String written() {
        return pack.map(value -> value.value() + SEPARATOR + id).orElse(id);
    }
}

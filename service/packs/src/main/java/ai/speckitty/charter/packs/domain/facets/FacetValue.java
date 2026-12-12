package ai.speckitty.charter.packs.domain.facets;

import ai.speckitty.charter.kernel.domain.IdentifierGrammar;
import java.util.Objects;
import java.util.Optional;

/**
 * One value a facet declares or an extension adds: its id, which is unique within the facet across a closure, and the
 * words that give it meaning.
 *
 * @param id the value id, a kebab slug
 * @param title its short meaning
 * @param description its longer meaning, when written
 */
public record FacetValue(String id, String title, Optional<String> description) {

    /** The longest value id accepted. */
    public static final int MAX_ID_LENGTH = 64;

    /**
     * Checks the parts.
     *
     * @param id the value id
     * @param title its short meaning
     * @param description its longer meaning, when written
     * @throws IllegalArgumentException when the id is no kebab slug of at most {@value #MAX_ID_LENGTH} characters, or
     *     the title is blank
     */
    public FacetValue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(description, "description");
        if (!isValueId(id)) {
            throw new IllegalArgumentException("A facet value id must be a kebab slug of at most " + MAX_ID_LENGTH
                    + " characters, not '" + id + "'.");
        }
        if (title.isBlank()) {
            throw new IllegalArgumentException("Facet value '" + id + "' needs a title.");
        }
    }

    /**
     * Whether a text is a value id: a kebab slug of at most {@value #MAX_ID_LENGTH} characters, so it never holds the
     * {@code :} or {@code ,} of a request statement.
     *
     * @param text the candidate
     * @return {@code true} when it is a value id
     */
    public static boolean isValueId(String text) {
        return IdentifierGrammar.isSlug(text) && text.length() <= MAX_ID_LENGTH;
    }
}

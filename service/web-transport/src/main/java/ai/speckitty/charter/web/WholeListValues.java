package ai.speckitty.charter.web;

import java.beans.PropertyEditorSupport;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.web.bind.WebDataBinder;

/**
 * Keeps each value of a repeatable query parameter whole (I-1): an {@code env} entry's grammar separates a facet's
 * values with {@code ,}, and the default conversion of one query value to a list splits at every comma, so
 * {@code env=language:java,python} would reach the contract's pattern as two entries and be refused 400. A list is
 * converted from the values as the query repeats them, each kept as written. A controller whose only list parameter is
 * {@code env} registers it from its {@code @InitBinder}.
 */
public final class WholeListValues extends PropertyEditorSupport {

    private WholeListValues() {}

    /**
     * Registers the conversion for every list parameter of a controller's requests.
     *
     * @param binder the binder of the controller's requests
     */
    public static void register(WebDataBinder binder) {
        binder.registerCustomEditor(List.class, new WholeListValues());
    }

    @Override
    public void setAsText(String text) {
        setValue(new ArrayList<>(List.of(text)));
    }

    @Override
    public void setValue(@Nullable Object value) {
        if (value instanceof String[] values) {
            super.setValue(new ArrayList<>(List.of(values)));
        } else {
            super.setValue(value);
        }
    }
}

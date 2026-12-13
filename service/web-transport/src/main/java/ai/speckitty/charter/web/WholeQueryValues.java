package ai.speckitty.charter.web;

import java.beans.PropertyEditorSupport;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.web.bind.WebDataBinder;

/**
 * Keeps each value of a list query parameter whole, as the query repeats it (I-1). An {@code env} entry separates a
 * facet's values with {@code ,}, and the default conversion of one query value to a list splits at every comma, so
 * {@code env=activity:analysis,review} would reach the contract's pattern as two entries and be refused 400. Every
 * controller that reads {@code env} registers it from an {@code @InitBinder} method with {@link #register}.
 */
public final class WholeQueryValues extends PropertyEditorSupport {

    private WholeQueryValues() {}

    /**
     * Registers the editor for every list parameter the binder converts.
     *
     * @param binder the binder of a controller's requests
     */
    public static void register(WebDataBinder binder) {
        binder.registerCustomEditor(List.class, new WholeQueryValues());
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

package ai.speckitty.charter.deployable.bdd;

import ai.speckitty.charter.testfixtures.TokenDigests;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The scoped tokens the contract suite configures beside its own token (ADR-0087), each a holder the token reshape
 * designs for. A scenario sends one by its name ({@code I use the token "reader"}).
 *
 * <ul>
 *   <li>{@code reader}: {@code offering:read activation:read}, an agent that reads guidance;
 *   <li>{@code publisher}: {@code offering:read offering:publish}, a pack publisher such as open-packs CI;
 *   <li>{@code modifier}: {@code activation:read activation:modify}, a client that only adds selections, never
 *       undoing or undermining an established choice (B2-3, ADR-0087 amendment of 2026-12-13);
 *   <li>{@code composer}: {@code offering:read activation:read activation:compose}, a client that establishes
 *       activations and undoes what they established (unselect, exclude, re-activate);
 *   <li>{@code curator}: {@code activation:read activation:compose activation:modify}, a client that both establishes
 *       and modifies, so it may apply a preset with {@code replace: true} and make a write whose effect undermines an
 *       established choice.
 * </ul>
 */
public final class ScenarioTokens {

    private record Holder(String token, String scopes) {}

    private static final Map<String, Holder> HOLDERS = holders();

    private ScenarioTokens() {}

    private static Map<String, Holder> holders() {
        Map<String, Holder> holders = new LinkedHashMap<>();
        holders.put("reader", new Holder("scenario-reader-token-0123456789-abcdefgh", "offering:read activation:read"));
        holders.put(
                "publisher", new Holder("scenario-publisher-token-0123456789-abcde", "offering:read offering:publish"));
        holders.put(
                "modifier",
                new Holder("scenario-modifier-token-0123456789-abcdef", "activation:read activation:modify"));
        holders.put(
                "composer",
                new Holder(
                        "scenario-composer-token-0123456789-abcdef",
                        "offering:read activation:read activation:compose"));
        holders.put(
                "curator",
                new Holder(
                        "scenario-curator-token-0123456789-abcdefgh",
                        "activation:read activation:compose activation:modify"));
        return Map.copyOf(holders);
    }

    /**
     * The token a scenario names.
     *
     * @param name the holder's name
     * @return the token
     * @throws IllegalArgumentException when the suite configures no token of that name
     */
    public static String token(String name) {
        Holder holder = HOLDERS.get(name);
        if (holder == null) {
            throw new IllegalArgumentException(
                    "the suite configures no token named " + name + "; it has " + HOLDERS.keySet());
        }
        return holder.token();
    }

    /**
     * The value of {@code charter.scoped-tokens} that configures them.
     *
     * @return one entry per line
     */
    public static String configuration() {
        return HOLDERS.entrySet().stream()
                .map(holder -> TokenDigests.entry(
                        holder.getKey(),
                        holder.getValue().token(),
                        holder.getValue().scopes()))
                .collect(Collectors.joining("\n"));
    }
}

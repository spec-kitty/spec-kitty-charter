package ai.speckitty.charter.packs.infra.fetch.badfixture;

import java.util.List;

/** Starts a process outside the two classes the rule allows; the rule must name it. */
public final class StartsAProcess {

    private StartsAProcess() {}

    /**
     * Builds a process.
     *
     * @return the builder
     */
    public static ProcessBuilder build() {
        return new ProcessBuilder(List.of("git", "config"));
    }
}

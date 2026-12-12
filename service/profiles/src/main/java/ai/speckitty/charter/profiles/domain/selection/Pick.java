package ai.speckitty.charter.profiles.domain.selection;

import java.util.Objects;

/**
 * A profile selection answers.
 *
 * @param profileId the profile's id
 * @param pack the pack that holds it
 * @param fit how it fills the role
 * @param applicable its mark in the asked environment: applicable or undetermined, and inapplicable only for the
 *     pinned profile, which a pin answers whatever its mark (I-1 §3.1)
 */
public record Pick(String profileId, String pack, Fit fit, Applicable applicable) {

    /**
     * Checks that every part is present.
     *
     * @param profileId the profile's id
     * @param pack the pack that holds it
     * @param fit how it fills the role
     * @param applicable its mark
     */
    public Pick {
        Objects.requireNonNull(profileId, "profileId");
        Objects.requireNonNull(pack, "pack");
        Objects.requireNonNull(fit, "fit");
        Objects.requireNonNull(applicable, "applicable");
    }
}

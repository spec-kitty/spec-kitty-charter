package ai.speckitty.charter.profiles.application;

import ai.speckitty.charter.kernel.domain.CharterRefusal;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * The port of the activation-scoped profile read (ADR-0037 as amended 2026-11-09): where the effective profile under an
 * activation (R8; rulings D5 to D7 of ADR-0078), with the state of its winner, its lineage and its governance, comes
 * from. The adapter is {@code profiles.infra.activations}, the one
 * place of the slice that asks the activations slice; the application ring names no activations type.
 */
public interface EffectiveProfiles {

    /**
     * One agent profile under an activation, read once from one verified session.
     *
     * @param activationId the activation's id, exactly as the request names it
     * @param profileId the profile's id, exactly as declared
     * @param depth the number of {@code suggests} hops of the governance walk, 0 or 1
     * @param env the request's {@code env} entries, verbatim: the environment the profile and its governance's entries
     *     are marked in, beside the activation's established facts (I-1, D1)
     * @param ifNoneMatch the {@code If-None-Match} header, verbatim; null when absent
     * @return the profile read, or that the client holds the current representation
     * @throws CharterRefusal with {@code ACTIVATION_NOT_FOUND}, {@code ARTIFACT_NOT_FOUND}, {@code PACK_UNREADABLE}, the
     *     code of a closure that cannot compose or merge, {@code PROFILE_ENHANCEMENT_DROPS_FIELD} for an in-force
     *     enhancement of a profile of the chain that would drop part of it, naming the enhancing pack first, or
     *     {@code STALE_INPUT}; with {@code VALIDATION_FAILED} when the closure cannot resolve {@code env}
     */
    Outcome read(String activationId, String profileId, int depth, List<String> env, @Nullable String ifNoneMatch);

    /** What a read under an activation answers. */
    sealed interface Outcome {

        /**
         * The client holds the current representation ({@code 304}).
         *
         * @param etag the current entity tag, unquoted
         */
        record NotModified(String etag) implements Outcome {

            /**
             * Checks the tag.
             *
             * @param etag the tag
             */
            public NotModified {
                Objects.requireNonNull(etag, "etag");
            }
        }

        /**
         * The current representation.
         *
         * @param read the profile under the activation
         * @param etag its entity tag, unquoted
         */
        record Found(EffectiveProfileRead read, String etag) implements Outcome {

            /**
             * Checks the fields.
             *
             * @param read the read
             * @param etag the tag
             */
            public Found {
                Objects.requireNonNull(read, "read");
                Objects.requireNonNull(etag, "etag");
            }
        }
    }
}

package ai.speckitty.charter.kernel.domain;

import java.util.List;
import java.util.Objects;

/** A named refusal. The charter fails loud: never an empty success in place of one of these. */
public final class CharterRefusal extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** What is refused; part of the serialized form. */
    private final RefusalCode code;

    /** The packs the refusal names, the violating pack first; empty for a refusal about no particular pack. */
    private final transient List<RefusalPack> packs;

    /** The parts of the request body refused; empty but for a {@code 422 activation_invalid} (ADR-0020 D10). */
    private final transient List<RefusalViolation> violations;

    /** The packs that require or lock the artifact; empty but for a {@code 409 artifact_required}/{@code _locked}. */
    private final transient List<RequiringPack> requiredBy;

    /**
     * Whether the request proposed what is refused: an activation write that changes the packs it builds on, whose
     * composition then refuses (#722). The transport answers such a refusal as the request's fault, not the packs'.
     */
    private final boolean proposedByTheRequest;

    /**
     * A refusal without an underlying cause.
     *
     * @param code what is refused
     * @param detail a sentence for the reader that names what was refused and why
     */
    public CharterRefusal(RefusalCode code, String detail) {
        this(code, detail, List.of());
    }

    /**
     * A refusal that names the packs that broke the rule.
     *
     * @param code what is refused
     * @param detail a sentence for the reader that names what was refused and why
     * @param packs the packs the refusal names, the violating pack first
     */
    public CharterRefusal(RefusalCode code, String detail, List<RefusalPack> packs) {
        this(code, detail, packs, List.of(), List.of());
    }

    private CharterRefusal(
            RefusalCode code,
            String detail,
            List<RefusalPack> packs,
            List<RefusalViolation> violations,
            List<RequiringPack> requiredBy) {
        super(detail);
        this.code = Objects.requireNonNull(code, "code");
        this.packs = List.copyOf(Objects.requireNonNull(packs, "packs"));
        this.violations = List.copyOf(Objects.requireNonNull(violations, "violations"));
        this.requiredBy = List.copyOf(Objects.requireNonNull(requiredBy, "requiredBy"));
        this.proposedByTheRequest = false;
    }

    /** A copy of a refusal, marked as proposed by the request, keeping its cause and its stack trace. */
    private CharterRefusal(CharterRefusal refused) {
        super(refused.getMessage());
        if (refused.getCause() != null) {
            initCause(refused.getCause());
        }
        this.code = refused.code;
        this.packs = refused.packs;
        this.violations = refused.violations;
        this.requiredBy = refused.requiredBy;
        this.proposedByTheRequest = true;
        setStackTrace(refused.getStackTrace());
        for (Throwable suppressed : refused.getSuppressed()) {
            addSuppressed(suppressed);
        }
    }

    /**
     * A refusal caused by another failure, for example a YAML parse error.
     *
     * @param code what is refused
     * @param detail a sentence for the reader that names what was refused and why
     * @param cause the failure that led to the refusal
     */
    public CharterRefusal(RefusalCode code, String detail, Throwable cause) {
        super(detail, cause);
        this.code = Objects.requireNonNull(code, "code");
        this.packs = List.of();
        this.violations = List.of();
        this.requiredBy = List.of();
        this.proposedByTheRequest = false;
    }

    /**
     * A refusal that names the parts of the request body it refuses, as a {@code 422 activation_invalid} does
     * (ADR-0020 D10).
     *
     * @param code what is refused
     * @param detail a sentence for the reader that names what was refused and why
     * @param violations the refused parts of the request body
     * @return the refusal
     */
    public static CharterRefusal withViolations(RefusalCode code, String detail, List<RefusalViolation> violations) {
        return new CharterRefusal(code, detail, List.of(), violations, List.of());
    }

    /**
     * A refusal that names both the packs involved and the parts of the request it refuses, as a
     * {@code 409 artifact_referenced} does: the referring packs, and every referring artifact.
     *
     * @param code what is refused
     * @param detail a sentence for the reader that names what was refused and why
     * @param packs the packs the refusal names, the violating pack first
     * @param violations the refused parts
     * @return the refusal
     */
    public static CharterRefusal withPacksAndViolations(
            RefusalCode code, String detail, List<RefusalPack> packs, List<RefusalViolation> violations) {
        return new CharterRefusal(code, detail, packs, violations, List.of());
    }

    /**
     * A refusal that names the packs requiring or locking an artifact, as a {@code 409 artifact_required} or
     * {@code artifact_locked} does (ADR-0020 D10).
     *
     * @param code what is refused
     * @param detail a sentence for the reader that names what was refused and why
     * @param requiredBy the packs that require or lock the artifact
     * @return the refusal
     */
    public static CharterRefusal withRequiredBy(RefusalCode code, String detail, List<RequiringPack> requiredBy) {
        return new CharterRefusal(code, detail, List.of(), List.of(), requiredBy);
    }

    /**
     * A refusal with every part a refusal can name: the closure checks' one refusal of a write (#556), which may name
     * packs, violations and the packs whose floor requires what it refuses, all at once.
     *
     * @param code the refusal code
     * @param detail what the caller needs to read
     * @param packs the packs it names
     * @param violations its violations
     * @param requiredBy the packs whose floor requires what it refuses
     * @return the refusal
     */
    public static CharterRefusal of(
            RefusalCode code,
            String detail,
            List<RefusalPack> packs,
            List<RefusalViolation> violations,
            List<RequiringPack> requiredBy) {
        return new CharterRefusal(code, detail, packs, violations, requiredBy);
    }

    /**
     * This refusal, marked as proposed by the request (#722): what is refused is what the request asked for, such as an
     * activation write that names packs which do not compose, so the request is at fault, not the configured packs.
     *
     * @return the same refusal, marked; this one when it is marked already
     */
    public CharterRefusal proposedByTheRequest() {
        return proposedByTheRequest ? this : new CharterRefusal(this);
    }

    /**
     * Whether the request proposed what is refused ({@link #proposedByTheRequest()}).
     *
     * @return true when the request is at fault for the refusal
     */
    public boolean isProposedByTheRequest() {
        return proposedByTheRequest;
    }

    /**
     * The code of the refusal.
     *
     * @return what is refused
     */
    public RefusalCode code() {
        return code;
    }

    /**
     * The packs the refusal names, the violating pack first.
     *
     * @return the packs; empty when the refusal is about no particular pack
     */
    public List<RefusalPack> packs() {
        return packs;
    }

    /**
     * The parts of the request body the refusal names.
     *
     * @return the violations, unmodifiable; empty when the refusal names none
     */
    public List<RefusalViolation> violations() {
        return violations;
    }

    /**
     * The packs that require or lock the artifact the refusal is about.
     *
     * @return the requiring packs, unmodifiable; empty when the refusal names none
     */
    public List<RequiringPack> requiredBy() {
        return requiredBy;
    }
}

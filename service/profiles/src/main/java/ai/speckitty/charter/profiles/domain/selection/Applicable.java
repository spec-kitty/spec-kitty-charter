package ai.speckitty.charter.profiles.domain.selection;

/**
 * Whether a candidate's conditions hold in the environment a selection is asked in (I-1 §3.1, A2): its operational
 * applicability, which the activation's marking computes. A profile that writes no conditions is applicable.
 */
public enum Applicable {
    /** Every condition holds, or the profile writes none. */
    APPLICABLE,
    /** No condition fails, and one is open: its facet is unstated, or contradicted. */
    UNDETERMINED,
    /** A condition fails: the profile never acts for the role in this environment. */
    INAPPLICABLE
}

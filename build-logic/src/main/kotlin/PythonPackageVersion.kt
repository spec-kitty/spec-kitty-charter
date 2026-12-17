import org.gradle.api.GradleException

/**
 * The PEP 440 version of the published Python client, from the contract's `info.version` (a semantic version with
 * the service line's pre-release grammar, ADR-0022): `0.2.0` stays `0.2.0`, a release candidate `0.2.0-rc.5` is
 * `0.2.0rc5`, `-alpha.N` and `-beta.N` are `aN` and `bN`, and the unreleased `0.2.0-SNAPSHOT` is the development
 * release `0.2.0.dev0`. PEP 440 sorts it below every candidate of `0.2.0`, while this repository orders a snapshot after the
 * candidate it follows (ReleaseGate); it does not matter, as the snapshot is never published. Any other
 * pre-release has no PEP 440 form and fails the build rather than publish a version pip orders differently.
 */
object PythonPackageVersion {

    private val SEMVER = Regex("""(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)(?:-(.+))?""")
    private val PRE = Regex("""(rc|alpha|beta)\.(0|[1-9]\d*)""")
    private val PEP440_PRE = mapOf("rc" to "rc", "alpha" to "a", "beta" to "b")

    /**
     * The PEP 440 form of [contractVersion].
     *
     * @param contractVersion the contract's `info.version`
     */
    fun of(contractVersion: String): String {
        val match = SEMVER.matchEntire(contractVersion)
            ?: throw GradleException("The contract version $contractVersion is not a semantic version")
        val release = match.groupValues.subList(1, 4).joinToString(".")
        val pre = match.groupValues[4]
        return when {
            pre.isEmpty() -> release
            pre == "SNAPSHOT" -> "$release.dev0"
            else -> PRE.matchEntire(pre)?.let { "$release${PEP440_PRE.getValue(it.groupValues[1])}${it.groupValues[2]}" }
                ?: throw GradleException(
                    "The contract version $contractVersion has a pre-release ($pre) with no PEP 440 form: " +
                        "use rc.N, alpha.N or beta.N",
                )
        }
    }
}

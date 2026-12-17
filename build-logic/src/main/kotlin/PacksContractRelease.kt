import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.logging.Logging
import org.gradle.api.provider.Provider

/**
 * Which released packs contract a commit bundles, by the rule of the service release gate (ServiceReleaseGate,
 * charter.service-release): the top heading of `contracts/packs/CHANGELOG.md` when it names a release; while it is a
 * `-SNAPSHOT`, the newest `contract-packs-v*` release merged into HEAD whose files HEAD holds unchanged; and otherwise
 * the `-SNAPSHOT` heading itself, a packs contract no release carries yet. The service reports it as
 * `packsContractVersion` on `GET /info`, so a released service names the packs release its release notes name. The
 * gate and this build read the release through one function, [packsUnchangedSince], so the two cannot drift apart.
 */
object PacksContractRelease {

    private val HEADING = Regex("""(?m)^## (\S+)""")

    /**
     * The packs contract's version: the top heading of its CHANGELOG.
     *
     * @param changelog the text of `contracts/packs/CHANGELOG.md`
     */
    fun heading(changelog: String): String =
        HEADING.find(changelog)?.groupValues?.get(1)
            ?: throw GradleException("contracts/packs/CHANGELOG.md has no version heading (## X.Y.Z)")

    /** Whether [version] is a `-SNAPSHOT`, in any case, as ServiceReleaseGate reads it. */
    fun isSnapshot(version: String): Boolean = version.endsWith("-SNAPSHOT", ignoreCase = true)

    /**
     * The released packs contract the commit bundles.
     *
     * @param heading the CHANGELOG's top heading
     * @param unchangedRelease the release of the newest `contract-packs-v*` tag merged into HEAD whose files HEAD holds
     *   unchanged, or "" when there is none ([packsUnchangedSince])
     */
    fun bundled(heading: String, unchangedRelease: String): String =
        if (isSnapshot(heading) && unchangedRelease.isNotEmpty()) unchangedRelease else heading
}

/**
 * [PacksContractRelease.bundled] for this checkout. git is asked only while the heading is a `-SNAPSHOT`; a checkout
 * where git cannot answer (no history, no tags) reports the heading, with a warning when the checkout is shallow, since
 * a release build there would name a packs contract that was never released.
 */
fun Project.bundledPacksContract(): Provider<String> {
    val providers = providers
    val root = rootDir.absolutePath
    val heading = providers.fileContents(rootProject.layout.projectDirectory.file("contracts/packs/CHANGELOG.md"))
        .asText.map(PacksContractRelease::heading)
    val unchanged = packsUnchangedSince()
    return heading.flatMap { version ->
        if (!PacksContractRelease.isSnapshot(version)) {
            providers.provider { version }
        } else {
            unchanged.zip(
                providers.exec {
                    commandLine("git", "-C", root, "rev-parse", "--is-shallow-repository")
                    isIgnoreExitValue = true
                }.standardOutput.asText,
            ) { release, shallow ->
                if (release.isEmpty() && shallow.trim() == "true") {
                    Logging.getLogger(PacksContractRelease::class.java).warn(
                        "packsContractVersion is $version: this checkout is shallow, so no contract-packs-v* release " +
                            "is visible. Fetch the full history and tags before building a release.",
                    )
                }
                PacksContractRelease.bundled(version, release)
            }
        }
    }
}

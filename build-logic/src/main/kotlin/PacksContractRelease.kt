import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.provider.Provider

/**
 * Which released packs contract a commit bundles, by the rule of the service release gate (ServiceReleaseGate,
 * charter.service-release): the top heading of `contracts/packs/CHANGELOG.md` when it names a release; while it is a
 * `-SNAPSHOT`, the newest `contract-packs-v*` release merged into HEAD whose files HEAD holds unchanged; and otherwise
 * the `-SNAPSHOT` heading itself, a packs contract no release carries yet. The service reports it as
 * `packsContractVersion` on `GET /info`, so a released service names the packs release its release notes name.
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

    /**
     * The released packs contract the commit bundles.
     *
     * @param heading the CHANGELOG's top heading
     * @param newestMergedTag the highest `contract-packs-v*` tag merged into HEAD, or "" when there is none
     * @param changedSinceNewest whether the packs contract's files at HEAD differ from those at [newestMergedTag]
     */
    fun bundled(heading: String, newestMergedTag: String, changedSinceNewest: Boolean): String =
        when {
            !heading.endsWith("-SNAPSHOT") -> heading
            newestMergedTag.isNotEmpty() && !changedSinceNewest -> newestMergedTag.removePrefix("contract-packs-v")
            else -> heading
        }
}

/**
 * [PacksContractRelease.bundled] for this checkout. git is asked only while the heading is a `-SNAPSHOT`; a checkout
 * where git cannot answer (no history, no tags) reports the heading.
 */
fun Project.bundledPacksContract(): Provider<String> {
    val providers = providers
    val root = rootDir.absolutePath
    val heading = providers.fileContents(rootProject.layout.projectDirectory.file("contracts/packs/CHANGELOG.md"))
        .asText.map(PacksContractRelease::heading)
    return heading.flatMap { version ->
        if (!version.endsWith("-SNAPSHOT")) {
            providers.provider { version }
        } else {
            providers.exec {
                commandLine(
                    "git", "-C", root, "-c", "versionsort.suffix=-", "tag", "--merged", "HEAD", "--list",
                    "contract-packs-v*", "--sort=-v:refname",
                )
                isIgnoreExitValue = true
            }.standardOutput.asText
                .map { out -> out.lineSequence().map(String::trim).firstOrNull(String::isNotEmpty).orEmpty() }
                .flatMap { tag ->
                    if (tag.isEmpty()) {
                        providers.provider { version }
                    } else {
                        // As changedSince does, without the Project: a lambda here must not capture it.
                        providers.exec {
                            commandLine(
                                listOf("git", "-C", root, "diff", "--quiet", "refs/tags/$tag", "HEAD", "--") +
                                    PACKS_CONTRACT_FILES,
                            )
                            isIgnoreExitValue = true
                        }.result.map { result -> PacksContractRelease.bundled(version, tag, result.exitValue != 0) }
                    }
                }
        }
    }
}

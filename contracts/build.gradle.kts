// The charter contract's own checks (DM 01M57WH7P0QZWHKYGBA2R0MA3K): the single-file bundle core vendors,
// lint with the charter's ruleset and the planted fixtures of every rule, the closed-response-objects
// checker (Java, src/main/java; DM 01M584Q3NNK0B78H9NKHV7VJDK), the raised-code check of the refusals (Java,
// src/main/java; #176) and the breaking-change check against the
// baseline release the release gate names (Java, src/main/java; DM 01M5986KJ7B18K7GQ25E47J989) with its own
// planted pairs. All run in `check`, so `./gradlew verifyAll` runs them.
// Conventions and how to add a rule: contracts/lint/README.md.
//
// The tools are release binaries pinned below by version and SHA-256 per platform; a download whose
// checksum does not match fails the build before anything is extracted.
import groovy.json.JsonSlurper
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import javax.inject.Inject
import org.gradle.api.file.ArchiveOperations
import org.gradle.api.file.FileSystemOperations
import org.gradle.jvm.toolchain.JavaLauncher
import org.gradle.process.ExecOperations
import org.gradle.work.DisableCachingByDefault

plugins {
    id("charter.java-base")
    id("charter.hand-written")
}

dependencies {
    implementation(libs.snakeyaml.engine)
    // IdentifierPatternParityTest (#585) compares the contracts' identifier patterns with the kernel's predicates.
    // Test scope only: the contract's checkers stay free of the service, and the kernel is pure Java with no edge back.
    testImplementation(project(":kernel"))
}

// This project builds into the root build/contracts, not contracts/build. That is not what keeps :charter-api's
// code generation clean: it reads only contracts/charter and contracts/_shared (charter.contract-api.gradle.kts),
// so contracts/build would not be among its inputs either. The location stays because CI uploads the bundle from
// build/contracts/contract/ (.github/workflows/service.yml) and lint/README.md names that path.
layout.buildDirectory = rootProject.layout.buildDirectory.dir("contracts")

/** One pinned release archive of a tool and the name of the executable inside it. */
data class ToolPin(val url: String, val sha256: String, val executable: String)

// Versions released 2026-09-15. Each checksum was checked against the vendor's checksums.txt of the release.
val vacuumVersion = "0.30.6"
val oasdiffVersion = "1.32.1"
val vacuumRelease = "https://github.com/daveshanley/vacuum/releases/download/v$vacuumVersion"
val oasdiffRelease = "https://github.com/oasdiff/oasdiff/releases/download/v$oasdiffVersion"
val toolPins: Map<String, Map<String, ToolPin>> = mapOf(
    "vacuum" to mapOf(
        "linux-x86_64" to ToolPin("$vacuumRelease/vacuum_${vacuumVersion}_linux_x86_64.tar.gz",
            "179f038a71cd88721738d6c739dd07fbeebc905b48301935f2416e66aead95c6", "vacuum"),
        "linux-aarch64" to ToolPin("$vacuumRelease/vacuum_${vacuumVersion}_linux_arm64.tar.gz",
            "4e8389c0ad529b7bcdcfcff7e293f47adaf0e61a09e03186d5164dfd0a29cbe4", "vacuum"),
        "mac-x86_64" to ToolPin("$vacuumRelease/vacuum_${vacuumVersion}_darwin_x86_64.tar.gz",
            "1f862a54ea4067c6ca2b7213769ffc0fd5fa938565dae3d41559a0f408199077", "vacuum"),
        "mac-aarch64" to ToolPin("$vacuumRelease/vacuum_${vacuumVersion}_darwin_arm64.tar.gz",
            "2725a960bc3677c111c6659636e57dfbc899b266064c425d4410de169a681e4e", "vacuum"),
    ),
    "oasdiff" to mapOf(
        "linux-x86_64" to ToolPin("$oasdiffRelease/oasdiff_${oasdiffVersion}_linux_amd64.tar.gz",
            "7c8939fc49b75ee11fec66a5b83b37a2fca6aee109fed85013b1ba2ac2a1ee7f", "oasdiff"),
        "linux-aarch64" to ToolPin("$oasdiffRelease/oasdiff_${oasdiffVersion}_linux_arm64.tar.gz",
            "32fff58a120f75a723d6c2422444691c37fa6813fed61d23f53dbcb604b30f6d", "oasdiff"),
        // One universal archive for both macOS architectures.
        "mac-x86_64" to ToolPin("$oasdiffRelease/oasdiff_${oasdiffVersion}_darwin_all.tar.gz",
            "e4d74b7e2dfb9d4819e7fc720c905ec86547e4637ac270a2b0187c0f1fb7187e", "oasdiff"),
        "mac-aarch64" to ToolPin("$oasdiffRelease/oasdiff_${oasdiffVersion}_darwin_all.tar.gz",
            "e4d74b7e2dfb9d4819e7fc720c905ec86547e4637ac270a2b0187c0f1fb7187e", "oasdiff"),
    ),
)

val platform: String = run {
    val os = providers.systemProperty("os.name").get().lowercase()
    val arch = when (providers.systemProperty("os.arch").get().lowercase()) {
        "amd64", "x86_64" -> "x86_64"
        "aarch64", "arm64" -> "aarch64"
        else -> "unsupported"
    }
    when {
        os.startsWith("linux") -> "linux-$arch"
        os.startsWith("mac") -> "mac-$arch"
        else -> "unsupported-$os"
    }
}

fun pinFor(tool: String): ToolPin = toolPins.getValue(tool)[platform] ?: throw GradleException(
    "No pinned $tool binary for platform '$platform'. Pinned platforms: ${toolPins.getValue(tool).keys.sorted()}. " +
        "Add one to contracts/build.gradle.kts with the checksum from the release's checksums.txt.")

/**
 * Downloads one pinned archive, verifies its SHA-256, and only then extracts its executable. Cacheable, so CI
 * restores the tool from the Gradle build cache (setup-gradle keeps it) instead of downloading it again: the cache
 * key holds the pinned URL and checksum, and the outputs are the verified archive and the extracted executable.
 * The build cache is trusted the way class outputs are, not for the integrity of a tool that gets executed:
 * [VerifyTool] re-hashes the archive against the pin on every build, restored or not, and every consumer runs
 * only after it.
 *
 * A build-cache hit is not enough to stay off the network: the task's cache key also covers this build script's
 * classpath, and setup-gradle restores one build-cache snapshot per job, so a pull request that touches the build
 * misses and downloads (#420: every service job went red on a github.com 504 on 2026-11-08). So the task first
 * looks in [downloadCache], a directory of verified archives named by their SHA-256 under the Gradle user home's
 * `caches` (which setup-gradle saves and restores by prefix), and downloads only on a miss, with retries. A cached
 * archive is used only if it hashes to the pin; a mismatch is deleted and downloaded again.
 */
@CacheableTask
abstract class InstallTool @Inject constructor(
    private val archives: ArchiveOperations,
    private val files: FileSystemOperations,
) : DefaultTask() {
    @get:Input abstract val url: Property<String>
    @get:Input abstract val sha256: Property<String>
    @get:Input abstract val executable: Property<String>
    @get:OutputFile abstract val archive: RegularFileProperty
    @get:OutputDirectory abstract val installDir: DirectoryProperty
    /** Verified archives by SHA-256. Internal: where it lives must not change the build-cache key. */
    @get:Internal abstract val downloadCache: DirectoryProperty

    @TaskAction
    fun install() {
        val dir = installDir.get().asFile
        files.delete { delete(dir) }
        dir.mkdirs()
        val verified = archive.get().asFile
        verified.parentFile.mkdirs()
        val download = File(temporaryDir, "download.tar.gz")
        val cached = downloadCache.get().file("${sha256.get()}.tar.gz").asFile
        if (cached.isFile && hex(cached) == sha256.get()) {
            logger.lifecycle("Using the verified ${executable.get()} archive from $cached")
            Files.copy(cached.toPath(), download.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } else {
            if (cached.exists()) {
                logger.warn("Discarding $cached: it does not hash to the pinned ${sha256.get()}")
                cached.delete()
            }
            fetch(download)
            val actual = hex(download)
            if (actual != sha256.get()) {
                download.delete()
                throw GradleException("Checksum mismatch for ${url.get()}: expected ${sha256.get()}, got $actual. Nothing was extracted.")
            }
            remember(download, cached)
        }
        Files.move(download.toPath(), verified.toPath(), StandardCopyOption.REPLACE_EXISTING)
        files.copy {
            from(archives.tarTree(archives.gzip(verified))) { include(executable.get()) }
            into(dir)
        }
        val tool = File(dir, executable.get())
        if (!tool.isFile || !tool.setExecutable(true)) {
            throw GradleException("${url.get()} has no executable '${executable.get()}'")
        }
    }

    /** Downloads [url] to [target], retrying transient failures (a 5xx, a reset, a timeout) with backoff. */
    private fun fetch(target: File) {
        var attempt = 1
        while (true) {
            try {
                val connection = URI(url.get()).toURL().openConnection()
                connection.connectTimeout = CONNECT_TIMEOUT_MS
                connection.readTimeout = READ_TIMEOUT_MS
                connection.getInputStream().use { input ->
                    Files.copy(input, target.toPath(), StandardCopyOption.REPLACE_EXISTING)
                }
                return
            } catch (e: IOException) {
                val reason = if (e is SocketTimeoutException) {
                    "timed out (connect ${CONNECT_TIMEOUT_MS / 1000} s, read ${READ_TIMEOUT_MS / 1000} s without data): ${e.message}"
                } else {
                    "failed: $e"
                }
                if (attempt >= DOWNLOAD_ATTEMPTS) {
                    throw GradleException("Downloading ${url.get()} $reason (attempt $attempt of $DOWNLOAD_ATTEMPTS)", e)
                }
                val delayMs = RETRY_DELAY_MS * attempt
                logger.warn("Downloading ${url.get()} $reason; retrying in ${delayMs / 1000} s " +
                    "(attempt $attempt of $DOWNLOAD_ATTEMPTS)")
                Thread.sleep(delayMs)
                attempt++
            }
        }
    }

    /** Keeps a verified archive for later builds. Best effort: a failure here never fails the build. */
    private fun remember(verified: File, cached: File) {
        try {
            cached.parentFile.mkdirs()
            val partial = File(cached.parentFile, "${cached.name}.${System.nanoTime()}.part")
            Files.copy(verified.toPath(), partial.toPath(), StandardCopyOption.REPLACE_EXISTING)
            Files.move(partial.toPath(), cached.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } catch (e: IOException) {
            logger.warn("Could not keep the verified archive in $cached: $e")
        }
    }

    private fun hex(file: File): String =
        MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 30_000
        const val READ_TIMEOUT_MS = 60_000
        const val DOWNLOAD_ATTEMPTS = 4
        const val RETRY_DELAY_MS = 10_000L
    }
}

/**
 * Re-verifies an installed tool on every build, whether [InstallTool] ran or its outputs were restored from the
 * build cache: the archive must hash to the pin, and the executable must be byte for byte the one in that
 * archive. Not cacheable and without outputs, so it runs every time; it is cheap (one hash and one extraction of a
 * few megabytes). Every [ContractToolTask] depends on it, so none runs a tool that was not re-verified.
 */
@DisableCachingByDefault(because = "Verifies what is on disk now, which no cache can vouch for.")
abstract class VerifyTool @Inject constructor(
    private val archives: ArchiveOperations,
    private val files: FileSystemOperations,
) : DefaultTask() {
    @get:Input abstract val url: Property<String>
    @get:Input abstract val sha256: Property<String>
    @get:Input abstract val executable: Property<String>
    @get:Internal abstract val archive: RegularFileProperty
    @get:Internal abstract val installedExecutable: RegularFileProperty

    @TaskAction
    fun verify() {
        val actual = hex(archive.get().asFile)
        if (actual != sha256.get()) {
            throw GradleException("The installed archive ${archive.get().asFile} for ${url.get()} hashes to $actual, " +
                "not the pinned ${sha256.get()}: a restored or altered download. Run with " +
                "--rerun-tasks to download the pinned release again and replace the cached copy. Nothing was run.")
        }
        val fresh = File(temporaryDir, "extracted")
        files.delete { delete(fresh) }
        files.copy {
            from(archives.tarTree(archives.gzip(archive.get().asFile))) { include(executable.get()) }
            into(fresh)
        }
        val expected = File(fresh, executable.get())
        val installed = installedExecutable.get().asFile
        if (!expected.isFile || !installed.isFile || hex(installed) != hex(expected)) {
            throw GradleException("The installed ${installed.name} is not the executable in the verified archive " +
                "${archive.get().asFile.name}: a restored or altered tool. Run with " +
                "--rerun-tasks to install the pinned release again and replace the cached copy. Nothing was run.")
        }
    }

    private fun hex(file: File): String =
        MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
}

fun installTask(tool: String) = tasks.register<InstallTool>("install${tool.replaceFirstChar { it.uppercase() }}") {
    group = "contract"
    description = "Downloads the pinned $tool release for this platform and verifies its SHA-256."
    val pin = pinFor(tool)
    url = pin.url
    sha256 = pin.sha256
    executable = pin.executable
    archive = layout.buildDirectory.file("tools/archives/$tool.tar.gz")
    installDir = layout.buildDirectory.dir("tools/$tool")
    // Under `caches`, which setup-gradle saves with the Gradle user home by default (#420).
    downloadCache = File(gradle.gradleUserHomeDir, "caches/charter-tools")
}

fun verifyTask(tool: String, install: TaskProvider<InstallTool>) =
    tasks.register<VerifyTool>("verify${tool.replaceFirstChar { it.uppercase() }}") {
        group = "contract"
        description = "Re-verifies the installed $tool against the pinned SHA-256, also after a build cache restore."
        val pin = pinFor(tool)
        url = pin.url
        sha256 = pin.sha256
        executable = pin.executable
        archive = install.flatMap { it.archive }
        installedExecutable = install.flatMap { it.installDir.file(pin.executable) }
        dependsOn(install)
    }

val installVacuum = installTask("vacuum")
val installOasdiff = installTask("oasdiff")
val verifyVacuum = verifyTask("vacuum", installVacuum)
val verifyOasdiff = verifyTask("oasdiff", installOasdiff)
val vacuumExe = installVacuum.flatMap { it.installDir.file("vacuum") }
val oasdiffExe = installOasdiff.flatMap { it.installDir.file("oasdiff") }

/**
 * A task that runs the contract tools. Helpers live here, not at script level, so a task never captures the
 * build script (configuration cache).
 */
abstract class ContractToolTask : DefaultTask() {
    @get:Inject protected abstract val execOps: ExecOperations

    /** Runs a command, returning its exit code and combined output; never throws on a non-zero exit. */
    protected fun run(vararg command: String): Pair<Int, String> {
        val output = ByteArrayOutputStream()
        val result = execOps.exec {
            commandLine(*command)
            standardOutput = output
            errorOutput = output
            isIgnoreExitValue = true
        }
        return result.exitValue to output.toString(Charsets.UTF_8)
    }

    /**
     * The oasdiff breaking-change comparison every compatibility check uses: exit 1 means breaking. [levels] is
     * contracts/compat/severity-levels.txt; oasdiff reads no comments, so its `#` lines are dropped first.
     */
    protected fun breaking(oasdiff: File, levels: File, base: File, revision: File): Pair<Int, String> {
        val stripped = File(temporaryDir, "severity-levels.txt")
        stripped.writeText(levels.readLines().filter { it.isNotBlank() && !it.trimStart().startsWith("#") }
            .joinToString("\n", postfix = "\n"))
        // --flatten-allof: without it oasdiff judges each allOf part alone and reports an enum value added to a
        // composed response (a new refusal code in CharterRefusal) as a warning, which --fail-on ERR lets pass.
        return run(oasdiff.path, "breaking", "--flatten-allof", "--fail-on", "ERR", "--severity-levels", stripped.path,
            "--color", "never", base.path, revision.path)
    }

    protected fun sha256(file: File): String =
        MessageDigest.getInstance("SHA-256").digest(file.readBytes()).joinToString("") { "%02x".format(it) }
}

// No consumer runs a tool that was not re-verified this build, whether it was downloaded or restored from the cache.
tasks.withType<ContractToolTask>().configureEach { dependsOn(verifyVacuum, verifyOasdiff) }

/**
 * A contract tool task that bundles a split contract: the contract itself, each lint fixture and each released
 * baseline go through the one [bundle] step, so all are linted and compared in the shape core vendors.
 */
abstract class BundlingTask : ContractToolTask() {
    /** The runtime classpath of this project, which holds `ai.speckitty.charter.contracts.bundle.ComposedBundle`. */
    @get:Classpath abstract val bundlerClasspath: ConfigurableFileCollection
    @get:Nested abstract val launcher: Property<JavaLauncher>

    /**
     * Bundles [source] into [out], keeping `components` (#294): `vacuum bundle --composed` moves every referenced
     * file into `components` and points each reference there, and `ComposedBundle` normalizes that output (its
     * class Javadoc is the authority): path items back under `paths`, a file vacuum named twice merged into one
     * component, every `$ref` a reference to a component the bundle holds, no YAML anchors. vacuum reports an
     * unresolvable reference as an ERR line and still exits 0, so that is checked too. The result is null on
     * success, else the reason. A released baseline is re-bundled through this same step, so a rule added to
     * `ComposedBundle` also judges every earlier release's contract: weigh a tightening against them.
     */
    protected fun bundle(vacuum: File, source: File, out: File): String? {
        out.parentFile.mkdirs()
        val composed = File(File(temporaryDir, "composed").apply { mkdirs() }, out.name)
        val (code, output) = run(vacuum.path, "bundle", "--composed", "--no-style", "--no-update-check",
            "--base", source.parentFile.path, source.path, composed.path)
        if (code != 0 || output.lines().any { it.trimStart().startsWith("ERR") }) return output
        val normalized = ByteArrayOutputStream()
        val result = execOps.javaexec {
            executable = launcher.get().executablePath.asFile.absolutePath
            classpath = bundlerClasspath
            mainClass = "ai.speckitty.charter.contracts.bundle.ComposedBundle"
            args(composed.path, out.path)
            standardOutput = normalized
            errorOutput = normalized
            isIgnoreExitValue = true
        }
        return if (result.exitValue == 0) null else normalized.toString(Charsets.UTF_8)
    }
}

/** Bundles the split contract into one file that keeps `components`, and checks the bundle is valid OpenAPI. */
@CacheableTask
abstract class BundleContract : BundlingTask() {
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val contractFiles: ConfigurableFileCollection
    @get:Internal abstract val openapi: RegularFileProperty
    @get:Input abstract val openapiPath: Property<String>
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val vacuum: RegularFileProperty
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val oasdiff: RegularFileProperty
    @get:OutputFile abstract val bundle: RegularFileProperty
    @get:OutputFile abstract val checksum: RegularFileProperty

    @TaskAction
    fun bundleIt() {
        val out = bundle.get().asFile
        bundle(vacuum.get().asFile, openapi.get().asFile, out)?.let {
            throw GradleException("Bundling ${openapiPath.get()} failed:\n$it")
        }
        val (validCode, validation) = run(oasdiff.get().asFile.path, "validate", "--fail-on", "WARN",
            "--allow-external-refs=false", "--color", "never", out.path)
        if (validCode != 0) {
            throw GradleException("The bundle ${out.name} is not a valid OpenAPI document:\n$validation")
        }
        val digest = sha256(out)
        checksum.get().asFile.writeText("$digest  ${out.name}\n")
        logger.lifecycle("Bundled ${openapiPath.get()} into ${out.name} (sha256 $digest)")
    }
}

/** The rule ids of a ruleset: the keys directly under its `rules:` mapping. */
fun ruleIds(ruleset: File): List<String> {
    val ids = mutableListOf<String>()
    var inRules = false
    for (line in ruleset.readLines()) {
        if (line.startsWith("rules:")) { inRules = true; continue }
        if (inRules && line.isNotEmpty() && !line.startsWith(" ") && !line.startsWith("#")) inRules = false
        val id = Regex("^  ([A-Za-z0-9-]+):").find(line)?.groupValues?.get(1)
        if (inRules && id != null) ids += id
    }
    return ids
}

/** Lints the bundle with the charter's ruleset; any violation fails the build. */
@CacheableTask
abstract class LintContract : ContractToolTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.RELATIVE) abstract val ruleset: RegularFileProperty
    @get:InputFile @get:PathSensitive(PathSensitivity.RELATIVE) abstract val bundle: RegularFileProperty
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val vacuum: RegularFileProperty
    @get:Input abstract val ruleCount: Property<Int>
    @get:OutputFile abstract val report: RegularFileProperty

    @TaskAction
    fun lint() {
        // vacuum lints the bundle resolved, so keeping components (#294) roughly halves the lint, not more: on four
        // busy cores (the build's parallel tasks) the whole run took 6 to 7 seconds, and vacuum's default 5-second
        // rule timeout skipped rules. vacuum runs the rules concurrently and times each from the shared start, so the
        // timeout bounds the whole lint, not one rule. The lint costs about 10 CPU-seconds (3.5 s on 32 idle cores,
        // more than 20 s on a busy 4-core runner) and grows with the contract: after the mission-type reads (#472),
        // 20 seconds skipped a different rule on each main run. 60 seconds gives about three times the failing point;
        // if the contract keeps growing, run the lint without competing tasks rather than raising this again. CI does
        // that: service.yml lints the contract in its own step before verifyAll (#775).
        // A rule that times out is skipped, which the ERR check below refuses, so a longer timeout never lets one pass.
        // The JSONPath lookup timeout (vacuum's default 500 ms) is worse: a lookup that times out is silently treated
        // as "not found", so under load resource-property-cited reported every resource schema as uncited (and a rule
        // that flags what it finds would pass). 10 seconds per lookup keeps a loaded runner from changing the verdict.
        val (code, output) = run(vacuum.get().asFile.path, "lint", "--no-style", "--no-banner", "--no-update-check",
            "--details", "--all-results", "--no-clip", "--timeout", "60", "--lookup-timeout", "10000",
            "--ruleset", ruleset.get().asFile.path,
            bundle.get().asFile.path)
        report.get().asFile.writeText(output)
        // A ruleset vacuum could not read would lint against no rules and pass; the rule count rules that out.
        val loaded = Regex("containing (\\d+) rules").find(output)?.groupValues?.get(1)?.toInt()
        if (loaded != ruleCount.get()) {
            throw GradleException("vacuum loaded ${loaded ?: "no"} rules from ${ruleset.get().asFile.name}; " +
                "it declares ${ruleCount.get()}:\n$output")
        }
        // A rule that times out is reported as "ERR Rule timed out, skipping"; both checks refuse it, so a skipped rule
        // never passes the contract in silence.
        if (code != 0 || output.lines().any { it.trimStart().startsWith("ERR") || it.contains("timed out") }) {
            throw GradleException("The charter contract breaks its lint rules:\n$output")
        }
        logger.lifecycle("The charter contract passes all ${ruleCount.get()} lint rules.")
    }
}

/**
 * Every planted fixture fails exactly its own rule; the clean fixture fails none; every rule has a fixture.
 * A fixture is `<rule id>.yaml` or `<rule id>.<case>.yaml`. Each is bundled first, through the same step as the
 * contract, so a rule is proven on the shape it judges the contract in.
 */
@CacheableTask
abstract class LintFixtures : BundlingTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.RELATIVE) abstract val ruleset: RegularFileProperty
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val fixtures: ConfigurableFileCollection
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val vacuum: RegularFileProperty
    @get:Input abstract val rules: ListProperty<String>
    @get:OutputFile abstract val report: RegularFileProperty

    @TaskAction
    fun check() {
        val byName = fixtures.files.associateBy { it.name.removeSuffix(".yaml") }
        val ruleOf = byName.keys.associateWith { it.substringBefore('.') }
        val problems = mutableListOf<String>()
        val missing = rules.get() - ruleOf.values.toSet()
        val stray = ruleOf.filterValues { it != "clean" && it !in rules.get() }.keys
        if (missing.isNotEmpty()) problems += "rules without a planted fixture: $missing"
        if (stray.isNotEmpty()) problems += "fixtures that name no rule: $stray"
        if ("clean" !in byName) problems += "no clean fixture (clean.yaml)"
        val lines = mutableListOf<String>()
        for ((name, file) in byName.toSortedMap()) {
            val bundled = File(temporaryDir, "$name.yaml")
            bundle(vacuum.get().asFile, file, bundled)?.let { problems += "$name: bundling failed: $it"; continue }
            // The same rule and lookup timeouts as LintContract: a rule that timed out, or a lookup that timed out, on the
            // clean fixture would otherwise pass, and on a planted one would misreport.
            val (code, output) = run(vacuum.get().asFile.path, "report", "--stdout", "--no-style",
                "--no-update-check", "--timeout", "60", "--lookup-timeout", "10000", "--ruleset", ruleset.get().asFile.path,
                bundled.path)
            if (code != 0) { problems += "$name: vacuum report failed:\n$output"; continue }
            if (output.contains("timed out")) { problems += "$name: a rule timed out and was skipped:\n$output"; continue }
            @Suppress("UNCHECKED_CAST")
            val results = ((JsonSlurper().parseText(output) as Map<String, Any?>)["resultSet"] as Map<String, Any?>?)
                ?.get("results") as List<Map<String, Any?>>? ?: emptyList()
            val fired = results.map { it["ruleId"] as String }.toSortedSet()
            val rule = ruleOf.getValue(name)
            val expected = if (rule == "clean") sortedSetOf() else sortedSetOf(rule)
            lines += "$name: ${if (fired.isEmpty()) "no violation" else fired.joinToString()}"
            if (fired != expected) problems += "$name: expected ${expected.ifEmpty { "no violation" }}, got ${fired.ifEmpty { "no violation" }}"
        }
        report.get().asFile.writeText(lines.joinToString("\n", postfix = "\n"))
        if (problems.isNotEmpty()) {
            throw GradleException("The lint fixtures do not match the ruleset:\n" + problems.joinToString("\n") { "- $it" })
        }
        logger.lifecycle("Each of ${rules.get().size} rules fails its ${byName.size - 1} planted fixtures, and only them; " +
            "the clean fixture passes.")
    }
}

/**
 * The compatibility check on planted pairs: each `compat/fixtures/<case>/` holds `base.yaml` and `revision.yaml`
 * (inlined documents, and `breaking-refusal-code-added-in-component` in the shape the bundle keeps, its change
 * reached only through component references, which oasdiff resolves). A `breaking-*` case must fail the comparison, a `compatible-*`
 * case must pass it, and there is at least one of each.
 */
@CacheableTask
abstract class CompatibilityFixtures : ContractToolTask() {
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val fixtures: ConfigurableFileCollection
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val severityLevels: RegularFileProperty
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val oasdiff: RegularFileProperty
    @get:OutputFile abstract val report: RegularFileProperty

    @TaskAction
    fun check() {
        val cases = fixtures.files.map { it.parentFile }.distinct().sortedBy { it.name }
        val problems = mutableListOf<String>()
        if (cases.none { it.name.startsWith("breaking-") }) problems += "no breaking-* case"
        if (cases.none { it.name.startsWith("compatible-") }) problems += "no compatible-* case"
        val lines = mutableListOf<String>()
        for (case in cases) {
            val base = File(case, "base.yaml")
            val revision = File(case, "revision.yaml")
            if (!base.isFile || !revision.isFile) { problems += "${case.name}: needs base.yaml and revision.yaml"; continue }
            val (code, output) = breaking(oasdiff.get().asFile, severityLevels.get().asFile, base, revision)
            val expected = when {
                case.name.startsWith("breaking-") -> 1
                case.name.startsWith("compatible-") -> 0
                else -> { problems += "${case.name}: name it breaking-* or compatible-*"; continue }
            }
            lines += "${case.name}: ${if (code == 1) "breaking" else if (code == 0) "compatible" else "error $code"}"
            if (code != expected) problems += "${case.name}: expected ${if (expected == 1) "breaking" else "compatible"}, " +
                "oasdiff exited $code:\n$output"
        }
        report.get().asFile.writeText(lines.joinToString("\n", postfix = "\n"))
        if (problems.isNotEmpty()) {
            throw GradleException("The compatibility fixtures do not hold:\n" + problems.joinToString("\n") { "- $it" })
        }
        logger.lifecycle("The compatibility check fails each of ${cases.count { it.name.startsWith("breaking-") }} " +
            "breaking cases and passes each of ${cases.count { it.name.startsWith("compatible-") }} compatible cases.")
    }
}

/**
 * The oasdiff breaking-change check of the bundle against the bundle of a released contract. Which release is the
 * baseline is the release gate's decision (`ai.speckitty.charter.contracts.compat.ReleaseGate`, whose class Javadoc
 * is the authority; DM 01M5986KJ7B18K7GQ25E47J989): `info.version` equals the top CHANGELOG heading, only
 * `contract-charter-v*` tags merged into HEAD count, only a release of the same line is a baseline (the same major
 * version, and while the major is 0 the same minor: ADR-0022), and
 * a pending release (released heading, no tag yet) is compared against the previous final release, and a commit after
 * a release's tag is refused until the next -SNAPSHOT is opened. A release candidate (X.Y.Z-<pre>) is published under
 * its tag but is never a baseline: it, and the -SNAPSHOT after it, are compared against the previous final release. A shallow clone fails,
 * because a released contract's tag may be missing. `-PcontractBaseline=none` skips the comparison on purpose and
 * says so, and is refused when the environment variable CI is true; the gates that read no git history (the version
 * gates and the Breaking subsection) still run.
 * It declares no outputs, so it runs every time: a new tag changes its answer without changing any file.
 */
@DisableCachingByDefault(because = "Reads git history and tags, which are not file inputs.")
abstract class CheckContractCompatibility @Inject constructor(
    private val archives: ArchiveOperations,
    private val files: FileSystemOperations,
) : BundlingTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val bundle: RegularFileProperty
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val openapi: RegularFileProperty
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val changelog: RegularFileProperty
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val severityLevels: RegularFileProperty
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val vacuum: RegularFileProperty
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val oasdiff: RegularFileProperty
    @get:Classpath abstract val gateClasspath: ConfigurableFileCollection
    @get:Input @get:Optional abstract val baselineOverride: Property<String>
    @get:Input @get:Optional abstract val ci: Property<String>
    @get:Internal abstract val repository: DirectoryProperty

    /**
     * Runs the release gate (`CheckReleaseGate`): its first line of standard output is the decision, its second
     * the message. Standard error is kept apart, since a JVM may print notes there (JAVA_TOOL_OPTIONS).
     */
    private fun gate(vararg mode: String): Pair<String, String> {
        val (exit, lines, errors) = runGate(openapi.get().asFile.absolutePath, changelog.get().asFile.absolutePath, *mode)
        val decision = lines.firstOrNull().orEmpty()
        if (exit != 0 || !Regex("COMPARE \\S+|NONE|SKIPPED").matches(decision)) {
            throw GradleException("The contract release gate refuses (exit $exit):\n" +
                lines.joinToString("\n") + errors.let { if (it.isBlank()) "" else "\n$it" })
        }
        return decision to lines.drop(1).joinToString("\n")
    }

    /** Runs `CheckReleaseGate` with [args]; the result is its exit code, its standard output lines and its standard error. */
    private fun runGate(vararg args: String): Triple<Int, List<String>, String> {
        val output = ByteArrayOutputStream()
        val errors = ByteArrayOutputStream()
        val result = execOps.javaexec {
            executable = launcher.get().executablePath.asFile.absolutePath
            classpath = gateClasspath
            mainClass = "ai.speckitty.charter.contracts.compat.CheckReleaseGate"
            args(*args)
            standardOutput = output
            errorOutput = errors
            isIgnoreExitValue = true
        }
        return Triple(result.exitValue, output.toString(Charsets.UTF_8).trim().lines(), errors.toString(Charsets.UTF_8))
    }

    /**
     * The bundle of the contract as released at [tag]: `git archive` of the tag, the check that its `info.version` is
     * the version the tag names, then the bundling every comparison uses.
     */
    private fun bundledRelease(repo: String, tag: String, work: File): File {
        val dir = File(work, tag)
        val tar = File(dir, "baseline.tar")
        dir.mkdirs()
        val (archiveCode, archiveOut) = run("git", "-C", repo, "archive", "--format=tar", "-o", tar.path,
            tag, "contracts/charter", "contracts/_shared")
        if (archiveCode != 0) throw GradleException("Cannot read the contract at $tag:\n$archiveOut")
        val tree = File(dir, "tree")
        files.copy { from(archives.tarTree(tar)); into(tree) }
        // The tag must name the contract it holds: a tag moved onto a later commit is not the release.
        val (versionExit, versionLines, versionErrors) =
            runGate("--baseline", File(tree, "contracts/charter/openapi.yaml").path, tag)
        if (versionExit != 0) {
            throw GradleException("The baseline $tag is not the release it names (exit $versionExit):\n" +
                versionLines.joinToString("\n") + versionErrors.let { if (it.isBlank()) "" else "\n$it" })
        }
        val bundled = File(dir, "openapi.yaml")
        bundle(vacuum.get().asFile, File(tree, "contracts/charter/openapi.yaml"), bundled)?.let {
            throw GradleException("Cannot bundle the contract at $tag:\n$it")
        }
        return bundled
    }

    /**
     * On a breaking bump (a major bump, or a minor bump while the major is 0), shows what the new version breaks
     * against the previous release, the newest of the earlier line: the oasdiff report, for information only. Nothing
     * here fails the build; a problem is logged and the check goes on.
     */
    private fun reportOnPreviousBreaking(repo: String, tagsFile: File, work: File) {
        val (exit, lines, _) = runGate("--previous-breaking", openapi.get().asFile.absolutePath,
            changelog.get().asFile.absolutePath, tagsFile.path)
        val first = lines.firstOrNull().orEmpty()
        if (exit != 0 || !first.startsWith("PREVIOUS_BREAKING ")) return
        val tag = first.removePrefix("PREVIOUS_BREAKING ")
        try {
            val previous = bundledRelease(repo, tag, work)
            val (code, output) = breaking(oasdiff.get().asFile, severityLevels.get().asFile, previous, bundle.get().asFile)
            val verdict = when (code) {
                0 -> "the new version breaks nothing"
                1 -> "the new version breaks:"
                else -> "oasdiff exited $code:"
            }
            logger.lifecycle("Information only (a major bump, or a minor bump of 0.x, may break; this does not fail " +
                "the build): compared with " +
                "$tag, $verdict" + if (output.isBlank()) "" else "\n$output")
        } catch (e: GradleException) {
            logger.warn("Could not compare the breaking bump with $tag (information only): ${e.message}")
        }
    }

    @TaskAction
    fun compare() {
        if (baselineOverride.orNull == "none") {
            if (ci.orNull.equals("true", ignoreCase = true)) {
                throw GradleException("-PcontractBaseline=none is refused when CI=true: CI must compare against the " +
                    "released baseline. Fetch the full history and tags (actions/checkout fetch-depth: 0) and drop " +
                    "the property.")
            }
            val (_, message) = gate("--no-git")
            logger.lifecycle("Compatibility check skipped on request (-PcontractBaseline=none): no baseline was " +
                "compared. $message")
            return
        } else if (baselineOverride.isPresent) {
            throw GradleException("-PcontractBaseline accepts only 'none', not '${baselineOverride.get()}'.")
        }
        val repo = repository.get().asFile.path
        val howToFix = "Fetch the full history and tags (actions/checkout fetch-depth: 0). Locally, when you " +
            "cannot deepen the clone, -PcontractBaseline=none skips the check on purpose; CI refuses it."
        val (shallowCode, shallow) = run("git", "-C", repo, "rev-parse", "--is-shallow-repository")
        if (shallowCode != 0) throw GradleException("Cannot read the git history of $repo:\n$shallow")
        if (shallow.trim() == "true") {
            throw GradleException("This is a shallow clone, so a released contract's tag may be missing. $howToFix")
        }
        // Only tags merged into HEAD: an older commit or a stale branch never sees a later release.
        val (tagCode, tagList) = run("git", "-C", repo, "tag", "--merged", "HEAD", "--list", "contract-charter-v*")
        if (tagCode != 0) throw GradleException("Cannot list the contract tags:\n$tagList")
        val work = temporaryDir
        files.delete { delete(work.listFiles()) }
        // The tags that point at HEAD itself tell the gate whether HEAD is the release commit.
        val (headCode, headTagList) = run("git", "-C", repo, "tag", "--points-at", "HEAD", "--list", "contract-charter-v*")
        if (headCode != 0) throw GradleException("Cannot list the contract tags at HEAD:\n$headTagList")
        val tagsFile = File(work, "merged-tags.txt")
        tagsFile.writeText(tagList)
        val headTagsFile = File(work, "head-tags.txt")
        headTagsFile.writeText(headTagList)
        val (decision, message) = gate("--git", tagsFile.path, headTagsFile.path)
        reportOnPreviousBreaking(repo, tagsFile, work)
        if (decision == "NONE") {
            logger.lifecycle(message)
            return
        }
        val baselineTag = decision.removePrefix("COMPARE ")
        val baseline = bundledRelease(repo, baselineTag, work)
        val (code, output) = breaking(oasdiff.get().asFile, severityLevels.get().asFile, baseline, bundle.get().asFile)
        if (code != 0) {
            throw GradleException("The charter contract breaks compatibility with $baselineTag ($message):\n$output")
        }
        logger.lifecycle("Compatible with $baselineTag ($message)." + if (output.isBlank()) "" else "\n$output")
    }
}

/**
 * Runs one of the contract's Java checkers over the bundle: the closed-response-objects checker
 * (`ai.speckitty.charter.contracts.closure`) or the raised-code check of the refusals
 * (`ai.speckitty.charter.contracts.refusal`, #176). Each checker's class Javadoc is the authority on what it refuses.
 * The checker's output is the report; any violation fails the task with [failure] as its first line.
 */
@CacheableTask
abstract class CheckBundle @Inject constructor(private val exec: ExecOperations) : DefaultTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val bundle: RegularFileProperty
    @get:Classpath abstract val checkerClasspath: ConfigurableFileCollection
    @get:Nested abstract val launcher: Property<JavaLauncher>
    @get:Input abstract val checker: Property<String>
    @get:Input abstract val failure: Property<String>
    @get:OutputFile abstract val report: RegularFileProperty

    @TaskAction
    fun check() {
        val output = ByteArrayOutputStream()
        val result = exec.javaexec {
            executable = launcher.get().executablePath.asFile.absolutePath
            classpath = checkerClasspath
            mainClass = checker
            args(bundle.get().asFile.absolutePath)
            standardOutput = output
            errorOutput = output
            isIgnoreExitValue = true
        }
        val text = output.toString(Charsets.UTF_8)
        report.get().asFile.writeText(text)
        if (result.exitValue != 0) {
            throw GradleException("${failure.get()}:\n$text")
        }
        logger.lifecycle(text.trim())
    }
}

/**
 * The publishing gate of a release tag (`ReleaseGate.releaseRefusal`): the tag `-PreleaseTag` names, `info.version`
 * and the top CHANGELOG heading must name one release or release candidate (X.Y.Z-<pre>; a malformed pre-release is
 * refused), and no changelog fragment may be left unassembled
 * in `charter/changes/` (ADR-0047). `contract-release.yml` runs it before it assembles anything; it is not part of
 * `check`, because a commit on main is not a release.
 */
@DisableCachingByDefault(because = "A gate with no outputs: it runs each time it is asked.")
abstract class CheckReleaseTag @Inject constructor(private val exec: ExecOperations) : DefaultTask() {
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val openapi: RegularFileProperty
    @get:InputFile @get:PathSensitive(PathSensitivity.NONE) abstract val changelog: RegularFileProperty
    // A String, not a directory input: the gate lists the directory itself, and a missing one holds no fragment.
    @get:Input abstract val changes: Property<String>
    @get:Classpath abstract val gateClasspath: ConfigurableFileCollection
    @get:Nested abstract val launcher: Property<JavaLauncher>
    @get:Input @get:Optional abstract val tag: Property<String>

    @TaskAction
    fun check() {
        val releaseTag = tag.orNull
            ?: throw GradleException("Name the release tag: -PreleaseTag=contract-charter-v<version>")
        val output = ByteArrayOutputStream()
        val errors = ByteArrayOutputStream()
        val result = exec.javaexec {
            executable = launcher.get().executablePath.asFile.absolutePath
            classpath = gateClasspath
            mainClass = "ai.speckitty.charter.contracts.compat.CheckReleaseGate"
            args("--release", openapi.get().asFile.absolutePath, changelog.get().asFile.absolutePath, releaseTag,
                changes.get())
            standardOutput = output
            errorOutput = errors
            isIgnoreExitValue = true
        }
        val text = output.toString(Charsets.UTF_8).trim()
        if (result.exitValue != 0) {
            throw GradleException("The release tag $releaseTag is refused (exit ${result.exitValue}):\n$text" +
                errors.toString(Charsets.UTF_8).let { if (it.isBlank()) "" else "\n$it" })
        }
        logger.lifecycle(text)
    }
}

val charterContract = layout.projectDirectory.dir("charter")
val rulesetFile = layout.projectDirectory.file("lint/ruleset.yaml")
// Raises oasdiff's response-*-property-added to ERR: an addition to a closed response is breaking
// (DM 01M5986E711JT296MA6NDN91MG).
val severityLevelsFile = layout.projectDirectory.file("compat/severity-levels.txt")

val bundleContract = tasks.register<BundleContract>("bundleContract") {
    group = "contract"
    description = "Bundles contracts/charter/openapi.yaml into build/contracts/contract/charter-openapi.yaml and validates it."
    contractFiles.from(fileTree(layout.projectDirectory) {
        include("charter/**/*.yaml", "_shared/**/*.yaml")
        exclude("charter/scenarios/**")
    })
    openapi = charterContract.file("openapi.yaml")
    openapiPath = "contracts/charter/openapi.yaml"
    vacuum = vacuumExe
    oasdiff = oasdiffExe
    bundle = layout.buildDirectory.file("contract/charter-openapi.yaml")
    checksum = layout.buildDirectory.file("contract/charter-openapi.yaml.sha256")
    bundlerClasspath.from(sourceSets.main.map { it.runtimeClasspath })
    launcher = javaToolchains.launcherFor(java.toolchain)
}

/** The variant attribute value of the bundled contract, which no Java variant carries. */
val contractBundleCategory: Category = objects.named("charter-contract-bundle")

// The bundle `bundleContract` writes (and validates with oasdiff), published as a variant: :deployable packages it
// and serves it as GET /openapi.yaml (#209), so the service serves the build output, never a copy. The checksum
// travels with it for the deployable's tests. Consumers reach it through the variant, never through the task, which
// keeps the configuration cache valid.
configurations.consumable("contractBundle") {
    attributes { attribute(Category.CATEGORY_ATTRIBUTE, contractBundleCategory) }
    outgoing.artifact(bundleContract.flatMap { it.bundle })
    outgoing.artifact(bundleContract.flatMap { it.checksum })
}

val lintContract = tasks.register<LintContract>("lintContract") {
    group = "verification"
    description = "Lints the bundled charter contract with the charter's ruleset (contracts/lint/ruleset.yaml)."
    ruleset = rulesetFile
    bundle = bundleContract.flatMap { it.bundle }
    vacuum = vacuumExe
    ruleCount = ruleIds(rulesetFile.asFile).size
    report = layout.buildDirectory.file("reports/lint/charter-openapi.txt")
}

val lintFixtures = tasks.register<LintFixtures>("lintFixtures") {
    group = "verification"
    description = "Checks that every lint rule fails its planted fixtures, and only it, and that the clean fixture passes."
    ruleset = rulesetFile
    fixtures.from(fileTree(layout.projectDirectory.dir("lint/fixtures")) { include("*.yaml") })
    vacuum = vacuumExe
    rules = ruleIds(rulesetFile.asFile)
    report = layout.buildDirectory.file("reports/lint/fixtures.txt")
    bundlerClasspath.from(sourceSets.main.map { it.runtimeClasspath })
    launcher = javaToolchains.launcherFor(java.toolchain)
}

val compatibilityFixtures = tasks.register<CompatibilityFixtures>("compatibilityFixtures") {
    group = "verification"
    description = "Checks that the breaking-change comparison fails each planted breaking pair and passes each compatible one."
    fixtures.from(fileTree(layout.projectDirectory.dir("compat/fixtures")) { include("*/*.yaml") })
    severityLevels = severityLevelsFile
    oasdiff = oasdiffExe
    report = layout.buildDirectory.file("reports/compat/fixtures.txt")
}

val checkContractCompatibility = tasks.register<CheckContractCompatibility>("checkContractCompatibility") {
    group = "verification"
    description = "Checks the bundle for breaking changes against the last released contract (see contracts/lint/README.md)."
    bundle = bundleContract.flatMap { it.bundle }
    openapi = charterContract.file("openapi.yaml")
    changelog = charterContract.file("CHANGELOG.md")
    severityLevels = severityLevelsFile
    vacuum = vacuumExe
    oasdiff = oasdiffExe
    gateClasspath.from(sourceSets.main.map { it.runtimeClasspath })
    bundlerClasspath.from(sourceSets.main.map { it.runtimeClasspath })
    launcher = javaToolchains.launcherFor(java.toolchain)
    baselineOverride = providers.gradleProperty("contractBaseline")
    ci = providers.environmentVariable("CI")
    repository = rootProject.layout.projectDirectory
}

val lintCleanFixture = layout.projectDirectory.file("lint/fixtures/clean.yaml")
// The relation table of the hypermedia guide is the one source of the relation keys; RelationTableParityTest checks
// the ruleset's list against it.
val hypermediaGuide = rootProject.layout.projectDirectory.file("docs/development/hypermedia-hateoas.md")
tasks.test {
    // The checker must pass the lint ruleset's own positive control too.
    inputs.file(lintCleanFixture).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("lintCleanFixture")
    systemProperty("charter.lintCleanFixture", lintCleanFixture.asFile.absolutePath)
    inputs.file(hypermediaGuide).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("hypermediaGuide")
    systemProperty("charter.hypermediaGuide", hypermediaGuide.asFile.absolutePath)
    inputs.file(rulesetFile).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("lintRuleset")
    systemProperty("charter.lintRuleset", rulesetFile.asFile.absolutePath)
    // ActivationConfigMirrorTest compares the canonical ActivationConfig JSON Schema with its OpenAPI mirror (#125).
    val offeringSchemas = layout.projectDirectory.dir("offering/schemas")
    val charterSchemas = layout.projectDirectory.dir("charter/schemas")
    inputs.dir(offeringSchemas).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("offeringSchemas")
    inputs.dir(charterSchemas).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("charterSchemas")
    systemProperty("charter.offeringSchemas", offeringSchemas.asFile.absolutePath)
    systemProperty("charter.charterSchemas", charterSchemas.asFile.absolutePath)
    // XSourceCitationsTest checks that every x-source.path of the charter contract exists under the repository root (#430).
    // The cited files are Java sources, ADRs and the offering schema, so those are inputs: a deleted source reruns it.
    val charterContractDir = layout.projectDirectory.dir("charter")
    val repositoryRoot = rootProject.layout.projectDirectory
    inputs.dir(charterContractDir).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("charterContractDir")
    // Each service module's main sources are named one by one: a tree rooted at the repository or at service/ would
    // contain other tasks' outputs (build/), which Gradle refuses as an undeclared dependency.
    val serviceSourceDirs = repositoryRoot.dir("service").asFile.listFiles().orEmpty()
        .filter { it.resolve("src/main/java").isDirectory }
        .map { repositoryRoot.dir("service/${it.name}/src/main/java") }
    inputs.files(serviceSourceDirs, repositoryRoot.dir("docs/adr"), repositoryRoot.dir("contracts/offering"))
        .withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("xSourceTargets")
    // IdentifierPatternParityTest walks every schema root for its identifier sites (#585).
    inputs.files(layout.projectDirectory.dir("_shared"), layout.projectDirectory.dir("packs/schemas"))
        .withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("identifierSchemaRoots")
    systemProperty("charter.contractDir", charterContractDir.asFile.absolutePath)
    systemProperty("charter.repositoryRoot", repositoryRoot.asFile.absolutePath)
}

val checkClosedResponseObjects = tasks.register<CheckBundle>("checkClosedResponseObjects") {
    group = "verification"
    description = "Checks that every response schema of the bundle is closed (the Java checker in src/main/java)."
    bundle = bundleContract.flatMap { it.bundle }
    checkerClasspath.from(sourceSets.main.map { it.runtimeClasspath })
    launcher = javaToolchains.launcherFor(java.toolchain)
    checker = "ai.speckitty.charter.contracts.closure.CheckClosedResponseObjects"
    failure = "The charter contract has open response schemas"
    report = layout.buildDirectory.file("reports/closure/charter-openapi.txt")
}

val checkRefusalExamples = tasks.register<CheckBundle>("checkRefusalExamples") {
    group = "verification"
    description = "Checks that every refusal example and response description of the bundle names raised codes only (#176)."
    bundle = bundleContract.flatMap { it.bundle }
    checkerClasspath.from(sourceSets.main.map { it.runtimeClasspath })
    launcher = javaToolchains.launcherFor(java.toolchain)
    checker = "ai.speckitty.charter.contracts.refusal.RefusalExamples"
    failure = "The charter contract names refusal codes it does not raise"
    report = layout.buildDirectory.file("reports/refusal/charter-openapi.txt")
}

tasks.register<CheckReleaseTag>("checkReleaseTag") {
    group = "contract"
    description = "Checks that -PreleaseTag, info.version and the top CHANGELOG heading name one release or release candidate."
    openapi = charterContract.file("openapi.yaml")
    changelog = charterContract.file("CHANGELOG.md")
    changes = charterContract.dir("changes").asFile.absolutePath
    gateClasspath.from(sourceSets.main.map { it.runtimeClasspath })
    launcher = javaToolchains.launcherFor(java.toolchain)
    tag = providers.gradleProperty("releaseTag")
}

// The publishing gate of a packs contract release tag (#559, ReleaseGate.packsReleaseRefusal): -PreleaseTag must be
// contract-packs-v<version> for the release or release candidate (X.Y.Z-<pre>) the top heading of
// contracts/packs/CHANGELOG.md names.
// packs-contract-release.yml runs it before it assembles anything; like checkReleaseTag, it is not part of `check`.
tasks.register<JavaExec>("checkPacksReleaseTag") {
    group = "contract"
    description = "Checks that -PreleaseTag and the top heading of contracts/packs/CHANGELOG.md name one release or release candidate."
    classpath(sourceSets.main.map { it.runtimeClasspath })
    javaLauncher = javaToolchains.launcherFor(java.toolchain)
    mainClass = "ai.speckitty.charter.contracts.compat.CheckReleaseGate"
    val changelog = layout.projectDirectory.file("packs/CHANGELOG.md").asFile.absolutePath
    val releaseTag = providers.gradleProperty("releaseTag")
    argumentProviders.add(CommandLineArgumentProvider {
        listOf("--packs-release", changelog, releaseTag.orNull
            ?: throw GradleException("Name the release tag: -PreleaseTag=contract-packs-v<version>"))
    })
    doNotTrackState("A gate with no outputs: it runs each time it is asked.")
}

// The packs contract's CHANGELOG rules on every build (#559): the heading, order and Breaking rules over
// contracts/packs/CHANGELOG.md, so a malformed heading or a missing ### Breaking fails the pull request, not the tag.
// Once the top heading's contract-packs-v<version> tag is merged into HEAD, HEAD's packs contract files must be those
// of the tag until the next -SNAPSHOT is opened, and every released heading below the top must have its tag merged
// (#663). The gate reads the headings; this task only lists the merged contract-packs-v* tags and those whose files
// differ at HEAD, with ContractReleaseGit.kt's probes, which the service release gate uses too. The tag rules fail
// closed: a shallow clone is refused, a git failure fails the build, and a clone without the tags fails on the first
// released heading whose tag is missing. -PcontractBaseline=none skips the tag rules on purpose outside CI, as it
// skips checkContractCompatibility, and is refused under CI=true.
val packsMergedTags: Provider<List<String>> = tagsMerged("contract-packs-v*")
val packsChangedTags: Provider<List<String>> = tagsChangedSince(packsMergedTags, PACKS_CONTRACT_FILES)
val packsShallow: Provider<Boolean> = shallowClone()
val checkPacksChangelog = tasks.register<JavaExec>("checkPacksChangelog") {
    group = "contract"
    description = "Checks contracts/packs/CHANGELOG.md: its headings, their order, the Breaking subsection, and that " +
        "HEAD under a released and tagged heading holds its release's packs contract files."
    classpath(sourceSets.main.map { it.runtimeClasspath })
    javaLauncher = javaToolchains.launcherFor(java.toolchain)
    mainClass = "ai.speckitty.charter.contracts.compat.CheckReleaseGate"
    val changelog = layout.projectDirectory.file("packs/CHANGELOG.md")
    val mergedFile = layout.buildDirectory.file("packs-gate/merged-tags.txt")
    val changedFile = layout.buildDirectory.file("packs-gate/changed-tags.txt")
    val merged = packsMergedTags
    val changed = packsChangedTags
    val shallow = packsShallow
    val baseline = providers.gradleProperty("contractBaseline")
    val ci = providers.environmentVariable("CI")
    val skipped = baseline.map { it == "none" }.orElse(false)
    args("--packs-changelog", changelog.asFile.absolutePath)
    argumentProviders.add(CommandLineArgumentProvider {
        if (skipped.get()) {
            listOf("--no-git")
        } else {
            listOf(mergedFile.get().asFile.absolutePath, changedFile.get().asFile.absolutePath)
        }
    })
    inputs.file(changelog).withPathSensitivity(PathSensitivity.NONE)
    doFirst {
        if (baseline.isPresent && baseline.get() != "none") {
            throw GradleException("-PcontractBaseline accepts only 'none', not '${baseline.get()}'.")
        }
        if (skipped.get()) {
            if (ci.orNull.equals("true", ignoreCase = true)) {
                throw GradleException("-PcontractBaseline=none is refused when CI=true: CI must check the packs " +
                    "contract against its released tags. Fetch the full history and tags (actions/checkout " +
                    "fetch-depth: 0) and drop the property.")
            }
            logger.lifecycle("The tag rules of the packs contract's CHANGELOG are skipped on request " +
                "(-PcontractBaseline=none): no contract-packs-v* tag was read.")
            return@doFirst
        }
        if (shallow.get()) {
            throw GradleException("This is a shallow clone, so a released packs contract's tag may be missing and the " +
                "packs contract files would go unchecked against it. Fetch the full history and tags " +
                "(actions/checkout fetch-depth: 0). Locally, -PcontractBaseline=none skips the tag rules on purpose; " +
                "CI refuses it.")
        }
        mergedFile.get().asFile.apply {
            parentFile.mkdirs()
            writeText(merged.get().joinToString("\n", postfix = "\n"))
        }
        changedFile.get().asFile.writeText(changed.get().joinToString("\n", postfix = "\n"))
    }
    doNotTrackState("Reads git history and tags, which are not file inputs.")
}

// The release pull request's step (ADR-0047): assembles charter/changes/*.md into the top CHANGELOG section and deletes
// them. It writes the source tree, so it is never part of `check`; run it, review the diff, commit it.
tasks.register<JavaExec>("assembleContractChangelog") {
    group = "contract"
    description = "Assembles the changelog fragments in contracts/charter/changes/ into contracts/charter/CHANGELOG.md."
    classpath(sourceSets.main.map { it.runtimeClasspath })
    javaLauncher = javaToolchains.launcherFor(java.toolchain)
    mainClass = "ai.speckitty.charter.contracts.compat.ChangelogFragments"
    args(charterContract.file("CHANGELOG.md").asFile.absolutePath, charterContract.dir("changes").asFile.absolutePath)
    notCompatibleWithConfigurationCache("A one-off source-tree edit, run by hand in the release pull request.")
}

// Checks every changelog fragment in charter/changes/ on each build (ADR-0047), so a malformed or misnamed one fails the
// pull request that adds it, not the release pull request that assembles it.
val checkContractChangelogFragments = tasks.register<JavaExec>("checkContractChangelogFragments") {
    group = "contract"
    description = "Checks the changelog fragments in contracts/charter/changes/: one dated ### block each."
    classpath(sourceSets.main.map { it.runtimeClasspath })
    javaLauncher = javaToolchains.launcherFor(java.toolchain)
    mainClass = "ai.speckitty.charter.contracts.compat.ChangelogFragments"
    args("--check", charterContract.dir("changes").asFile.absolutePath)
    inputs.files(fileTree(charterContract.dir("changes"))).withPathSensitivity(PathSensitivity.RELATIVE)
}

tasks.named("check") {
    dependsOn(bundleContract, lintContract, lintFixtures, checkClosedResponseObjects, checkRefusalExamples,
        compatibilityFixtures, checkContractCompatibility, checkContractChangelogFragments, checkPacksChangelog)
}

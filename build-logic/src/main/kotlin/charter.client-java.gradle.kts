// The Java client of the charter contract (#217, #218): openapi-generator's `java` generator with its `okhttp-gson`
// library, run on the single-file bundle the contract build publishes, plus one hand-written class (ProblemDetails).
// The generated sources live in their own source set, `generated`, outside every gate, as Spring's AOT sources do in
// charter.native-image; the hand-written main and test sources keep every gate of `charter.hand-written`.
// Everything compiles with --release 21 on the build's toolchain: consumers run Java 21 or 25 (operator, #217).
import net.ltgt.gradle.errorprone.errorprone
import org.openapitools.generator.gradle.plugin.tasks.GenerateTask

plugins {
    id("charter.java-base")
    id("charter.hand-written")
    id("org.openapi.generator")
    `maven-publish`
}

// Coordinates (operator, #217; group org.open-kitty since 2026-12-15, was ai.speckitty.charter): artifact
// charter-client, package org.openkitty.charter.client (ai.speckitty.charter.client until 2026-12-16). The client's version
// is the contract's info.version; each contract release publishes its jar and sources jar (#220).
group = "org.open-kitty"
base.archivesName = "charter-client"
version = contractInfoVersion.get()

val consumerRelease = 21
tasks.withType<JavaCompile>().configureEach { options.release = consumerRelease }

// The bundle, through the `contractBundle` variant :contracts publishes (its YAML and its .sha256). The generator
// reads the YAML only.
val contractBundle = configurations.dependencyScope("contractBundle")
val contractBundleFiles = configurations.resolvable("contractBundleFiles") {
    extendsFrom(contractBundle.get())
    attributes { attribute(Category.CATEGORY_ATTRIBUTE, objects.named("charter-contract-bundle")) }
}
dependencies {
    "contractBundle"(project(":contracts"))
}
val bundle = layout.file(
    contractBundleFiles.flatMap { it.elements }
        .map { files -> files.single { it.asFile.name == "charter-openapi.yaml" }.asFile },
)

val templates = layout.projectDirectory.dir("templates")

/**
 * The guide's `--openapi-normalizer` rules, for both clients; HowToTest holds both of the guide's commands to it. The
 * rule drops a `oneOf` that only says which declared member is present (`Artifact`, `ToolguideRegistration`):
 * without it Python's `from_dict` reads no member, and Java's models declare no field, so every member also lands in
 * the additional properties and the toolguide registration body is not required (the guide's options table).
 */
val clientNormalizer = "REMOVE_ANYOF_ONEOF_AND_KEEP_PROPERTIES_ONLY=true"
/** `a=1,b=2` as a map, the form the generator's command-line options take. */
fun keyValues(options: String): Map<String, String> =
    options.split(",").associate { it.substringBefore("=") to it.substringAfter("=") }

/** Generates the client from the bundle into [dir]; the build generates twice to prove the output reproducible. */
fun GenerateTask.client(dir: Provider<Directory>) {
    group = "build"
    inputs.files(contractBundleFiles).withPathSensitivity(PathSensitivity.NAME_ONLY).withPropertyName("contractBundle")
    inputs.dir(templates).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("templates")
    generatorName = "java"
    library = "okhttp-gson"
    inputSpec = bundle
    outputDir = dir
    // One override, the file header: SPDX licence and the do-not-edit note (operator, #217).
    templateDir = templates
    invokerPackage = "org.openkitty.charter.client"
    apiPackage = "org.openkitty.charter.client.api"
    modelPackage = "org.openkitty.charter.client.model"
    cleanupOutput = true
    generateApiTests = false
    generateModelTests = false
    generateApiDocumentation = false
    generateModelDocumentation = false
    // Reads every closed object as open, so a member a later 0.x minor adds is kept, not refused; folds #119's copies.
    openapiNormalizer = keyValues(clientNormalizer) + ("NORMALIZER_CLASS" to TolerantClientNormalizer::class.java.name)
    configOptions = mapOf(
        "sourceFolder" to "src/main/java",
        // An enum value a later 0.x minor adds decodes to UNKNOWN_DEFAULT_OPEN_API instead of failing the decode.
        "enumUnknownDefaultCase" to "true",
        // An object that declares no additionalProperties is open as well.
        "disallowAdditionalPropertiesIfNotPresent" to "false",
        "openApiNullable" to "false",
        "dateLibrary" to "java8",
        "hideGenerationTimestamp" to "true",
        "useJakartaEe" to "true",
        "annotationLibrary" to "none",
        "documentationProvider" to "none",
        "serializableModel" to "false",
        // An optional list the answer left out stays null, so a fetched document is sent back as it was read (FR-042,
        // decision DM-01M6RN62PPCMSH6M54D2HXYZEQ): without it an absent languages went back as [], "keep only
        // untagged artifacts" instead of "no filter" (ActivationRoundTripTest). The server could not repair it,
        // since absent and [] differ for languages and packs; for a selected kind the two already register alike.
        "containerDefaultToNull" to "true",
    )
}

val generatedDir = layout.buildDirectory.dir("generated/client")
val generateClient = tasks.register<GenerateTask>("generateClient") {
    description = "Generates the Java client (okhttp-gson) from the bundled charter contract."
    client(generatedDir)
}

val generated = sourceSets.create("generated") {
    java.srcDir(files(generatedDir.map { it.dir("src/main/java") }).builtBy(generateClient))
}

// Generated code is outside the gates, by name, as in charter.native-image (both are named in the register of
// exemptions at the head of charter.hand-written): no lint as errors, no Error Prone, no
// Checkstyle. Spotless only ever reads src/.
tasks.named<JavaCompile>(generated.compileJavaTaskName) {
    options.compilerArgs.removeAll(listOf("-Xlint:all", "-Werror"))
    options.errorprone.enabled = false
}
tasks.named("checkstyle" + generated.name.replaceFirstChar(Char::titlecase)) { enabled = false }

// The client's runtime: what the generated sources import, pinned in the catalog. `api`, because the generated
// ApiClient exposes okhttp and gson types; the generated source set compiles against the same set.
configurations.named(generated.compileClasspathConfigurationName) { extendsFrom(configurations["api"]) }
dependencies {
    "api"(catalog.lib("okhttp"))
    "api"(catalog.lib("okhttp-logging-interceptor"))
    "api"(catalog.lib("gson"))
    "api"(catalog.lib("gson-fire"))
    "api"(catalog.lib("jakarta-annotation-api-client"))
    "implementation"(generated.output)
}

// One jar and one sources jar for the client: the generated classes beside the hand-written one. Each carries the
// licence (its copyright and permission notice) and names itself in its manifest.
val licence = rootProject.layout.projectDirectory.file("LICENSE")
tasks.withType<Jar>().configureEach {
    from(licence) { into("META-INF") }
    manifest {
        attributes(
            "Implementation-Title" to "charter-client",
            "Implementation-Version" to project.version.toString(),
            "Implementation-Vendor" to "Open Kitty Community",
        )
    }
}
tasks.jar { from(generated.output) }
tasks.named<Jar>("sourcesJar") { from(generated.allJava) }

// Generating again from the same bundle gives the same bytes: no timestamp, no unordered output (#218). The second
// generation is never taken from the build cache, which would restore the first one's entry (same inputs) and prove
// nothing; it runs in the same JVM as the first, so the check does not cover nondeterminism across JVMs.
val generatedAgainDir = layout.buildDirectory.dir("generated/client-again")
val generateClientAgain = tasks.register<GenerateTask>("generateClientAgain") {
    description = "Generates the client a second time, for checkClientReproducible."
    client(generatedAgainDir)
    outputs.cacheIf("a second generation must run, not be restored from the first one's cache entry") { false }
}
val checkClientReproducible = tasks.register<CheckTreesIdentical>("checkClientReproducible") {
    group = "verification"
    description = "Fails unless two generations of the client from the same bundle are byte-identical."
    first.set(generatedDir.map { it.dir("src/main/java") })
    second.set(generatedAgainDir.map { it.dir("src/main/java") })
    dependsOn(generateClient, generateClientAgain)
    marker = layout.buildDirectory.file("reports/client-reproducible.txt")
}

// The Python client of "Generate your own client" (Step 4), generated here so CI can check the recipe works: the
// same generator, options, normalizer rule and enum-template change, from the same bundle. The published Python client
// is generatePythonClientPackage below, with the same settings under the published names.
// It lives in this plugin because it shares the contract bundle and the generator pin with the Java client.
// The service job installs it and runs it against the built jar (scripts/ci/generated-client/ci-check.sh).
/** The guide's `--additional-properties` for the Python client; HowToTest holds the guide to this string. */
val pythonClientOptions = "enumUnknownDefaultCase=true,disallowAdditionalPropertiesIfNotPresent=false,hideGenerationTimestamp=true"
/** The guide's `--package-name` for the Python client; HowToTest holds the guide to it. */
val pythonClientPackage = "charter_client"
val pythonTemplates = tasks.register<PythonEnumTemplate>("pythonClientTemplates") {
    description = "Writes the Python enum template with the guide's _missing_ method, from the pinned generator."
    templateDir = layout.buildDirectory.dir("python-client-templates")
}
tasks.register<GenerateTask>("generatePythonClient") {
    group = "build"
    description = "Generates the Python client as the generate-a-client guide does, for the service job's check."
    inputs.files(contractBundleFiles).withPathSensitivity(PathSensitivity.NAME_ONLY).withPropertyName("contractBundle")
    generatorName = "python"
    inputSpec = bundle
    outputDir = layout.buildDirectory.dir("generated/client-python")
    templateDir = pythonTemplates.flatMap { it.templateDir }
    packageName = pythonClientPackage
    cleanupOutput = true
    generateApiTests = false
    generateModelTests = false
    generateApiDocumentation = false
    generateModelDocumentation = false
    additionalProperties = keyValues(pythonClientOptions)
    openapiNormalizer = keyValues(clientNormalizer)
}

// The published Python client (operator decision of 2026-12-17, ADR-0021 amendment of that date): the same generator, options, normalizer rule and enum
// template as the guide's recipe above, under the published names, at the contract's version in its PEP 440 form.
// scripts/release/python-client-wheel.py packs it as a wheel; each contract release attaches the wheel and its .sha256.
/** The published Python client's import package. */
val publishedPythonPackage = "openkitty_charter_client"
/** The published Python client's distribution name, the name pip installs. */
val publishedPythonDistribution = "openkitty-charter-client"
tasks.register<GenerateTask>("generatePythonClientPackage") {
    group = "build"
    description = "Generates the published Python client (openkitty_charter_client) at the contract's PEP 440 version."
    inputs.files(contractBundleFiles).withPathSensitivity(PathSensitivity.NAME_ONLY).withPropertyName("contractBundle")
    generatorName = "python"
    inputSpec = bundle
    outputDir = layout.buildDirectory.dir("generated/client-python-package")
    templateDir = pythonTemplates.flatMap { it.templateDir }
    packageName = publishedPythonPackage
    cleanupOutput = true
    generateApiTests = false
    generateModelTests = false
    generateApiDocumentation = false
    generateModelDocumentation = false
    additionalProperties = keyValues(pythonClientOptions) + mapOf(
        "projectName" to publishedPythonDistribution,
        "packageUrl" to "https://github.com/open-kitty/spec-kitty-charter",
    )
    // Mapped when the task runs, not when the build is configured: a contract version with no PEP 440 form fails this
    // task alone (and so the contract release's assets), never an unrelated build.
    additionalProperties.put("packageVersion", contractInfoVersion.map(PythonPackageVersion::of))
    openapiNormalizer = keyValues(clientNormalizer)
}

/** Hands the generated sources and every class directory of the client to the tests that check them. */
abstract class ClientOutputArguments : CommandLineArgumentProvider {
    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val sources: ConfigurableFileCollection

    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val generatedClasses: ConfigurableFileCollection

    @get:InputFiles @get:PathSensitive(PathSensitivity.RELATIVE) abstract val mainClasses: ConfigurableFileCollection

    @get:Input abstract val contractVersion: Property<String>

    @get:Input abstract val release: Property<Int>

    @get:Input abstract val generatorVersion: Property<String>

    @get:Input abstract val pythonOptions: Property<String>

    @get:Input abstract val normalizer: Property<String>

    @get:Input abstract val pythonPackage: Property<String>

    @get:Input abstract val pythonEnumPatch: Property<String>

    @get:InputFile @get:PathSensitive(PathSensitivity.RELATIVE) abstract val howTo: RegularFileProperty

    override fun asArguments(): List<String> = listOf(
        "-Dcharter.client.generated-sources=" + sources.files.joinToString(File.pathSeparator),
        "-Dcharter.client.generated-classes=" + generatedClasses.files.joinToString(File.pathSeparator),
        "-Dcharter.client.main-classes=" + mainClasses.files.joinToString(File.pathSeparator),
        "-Dcharter.client.contract-version=" + contractVersion.get(),
        "-Dcharter.client.release=" + release.get(),
        "-Dcharter.client.generator-version=" + generatorVersion.get(),
        "-Dcharter.client.python-options=" + pythonOptions.get(),
        "-Dcharter.client.normalizer=" + normalizer.get(),
        "-Dcharter.client.python-package=" + pythonPackage.get(),
        "-Dcharter.client.python-enum-patch=" + pythonEnumPatch.get(),
        "-Dcharter.client.how-to=" + howTo.get().asFile.absolutePath,
    )
}

tasks.test {
    jvmArgumentProviders.add(objects.newInstance<ClientOutputArguments>().apply {
        sources.from(files(generatedDir.map { it.dir("src/main/java") }).builtBy(generateClient))
        release = consumerRelease
        generatorVersion = catalog.version("openapi-generator")
        pythonOptions = pythonClientOptions
        normalizer = clientNormalizer
        pythonPackage = pythonClientPackage
        // The anchor line and the method the build adds; the guide's script must add the same lines.
        pythonEnumPatch = PythonEnumTemplate.ANCHOR + PythonEnumTemplate.MISSING
        // The how-to names the generator version a reader must use; HowToTest fails when a bump leaves it stale.
        howTo = rootProject.layout.projectDirectory.file("docs/guides/generate-a-client.md")
        generatedClasses.from(generated.output.classesDirs)
        mainClasses.from(sourceSets.main.map { it.output.classesDirs })
        contractVersion = contractInfoVersion
    })
}

tasks.named("check") { dependsOn(checkClientReproducible) }

// GitHub Packages (operator decision of 2026-12-17, "Add Maven publishing"): the client is also published to the Maven
// registry of this repository, org.open-kitty:charter-client:<contract version>, with its sources and a POM. The release
// publishes the jars it attached to the contract release, not new ones: .github/workflows/client-packages.yml downloads
// them, checks them against the release's .sha256 files and passes their directory and version as -PreleasedClientDir
// and -PreleasedClientVersion, so the registry holds the same bytes as the release, also for a release older than this
// build (the workflow runs this build, from its own commit, and checks the client's runtime dependencies are the
// tag's). Without the properties (publishToMavenLocal, to look at the POM) the jars this build makes are published.
// Gradle module metadata is not published: it would describe the files this build makes, and the POM alone carries
// the coordinates and the runtime dependencies. The registry's credentials are the GitHubPackages repository's
// (GitHubPackagesUsername, GitHubPackagesPassword), read only when a publish to it runs.
val releasedClientDir = providers.gradleProperty("releasedClientDir")
val releasedClientVersion = providers.gradleProperty("releasedClientVersion")
val publishedVersion = releasedClientVersion.orElse(project.version.toString())
publishing {
    publications {
        register<MavenPublication>("client") {
            artifactId = "charter-client"
            version = publishedVersion.get()
            from(components["java"])
            if (releasedClientDir.isPresent) {
                val dir = rootProject.layout.projectDirectory.dir(releasedClientDir.get())
                val stem = "charter-client-${publishedVersion.get()}"
                setArtifacts(emptyList<Any>())
                artifact(dir.file("$stem.jar"))
                artifact(dir.file("$stem-sources.jar")) { classifier = "sources" }
            }
            pom {
                name = "Charter client"
                description = "The Java client of the Charter service, generated from the charter contract " +
                    "(okhttp-gson, Java 21). Its version is the contract's."
                url = "https://github.com/open-kitty/spec-kitty-charter"
                organization {
                    name = "Open Kitty Community"
                    url = "https://github.com/open-kitty"
                }
                licenses {
                    license {
                        name = "MIT License"
                        url = "https://github.com/open-kitty/spec-kitty-charter/blob/main/LICENSE"
                        distribution = "repo"
                    }
                }
                scm {
                    url = "https://github.com/open-kitty/spec-kitty-charter"
                    connection = "scm:git:https://github.com/open-kitty/spec-kitty-charter.git"
                    developerConnection = "scm:git:https://github.com/open-kitty/spec-kitty-charter.git"
                    tag = "contract-charter-v${publishedVersion.get()}"
                }
            }
        }
    }
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/open-kitty/spec-kitty-charter")
            credentials(PasswordCredentials::class)
        }
    }
}
tasks.withType<GenerateModuleMetadata>().configureEach { enabled = false }

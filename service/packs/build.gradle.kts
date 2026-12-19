// The pack vertical slice: domain, application, infra.storage, infra.api under ai.speckitty.charter.packs.
// WP05 activated the infra.storage dependencies; WP06 activated the infra.api ones.
plugins {
    id("charter.spring-conventions")
    id("charter.hand-written")
    // The weekly mutation floor (#239). Packs cannot use charter.domain-conventions, which refuses external
    // dependencies, so it applies the mutation conventions itself; the PIT scope and its floors are below.
    id("charter.mutation-conventions")
    // The example packs every pack-reading test reads (ADR-0070): a test-fixtures source set :deployable consumes.
    `java-test-fixtures`
}

dependencies {
    // The test fixtures (ADR-0070) resolve versions through the same BOM as main and test.
    testFixturesImplementation(platform(catalog.lib("spring-boot-bom")))
    // GoldenSubjects reads each plant's expected.json: the golden subjects :packs and :pack-validation share (#554).
    testFixturesImplementation(catalog.lib("jackson-databind"))
    api(project(":kernel"))
    // The profiles slice's domain: the pack store binds the agent-profile kind (ADR-0037, amendment of 2026-10-27).
    api(project(":profiles"))
    // packs.infra.storage binds the routing catalog (ADR-0080; ADR-0037, amendment of 2026-11-18).
    api(project(":routing"))
    // The missions slice's domain: the pack store binds the mission-type kind (ADR-0044).
    api(project(":missions"))

    // infra.storage: YAML codec and pack-file schema validation (confined to this module, ADR-0017).
    implementation(catalog.lib("snakeyaml-engine"))
    // networknt json-schema-validator validates pack files against contracts/packs/schemas (ADR-0017).
    // The Spring Boot BOM is used here only to pin Jackson 3 and slf4j to the versions the service runs;
    // networknt's own Jackson (3.2.x) and slf4j pins are excluded so the service classpath does not move.
    implementation(platform(catalog.lib("spring-boot-bom")))
    implementation(catalog.lib("json-schema-validator")) {
        exclude(group = "tools.jackson.core")
        exclude(group = "tools.jackson.dataformat", module = "jackson-dataformat-yaml")
        exclude(group = "org.slf4j", module = "slf4j-api")
    }
    // re2j runs the patterns a pack writes into a config_schema in linear time (no backtracking).
    implementation(catalog.lib("re2j"))
    implementation(catalog.lib("jackson-databind"))
    // infra.archive: the tar and zip readers of the bounded pack archive extractor (IC-03, DIRECTIVE_051). Only the
    // JDK-backed STORED and DEFLATED paths run; the optional codecs are not on the classpath.
    implementation(catalog.lib("commons-compress"))
    implementation(catalog.lib("slf4j-api"))

    // infra.api: the inbound REST adapter implements the generated contract interfaces.
    api(project(":charter-api"))
    // The service-wide transport: problem rendering, refusal mapping and the JSON body guard.
    implementation(project(":web-transport"))
    implementation(catalog.lib("spring-boot-starter-webmvc"))

    testImplementation(catalog.lib("spring-boot-starter-test"))
    // NetworkCodeBoundaryTest: the inner rings name no java.net type but URI (WP08; the version deployable pins).
    testImplementation(catalog.lib("archunit"))
    // OwnerOnlyTest: a file system without POSIX views, to run the ACL path of the owner-only helper on Linux (#510).
    testImplementation(catalog.lib("jimfs"))
    // pack-validation's ADR-0036 oracle (MeaningComparator) and the round trip's observation, which the per-kind codec
    // tests here compare with (ADR-0075 decision 8, as amended 2026-11-15). Test scope only: main code depends the other
    // way, pack-validation on packs.
    testImplementation(project(":pack-validation"))
}

// The contract versions the service reports (ContractVersion): the info.version of contracts/charter/openapi.yaml, and
// the released packs contract this commit bundles (PacksContractRelease: the top heading of contracts/packs/CHANGELOG.md,
// or, while it is a -SNAPSHOT, the newest merged release whose files are unchanged), so a released service names the
// packs release its release notes name. Both are written as a resource so the service parses neither at run time.
val contractVersion = tasks.register("contractVersionResource") {
    description = "Writes the charter contract's info.version and the bundled packs contract into contract-version.properties."
    val spec = rootProject.layout.projectDirectory.file("contracts/charter/openapi.yaml")
    val out = layout.buildDirectory.dir("generated/contract-version")
    val bundledPacks = bundledPacksContract()
    val packSchemas = rootProject.layout.projectDirectory.dir("contracts/packs/schemas")
    inputs.file(spec).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("contract")
    inputs.dir(packSchemas).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("packSchemas")
    inputs.property("packsContract", bundledPacks)
    outputs.dir(out).withPropertyName("resources")
    doLast {
        val version = Regex("""(?m)^info:\n(?:[ ]+.*\n)*?[ ]{2}version:[ ]*(\S+)""")
            .find(spec.asFile.readText())
            ?.groupValues?.get(1)
            ?: throw GradleException("contracts/charter/openapi.yaml has no info.version")
        val file = out.get().file("ai/speckitty/charter/packs/infra/api/contract-version.properties").asFile
        file.parentFile.mkdirs()
        // The schema_version each pack schema pins: a const, or a pattern that admits exactly one literal (^1\.0$).
        // A schema with no schema_version, or one that admits several (charter.yaml's semantic version), is left out.
        val literal = Regex("""\^((?:[A-Za-z0-9_-]|\\\.)+)\$""")
        val schemas = packSchemas.asFile.listFiles { f -> f.name.endsWith(".schema.json") }.orEmpty()
            .sortedBy { it.name }
            .mapNotNull { f ->
                @Suppress("UNCHECKED_CAST")
                val root = groovy.json.JsonSlurper().parse(f) as Map<String, Any?>
                val properties = root["properties"] as? Map<String, Any?>
                val declared = properties?.get("schema_version") as? Map<String, Any?> ?: return@mapNotNull null
                val pinned = declared["const"]?.toString()
                    ?: (declared["pattern"] as? String)
                        ?.let { literal.matchEntire(it)?.groupValues?.get(1)?.replace("\\.", ".") }
                pinned?.let { "schema.${f.name.removeSuffix(".schema.json")}=$it" }
            }
        file.writeText((listOf("version=$version", "packs=${bundledPacks.get()}") + schemas).joinToString("\n", postfix = "\n"))
    }
}
sourceSets.main { resources.srcDir(contractVersion) }

// The service's own version (ServiceVersion): the root project's `version`, from gradle.properties, written as a
// resource. It is independent of the contract version above. The value is read at configuration time, so the task
// holds no Project at execution and is configuration-cache safe.
val serviceVersion = tasks.register("serviceVersionResource") {
    description = "Writes the root project's version into service-version.properties."
    val value = rootProject.version.toString()
    val out = layout.buildDirectory.dir("generated/service-version")
    inputs.property("version", value)
    outputs.dir(out).withPropertyName("resources")
    doLast {
        val file = out.get().file("ai/speckitty/charter/packs/infra/api/service-version.properties").asFile
        file.parentFile.mkdirs()
        file.writeText("version=$value\n")
    }
}
sourceSets.main { resources.srcDir(serviceVersion) }

// ServiceVersionTest checks the written version against the root project's own, which can equal the contract version
// (both are 0.1.0-SNAPSHOT today), so the test cannot tell the two sources apart by their values alone.
tasks.named<Test>("test") {
    val projectVersion = rootProject.version.toString()
    inputs.property("projectVersion", projectVersion)
    systemProperty("charter.projectVersion", projectVersion)
    // ContractVersionTest checks the written packs contract against the one the build resolved (PacksContractRelease,
    // whose rule build-logic's PacksContractReleaseTest holds).
    val packsContract = bundledPacksContract()
    inputs.property("packsContract", packsContract)
    systemProperty("charter.packsContract", packsContract.get())
}

// The pack schemas and the file-kind table are bundled as main resources under packs/, so that
// classpath:packs/schemas/<kind>.schema.json and classpath:packs/file-kinds.yaml resolve offline. The copy
// is a declared input of processResources, so a schema change re-runs the tests.
val packContracts = rootProject.layout.projectDirectory.dir("contracts/packs")
tasks.processResources {
    from(packContracts) {
        include("schemas/*.schema.json", "file-kinds.yaml")
        into("packs")
    }
}

val testSourceSet = sourceSets.test.get()

// The real-git tests of the git source (WP18, T093, T152): bare repositories served over https by `git http-backend`
// behind a test HTTPS server, fetched with the host git, which must be 2.43.0 or later (C-008, NFR-011). They carry the
// `git-host` tag, which `test`, `check` and PIT leave out (unitTestExcludedTags, below). Locally, with an older git or none,
// they are skipped and reported as skipped; the `git-source` job of .github/workflows/service.yml runs this task with
// -PrequireGitHost=true, so there a git that is too old fails them instead of skipping them.
val requireGitHost = providers.gradleProperty("requireGitHost").orElse("false")
tasks.register<Test>("gitHostTest") {
    group = "verification"
    description = "The real-git tests of the git source (tag git-host); need git 2.43.0 or later; not part of check (WP18)."
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform { includeTags("git-host") }
    systemProperty("charter.requireGitHost", requireGitHost.get())
    inputs.property("requireGitHost", requireGitHost)
    // The tests start a server and run git: never cached as a pass for another host.
    doNotTrackState("a result measured with another git says nothing about this one (WP18)")
    testLogging { showStandardStreams = true }
}

// The CPU-time budgets (#316): tests tagged `timing` hold a piece of work to a CPU-time budget, which only means
// something on a quiet machine. Under verifyAll every module's tests run at once, and that load pushed the generated-tree
// checks, then in PackFileSetExactnessTest, past their budget (13.1 s of a 10 s budget on a merge-queue runner) although
// nothing in them had changed. So they are not part of `test` or `check`: this task runs them in one test JVM, and the
// nightly CI workflow runs the packs and activations budgets with --no-parallel. The correctness of the same work stays
// in `test` (PackFileSetExactnessTest). Run it in an invocation of its own, as the only task named:
//
//   ./gradlew :packs:timingBudgets
tasks.register<Test>("timingBudgets") {
    group = "verification"
    description = "The CPU-time budgets (tests tagged timing), run alone; not part of check (#316)."
    testClassesDirs = testSourceSet.output.classesDirs
    classpath = testSourceSet.runtimeClasspath
    useJUnitPlatform { includeTags("timing") }
    // Only the classes tagged timing reach a fork: one JVM per tagged class, not per test class (TimingBudgets.kt).
    onlyTimingClasses(file("src/test/java"))
    maxParallelForks = 1
    // Each budget measures in a fresh JVM: a timing class that ran earlier in the same JVM leaves heap and JIT state
    // that costs the next one's measured thread about 10% (ResolverCostBoundTest before PackFileSetBudgetTest).
    setForkEvery(1)
    // Never beside this module's other test tasks, when they are named in the same invocation.
    mustRunAfter(tasks.test)
    doNotTrackState("a budget measured on another run says nothing about this one (#316)")
    // The generated trees plant symbolic links. A budget that skips is never meaningful, so a file system without them
    // fails here, whatever -PrequireSymlinks says.
    systemProperty("charter.requireSymlinks", "true")
    // The budget tests that report a measured time (PackFileSetBudgetTest, ResolverCostBoundTest) print it, so the margin
    // shows in every run.
    testLogging { showStandardStreams = true }
}

// Gates what the report-only run above cannot: every tagged budget class left a result. The nightly runs it after
// timingBudgets, outside that step's continue-on-error (#644 landing).
registerVerifyTimingBudgetsRan(file("src/test/java"))

// What the unit tests need from the repository, shared by `test` and `pitest` (below), which runs the same tests in its
// own JVMs: the tags they leave out, the system properties they read and the repository files they read, declared as
// inputs so a cached result never outlives them.
val repositoryDir = rootProject.layout.projectDirectory
// `git-host` (WP18's real-git tests) needs the host git binary and runs in its own CI job, so neither `test` nor `check`
// runs it. `stress` (the 100-run concurrency tests of WP12, WP14 and WP19) still runs in `test` and `check`, and only PIT
// leaves it out (pitest, below): a mutant would multiply its cost by the mutant count.
val unitTestExcludedTags = listOf("timing", "git-host")
// The link tests skip where the file system cannot make a symbolic link; -PrequireSymlinks=true, which CI passes
// (service.yml), makes them fail there instead, so a runner without links cannot stay green by skipping (#286).
val requireSymlinks = providers.gradleProperty("requireSymlinks").orElse("false")
val unitTestSystemProperties = mapOf(
    // PackSchemasTest checks that every schema file in the repository is bundled and listed in file-kinds.yaml;
    // PlantedFilesTest reads the repository's conformance files. Both find the repository by this property.
    "charter.repositoryRoot" to repositoryDir.asFile.absolutePath,
    // VocabularyEqualityTest checks that every load-path wire code is in the contract's code enums.
    "charter.contractSchemas" to repositoryDir.dir("contracts/charter/schemas").asFile.absolutePath,
    // ActivationConfigSchemaParityTest validates the ActivationConfig corpus against the canonical JSON Schema and its
    // OpenAPI mirror (#125).
    "charter.offering" to repositoryDir.dir("contracts/offering").asFile.absolutePath,
    "charter.requireSymlinks" to requireSymlinks.get(),
)
fun Task.readsTheUnitTestInputs() {
    mapOf(
        "packSchemaFiles" to "contracts/packs/schemas",
        // ClassifierConformanceTest runs the packs contract's classifier conformance cases (#559).
        "packsConformance" to "contracts/packs/conformance",
        // PlantedFilesTest and DivergenceRegisterTest read the register in both forms.
        "conformanceDocs" to "docs/conformance",
        "contractSchemas" to "contracts/charter/schemas",
        "offering" to "contracts/offering",
    ).forEach { (name, dir) ->
        inputs.dir(repositoryDir.dir(dir)).withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName(name)
    }
    // ProjectCharterYamlSchemaTest validates a canonical example charter.yaml against the charter schema (#131), not
    // this repository's core-written .kittify/charter/charter.yaml (DM-01M7CEZ19K8QRA3KX68KRWX22G).
    inputs.file(layout.projectDirectory.file("src/test/resources/project-charter/charter.yaml"))
        .withPathSensitivity(PathSensitivity.RELATIVE)
        .withPropertyName("projectCharterYaml")
    // EndpointTableAdrTest parses the endpoint table of ADR-0077 decision 5 (FR-012's independent oracle).
    inputs.file(repositoryDir.file("docs/adr/0077-kind-taxonomy-and-step-authority.md"))
        .withPathSensitivity(PathSensitivity.RELATIVE).withPropertyName("endpointTableAdr")
    inputs.property("requireSymlinks", requireSymlinks)
    // SymbolicLinksTest fails a GitHub Actions run without -PrequireSymlinks=true; GITHUB_ACTIONS is an input, so a
    // cached result from a run without it never stands in for one with it.
    inputs.property("githubActions", providers.environmentVariable("GITHUB_ACTIONS").orElse(""))
}

tasks.test {
    useJUnitPlatform { excludeTags(*unitTestExcludedTags.toTypedArray()) }
    systemProperties(unitTestSystemProperties)
    readsTheUnitTestInputs()
    // The golden snapshot of every pack-judging surface (#554, IC-01): SurfaceGoldenTest and CompositionGoldenTest
    // compare with src/test/resources/golden/, and `-Dgolden.update=true` makes them rewrite those files instead, the
    // only way they are written. The switch is an input, so a cached comparison never stands in for a rewrite.
    val goldenUpdate = providers.systemProperty("golden.update").orElse("false")
    inputs.property("goldenUpdate", goldenUpdate)
    systemProperty("golden.update", goldenUpdate.get())
    systemProperty("charter.goldenDir", layout.projectDirectory.dir("src/test/resources/golden").asFile.absolutePath)
}

// The weekly mutation floor (#239; operator rulings of 2026-11-05). PIT mutates domain, application, infra.storage
// (infra.storage.config included), infra.fetch, and since WP13 infra.archive (the archive extractor, which carries the upload's
// safety rules; floor group infra.archive), but never the Spring wiring (application.config, infra.fetch.config) nor the
// inbound REST adapter (infra.api), and runs only the unit tests of those packages: the Spring-wired tests
// (*WiredTest, the only @SpringBootTest among them) and the tagged suites that `test` leaves out (
// timing, git-host, and stress for PIT alone) stay out of PIT too. pit-targets.init.gradle narrows this scope further for a run of
// one work package's classes.
val packsPackage = "ai.speckitty.charter.packs"
val mutatedPackages =
    listOf("domain", "application", "infra.storage", "infra.fetch", "infra.archive")
        .map { "$packsPackage.$it.*" }
        .toSet()
pitest {
    targetClasses = mutatedPackages
    excludedClasses = setOf(
        "$packsPackage.application.config.*",
        "$packsPackage.infra.fetch.config.*",
        "$packsPackage.infra.api.*",
    )
    targetTests = mutatedPackages
    excludedTestClasses = setOf("*WiredTest")
    // charter.mutation-conventions gives PIT's minion the tags `test` leaves out and its system properties (#461);
    // the inputs are declared below. PIT alone also leaves out `stress`: the 100-run concurrency tests run in `test`
    // but are too slow to repeat per mutant.
    excludedGroups = setOf("stress")
}
tasks.named("pitest") { readsTheUnitTestInputs() }

// Three floor groups, as the operator ruled them on 2026-11-05 (C-001): each at or below floor5(score - 3) of its first
// measured run. domain+application (92.7 %) and infra.storage (90.7 %) take 85; infra.fetch (77.3 %) takes 70. WP13 adds
// infra.archive on the same rule: 87.5 % (239 of 273) on its first narrowed run takes 80. infra.api is not mutated (it is
// excluded above and left out of mutatedPackages), so it has no floor.
mutationFloors {
    // The storage rules (#554, S3) are pure kernel rulesets over the one read, held to the core rules' floor: they count
    // with domain+application, not with the storage adapters (squad-shaping Q6, ADR-0062 amendment of 2026-11-17).
    // Measured on #554's head: domain+application 3846 of 4240 (90.7 %, margin 242), infra.storage without the rules
    // 3134 of 3439 (91.1 %, margin 210); floor5(score - 3) keeps both at 85.
    group("domain+application") {
        packages.addAll("$packsPackage.domain", "$packsPackage.application", "$packsPackage.infra.storage.rules")
        excludes.add("$packsPackage.application.config")
        floor = 85
        // Too big for one runner's 110 minutes (#644): the mutation run takes it in parts, one shard each, and the
        // summary scores the group once on the merged parts. A whole-module run still scores it whole. packs.domain
        // alone took 107 of its 110 minutes on 2026-11-30 (46342756448, #686), so it runs in three parts: the
        // sub-package rules (about 30 % of its test runs), its top-level classes A to O (about 29 %), and the rest of
        // the package (about 41 %: classes P to Z, any other name, and every other sub-package, new ones included). A
        // class belongs to the part with the most specific entry that holds it (MutationFloors.Group).
        part("domain", "$packsPackage.domain")
        part("domain.a-o", "$packsPackage.domain.[A-O]*")
        part("domain.rules", "$packsPackage.domain.rules")
        part("application", "$packsPackage.application")
        part("storage.rules", "$packsPackage.infra.storage.rules")
    }
    group("infra.storage") {
        packages.add("$packsPackage.infra.storage")
        excludes.add("$packsPackage.infra.storage.rules")
        floor = 85
        // #657: one flat package of about 140 classes, which took 106 of its shard's 110 minutes on 2026-12-14
        // (49201080161; 4133 mutants, from 2092 when first measured). It runs in two parts, by class name: its
        // top-level classes A to M (about 46 % of its code lines), and the rest (classes N to Z, any other name, and
        // the sub-packages config and markdown). The summary scores the group once on the merged parts.
        part("storage", "$packsPackage.infra.storage")
        part("storage.a-m", "$packsPackage.infra.storage.[A-M]*")
    }
    group("infra.archive") {
        packages.add("$packsPackage.infra.archive")
        floor = 80
    }
    group("infra.fetch") {
        packages.add("$packsPackage.infra.fetch")
        excludes.add("$packsPackage.infra.fetch.config")
        floor = 70
    }
}

import java.io.File
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test

/** The weekly mutation floor (#239): lenient reading of PIT's mutations.xml, scoring per group, and the verdict. */
class MutationFloorsTest {

    private val kernel = MutationFloors.Group("kernel", listOf("ai.speckitty.charter.kernel"), emptyList(), 65)

    private val packs = listOf(
        MutationFloors.Group(
            "domain+application",
            listOf("ai.speckitty.charter.packs.application", "ai.speckitty.charter.packs.domain"),
            listOf("ai.speckitty.charter.packs.application.config"),
            85,
        ),
        MutationFloors.Group("infra.storage", listOf("ai.speckitty.charter.packs.infra.storage"), emptyList(), 85),
        MutationFloors.Group(
            "infra.fetch",
            listOf("ai.speckitty.charter.packs.infra.fetch"),
            listOf("ai.speckitty.charter.packs.infra.fetch.config"),
            70,
        ),
    )

    @Test
    fun aShardMutatesAndScoresOnlyItsGroupsInTheModulesOrder() {
        val shard = MutationFloors.shard(":packs", " infra.fetch , domain+application", packs)

        assertThat(shard.groups.map { it.name }).containsExactly("domain+application", "infra.fetch")
        assertThat(shard.name).isEqualTo("domain-application_infra.fetch")
        assertThat(shard.targetClasses).containsExactlyInAnyOrder(
            "ai.speckitty.charter.packs.application.*",
            "ai.speckitty.charter.packs.domain.*",
            "ai.speckitty.charter.packs.infra.fetch.*",
        )
        assertThat(shard.excludedClasses).containsExactlyInAnyOrder(
            "ai.speckitty.charter.packs.application.config.*",
            "ai.speckitty.charter.packs.infra.fetch.config.*",
        )
        // A package PIT mutates that no floor group holds would be dropped by every shard: refused, never silent.
        assertThat(MutationFloors.unheldTargets(shard.targetClasses, packs)).isEmpty()
        // A broad pattern is not held by a group that covers only part of it.
        assertThat(MutationFloors.unheldTargets(setOf("ai.speckitty.charter.packs.infra.*"), listOf(packs[1]))).isNotEmpty()
        val mutated = shard.targetClasses + "ai.speckitty.charter.packs.infra.archive.*"
        assertThatThrownBy { MutationFloors.requireTargetsHeld(":packs", mutated, packs) }
            .hasMessageContaining(":packs: PIT mutates ai.speckitty.charter.packs.infra.archive.*, which no floor group holds")
    }

    @Test
    fun aMisspeltOrEmptyShardFailsInsteadOfWideningOrNarrowing() {
        assertThatThrownBy { MutationFloors.shard(":packs", "infra.storage,infra.fecth", packs) }
            .hasMessageContaining(":packs: -PmutationGroups names infra.fecth, which are not among its floor groups")
        assertThatThrownBy { MutationFloors.shard(":packs", " , ", packs) }
            .hasMessageContaining(":packs: -PmutationGroups names no floor group")
    }

    @Test
    fun aRawLessThanInADescriptionDoesNotStopTheReading() {
        val parsed = MutationFloors.parse(report(killed = 2, survived = 1, noCoverage = 1))
        val mutants = parsed.mutants

        assertThat(parsed.unreadable).isZero()
        assertThat(mutants).hasSize(4)
        assertThat(mutants.map { it.status }).containsExactly("KILLED", "KILLED", "SURVIVED", "NO_COVERAGE")
        assertThat(mutants).allSatisfy { assertThat(it.mutatedClass).isEqualTo("ai.speckitty.charter.kernel.domain.A") }
    }

    @Test
    fun everyPitStatusIsCountedAsPitCountsIt() {
        val xml = mutations(*PIT_STATUSES.keys.map { mutation("ai.speckitty.charter.kernel.domain.A", it) }.toTypedArray())

        val result = MutationFloors.score(MutationFloors.parse(xml).mutants, listOf(kernel)).single()

        assertThat(MutationFloors.DETECTED).isEqualTo(PIT_STATUSES.filterValues { it }.keys)
        assertThat(result.mutants).isEqualTo(10)
        assertThat(result.detected).isEqualTo(6)
        assertThat(result.survived).isEqualTo(1)
        assertThat(result.noCoverage).isEqualTo(1)
        for ((status, detected) in PIT_STATUSES) {
            val one = MutationFloors.score(
                MutationFloors.parse(mutations(mutation("ai.speckitty.charter.kernel.domain.A", status))).mutants,
                listOf(kernel),
            ).single()
            assertThat(one.detected).describedAs(status).isEqualTo(if (detected) 1 else 0)
        }
    }

    @Test
    fun theScoreCountsEveryDetectedStatusOverAllMutantsAndTheStrengthOverTheCoveredOnes() {
        val xml = mutations(
            mutation("ai.speckitty.charter.kernel.domain.A", "KILLED"),
            mutation("ai.speckitty.charter.kernel.domain.A", "TIMED_OUT"),
            mutation("ai.speckitty.charter.kernel.domain.A", "MEMORY_ERROR"),
            mutation("ai.speckitty.charter.kernel.domain.A", "RUN_ERROR"),
            mutation("ai.speckitty.charter.kernel.domain.A", "SURVIVED"),
            mutation("ai.speckitty.charter.kernel.domain.A", "SURVIVED"),
            mutation("ai.speckitty.charter.kernel.domain.A", "NO_COVERAGE"),
            mutation("ai.speckitty.charter.kernel.domain.A", "NO_COVERAGE"),
        )

        val result = MutationFloors.score(MutationFloors.parse(xml).mutants, listOf(kernel)).single()

        assertThat(result.mutants).isEqualTo(8)
        assertThat(result.detected).isEqualTo(4)
        assertThat(result.survived).isEqualTo(2)
        assertThat(result.noCoverage).isEqualTo(2)
        assertThat(result.score).isEqualTo(50.0)
        assertThat(result.strength).isEqualTo(4 * 100.0 / 6)
    }

    @Test
    fun aGroupBelowItsFloorFailsNamingTheModuleTheGroupTheScoreAndTheFloor() {
        // 64 of 100 detected: 64.0 % against a floor of 65 %.
        val result = scoreKernel(killed = 64, survived = 30, noCoverage = 6)

        assertThat(result.passes).isFalse()
        assertThat(MutationFloors.failures(":kernel", listOf(result))).containsExactly(
            ":kernel kernel: mutation score 64.0 % is below its floor 65 % (#239, ADR-0062)",
        )
        // A mutant outside every group fails the check too, whatever the module's PIT targets say.
        val stray = mutations(mutation("ai.speckitty.charter.other.C\$D", "KILLED"))
        assertThat(MutationFloors.evaluate(":kernel", "r", stray, listOf(kernel)).failures)
            .anyMatch { it.contains(":kernel: PIT mutated ai.speckitty.charter.other.C, which no floor group holds") }
    }

    @Test
    fun aScoreJustUnderTheFloorFailsThoughPitWouldRoundItUp() {
        // 129 of 200 is 64.5 %, which PIT's integer percentage rounds to 65.
        val result = scoreKernel(killed = 129, survived = 71, noCoverage = 0)

        assertThat(result.failure(":kernel")).isEqualTo(
            ":kernel kernel: mutation score 64.5 % is below its floor 65 % (#239, ADR-0062)",
        )
    }

    @Test
    fun aGroupExactlyAtItsFloorPasses() {
        val result = scoreKernel(killed = 13, survived = 5, noCoverage = 2)

        assertThat(result.score).isEqualTo(65.0)
        assertThat(result.passes).isTrue()
        assertThat(result.failure(":kernel")).isNull()
    }

    @Test
    fun aGroupOverItsFloorPasses() {
        val result = scoreKernel(killed = 9, survived = 1, noCoverage = 0)

        assertThat(result.passes).isTrue()
        assertThat(MutationFloors.failures(":kernel", listOf(result))).isEmpty()
    }

    @Test
    fun groupsTakeTheirPackagesAndSubPackagesButNotTheExcludedOnesNorLookAlikes() {
        val packs = MutationFloors.Group(
            "domain+application",
            listOf("ai.speckitty.charter.packs.domain", "ai.speckitty.charter.packs.application"),
            listOf("ai.speckitty.charter.packs.application.config"),
            70,
        )
        val storage = MutationFloors.Group("infra.storage", listOf("ai.speckitty.charter.packs.infra.storage"), emptyList(), 50)
        val xml = mutations(
            mutation("ai.speckitty.charter.packs.domain.Pack", "KILLED"),
            mutation("ai.speckitty.charter.packs.domain.model.Pack\$Entry", "SURVIVED"),
            mutation("ai.speckitty.charter.packs.application.Load", "KILLED"),
            mutation("ai.speckitty.charter.packs.application.config.Wiring", "SURVIVED"),
            mutation("ai.speckitty.charter.packs.domainextra.Other", "SURVIVED"),
            mutation("ai.speckitty.charter.packs.infra.storage.FileStore", "NO_COVERAGE"),
            mutation("ai.speckitty.charter.packs.infra.web.Controller", "SURVIVED"),
        )

        val (domainApplication, infraStorage) = MutationFloors.score(MutationFloors.parse(xml).mutants, listOf(packs, storage))

        assertThat(domainApplication.mutants).isEqualTo(3)
        assertThat(domainApplication.detected).isEqualTo(2)
        assertThat(domainApplication.topClasses)
            .containsExactly(MutationFloors.ClassGaps("ai.speckitty.charter.packs.domain.model.Pack", 1, 0))
        assertThat(infraStorage.mutants).isEqualTo(1)
        assertThat(infraStorage.noCoverage).isEqualTo(1)
        assertThat(infraStorage.failure(":packs")).isEqualTo(
            ":packs infra.storage: mutation score 0.0 % is below its floor 50 % (#239, ADR-0062)",
        )
    }

    @Test
    fun theTopClassesAreTheFiveWithTheMostSurvivingAndUncoveredMutants() {
        val xml = mutations(
            *(1..7).flatMap { n ->
                List(n) { mutation("ai.speckitty.charter.kernel.domain.C$n", if (it % 2 == 0) "SURVIVED" else "NO_COVERAGE") }
            }.toTypedArray(),
            mutation("ai.speckitty.charter.kernel.domain.C9", "KILLED"),
        )

        val top = MutationFloors.score(MutationFloors.parse(xml).mutants, listOf(kernel)).single().topClasses

        assertThat(top.map { it.className.substringAfterLast('.') }).containsExactly("C7", "C6", "C5", "C4", "C3")
        assertThat(top.first()).isEqualTo(MutationFloors.ClassGaps("ai.speckitty.charter.kernel.domain.C7", 4, 3))
    }

    @Test
    fun anEmptyReportHasNoMutantsAndFailsRatherThanPassingSilently() {
        val mutants = MutationFloors.parse(EMPTY_REPORT).mutants
        val result = MutationFloors.score(mutants, listOf(kernel)).single()

        assertThat(mutants).isEmpty()
        assertThat(MutationFloors.parse("")).isEqualTo(MutationFloors.Report(emptyList(), 0))
        assertThat(result.mutants).isZero()
        assertThat(result.score).isZero()
        assertThat(result.strength).isZero()
        assertThat(result.passes).isFalse()
        assertThat(result.failure(":kernel"))
            .startsWith(":kernel kernel: no mutant lies in its packages")
            .endsWith("(#239, ADR-0062)")
    }

    @Test
    fun theSummaryHoldsOneEntryPerGroupWithItsFigures() {
        val result = scoreKernel(killed = 2, survived = 1, noCoverage = 1)

        // The module has 7 mutants, the group 4 of them: the top-level count and the group's are told apart.
        val json = MutationFloors.toJson(":kernel", 7, listOf(result))

        assertThat(json).contains("\n  \"mutants\": 7,\n  \"groups\": [\n", "\n      \"mutants\": 4,\n")
        assertThat(json).doesNotContain("\"mutants\": 4,\n  \"groups\"", "      \"mutants\": 7")
        assertThat(json).contains(
            "\"project\": \":kernel\"",
            "\"group\": \"kernel\"",
            "\"detected\": 2",
            "\"survived\": 1",
            "\"noCoverage\": 1",
            "\"score\": 50.0",
            "\"strength\": 66.6",
            "\"floor\": 65",
            "\"passed\": false",
            "{\"class\": \"ai.speckitty.charter.kernel.domain.A\", \"survived\": 1, \"noCoverage\": 1}",
        )
        assertThat(MutationFloors.toJson(":x\"y", 0, emptyList())).contains("\"project\": \":x\\\"y\"", "\"groups\": []")
    }

    @Test
    fun theMarginIsTheDetectedMutantsAGroupCanLoseAndStillPassAndItsPointsOverTheFloor() {
        // 70 of 100 against 65 %: 65 must be detected, so 5 can be lost; 70.0 - 65 = +5.0 points.
        val over = scoreKernel(killed = 70, survived = 30, noCoverage = 0)
        assertThat(over.marginMutants).isEqualTo(5)
        assertThat(over.marginPoints).isEqualTo("5.0")

        // 13 of 20 is exactly 65 %: one lost mutant fails it.
        val at = scoreKernel(killed = 13, survived = 5, noCoverage = 2)
        assertThat(at.marginMutants).isZero()
        assertThat(at.marginPoints).isEqualTo("0.0")

        // 5 of 7 against 65 %: 4.55 must be detected, so 5 must, and none can be lost; 71.4 - 65 = 6.4 points.
        val rounded = scoreKernel(killed = 5, survived = 2, noCoverage = 0)
        assertThat(rounded.marginMutants).isZero()
        assertThat(rounded.marginPoints).isEqualTo("6.4")

        // Below the floor the margin is negative: the mutants it must gain, and the points it lacks, truncated as the
        // score is (64.95 % reads 64.9 %, so -0.1 points, never -0.0).
        val under = scoreKernel(killed = 1299, survived = 701, noCoverage = 0)
        assertThat(under.marginMutants).isEqualTo(-1)
        assertThat(under.marginPoints).isEqualTo("-0.1")
        assertThat(scoreKernel(killed = 64, survived = 36, noCoverage = 0).marginPoints).isEqualTo("-1.0")
    }

    @Test
    fun timedOutMutantsAreCountedApartThoughTheyCountAsDetected() {
        val xml = mutations(
            mutation("ai.speckitty.charter.kernel.domain.A", "KILLED"),
            mutation("ai.speckitty.charter.kernel.domain.A", "TIMED_OUT"),
            mutation("ai.speckitty.charter.kernel.domain.A", "TIMED_OUT"),
            mutation("ai.speckitty.charter.kernel.domain.A", "SURVIVED"),
        )

        val result = MutationFloors.score(MutationFloors.parse(xml).mutants, listOf(kernel)).single()

        assertThat(result.timedOut).isEqualTo(2)
        assertThat(result.detected).isEqualTo(3)
        assertThat(MutationFloors.toJson(":kernel", 4, listOf(result))).contains(
            "\"timedOut\": 2,\n",
            "\"marginMutants\": 0,\n",
            "\"marginPoints\": 10.0,\n",
        )
    }

    @Test
    fun aFailingScoreIsTruncatedNeverRoundedUpToItsFloor() {
        // 1299 of 2000 is 64.95 %: rounded to one decimal it would read 65.0 %, its floor.
        val result = scoreKernel(killed = 1299, survived = 701, noCoverage = 0)

        assertThat(result.failure(":kernel")).isEqualTo(
            ":kernel kernel: mutation score 64.9 % is below its floor 65 % (#239, ADR-0062)",
        )
        assertThat(MutationFloors.percent(2, 3)).isEqualTo("66.6")
        assertThat(MutationFloors.percent(13, 20)).isEqualTo("65.0")
        assertThat(MutationFloors.percent(1, 0)).isEqualTo("0.0")
    }

    @Test
    fun aMutationWithoutStatusOrClassIsCountedAndRefusesTheReport() {
        val xml = mutations(
            mutation("ai.speckitty.charter.kernel.domain.A", "KILLED"),
            mutation("ai.speckitty.charter.kernel.domain.A", "KILLED").replace(" status='KILLED'", ""),
            mutation("ai.speckitty.charter.kernel.domain.A", "SURVIVED").replace("<mutatedClass>", "<mutatedKlass>"),
        )

        assertThat(MutationFloors.parse(xml).unreadable).isEqualTo(2)
        val outcome = MutationFloors.evaluate(":kernel", "build/reports/pitest/mutations.xml", xml, listOf(kernel))
        assertThat(outcome.summary).isNull()
        assertThat(outcome.failures).containsExactly(
            ":kernel: 2 <mutation> element(s) in build/reports/pitest/mutations.xml lack a status or a mutatedClass," +
                " so the report cannot be scored (#239, ADR-0062)",
        )
    }

    @Test
    fun aMissingReportFailsWithoutASummary() {
        val outcome = MutationFloors.evaluate(":kernel", "build/reports/pitest/mutations.xml", null, listOf(kernel))

        assertThat(outcome.summary).isNull()
        assertThat(outcome.lines).isEmpty()
        assertThat(outcome.failures).containsExactly(
            ":kernel: there is no PIT report at build/reports/pitest/mutations.xml, so no floor can be checked",
        )
    }

    @Test
    fun aModuleWithoutGroupsFails() {
        val outcome = MutationFloors.evaluate(":kernel", "mutations.xml", EMPTY_REPORT, emptyList())

        assertThat(outcome.summary).isNull()
        assertThat(outcome.failures).containsExactly(
            ":kernel applies charter.mutation-conventions but declares no mutationFloors group",
        )
    }

    @Test
    fun aScoredReportGivesTheLinesTheSummaryAndTheFailures() {
        val outcome = MutationFloors.evaluate(
            ":kernel",
            "mutations.xml",
            report(killed = 2, survived = 1, noCoverage = 1),
            listOf(kernel),
        )

        assertThat(outcome.lines).containsExactly(":kernel kernel: 4 mutants, score 50.0 %, strength 66.6 %, floor 65 %")
        assertThat(outcome.summary).contains("\"group\": \"kernel\"", "\"passed\": false")
        assertThat(outcome.failures).containsExactly(":kernel kernel: mutation score 50.0 % is below its floor 65 % (#239, ADR-0062)")
    }

    @Test
    fun aGroupMustNameAPackageAndAPercentage() {
        assertThatThrownBy { MutationFloors.Group("g", emptyList(), emptyList(), 50) }
            .hasMessageContaining("names no package")
        assertThatThrownBy { MutationFloors.Group("g", listOf("a"), emptyList(), 101) }
            .hasMessageContaining("not a percentage")
    }

    /**
     * The key contract with `scripts/ci/mutation_summary.py`: this summary, written by [MutationFloors.toJson], is the
     * committed fixture `scripts/ci/fixtures/floors.json` that the Python tests read. A change to the summary's keys or
     * layout fails here until the fixture is rewritten, and then fails the Python tests until the reader follows:
     *
     *     ./gradlew -p build-logic test --tests MutationFloorsTest -PupdateMutationFixture=true
     */
    @Test
    fun theCommittedSummaryFixtureIsWhatToJsonWrites() {
        val packs = MutationFloors.Group(
            "domain+application",
            listOf("ai.speckitty.charter.packs.application", "ai.speckitty.charter.packs.domain"),
            listOf("ai.speckitty.charter.packs.application.config"),
            85,
        )
        val storage = MutationFloors.Group("infra.storage", listOf("ai.speckitty.charter.packs.infra.storage"), emptyList(), 85)
        val xml = mutations(
            *(List(9) { mutation("ai.speckitty.charter.packs.domain.Pack", "KILLED") } +
                mutation("ai.speckitty.charter.packs.domain.Pack", "SURVIVED") +
                List(3) { mutation("ai.speckitty.charter.packs.infra.storage.FileStore", "KILLED") } +
                mutation("ai.speckitty.charter.packs.infra.storage.FileStore\$Entry", "NO_COVERAGE")).toTypedArray(),
        )
        val mutants = MutationFloors.parse(xml).mutants
        val json = MutationFloors.toJson(":packs", mutants.size, MutationFloors.score(mutants, listOf(packs, storage)))

        val fixture = File(checkNotNull(System.getProperty("mutationFloors.fixture")) { "mutationFloors.fixture is not set" })
        if (System.getProperty("mutationFloors.updateFixture") == "true") {
            fixture.parentFile.mkdirs()
            fixture.writeText(json)
        }
        assertThat(fixture).describedAs("rewrite it with -PupdateMutationFixture=true").hasContent(json)
    }

    // #644: a group too big for one runner runs as parts, each on its own shard; the summary scores it once, merged.
    // #686: the partition of service/packs/build.gradle.kts. packs.domain is split by class-name pattern and
    // sub-package; the `domain` part holds the rest of it.
    private val patterned = MutationFloors.Group(
        "domain+application",
        listOf(
            "ai.speckitty.charter.packs.application",
            "ai.speckitty.charter.packs.domain",
            "ai.speckitty.charter.packs.infra.storage.rules",
        ),
        listOf("ai.speckitty.charter.packs.application.config"),
        85,
        partition = mapOf(
            "domain" to listOf("ai.speckitty.charter.packs.domain"),
            "domain.a-o" to listOf("ai.speckitty.charter.packs.domain.[A-O]*"),
            "domain.rules" to listOf("ai.speckitty.charter.packs.domain.rules"),
            "application" to listOf("ai.speckitty.charter.packs.application"),
            "storage.rules" to listOf("ai.speckitty.charter.packs.infra.storage.rules"),
        ),
    )

    /** PIT's glob, as `org.pitest.util.Glob` reads it: `*` any text, `?` one character, everything else literal. */
    private fun pitGlob(glob: String): Regex = Regex(glob.map {
        when (it) {
            '*' -> ".*"
            '?' -> "."
            else -> Regex.escape(it.toString())
        }
    }.joinToString(""))

    // Each shard mutates through PIT's globs and scores through the Kotlin rule: the two must pick the same classes,
    // and every class of the group lies in exactly one part, the one expected.
    @Test
    fun theShardThatMutatesAClassIsThePartThatHoldsIt() {
        val groups = listOf(patterned) + packs.drop(1)
        val shards = patterned.parts.associateWith { MutationFloors.shard(":packs", "domain+application/$it", groups) }
        assertThat(shards.getValue("domain.a-o").name).isEqualTo("domain-application-domain.a-o")
        val domain = "ai.speckitty.charter.packs.domain"
        val owners = mapOf(
            "$domain.Pack" to "domain",
            "$domain.Pack\$Step" to "domain",
            "$domain.PackGraph\$1" to "domain",
            "$domain.Zeta" to "domain",
            "$domain.InForceResolution" to "domain.a-o",
            "$domain.Artifact\$Kind" to "domain.a-o",
            "$domain.Oddity" to "domain.a-o",
            "$domain.Oddity\$1" to "domain.a-o",
            // A name no pattern covers, and a sub-package no part names, fall to the part that holds the package.
            "$domain.lowercase" to "domain",
            "$domain._Under" to "domain",
            "$domain.\$Generated" to "domain",
            "$domain.graph.Edge" to "domain",
            "$domain.walks.Alpha" to "domain",
            // A capitalized sub-package goes with the pattern of its letter, as PIT's glob `domain.M*` takes it.
            "$domain.Model.Inner" to "domain.a-o",
            "$domain.Quirk.Inner" to "domain",
            // A sub-package a part names is that part's, whatever its classes are called.
            "$domain.rules.GraphRules" to "domain.rules",
            "$domain.rules.Oddity" to "domain.rules",
            "$domain.rules.nested.Any" to "domain.rules",
            "ai.speckitty.charter.packs.application.Reader" to "application",
            "ai.speckitty.charter.packs.infra.storage.rules.StorageRules" to "storage.rules",
        )
        fun mutatedBy(cls: String) = shards.filterValues { shard ->
            shard.targetClasses.any { pitGlob(it).matches(cls) } &&
                shard.excludedClasses.none { pitGlob(it).matches(cls) }
        }.keys

        owners.forEach { (cls, owner) ->
            assertThat(mutatedBy(cls)).describedAs(cls).isEqualTo(setOf(owner))
            assertThat(patterned.partsHolding(cls)).describedAs(cls).isEqualTo(setOf(owner))
            assertThat(patterned.contains(cls)).describedAs(cls).isTrue()
            shards.forEach { (partName, shard) ->
                assertThat(shard.groups.single().contains(cls)).describedAs("$cls in $partName")
                    .isEqualTo(partName == owner)
            }
        }
        // The group's excludes stay out of every part, and no shard mutates them.
        val excluded = "ai.speckitty.charter.packs.application.config.Wiring"
        assertThat(mutatedBy(excluded)).isEmpty()
        assertThat(patterned.partsHolding(excluded)).isEmpty()
        assertThat(shards.values.filter { it.groups.single().contains(excluded) }).isEmpty()
    }

    @Test
    fun aPartScoresOnlyTheMutantsItHoldsAndRefusesTheOthers() {
        val rest = patterned.part("domain")
        val xml = mutations(
            mutation("ai.speckitty.charter.packs.domain.Pack", "KILLED"),
            mutation("ai.speckitty.charter.packs.domain.graph.Edge", "SURVIVED"),
        )

        val outcome = MutationFloors.evaluate(":packs", "mutations.xml", xml, listOf(rest))
        assertThat(outcome.failures).isEmpty()
        assertThat(outcome.lines.single()).contains("2 mutants")

        // A mutant another part holds, reaching this shard, is scored by no floor here: refused, never counted twice.
        val stray = mutations(
            mutation("ai.speckitty.charter.packs.domain.Pack", "KILLED"),
            mutation("ai.speckitty.charter.packs.domain.InForceResolution", "KILLED"),
        )
        assertThat(MutationFloors.evaluate(":packs", "mutations.xml", stray, listOf(rest)).failures.single())
            .contains("InForceResolution").contains("part domain.a-o holds it")
    }

    @Test
    fun aPartNamesItsEntriesAndRefusesAnEntryItCannotRead() {
        val empty = MutationFloors.score(emptyList(), listOf(patterned.part("domain.a-o"))).single()
        assertThat(empty.failure(":packs"))
            .contains("no mutant lies in its entries [ai.speckitty.charter.packs.domain.[A-O]*]")

        // A part is built without the whole partition's check; an entry it cannot read fails, never drops silently.
        val part = MutationFloors.Group(
            "g", listOf("p.a"), emptyList(), 80, partition = mapOf("a" to listOf("p.a"), "b" to listOf("p.a.[a-k]*")),
            part = "a",
        )
        assertThatThrownBy { part.partsHolding("p.a.Thing") }
            .isInstanceOf(IllegalArgumentException::class.java).hasMessageContaining("p.a.[a-k]*")
        assertThatThrownBy { part.excludedGlobs }
            .isInstanceOf(IllegalArgumentException::class.java).hasMessageContaining("p.a.[a-k]*")
    }

    @Test
    fun aPartEntryIsAPackageOrAClassNamePatternWithinTheGroup() {
        fun parts(vararg part: Pair<String, List<String>>) = MutationFloors.Group(
            "g", listOf("p.a", "p.b"), listOf("p.b.cfg"), 80, partition = mapOf(*part),
        )

        assertThat(parts("rest" to listOf("p.a", "p.b"), "early" to listOf("p.a.[A-K]*", "p.b.x")).partition).hasSize(2)
        // Adjacent ranges of one package do not overlap: K and L are different capitals.
        val adjacent =
            parts("rest" to listOf("p.a", "p.b"), "early" to listOf("p.a.[A-K]*"), "late" to listOf("p.a.[L-Z]*"))
        assertThat(adjacent.partsHolding("p.a.Kilo")).containsExactly("early")
        assertThat(adjacent.partsHolding("p.a.Lima")).containsExactly("late")
        listOf("p.a.[a-k]*", "p.a.[K-A]*", "p.a.[A-K]", "p.a.A*", "p.a.*", "p.a.[AB]*", "p a").forEach { bad ->
            assertThatThrownBy { parts("rest" to listOf("p.a", "p.b"), "bad" to listOf(bad)) }
                .describedAs(bad).isInstanceOf(IllegalArgumentException::class.java).hasMessageContaining(bad)
        }
        // Outside the group, or inside its excludes, an entry would hold nothing of the group.
        assertThatThrownBy { parts("rest" to listOf("p.a", "p.b"), "out" to listOf("p.c.[A-K]*")) }
            .isInstanceOf(IllegalArgumentException::class.java).hasMessageContaining("p.c.[A-K]*")
        assertThatThrownBy { parts("rest" to listOf("p.a", "p.b"), "cfg" to listOf("p.b.cfg.inner")) }
            .isInstanceOf(IllegalArgumentException::class.java).hasMessageContaining("p.b.cfg.inner")
            .hasMessageContaining("excludes")
        // Two parts that hold the same classes would score them twice.
        assertThatThrownBy {
            parts("rest" to listOf("p.a", "p.b"), "one" to listOf("p.a.[A-K]*"), "two" to listOf("p.a.[K-M]*"))
        }.isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("p.a.[K-M]*").hasMessageContaining("twice")
        assertThatThrownBy { parts("rest" to listOf("p.a", "p.b"), "one" to listOf("p.a.x"), "two" to listOf("p.a.x")) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("p.a.x").hasMessageContaining("twice")
        // A package entry must read as a package: a capitalized segment is what a class-name pattern's glob takes.
        assertThatThrownBy { parts("rest" to listOf("p.a", "p.b"), "cap" to listOf("p.a.Model")) }
            .isInstanceOf(IllegalArgumentException::class.java).hasMessageContaining("p.a.Model")
        // The same with a package inside a package: the rest part's shard excludes p.a.x, so p.a.x.y would be lost.
        assertThatThrownBy { parts("rest" to listOf("p.a", "p.b", "p.a.x.y"), "x" to listOf("p.a.x")) }
            .isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("p.a.x.y").hasMessageContaining("PIT")
        // The rest part's shard excludes p.a.x whole, so it could never mutate the p.a.x classes it names by pattern.
        assertThatThrownBy {
            parts("rest" to listOf("p.a", "p.b", "p.a.x.[A-K]*"), "x" to listOf("p.a.x"))
        }.isInstanceOf(IllegalArgumentException::class.java)
            .hasMessageContaining("p.a.x.[A-K]*").hasMessageContaining("PIT")
    }

    // A part's shard excludes its siblings' entries and a group's excludes, so a shard taking both would lose classes.
    @Test
    fun aShardRefusesGroupsWhoseExcludesWouldDropEachOther() {
        val groups = listOf(patterned) + MutationFloors.Group(
            "infra.storage", listOf("ai.speckitty.charter.packs.infra.storage"),
            listOf("ai.speckitty.charter.packs.infra.storage.rules"), 85,
        )

        val siblings = "domain+application/domain,domain+application/domain.a-o"
        assertThatThrownBy { MutationFloors.shard(":packs", siblings, groups) }
            .hasMessageContaining("domain+application/domain").hasMessageContaining("domain.a-o")
        assertThatThrownBy { MutationFloors.shard(":packs", "infra.storage,domain+application/storage.rules", groups) }
            .hasMessageContaining("infra.storage").hasMessageContaining("storage.rules")
        // Parts that exclude nothing of each other still share a shard.
        val apart = "domain+application/application,domain+application/domain.rules"
        assertThat(MutationFloors.shard(":packs", apart, groups).groups).hasSize(2)
    }

    @Test
    fun aGroupsPartsPartitionItsPackagesExactly() {
        fun parts(vararg part: Pair<String, List<String>>) = MutationFloors.Group(
            "g", listOf("p.a", "p.b"), emptyList(), 80, partition = mapOf(*part),
        )

        assertThat(parts("one" to listOf("p.a"), "two" to listOf("p.b")).partition.keys).containsExactly("one", "two")
        assertThatThrownBy { parts("one" to listOf("p.a")) }
            .isInstanceOf(IllegalArgumentException::class.java).hasMessageContaining("p.b").hasMessageContaining("no part")
        assertThatThrownBy { parts("one" to listOf("p.a", "p.b"), "two" to listOf("p.b")) }
            .isInstanceOf(IllegalArgumentException::class.java).hasMessageContaining("p.b").hasMessageContaining("two parts")
        assertThatThrownBy { parts("one" to listOf("p.a", "p.b"), "two" to listOf("p.c")) }
            .isInstanceOf(IllegalArgumentException::class.java).hasMessageContaining("p.c")
        assertThatThrownBy { parts("one" to listOf("p.a", "p.b"), "two" to emptyList()) }
            .isInstanceOf(IllegalArgumentException::class.java).hasMessageContaining("two")
        assertThatThrownBy { parts("one" to listOf("p.a", "p.b"), "bad/name" to emptyList()) }
            .isInstanceOf(IllegalArgumentException::class.java).hasMessageContaining("bad/name")
        // A part's package nested in another part's package is that part's alone: the most specific entry holds it.
        val nested = MutationFloors.Group(
            "g", listOf("p.a", "p.a.b"), emptyList(), 80, partition = mapOf("one" to listOf("p.a"), "two" to listOf("p.a.b")),
        )
        assertThat(nested.partsHolding("p.a.b.C")).containsExactly("two")
        assertThat(nested.partsHolding("p.a.C")).containsExactly("one")
    }

    @Test
    fun aShardCanTakeOnePartOfAGroupWithTheGroupsExcludesAndFloor() {
        val shard = MutationFloors.shard(":packs", "domain+application/application", listOf(patterned) + packs.drop(1))

        val part = shard.groups.single()
        assertThat(part.name).isEqualTo("domain+application")
        assertThat(part.part).isEqualTo("application")
        assertThat(part.parts).containsExactly("application", "domain", "domain.a-o", "domain.rules", "storage.rules")
        assertThat(part.packages).containsExactly("ai.speckitty.charter.packs.application")
        assertThat(part.floor).isEqualTo(85)
        assertThat(shard.name).isEqualTo("domain-application-application")
        assertThat(shard.targetClasses).containsExactly("ai.speckitty.charter.packs.application.*")
        assertThat(shard.excludedClasses).containsExactly("ai.speckitty.charter.packs.application.config.*")
    }

    @Test
    fun aShardRefusesAPartItCannotTakeWhole() {
        val groups = listOf(patterned) + packs.drop(1)

        assertThatThrownBy { MutationFloors.shard(":packs", "infra.fetch/x", groups) }
            .hasMessageContaining("infra.fetch").hasMessageContaining("declares no parts")
        assertThatThrownBy { MutationFloors.shard(":packs", "domain+application/nope", groups) }
            .hasMessageContaining("nope")
            .hasMessageContaining("application, domain, domain.a-o, domain.rules, storage.rules")
        assertThatThrownBy { MutationFloors.shard(":packs", "domain+application,domain+application/domain", groups) }
            .hasMessageContaining("domain+application").hasMessageContaining("whole and in part")
    }

    @Test
    fun aPartIsScoredButOnlyTheMergedGroupMeetsTheFloor() {
        val part = patterned.part("domain")
        val below = mutations(
            mutation("ai.speckitty.charter.packs.domain.Pack", "KILLED"),
            mutation("ai.speckitty.charter.packs.domain.Pack", "SURVIVED"),
        )

        val outcome = MutationFloors.evaluate(":packs", "mutations.xml", below, listOf(part))

        assertThat(outcome.failures).isEmpty()
        assertThat(outcome.lines.single())
            .contains("domain+application (part domain of")
            .contains("of application, domain, domain.a-o, domain.rules, storage.rules)")
        assertThat(outcome.summary).contains("\"part\": \"domain\"")
            .contains("\"parts\": [\"application\", \"domain\", \"domain.a-o\", \"domain.rules\", \"storage.rules\"]")
        assertThat(MutationFloors.evaluate(":packs", "mutations.xml", EMPTY_REPORT, listOf(part)).failures.single())
            .contains("domain+application").contains("no mutant")
    }

    /**
     * The part entries the summary script merges ([theCommittedSummaryFixtureIsWhatToJsonWrites] for a whole group):
     * `scripts/ci/fixtures/floors-parts.json`, three shards' entries of one group, one of them a class-name pattern
     * part (#686), read by test_mutation_summary.py.
     */
    @Test
    fun theCommittedPartsFixtureIsWhatToJsonWrites() {
        val two = MutationFloors.Group(
            "domain+application",
            listOf("ai.speckitty.charter.packs.application", "ai.speckitty.charter.packs.domain"),
            listOf("ai.speckitty.charter.packs.application.config"),
            85,
            partition = mapOf(
                "domain" to listOf("ai.speckitty.charter.packs.domain"),
                "domain.a-o" to listOf("ai.speckitty.charter.packs.domain.[A-O]*"),
                "application" to listOf("ai.speckitty.charter.packs.application"),
            ),
        )
        val xml = mutations(
            *(List(8) { mutation("ai.speckitty.charter.packs.domain.Pack", "KILLED") } +
                mutation("ai.speckitty.charter.packs.domain.Pack", "SURVIVED") +
                List(4) { mutation("ai.speckitty.charter.packs.domain.InForceResolution", "KILLED") } +
                List(9) { mutation("ai.speckitty.charter.packs.application.Reader", "KILLED") } +
                mutation("ai.speckitty.charter.packs.application.Reader", "NO_COVERAGE") +
                mutation("ai.speckitty.charter.packs.application.Reader\$Step", "TIMED_OUT")).toTypedArray(),
        )
        val mutants = MutationFloors.parse(xml).mutants
        val parts = listOf(two.part("domain"), two.part("domain.a-o"), two.part("application"))
        val json = MutationFloors.toJson(":packs", mutants.size, MutationFloors.score(mutants, parts))

        val fixture = File(checkNotNull(System.getProperty("mutationFloors.partsFixture")) { "mutationFloors.partsFixture is not set" })
        if (System.getProperty("mutationFloors.updateFixture") == "true") {
            fixture.parentFile.mkdirs()
            fixture.writeText(json)
        }
        assertThat(fixture).describedAs("rewrite it with -PupdateMutationFixture=true").hasContent(json)
    }

    private companion object {
        /** Every status PIT writes, and whether PIT counts it as detected (`DetectionStatus.isDetected`). */
        val PIT_STATUSES: Map<String, Boolean> = linkedMapOf(
            "KILLED" to true,
            "TIMED_OUT" to true,
            "NON_VIABLE" to true,
            "MEMORY_ERROR" to true,
            "RUN_ERROR" to true,
            "EQUIVALENT" to true,
            "SURVIVED" to false,
            "NO_COVERAGE" to false,
            "NOT_STARTED" to false,
            "STARTED" to false,
        )

        const val EMPTY_REPORT = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<mutations partial=\"true\">\n</mutations>\n"
    }

    // The 2026-11-10 run lost :activations because a property `test` set never reached PIT's minion (#461).
    @Test
    fun theMinionGetsEveryPropertyOfTheUnitTestsInNameOrder() {
        val args = MutationFloors.minionSystemProperties(
            ":activations",
            mapOf("charter.requireSymlinks" to true, "charter.contractSchemas" to "/repo/contracts dir"),
        )

        assertThat(args).containsExactly(
            "-Dcharter.contractSchemas=/repo/contracts dir",
            "-Dcharter.requireSymlinks=true",
        )
    }

    // The plugin joins PIT's jvmArgs with commas: a comma in a value would split it into bogus arguments, silently.
    @Test
    fun aPropertyTheMinionCannotReceiveIntactFailsNamingIt() {
        assertThatThrownBy { MutationFloors.minionSystemProperties(":packs", mapOf("charter.dirs" to "/a,/b")) }
            .hasMessageContaining(":packs").hasMessageContaining("charter.dirs").hasMessageContaining("/a,/b")
        assertThatThrownBy { MutationFloors.minionSystemProperties(":packs", mapOf("charter.unset" to null)) }
            .hasMessageContaining("charter.unset")
    }

    private fun scoreKernel(killed: Int, survived: Int, noCoverage: Int): MutationFloors.GroupResult =
        MutationFloors.score(MutationFloors.parse(report(killed, survived, noCoverage)).mutants, listOf(kernel)).single()

    /** A report of class A in kernel.domain, every mutant described with a raw `<` as PIT writes it. */
    private fun report(killed: Int, survived: Int, noCoverage: Int): String = mutations(
        *(List(killed) { "KILLED" } + List(survived) { "SURVIVED" } + List(noCoverage) { "NO_COVERAGE" })
            .map { mutation("ai.speckitty.charter.kernel.domain.A", it) }
            .toTypedArray(),
    )

    private fun mutations(vararg mutation: String): String =
        "<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n<mutations partial=\"true\">\n" +
            mutation.joinToString("\n") + "\n</mutations>\n"

    private fun mutation(mutatedClass: String, status: String): String =
        "<mutation detected='${checkNotNull(PIT_STATUSES[status]) { status }}' status='$status' numberOfTestsRun='1'>" +
            "<sourceFile>A.java</sourceFile><mutatedClass>$mutatedClass</mutatedClass><mutatedMethod>m</mutatedMethod>" +
            "<methodDescription>(I)Z</methodDescription><lineNumber>3</lineNumber>" +
            "<mutator>org.pitest.mutationtest.engine.gregor.mutators.ConditionalsBoundaryMutator</mutator>" +
            "<indexes><index>1</index></indexes><blocks><block>0</block></blocks><killingTest/>" +
            "<description>changed conditional boundary: x < 3 became x <= 3</description></mutation>"
}

import java.io.Serializable
import java.util.Locale
import javax.inject.Inject
import org.gradle.api.Action
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Named
import org.gradle.api.NamedDomainObjectContainer
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.model.ObjectFactory
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/**
 * The mutation floor (#239): the pure reading and scoring of PIT's `mutations.xml`, kept free of Gradle so
 * that it is unit-tested in build-logic. [CheckMutationFloors] is the task around it.
 *
 * **Score.** The score is PIT's own "mutation score" (`MutationStatistics.getPercentageDetected`): the mutants PIT
 * counts as *detected* over **all** mutants, uncovered ones included. PIT's detected statuses
 * (`DetectionStatus.isDetected`) are KILLED, TIMED_OUT, MEMORY_ERROR, RUN_ERROR, NON_VIABLE and EQUIVALENT; SURVIVED,
 * NO_COVERAGE, NOT_STARTED and STARTED are not. **Test strength** is detected over the mutants that some test covers
 * (all minus NO_COVERAGE), as PIT reports it. A group passes when its unrounded score is at or above its floor: the
 * comparison is exact (`detected * 100 >= floor * mutants`), not PIT's rounded integer percentage. Printed scores
 * and strengths are truncated, never rounded, to one decimal, so a failing score never reads as its floor
 * (64.95 % prints as 64.9 %).
 *
 * **Lenient reading.** `mutations.xml` is not parsed as XML: PIT writes mutator descriptions with a raw `<` in them
 * (#239), which a strict parser refuses. Each `<mutation ...>` element is found by a regex scan, and only its
 * `status` attribute and its `<mutatedClass>` are read; anything else in the element is ignored. An element in which
 * either cannot be found is counted as unreadable, and a report with any unreadable element is refused rather than
 * scored on fewer mutants.
 *
 * **Margin.** How close a group is to its floor (#389): `marginMutants` is how many detected mutants it can lose and
 * still pass (negative: how many it must gain), and `marginPoints` is its printed score minus its floor, in points.
 * `timedOut` counts the TIMED_OUT mutants, which count as detected but are often noise from a loaded runner.
 *
 * **Summary.** [evaluate] gives the summary, `build/reports/mutation-floors/floors.json` in a module (its own output
 * directory, outside PIT's report directory): one entry per group with `mutants`, `detected`, `survived`,
 * `noCoverage`, `timedOut`, `score`, `strength`, `floor`, `marginMutants`, `marginPoints`, `passed` and the
 * [TOP_CLASSES] classes with the most surviving and uncovered mutants.
 */
object MutationFloors {

    /** PIT's detected statuses (`DetectionStatus.isDetected()` is true), the numerator of the score. */
    val DETECTED: Set<String> = setOf("KILLED", "TIMED_OUT", "MEMORY_ERROR", "RUN_ERROR", "NON_VIABLE", "EQUIVALENT")

    private const val SURVIVED = "SURVIVED"
    private const val NO_COVERAGE = "NO_COVERAGE"
    private const val TIMED_OUT = "TIMED_OUT"

    /** Where the floor and its raise rule are recorded, quoted in every failure. */
    private const val REFERENCE = "(#239, ADR-0062)"

    /** How many classes the summary lists per group. */
    const val TOP_CLASSES = 5

    private val MUTATION_START = Regex("""<mutation\s""")
    private val STATUS = Regex("""\bstatus\s*=\s*['"]([A-Z_]+)['"]""")
    private val MUTATED_CLASS = Regex("""<mutatedClass>\s*([^<\s]+)\s*</mutatedClass>""")

    /** One mutant as the floor check needs it: the mutated class (binary name) and PIT's status. */
    data class Mutant(val mutatedClass: String, val status: String) {
        /** The top-level class, without any `$Nested` suffix. */
        val topLevelClass: String get() = mutatedClass.substringBefore('$')
    }

    /**
     * A floor group: the mutants whose class lies in one of [packages] and in none of [excludes], held to [floor]
     * percent. A package matches itself and its sub-packages.
     *
     * **Parts (#644, #686).** A group too big for one runner declares a [partition]: named parts that together hold
     * every class of the group, each class in exactly one part. A shard can then take one part ([part],
     * `-PmutationGroups=<group>/<part>`); that shard scores the part but never holds it to the floor, and the summary
     * script merges the parts' figures and scores the group once (`scripts/ci/mutation_summary.py`).
     *
     * A part lists [PartEntry] entries: a package (with its sub-packages) or a class-name pattern `<package>.[X-Y]*`,
     * the top-level classes directly in that package whose simple name starts with a capital from `X` to `Y`, their
     * nested classes with them. A class belongs to the part with the **most specific** entry that holds it: a pattern
     * before its package, a sub-package before its parent. So a part that names a group package holds the rest of it,
     * new sub-packages and names no pattern covers included, and no class is ever in no part. The partition is refused
     * when an entry lies outside the group's packages or inside its excludes, when a group package is not named by
     * exactly one part, or when two parts name entries that hold the same classes (the same package, or overlapping
     * patterns of one package): each would score those mutants twice.
     *
     * A part is itself a [Group] with the part's entries as [packages], the group's excludes, floor and [partition],
     * and its [part] name.
     */
    data class Group(
        val name: String,
        val packages: List<String>,
        val excludes: List<String>,
        val floor: Int,
        val partition: Map<String, List<String>> = emptyMap(),
        val part: String? = null,
    ) : Serializable {
        init {
            require(name.isNotBlank()) { "A mutation floor group needs a name" }
            require(packages.isNotEmpty()) { "Mutation floor group '$name' names no package" }
            require(floor in 0..100) { "Mutation floor group '$name' has floor $floor, which is not a percentage" }
            if (part == null) {
                checkPartition()
            } else {
                require(partition[part] == packages) {
                    "Mutation floor group '$name' part '$part' must carry its own entries as packages"
                }
            }
        }

        private fun checkPartition() {
            val entries = partition.flatMap { (partName, partEntries) ->
                require(PART_NAME.matches(partName)) {
                    "Mutation floor group '$name' has a part named '$partName': letters, digits, '.' and '-' only"
                }
                require(partEntries.isNotEmpty()) {
                    "Mutation floor group '$name' has part '$partName' with no package"
                }
                partEntries.map { text ->
                    val entry = requireNotNull(PartEntry.parse(text)) {
                        "Mutation floor group '$name' has part '$partName' naming '$text', which is neither a package" +
                            " nor a class-name pattern <package>.[X-Y]* with capitals X to Y"
                    }
                    require(packages.any { within(entry.pkg, it) }) {
                        "Mutation floor group '$name' has part '$partName' naming $text, which is not among the" +
                            " group's packages $packages"
                    }
                    require(excludes.none { within(entry.pkg, it) }) {
                        "Mutation floor group '$name' has part '$partName' naming $text, inside the group's excludes" +
                            " $excludes, so it holds nothing"
                    }
                    partName to entry
                }
            }
            entries.forEachIndexed { index, (partName, entry) ->
                entries.drop(index + 1).filter { (other, rival) -> other != partName && entry.overlaps(rival) }
                    .forEach { (other, rival) ->
                        throw IllegalArgumentException(
                            "Mutation floor group '$name' holds the same classes in two parts: ${entry.text} in" +
                                " '$partName' and ${rival.text} in '$other', so their mutants would be scored twice",
                        )
                    }
            }
            // A part's shard drops, through PIT's excludedClasses, every other part's entry inside its own packages;
            // PIT cannot take a class back in, so the part may hold nothing inside such an entry.
            partition.keys.forEach { partName ->
                othersInside(partName).filter { it.range == null }.forEach { other ->
                    entriesOf(partName).filter { own -> within(own.pkg, other.pkg) }.forEach { own ->
                        throw IllegalArgumentException(
                            "Mutation floor group '$name' has part '$partName' naming ${own.text} inside" +
                                " ${other.text}," +
                                " which another part holds inside '$partName''s own package: PIT could not mutate it",
                        )
                    }
                }
            }
            if (partition.isNotEmpty()) {
                packages.forEach { pkg ->
                    val holders = partition.filterValues { pkg in it }.keys
                    require(holders.isNotEmpty()) { "Mutation floor group '$name' has package $pkg in no part" }
                    require(holders.size == 1) {
                        "Mutation floor group '$name' has package $pkg in two parts (${holders.joinToString()})," +
                            " so its mutants would be scored twice"
                    }
                }
            }
        }

        /** The names of the group's parts, sorted. */
        val parts: List<String> get() = partition.keys.sorted()

        /** The part [partName] of this group, as a group of its own (see [Group]). */
        fun part(partName: String): Group {
            val partEntries = requireNotNull(partition[partName]) {
                "Mutation floor group '$name' has no part '$partName' (${parts.joinToString()})"
            }
            return Group(name, partEntries, excludes, floor, partition, part = partName)
        }

        /** The group's name, and the part it is when it is one. */
        val label: String get() = part?.let { "$name (part $it of ${parts.joinToString()})" } ?: name

        /**
         * The parts that hold [mutatedClass]: those with the most specific entry that matches it. Exactly one for a
         * class of the group (the partition is refused otherwise), none for a class outside it or in its excludes.
         */
        fun partsHolding(mutatedClass: String): Set<String> {
            if (excludes.any { inPackage(mutatedClass, it) }) return emptySet()
            val topLevel = mutatedClass.substringBefore('$')
            val matches = partition.flatMap { (partName, partEntries) ->
                partEntries.map { entry(partName, it) }.filter { it.holds(topLevel) }
                    .map { partName to it.specificity }
            }
            val best = matches.maxOfOrNull { it.second } ?: return emptySet()
            return matches.filter { it.second == best }.map { it.first }.toSet()
        }

        fun contains(mutatedClass: String): Boolean = when (part) {
            null -> packages.any { inPackage(mutatedClass, it) } && excludes.none { inPackage(mutatedClass, it) }
            else -> partsHolding(mutatedClass) == setOf(part)
        }

        /**
         * PIT's `targetClasses` for this group: each package with its sub-packages, and each class-name pattern as one
         * glob per capital, which PIT's globs (only `*` and `?`) can express.
         */
        val targetGlobs: Set<String>
            get() = if (part == null) {
                packages.map { "$it.*" }.toSet()
            } else {
                packages.flatMap { entry(part, it).globs }.toSet()
            }

        /**
         * PIT's `excludedClasses` for this group: its excludes, and for a part, every other part's entry inside one of
         * this part's packages, whose classes that other part holds.
         */
        val excludedGlobs: Set<String>
            get() {
                val own = excludes.map { "$it.*" }
                if (part == null) return own.toSet()
                return (own + othersInside(part).flatMap { it.globs }).toSet()
            }

        /** The entries of parts other than [partName] that lie inside one of [partName]'s packages. */
        private fun othersInside(partName: String): List<PartEntry> {
            val ownPackages = entriesOf(partName).filter { it.range == null }
            return partition.filterKeys { it != partName }.keys.flatMap { entriesOf(it) }
                .filter { other -> ownPackages.any { within(other.pkg, it.pkg) } }
        }

        private fun entriesOf(partName: String): List<PartEntry> =
            partition.getValue(partName).map { entry(partName, it) }

        /** The entry [text] of part [partName]; the partition is checked at construction, so it always parses. */
        private fun entry(partName: String, text: String): PartEntry = requireNotNull(PartEntry.parse(text)) {
            "Mutation floor group '$name' part '$partName' names '$text', which is no part entry"
        }

        private fun inPackage(mutatedClass: String, pkg: String): Boolean {
            val prefix = pkg.removeSuffix(".*").removeSuffix(".")
            return mutatedClass.startsWith("$prefix.")
        }

        companion object {
            private const val serialVersionUID = 2L
            private val PART_NAME = Regex("[A-Za-z0-9.-]+")

            /** Whether package [inner] is [outer] or one of its sub-packages. */
            private fun within(inner: String, outer: String): Boolean = inner == outer || inner.startsWith("$outer.")
        }
    }

    /**
     * One entry of a part (#686): a package with its sub-packages ([range] null), or the class-name pattern
     * `<pkg>.[X-Y]*`, the top-level classes directly in [pkg] whose simple name starts with a capital in [range]. A
     * pattern also holds what PIT's glob `<pkg>.X*` takes beyond them, a sub-package with a capitalized name, so that
     * the shard that mutates a class is always the part that holds it; a package entry may not be capitalized.
     */
    data class PartEntry(val text: String, val pkg: String, val range: CharRange?) {
        /** A pattern outranks its own package, and a sub-package outranks its parent; the two never hold one class. */
        val specificity: Int get() = pkg.count { it == '.' } * 2 + (if (range == null) 0 else 1)

        /** Whether the top-level class [topLevel] (a binary name without `$`) is held by this entry. */
        fun holds(topLevel: String): Boolean = topLevel.startsWith("$pkg.") &&
            (range == null || topLevel.removePrefix("$pkg.").firstOrNull()?.let { it in range } == true)

        /** Whether this entry and [other] can hold the same class at the same specificity. */
        fun overlaps(other: PartEntry): Boolean = pkg == other.pkg && when {
            range == null && other.range == null -> true
            range != null && other.range != null -> range.first <= other.range.last && other.range.first <= range.last
            else -> false
        }

        /** The PIT globs that select this entry's classes. */
        val globs: List<String> get() = range?.map { "$pkg.$it*" } ?: listOf("$pkg.*")

        companion object {
            // A package segment starts in lower case: a capitalized one is what a pattern's glob `<pkg>.X*` takes.
            private const val IDENT = "[a-z_][A-Za-z0-9_]*"
            private val PACKAGE = Regex("$IDENT(?:\\.$IDENT)*")
            private val PATTERN = Regex("(${PACKAGE.pattern})\\.\\[([A-Z])-([A-Z])]\\*")

            /** The entry [text] names, or null when it is neither a package nor a class-name pattern. */
            fun parse(text: String): PartEntry? {
                if (PACKAGE.matches(text)) return PartEntry(text, text, null)
                val match = PATTERN.matchEntire(text) ?: return null
                val (pkg, from, to) = match.destructured
                return if (from <= to) PartEntry(text, pkg, from.single()..to.single()) else null
            }
        }
    }

    /** The mutants of one class within a group that no test killed. */
    data class ClassGaps(val className: String, val survived: Int, val noCoverage: Int)

    /** The mutants of a report, and how many `<mutation` elements lacked a status or a mutated class. */
    data class Report(val mutants: List<Mutant>, val unreadable: Int)

    /**
     * What a check concludes: the lines to log, the summary to write (null when the report could not be scored) and
     * the failures (empty when every group passes).
     */
    data class Outcome(val lines: List<String>, val summary: String?, val failures: List<String>)

    /** The figures of one group. */
    data class GroupResult(
        val group: Group,
        val mutants: Int,
        val detected: Int,
        val survived: Int,
        val noCoverage: Int,
        val timedOut: Int,
        val topClasses: List<ClassGaps>,
    ) {
        /** Detected over all mutants, in percent; 0 for a group without mutants. */
        val score: Double get() = if (mutants == 0) 0.0 else detected * 100.0 / mutants

        /** Detected over covered mutants (all minus NO_COVERAGE), in percent; 0 when nothing is covered. */
        val strength: Double
            get() = (mutants - noCoverage).let { covered -> if (covered == 0) 0.0 else detected * 100.0 / covered }

        /**
         * The detected mutants the group can lose and still pass: [detected] minus the fewest that pass, which is
         * `ceil(floor * mutants / 100)`. Negative when it fails: the mutants it must gain.
         */
        val marginMutants: Int
            get() = (detected - (group.floor.toLong() * mutants + 99) / 100).toInt()

        /**
         * The printed score minus the floor, in points to one decimal: the score is truncated as [percent] prints it,
         * so a group below its floor never reads as 0.0.
         */
        val marginPoints: String
            get() = points(tenths(detected, mutants) - group.floor * 10L)

        /** Whether the group has mutants and its exact score is at or above its floor. */
        val passes: Boolean get() = mutants > 0 && detected.toLong() * 100 >= group.floor.toLong() * mutants

        /**
         * The failure line for [projectPath], or null when the group passes. A part fails only when it has no mutant:
         * its floor is checked on the merged group, by the summary script (#644).
         */
        fun failure(projectPath: String): String? = when {
            mutants == 0 ->
                "$projectPath ${group.label}: no mutant lies in its" +
                    " ${if (group.part == null) "packages" else "entries"} ${group.packages}, so its floor" +
                    " ${group.floor} % cannot be checked $REFERENCE"
            group.part != null -> null
            !passes ->
                "$projectPath ${group.name}: mutation score ${percent(detected, mutants)} % is below its floor" +
                    " ${group.floor} % $REFERENCE"
            else -> null
        }

        /** The log line of the group. */
        fun line(projectPath: String): String =
            "$projectPath ${group.label}: $mutants mutants, score ${percent(detected, mutants)} %," +
                " strength ${percent(detected, mutants - noCoverage)} %, floor ${group.floor} %"
    }

    /** Reads every mutant of a `mutations.xml` text leniently; a text without mutants gives an empty report. */
    fun parse(xml: String): Report {
        val starts = MUTATION_START.findAll(xml).map { it.range.first }.toList()
        val mutants = starts.mapIndexedNotNull { index, start ->
            val end = if (index + 1 < starts.size) starts[index + 1] else xml.length
            val element = xml.substring(start, end)
            val openTag = element.substringBefore('>')
            val status = STATUS.find(openTag)?.groupValues?.get(1)
            val mutatedClass = MUTATED_CLASS.find(element)?.groupValues?.get(1)
            if (status == null || mutatedClass == null) null else Mutant(mutatedClass, status)
        }
        return Report(mutants, starts.size - mutants.size)
    }

    /**
     * Checks a module's report against its groups.
     *
     * @param projectPath the module's Gradle path, which every line names
     * @param reportLocation where the report is, for the message when it is missing
     * @param reportText the text of `mutations.xml`, or null when there is none
     * @param groups the module's `mutationFloors` groups
     */
    fun evaluate(projectPath: String, reportLocation: String, reportText: String?, groups: List<Group>): Outcome {
        if (groups.isEmpty()) {
            return refused("$projectPath applies charter.mutation-conventions but declares no mutationFloors group")
        }
        if (reportText == null) {
            return refused("$projectPath: there is no PIT report at $reportLocation, so no floor can be checked")
        }
        val report = parse(reportText)
        if (report.unreadable > 0) {
            return refused(
                "$projectPath: ${report.unreadable} <mutation> element(s) in $reportLocation lack a status or a" +
                    " mutatedClass, so the report cannot be scored $REFERENCE",
            )
        }
        val results = score(report.mutants, groups)
        // A mutant no group holds is scored by no floor, however the module's PIT targets are written.
        // In a part's shard, a mutant another part holds is named with that part: the shards' globs disagree.
        val holders = report.mutants.map { it.topLevelClass }.toSortedSet().associateWith { cls ->
            groups.filter { it.part != null }
                .flatMap { group -> group.partsHolding(cls).filter { it != group.part } }.toSet()
        }.filterValues { it.isNotEmpty() && groups.none { group -> group.part in it } }
        val misplaced = holders.map { (cls, parts) ->
            "$projectPath: PIT mutated $cls in a shard of part ${groups.mapNotNull { it.part }.joinToString()}, but" +
                " part ${parts.joinToString()} holds it $REFERENCE"
        }
        val unscored = report.mutants.map { it.topLevelClass }
            .filter { cls -> groups.none { it.contains(cls) } && cls !in holders }.toSortedSet()
        val gap = if (unscored.isEmpty()) emptyList() else listOf(
            "$projectPath: PIT mutated ${unscored.take(5).joinToString()}${if (unscored.size > 5) ", ..." else ""}," +
                " which no floor group holds (${groups.joinToString { it.name }}) $REFERENCE",
        )
        return Outcome(
            lines = results.map { it.line(projectPath) },
            summary = toJson(projectPath, report.mutants.size, results),
            failures = failures(projectPath, results) + gap + misplaced,
        )
    }

    private fun refused(failure: String) = Outcome(emptyList(), null, listOf(failure))

    /**
     * A shard of a module's PIT run (#461): the floor groups that `-PmutationGroups` names, in the module's own order.
     * The shard mutates exactly those groups' classes ([targetClasses] less [excludedClasses]) and is scored on exactly
     * those groups, so each group's score is the one a whole-module run gives: PIT runs a mutant's covering tests either
     * way. [name] names the shard's report directory and floors file, so two shards of one module never overwrite
     * each other.
     */
    data class Shard(val name: String, val groups: List<Group>) {
        // A part's groups carry the part's packages, so a part shard mutates only its part (#644).
        val targetClasses: Set<String> get() = groups.flatMap { it.targetGlobs }.toSet()
        val excludedClasses: Set<String> get() = groups.flatMap { it.excludedGlobs }.toSet()
    }

    /**
     * The shard that [requested] (`-PmutationGroups`, comma-separated) selects from a module's [groups]: a group by its
     * name, or one part of a group that declares parts as `<group>/<part>` (#644). Every name must be one of the
     * module's groups, every part one of its group's parts, and at least one must be given: a misspelt name never
     * widens a shard back to the whole module, nor narrows it to nothing. A group is taken whole or in parts, never
     * both, so no mutant is scored twice.
     */
    fun shard(projectPath: String, requested: String, groups: List<Group>): Shard {
        val names = requested.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        if (names.isEmpty()) {
            throw GradleException("$projectPath: -PmutationGroups names no floor group")
        }
        val byName = groups.associateBy { it.name }
        val unknown = names.map { it.substringBefore('/') }.toSet() - byName.keys
        if (unknown.isNotEmpty()) {
            throw GradleException(
                "$projectPath: -PmutationGroups names ${unknown.sorted().joinToString()}, which are not among its" +
                    " floor groups (${groups.joinToString { it.name }})",
            )
        }
        val wanted = names.groupBy({ it.substringBefore('/') }, { it.substringAfter('/', "") })
        val selected = groups.filter { it.name in wanted }.flatMap { group ->
            val parts = wanted.getValue(group.name)
            when {
                parts == listOf("") -> listOf(group)
                "" in parts -> throw GradleException(
                    "$projectPath: -PmutationGroups names ${group.name} whole and in part, so its mutants would be" +
                        " scored twice",
                )
                group.partition.isEmpty() -> throw GradleException(
                    "$projectPath: -PmutationGroups names ${parts.joinToString { "${group.name}/$it" }}, but" +
                        " ${group.name} declares no parts",
                )
                else -> parts.sorted().map { partName ->
                    if (partName !in group.partition) {
                        throw GradleException(
                            "$projectPath: -PmutationGroups names ${group.name}/$partName; the parts of" +
                                " ${group.name} are ${group.parts.joinToString()}",
                        )
                    }
                    group.part(partName)
                }
            }
        }
        // A part's shard excludes its siblings' entries, and a group its excludes: one shard taking both loses classes.
        selected.forEach { group ->
            selected.filter { it !== group }.forEach { other ->
                val dropped = other.targetGlobs.filter { glob ->
                    (group.excludedGlobs - other.excludedGlobs).any { overlap(glob, it) }
                }
                if (dropped.isNotEmpty()) {
                    throw GradleException(
                        "$projectPath: -PmutationGroups names ${shardLabel(group)} and ${shardLabel(other)}, but the" +
                            " first excludes ${dropped.joinToString()} of the second, so one shard cannot take both",
                    )
                }
            }
        }
        val name = selected.joinToString("_") { group ->
            (group.name + (group.part?.let { "/$it" } ?: "")).replace(Regex("[^A-Za-z0-9.-]"), "-")
        }
        return Shard(name, selected)
    }

    /** Whether two PIT globs that end in their only `*` can take one class: one's prefix starts the other's. */
    private fun overlap(first: String, second: String): Boolean {
        val (a, b) = first.removeSuffix("*") to second.removeSuffix("*")
        return a.startsWith(b) || b.startsWith(a)
    }

    private fun shardLabel(group: Group): String = group.name + (group.part?.let { "/$it" } ?: "")

    /**
     * The module's [targetClasses] patterns (PIT's `targetClasses`) that no floor group holds: a package PIT mutates
     * but no group scores, which a shard would silently drop (#461). A pattern is held when a group's package is it,
     * or above it, and does not exclude it: a narrower group leaves the rest of the pattern unscored.
     */
    fun unheldTargets(targetClasses: Set<String>, groups: List<Group>): List<String> = targetClasses.sorted().filter { target ->
        val prefix = target.removeSuffix("*").removeSuffix(".")
        groups.none { group ->
            group.packages.any { pkg ->
                val held = pkg.removeSuffix(".*").removeSuffix(".")
                held == prefix || prefix.startsWith("$held.")
            } && group.excludes.none { ex ->
                val excluded = ex.removeSuffix(".*").removeSuffix(".")
                prefix == excluded || prefix.startsWith("$excluded.")
            }
        }
    }

    /**
     * The `-D` arguments that give PIT's minion JVM the module's unit-test [systemProperties], in name order. The
     * minion inherits none of the `test` task's properties, so a test that reads one fails with no mutation applied,
     * and PIT writes no report for the module (#461: `:activations` on 2026-11-10). The plugin hands PIT its
     * `jvmArgs` joined by commas, so a value with a comma, a `null` or an unresolved provider would reach the minion
     * cut up or as text: each fails here, naming the property.
     */
    fun minionSystemProperties(projectPath: String, systemProperties: Map<String, Any?>): List<String> =
        systemProperties.toSortedMap().map { (name, value) ->
            if (value == null || value is org.gradle.api.provider.Provider<*> || ',' in value.toString()) {
                throw GradleException(
                    "$projectPath: the test system property $name cannot be passed to PIT's minion" +
                        " (null, a provider or a comma in its value): '$value' (#461)",
                )
            }
            "-D$name=$value"
        }

    /** Fails naming every [targetClasses] pattern of the module that no floor group holds. */
    fun requireTargetsHeld(projectPath: String, targetClasses: Set<String>, groups: List<Group>) {
        val unheld = unheldTargets(targetClasses, groups)
        if (unheld.isNotEmpty()) {
            throw GradleException(
                "$projectPath: PIT mutates ${unheld.joinToString()}, which no floor group holds" +
                    " (${groups.joinToString { it.name }}): add it to a group, or leave it out of the mutated packages",
            )
        }
    }

    /** Scores [mutants] per group, in the order of [groups]. */
    fun score(mutants: List<Mutant>, groups: List<Group>): List<GroupResult> = groups.map { group ->
        val mine = mutants.filter { group.contains(it.mutatedClass) }
        val topClasses = mine
            .groupBy { it.topLevelClass }
            .map { (className, ofClass) ->
                ClassGaps(
                    className,
                    survived = ofClass.count { it.status == SURVIVED },
                    noCoverage = ofClass.count { it.status == NO_COVERAGE },
                )
            }
            .filter { it.survived + it.noCoverage > 0 }
            .sortedWith(compareByDescending<ClassGaps> { it.survived + it.noCoverage }.thenBy { it.className })
            .take(TOP_CLASSES)
        GroupResult(
            group = group,
            mutants = mine.size,
            detected = mine.count { it.status in DETECTED },
            survived = mine.count { it.status == SURVIVED },
            noCoverage = mine.count { it.status == NO_COVERAGE },
            timedOut = mine.count { it.status == TIMED_OUT },
            topClasses = topClasses,
        )
    }

    /** The failure lines of [results] for [projectPath]; empty when every group passes. */
    fun failures(projectPath: String, results: List<GroupResult>): List<String> =
        results.mapNotNull { it.failure(projectPath) }

    /** The machine-readable summary (`floors.json`) the mutation workflow reads. */
    fun toJson(projectPath: String, totalMutants: Int, results: List<GroupResult>): String = buildString {
        append("{\n")
        append("  \"project\": ").append(quote(projectPath)).append(",\n")
        append("  \"mutants\": ").append(totalMutants).append(",\n")
        append("  \"groups\": [")
        results.forEachIndexed { index, result ->
            append(if (index == 0) "\n" else ",\n")
            append("    {\n")
            append("      \"group\": ").append(quote(result.group.name)).append(",\n")
            result.group.part?.let { partName ->
                append("      \"part\": ").append(quote(partName)).append(",\n")
                append("      \"parts\": ").append(result.group.parts.joinToString(", ", "[", "]") { quote(it) })
                    .append(",\n")
            }
            append("      \"packages\": ").append(result.group.packages.joinToString(", ", "[", "]") { quote(it) })
                .append(",\n")
            append("      \"excludes\": ").append(result.group.excludes.joinToString(", ", "[", "]") { quote(it) })
                .append(",\n")
            append("      \"mutants\": ").append(result.mutants).append(",\n")
            append("      \"detected\": ").append(result.detected).append(",\n")
            append("      \"survived\": ").append(result.survived).append(",\n")
            append("      \"noCoverage\": ").append(result.noCoverage).append(",\n")
            append("      \"timedOut\": ").append(result.timedOut).append(",\n")
            append("      \"score\": ").append(percent(result.detected, result.mutants)).append(",\n")
            append("      \"strength\": ")
                .append(percent(result.detected, result.mutants - result.noCoverage)).append(",\n")
            append("      \"floor\": ").append(result.group.floor).append(",\n")
            append("      \"marginMutants\": ").append(result.marginMutants).append(",\n")
            append("      \"marginPoints\": ").append(result.marginPoints).append(",\n")
            append("      \"passed\": ").append(result.passes).append(",\n")
            append("      \"topClasses\": [")
            result.topClasses.forEachIndexed { classIndex, gaps ->
                append(if (classIndex == 0) "\n" else ",\n")
                append("        {\"class\": ").append(quote(gaps.className))
                append(", \"survived\": ").append(gaps.survived)
                append(", \"noCoverage\": ").append(gaps.noCoverage).append("}")
            }
            append(if (result.topClasses.isEmpty()) "]\n" else "\n      ]\n")
            append("    }")
        }
        append(if (results.isEmpty()) "]\n" else "\n  ]\n")
        append("}\n")
    }

    /**
     * [numerator] over [denominator] in percent, truncated (never rounded) to one decimal, as the failure line, the
     * log and the summary print it; 0.0 when [denominator] is 0. Integer arithmetic, so 65 % is never 64.9 %.
     */
    fun percent(numerator: Int, denominator: Int): String = points(tenths(numerator, denominator))

    /** [numerator] over [denominator] in tenths of a percent, truncated; 0 when [denominator] is 0. */
    private fun tenths(numerator: Int, denominator: Int): Long =
        if (denominator <= 0) 0 else numerator.toLong() * 1000 / denominator

    /** Tenths written as a decimal with one digit after the point, a minus sign when negative. */
    private fun points(tenths: Long): String {
        val magnitude = kotlin.math.abs(tenths)
        return "${if (tenths < 0) "-" else ""}${magnitude / 10}.${magnitude % 10}"
    }

    private fun quote(text: String): String = buildString {
        append('"')
        for (ch in text) {
            when {
                ch == '"' -> append("\\\"")
                ch == '\\' -> append("\\\\")
                ch < ' ' -> append(String.format(Locale.ROOT, "\\u%04x", ch.code))
                else -> append(ch)
            }
        }
        append('"')
    }
}

/** One group of the `mutationFloors` extension: package prefixes, optional excludes and a floor in percent. */
abstract class MutationFloorGroupSpec @Inject constructor(private val groupName: String) : Named {
    override fun getName(): String = groupName

    /** The packages whose classes the group holds (each with its sub-packages). */
    abstract val packages: SetProperty<String>

    /** Packages left out of the group, though inside [packages]. */
    abstract val excludes: SetProperty<String>

    /** The floor, in percent of PIT's mutation score. */
    abstract val floor: Property<Int>

    /** The group's parts, by name: each a list of its entries, together splitting the group's [packages] (#644). */
    abstract val parts: MapProperty<String, List<String>>

    /**
     * Declares the part [name], holding [entries] within the group's [packages]: each a package or a class-name
     * pattern `<package>.[X-Y]*`. A class belongs to the part with the most specific entry that holds it (#686; see
     * [MutationFloors.Group]).
     */
    fun part(name: String, vararg entries: String) {
        parts.put(name, entries.toList())
    }

    internal fun toGroup(): MutationFloors.Group = MutationFloors.Group(
        name = groupName,
        packages = packages.get().sorted(),
        excludes = excludes.getOrElse(emptySet()).sorted(),
        floor = floor.orNull ?: throw GradleException("Mutation floor group '$groupName' declares no floor"),
        partition = parts.getOrElse(emptyMap()).mapValues { it.value.sorted() }.toSortedMap(),
    )
}

/** The `mutationFloors { group("name") { ... } }` extension of `charter.mutation-conventions`. */
abstract class MutationFloorsExtension @Inject constructor(objects: ObjectFactory) {
    /** The groups, each held to its own floor. */
    val groups: NamedDomainObjectContainer<MutationFloorGroupSpec> =
        objects.domainObjectContainer(MutationFloorGroupSpec::class.java)

    /** Declares (or configures) the group [name]. */
    fun group(name: String, action: Action<in MutationFloorGroupSpec>) {
        if (name in groups.names) groups.named(name, action) else groups.register(name, action)
    }
}

/**
 * Checks a module's PIT run against its floors: reads `mutations.xml` leniently, writes `floors.json`, and fails
 * naming the module, the group, the score and the floor when a group is below it. Configuration-cache compatible:
 * every value is a declared input, and nothing reaches the project at execution time.
 */
@DisableCachingByDefault(because = "Reads one small report: restoring its summary from the cache would save nothing")
abstract class CheckMutationFloors : DefaultTask() {

    /** PIT's `mutations.xml`; a missing report fails the check. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val report: RegularFileProperty

    @get:Input
    abstract val projectPath: Property<String>

    @get:Input
    abstract val groups: ListProperty<MutationFloors.Group>

    @get:OutputFile
    abstract val summary: RegularFileProperty

    @TaskAction
    fun check() {
        // A summary from an earlier run must never outlive a check that cannot write a new one.
        val summaryFile = summary.get().asFile
        summaryFile.delete()
        val reportFile = report.get().asFile
        val outcome = MutationFloors.evaluate(
            projectPath.get(),
            reportFile.path,
            if (reportFile.isFile) reportFile.readText() else null,
            groups.get(),
        )
        outcome.summary?.let {
            summaryFile.parentFile.mkdirs()
            summaryFile.writeText(it)
        }
        outcome.lines.forEach { logger.lifecycle(it) }
        if (outcome.failures.isNotEmpty()) {
            throw GradleException(outcome.failures.joinToString("\n"))
        }
    }
}

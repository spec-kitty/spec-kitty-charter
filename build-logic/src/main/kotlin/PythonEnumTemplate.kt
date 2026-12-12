import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import org.openapitools.codegen.OpenAPINormalizer

/**
 * Writes the Python generator's enum template with the one change "Generate your own client" (Step 4) makes: a
 * `_missing_` method that maps an enum value the client does not know to `UNKNOWN_DEFAULT_OPEN_API`. Pydantic refuses
 * an unknown value even with `enumUnknownDefaultCase=true`, so without it a value a later 0.x minor adds fails the
 * decode.
 *
 * The template comes from the openapi-generator on the build's own class path, the version the catalog pins and
 * `gradle/verification-metadata.xml` verifies, so the patch always applies to the generator that runs. A generator bump
 * changes the task's class path, so Gradle writes the template again. A template whose anchor is not there exactly
 * once fails the build, as the guide's script does.
 */
@DisableCachingByDefault(because = "It reads one resource; a cache entry would cost more than the work")
abstract class PythonEnumTemplate : DefaultTask() {
    @get:OutputDirectory abstract val templateDir: DirectoryProperty

    @TaskAction
    fun write() {
        val source = OpenAPINormalizer::class.java.classLoader.getResourceAsStream(TEMPLATE)
            ?: throw GradleException("the openapi-generator on the build's class path has no $TEMPLATE")
        val text = source.use { it.readBytes().toString(Charsets.UTF_8) }
        val target = templateDir.get().file("model_enum.mustache").asFile
        target.parentFile.mkdirs()
        target.writeText(patch(text), Charsets.UTF_8)
    }

    companion object {
        const val TEMPLATE = "python/model_enum.mustache"

        /** The line the method follows; the guide's script anchors on the same line. */
        const val ANCHOR = "        return cls(json.loads(json_str))\n"

        const val MISSING = "\n    @classmethod\n" +
            "    def _missing_(cls, value):\n" +
            "        \"\"\"A value this client does not know, from a later 0.x minor of the contract.\"\"\"\n" +
            "        return cls.UNKNOWN_DEFAULT_OPEN_API\n"

        /** The template with [MISSING] after [ANCHOR]; fails unless the anchor occurs exactly once. */
        fun patch(template: String): String {
            val count = Regex(Regex.escape(ANCHOR)).findAll(template).count()
            if (count != 1) {
                throw GradleException("the Python enum template holds its anchor $count times, not once; check it")
            }
            return template.replace(ANCHOR, ANCHOR + MISSING)
        }
    }
}

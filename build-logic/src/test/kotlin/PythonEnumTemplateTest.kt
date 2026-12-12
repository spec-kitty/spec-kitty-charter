import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.gradle.api.GradleException
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.openapitools.codegen.OpenAPINormalizer

class PythonEnumTemplateTest {

    /** The early signal, in build-logic, that a generator bump changed the anchor line the guide's script patches. */
    @Test
    fun thePinnedGeneratorsTemplateTakesTheMethodOnce() {
        val template = OpenAPINormalizer::class.java.classLoader.getResourceAsStream(PythonEnumTemplate.TEMPLATE)!!
            .use { it.readBytes().toString(Charsets.UTF_8) }
        assertThat(PythonEnumTemplate.patch(template)).contains(PythonEnumTemplate.ANCHOR + PythonEnumTemplate.MISSING)
    }

    @ParameterizedTest
    @ValueSource(ints = [0, 2])
    fun aTemplateWhoseAnchorIsNotThereExactlyOnceFails(occurrences: Int) {
        val template = "class X:\n    pass\n" + PythonEnumTemplate.ANCHOR.repeat(occurrences)
        assertThatThrownBy { PythonEnumTemplate.patch(template) }
            .isInstanceOf(GradleException::class.java)
            .hasMessageContaining("$occurrences times")
    }
}

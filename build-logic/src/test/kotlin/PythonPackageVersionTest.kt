import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.gradle.api.GradleException
import org.junit.jupiter.api.Test

class PythonPackageVersionTest {

    @Test
    fun `a final release keeps its version`() {
        assertThat(PythonPackageVersion.of("0.2.0")).isEqualTo("0.2.0")
    }

    @Test
    fun `pre-releases take their PEP 440 forms`() {
        assertThat(PythonPackageVersion.of("0.2.0-rc.5")).isEqualTo("0.2.0rc5")
        assertThat(PythonPackageVersion.of("1.10.0-alpha.2")).isEqualTo("1.10.0a2")
        assertThat(PythonPackageVersion.of("1.0.0-beta.0")).isEqualTo("1.0.0b0")
    }

    @Test
    fun `the snapshot is a development release`() {
        assertThat(PythonPackageVersion.of("0.2.0-SNAPSHOT")).isEqualTo("0.2.0.dev0")
    }

    @Test
    fun `a pre-release with no PEP 440 form is refused`() {
        assertThatThrownBy { PythonPackageVersion.of("0.2.0-rc-1") }.isInstanceOf(GradleException::class.java)
        assertThatThrownBy { PythonPackageVersion.of("0.2.0-preview.1") }.isInstanceOf(GradleException::class.java)
        assertThatThrownBy { PythonPackageVersion.of("0.2") }.isInstanceOf(GradleException::class.java)
    }
}

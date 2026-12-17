import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.gradle.api.GradleException
import org.junit.jupiter.api.Test

class PacksContractReleaseTest {

    @Test
    fun `a released heading is the bundled release`() {
        assertThat(PacksContractRelease.bundled("0.1.0-rc.3", "")).isEqualTo("0.1.0-rc.3")
    }

    @Test
    fun `a snapshot heading unchanged since the newest release is that release`() {
        assertThat(PacksContractRelease.bundled("0.1.0-SNAPSHOT", "0.1.0-rc.3"))
            .isEqualTo("0.1.0-rc.3")
    }

    @Test
    fun `a snapshot heading with no unchanged release merged stays a snapshot`() {
        assertThat(PacksContractRelease.bundled("0.1.0-SNAPSHOT", "")).isEqualTo("0.1.0-SNAPSHOT")
    }

    @Test
    fun `a snapshot is read in any case, as the service release gate reads it`() {
        assertThat(PacksContractRelease.bundled("0.1.0-snapshot", "0.1.0-rc.3")).isEqualTo("0.1.0-rc.3")
        assertThat(PacksContractRelease.isSnapshot("0.1.0-Snapshot")).isTrue()
        assertThat(PacksContractRelease.isSnapshot("0.1.0-rc.3")).isFalse()
    }

    @Test
    fun `the heading is the first second-level heading`() {
        assertThat(PacksContractRelease.heading("# Changelog\n\ntext\n\n## 0.1.0-rc.3\n\n## 0.1.0-rc.2\n"))
            .isEqualTo("0.1.0-rc.3")
        assertThatThrownBy { PacksContractRelease.heading("# Changelog\n") }.isInstanceOf(GradleException::class.java)
    }
}

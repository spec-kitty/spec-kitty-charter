import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.gradle.api.GradleException
import org.junit.jupiter.api.Test

class PacksContractReleaseTest {

    @Test
    fun `a released heading is the bundled release`() {
        assertThat(PacksContractRelease.bundled("0.1.0-rc.3", "contract-packs-v0.1.0-rc.2", true)).isEqualTo("0.1.0-rc.3")
    }

    @Test
    fun `a snapshot heading unchanged since the newest release is that release`() {
        assertThat(PacksContractRelease.bundled("0.1.0-SNAPSHOT", "contract-packs-v0.1.0-rc.3", false))
            .isEqualTo("0.1.0-rc.3")
    }

    @Test
    fun `a snapshot heading changed since the newest release stays a snapshot`() {
        assertThat(PacksContractRelease.bundled("0.1.0-SNAPSHOT", "contract-packs-v0.1.0-rc.3", true))
            .isEqualTo("0.1.0-SNAPSHOT")
    }

    @Test
    fun `a snapshot heading with no release merged stays a snapshot`() {
        assertThat(PacksContractRelease.bundled("0.1.0-SNAPSHOT", "", false)).isEqualTo("0.1.0-SNAPSHOT")
    }

    @Test
    fun `the heading is the first second-level heading`() {
        assertThat(PacksContractRelease.heading("# Changelog\n\ntext\n\n## 0.1.0-rc.3\n\n## 0.1.0-rc.2\n"))
            .isEqualTo("0.1.0-rc.3")
        assertThatThrownBy { PacksContractRelease.heading("# Changelog\n") }.isInstanceOf(GradleException::class.java)
    }
}

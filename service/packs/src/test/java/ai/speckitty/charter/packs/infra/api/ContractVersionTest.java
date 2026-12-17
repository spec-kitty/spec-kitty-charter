package ai.speckitty.charter.packs.infra.api;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * The packs contract version the build writes is the released packs contract the commit bundles, as the build resolved
 * it (build-logic's {@code PacksContractRelease}, whose rule its own test holds), not the charter contract's version,
 * which is versioned apart.
 */
class ContractVersionTest {

    @Test
    void theBuildWritesTheBundledPacksContract() {
        assertThat(ContractVersion.packs()).isEqualTo(System.getProperty("charter.packsContract"));
    }

    /**
     * Read from the bundled schemas: a const and a one-literal pattern are both pinned versions, an integer const is
     * its decimal text, and a schema that admits any semantic version (charter.yaml's) or declares none is absent.
     */
    @Test
    void theBuildWritesTheSchemaVersionEachPackSchemaPins() {
        assertThat(ContractVersion.packSchemas())
                .containsEntry("pack-descriptor", "1.0")
                .containsEntry("directive", "1.0")
                .containsEntry("policy", "1")
                .doesNotContainKey("charter")
                .doesNotContainKey("agent-profile");
    }
}

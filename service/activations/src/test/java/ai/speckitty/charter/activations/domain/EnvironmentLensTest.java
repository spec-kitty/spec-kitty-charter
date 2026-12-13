package ai.speckitty.charter.activations.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The lens of a read: what a link that repeats the read writes, every include among it (I-1, J5). */
class EnvironmentLensTest {

    @Test
    void aLinkRepeatsTheEnvEntriesAndEveryIncludeInTheContractsOrderWhateverOrderTheyWereAskedIn() {
        EnvironmentLens lens = EnvironmentLens.of(
                List.of("language:java", "activity:review"),
                new LinkedHashSet<>(List.of(Include.BODY, Include.CONSIDERATIONS)));
        List<String> written = new ArrayList<>();

        lens.writeTo((name, value) -> written.add(name + "=" + value));

        assertThat(written)
                .containsExactly("env=language:java", "env=activity:review", "include=considerations", "include=body");
        assertThat(lens.asks(Include.BODY)).isTrue();
        assertThat(lens.includes()).containsExactly(Include.CONSIDERATIONS, Include.BODY);
    }

    @Test
    void aReadThatAsksNothingWritesNoIncludeAndAsksNothing() {
        List<String> written = new ArrayList<>();

        EnvironmentLens.NONE.writeTo((name, value) -> written.add(name + "=" + value));

        assertThat(written).isEmpty();
        assertThat(EnvironmentLens.of(List.of(), Set.of()).asks(Include.CONSIDERATIONS))
                .isFalse();
        assertThat(EnvironmentLens.of(List.of(), Set.of())).isEqualTo(EnvironmentLens.NONE);
    }

    @Test
    void eachIncludeIsReadFromItsTokenAndNoOtherTokenNamesOne() {
        assertThat(Include.fromToken("considerations")).contains(Include.CONSIDERATIONS);
        assertThat(Include.fromToken("body")).contains(Include.BODY);
        assertThat(Include.fromToken("considerations,body")).isEmpty();
        assertThat(Include.fromToken("Body")).isEmpty();
    }
}

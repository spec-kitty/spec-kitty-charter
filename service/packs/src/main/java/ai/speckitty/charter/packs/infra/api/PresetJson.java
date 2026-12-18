package ai.speckitty.charter.packs.infra.api;

import ai.speckitty.charter.api.model.Preset;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.module.SimpleModule;

/**
 * How a preset serializes (#98): a kind's list the preset does not carry is left out, never written as {@code null},
 * by the contract rule {@code NullOmissionTest} checks against the schemas ({@code Preset}'s {@code activated<Plural>}
 * arrays are optional and not nullable). The rule reaches the generated DTO only through the mix-in.
 */
@Configuration(proxyBeanMethods = false)
public class PresetJson {

    /** For Spring, which finds the configuration by component scan. */
    public PresetJson() {}

    /**
     * The module Spring Boot adds to the application's JSON mapper.
     *
     * @return a module that omits the {@code null} members of a preset
     */
    @Bean
    public JacksonModule presetJsonModule() {
        return new SimpleModule("charter-preset-json").setMixInAnnotation(Preset.class, OmitAbsentMembers.class);
    }

    /** The mix-in: every {@code null} member of the target is left out of the JSON. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private abstract static class OmitAbsentMembers {}
}

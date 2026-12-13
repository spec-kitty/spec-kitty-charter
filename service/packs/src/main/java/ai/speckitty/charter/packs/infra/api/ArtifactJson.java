package ai.speckitty.charter.packs.infra.api;

import ai.speckitty.charter.api.model.Artifact;
import ai.speckitty.charter.api.model.ArtifactNode;
import ai.speckitty.charter.api.model.Asset;
import ai.speckitty.charter.api.model.AssetExecutable;
import ai.speckitty.charter.api.model.KindRow;
import ai.speckitty.charter.api.model.ReferencedArtifact;
import ai.speckitty.charter.api.model.RoutingCatalog;
import ai.speckitty.charter.api.model.RoutingCatalogCost;
import ai.speckitty.charter.api.model.RoutingCatalogModel;
import ai.speckitty.charter.api.model.RoutingCatalogSource;
import ai.speckitty.charter.api.model.RoutingCatalogSummary;
import ai.speckitty.charter.api.model.RoutingCatalogTaskFit;
import ai.speckitty.charter.api.model.RoutingCatalogTaskType;
import ai.speckitty.charter.api.model.Skill;
import ai.speckitty.charter.api.model.SkillExpansion;
import ai.speckitty.charter.api.model.SkillInvocation;
import ai.speckitty.charter.api.model.SkillParameter;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.jspecify.annotations.Nullable;
import org.springframework.aot.hint.RuntimeHints;
import org.springframework.aot.hint.RuntimeHintsRegistrar;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.ImportRuntimeHints;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.module.SimpleModule;

/**
 * How the {@code Artifact} envelope serializes: the kind members its kind does not name are omitted, never written as
 * {@code null}, and so are the optional members of an asset's
 * or a skill's member and their parts (an asset's title and executable block, a skill's body), and a kind taxonomy
 * row's plural and artifact kind, by the same
 * contract rule the shared web transport's {@code ProblemJson} applies to the problem and link bodies (a member the
 * schema neither requires nor allows to be {@code null} is omitted, which {@code NullOmissionTest} checks against the
 * schemas). The rule reaches the generated DTOs only through the mix-in.
 */
@Configuration(proxyBeanMethods = false)
@ImportRuntimeHints(ArtifactJson.Hints.class)
public class ArtifactJson {

    /** For Spring, which finds the configuration by component scan. */
    public ArtifactJson() {}

    /**
     * The module Spring Boot adds to the application's JSON mapper.
     *
     * @return a module that omits the {@code null} members of the artifact DTOs, of an asset's, a skill's or a routing catalog's parts,
     *     and of a kind taxonomy row (a kind with no plural or no artifact kind)
     */
    @Bean
    public JacksonModule artifactJsonModule() {
        return new SimpleModule("charter-artifact-json")
                .setMixInAnnotation(Artifact.class, OmitAbsentMembers.class)
                .setMixInAnnotation(ReferencedArtifact.class, OmitAbsentMembers.class)
                .setMixInAnnotation(ArtifactNode.class, OmitAbsentMembers.class)
                .setMixInAnnotation(Asset.class, OmitAbsentMembers.class)
                .setMixInAnnotation(AssetExecutable.class, OmitAbsentMembers.class)
                .setMixInAnnotation(Skill.class, OmitAbsentMembers.class)
                .setMixInAnnotation(SkillParameter.class, OmitAbsentMembers.class)
                .setMixInAnnotation(SkillInvocation.class, OmitAbsentMembers.class)
                .setMixInAnnotation(SkillExpansion.class, OmitAbsentMembers.class)
                .setMixInAnnotation(RoutingCatalog.class, OmitAbsentMembers.class)
                .setMixInAnnotation(RoutingCatalogTaskType.class, OmitAbsentMembers.class)
                .setMixInAnnotation(RoutingCatalogModel.class, OmitAbsentMembers.class)
                .setMixInAnnotation(RoutingCatalogTaskFit.class, OmitAbsentMembers.class)
                .setMixInAnnotation(RoutingCatalogCost.class, OmitAbsentMembers.class)
                .setMixInAnnotation(RoutingCatalogSource.class, OmitAbsentMembers.class)
                .setMixInAnnotation(RoutingCatalogSummary.class, OmitAbsentMembers.class)
                .setMixInAnnotation(KindRow.class, OmitAbsentMembers.class);
    }

    /** The mix-in: every {@code null} member of the target is left out of the JSON. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private abstract static class OmitAbsentMembers {}

    /**
     * What a native executable needs to apply the mix-in (ADR-0046 decision 5): it is read only for its class
     * annotation, so the type alone is registered.
     */
    static class Hints implements RuntimeHintsRegistrar {

        @Override
        public void registerHints(RuntimeHints hints, @Nullable ClassLoader classLoader) {
            hints.reflection().registerType(OmitAbsentMembers.class);
        }
    }
}

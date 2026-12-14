package ai.speckitty.charter.packs.infra.storage;

import ai.speckitty.charter.kernel.domain.PackIdentifier;
import ai.speckitty.charter.packs.domain.PackNodeRepository;
import ai.speckitty.charter.packs.domain.PackRepository;

/**
 * A test double of the pack port whose packs declare no node: a test gives the load, and {@link #loadDeclared} answers
 * the loaded pack with {@link PackNodeRepository.Declarations#NONE}. A double that must declare nodes implements
 * {@link PackRepository} itself. It lives in the storage ring, where a port implementation may reside.
 */
@FunctionalInterface
public interface NodelessPacks extends PackRepository {

    /**
     * Adapts a load function to the port.
     *
     * @param load the pack each identity loads
     * @return the repository
     */
    static NodelessPacks of(NodelessPacks load) {
        return load;
    }

    @Override
    default Loaded loadDeclared(PackIdentifier pack, PackNodeRepository.Unreadable unreadable) {
        return new Loaded(load(pack), PackNodeRepository.Declarations.NONE);
    }
}

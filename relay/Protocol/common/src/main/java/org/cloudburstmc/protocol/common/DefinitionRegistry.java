package org.cloudburstmc.protocol.common;






public interface DefinitionRegistry<D extends Definition> {

    D getDefinition(int runtimeId);

    default D getDefinition(String identifier) {
        throw new UnsupportedOperationException();
    }

    boolean isRegistered(D definition);
}

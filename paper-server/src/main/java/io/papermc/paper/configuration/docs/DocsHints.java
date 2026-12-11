package io.papermc.paper.configuration.docs;

import org.spongepowered.configurate.RepresentationHint;
import org.spongepowered.configurate.objectmapping.ObjectMapper;

/**
 * Carries docs metadata from field annotations onto the serialized nodes.
 *
 * <p>The processors are only registered for the docs export and do not affect config file serialization.</p>
 */
public final class DocsHints {

    public static final RepresentationHint<DocsCallout.Severity> CALLOUT = RepresentationHint.<DocsCallout.Severity>builder()
        .identifier("paper:docs-callout")
        .valueType(DocsCallout.Severity.class)
        .inheritable(false)
        .build();

    private DocsHints() {
    }

    public static ObjectMapper.Factory.Builder addProcessors(final ObjectMapper.Factory.Builder builder) {
        return builder.addProcessor(DocsCallout.class, (data, type) -> (value, destination) -> destination.hint(CALLOUT, data.value()));
    }
}

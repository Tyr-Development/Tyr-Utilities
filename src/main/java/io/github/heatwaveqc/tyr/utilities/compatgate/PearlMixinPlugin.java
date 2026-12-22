package io.github.heatwaveqc.tyr.utilities.compatgate;

import java.util.Map;

/** Restrict the ticket intervention to the reviewed implementation. */
public final class PearlMixinPlugin extends ExactProviderMixinPlugin {
    @Override protected Map<String, Map<String, String>> requirements() {
        return Map.ofEntries(
            Map.entry("BackportPearlTicketMixin", Map.of("vanillabackport", "1.2.2"))
        );
    }
}

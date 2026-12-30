package io.github.heatwaveqc.tyr.utilities.compatgate;

import java.util.Map;

/** Never link the optional Ars adapter on a different native contract. */
public final class HubMixinPlugin extends ExactProviderMixinPlugin {
    @Override protected Map<String, Map<String, String>> requirements() {
        return Map.ofEntries(
            Map.entry("HubPortalMixin", Map.of("ars_nouveau","5.14.0")),
            Map.entry("HubArrivalMixin", Map.of()),
            Map.entry("HubEnvelopeMixin", Map.of())
        );
    }
}

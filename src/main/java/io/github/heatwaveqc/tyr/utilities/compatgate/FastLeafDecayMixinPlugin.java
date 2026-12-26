package io.github.heatwaveqc.tyr.utilities.compatgate;

import java.util.Map;

public final class FastLeafDecayMixinPlugin extends ExactProviderMixinPlugin {
    @Override protected Map<String, Map<String, String>> requirements() {
        return Map.ofEntries(
            Map.entry("FastLeafDecayMixin", Map.of())
        );
    }
}

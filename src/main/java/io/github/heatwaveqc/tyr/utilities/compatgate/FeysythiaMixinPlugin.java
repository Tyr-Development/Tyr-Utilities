package io.github.heatwaveqc.tyr.utilities.compatgate;

import java.util.Map;

public final class FeysythiaMixinPlugin extends ExactProviderMixinPlugin {
    @Override protected Map<String, Map<String, String>> requirements() {
        return Map.ofEntries(
            Map.entry("FeysythiaMixin", Map.of("masterfulbotany", "1.0.3", "feywild", "5.6.4", "botania", "3.0.1"))
        );
    }
}

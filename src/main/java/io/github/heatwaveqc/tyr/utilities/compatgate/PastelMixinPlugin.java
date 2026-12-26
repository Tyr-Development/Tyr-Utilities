package io.github.heatwaveqc.tyr.utilities.compatgate;

import java.util.Map;

public final class PastelMixinPlugin extends ExactProviderMixinPlugin {
    @Override protected Map<String, Map<String, String>> requirements() {
        return Map.ofEntries(
            Map.entry("PastelBrushMixin", Map.of("pastel", "1.1.5.5")),
            Map.entry("PastelLootrBrushMixin", Map.of("pastel", "1.1.5.5", "lootr", "1.21.1-1.11.38.127"))
        );
    }
}

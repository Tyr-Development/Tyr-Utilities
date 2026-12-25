package io.github.heatwaveqc.tyr.utilities.compatgate;

import java.util.Map;

/** Only the audited morph implementation shares the selected stack at this injection point. */
public final class AkashicMixinPlugin extends ExactProviderMixinPlugin {
    @Override protected Map<String, Map<String, String>> requirements() {
        return Map.ofEntries(
            Map.entry("AkashicBookIsolationMixin", Map.of("akashictome", "1.8-30"))
        );
    }
}

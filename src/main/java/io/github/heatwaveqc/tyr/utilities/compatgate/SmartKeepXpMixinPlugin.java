package io.github.heatwaveqc.tyr.utilities.compatgate;

import java.util.Map;

public final class SmartKeepXpMixinPlugin extends ExactProviderMixinPlugin {
    @Override protected Map<String, Map<String, String>> requirements() {
        return Map.ofEntries(
            Map.entry("TombstoneExperienceMixin", Map.of("tombstone", "9.5.6", "smart_keep_inventory", "1.21.1-1.0.1-neoforge"))
        );
    }
}

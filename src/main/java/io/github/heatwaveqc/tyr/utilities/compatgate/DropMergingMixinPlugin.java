package io.github.heatwaveqc.tyr.utilities.compatgate;

import java.util.Map;

public final class DropMergingMixinPlugin extends ExactProviderMixinPlugin {
    @Override protected Map<String, Map<String, String>> requirements() {
        return Map.ofEntries(
            Map.entry("DropMergingMixin", Map.of()),
            Map.entry("NaturalRegenerationMixin", Map.of())
        );
    }
}

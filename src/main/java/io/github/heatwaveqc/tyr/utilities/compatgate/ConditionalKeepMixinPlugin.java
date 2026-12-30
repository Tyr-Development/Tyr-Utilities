package io.github.heatwaveqc.tyr.utilities.compatgate;

import java.util.Map;

/** Native calls are always available. Additional death handlers are optional. */
public final class ConditionalKeepMixinPlugin extends ExactProviderMixinPlugin {
    @Override protected Map<String, Map<String, String>> requirements() {
        return Map.ofEntries(
            Map.entry("KeepPlayerMixin", Map.of()),
            Map.entry("KeepDropMixin", Map.of()),
            Map.entry("KeepCuriosMixin", Map.of("curios", "9.6.1+1.21.1")),
            Map.entry("KeepGraveMixin", Map.of("tombstone", "9.5.6")),
            Map.entry("KeepExperienceMixin", Map.of("tombstone", "9.5.6"))
        );
    }
}

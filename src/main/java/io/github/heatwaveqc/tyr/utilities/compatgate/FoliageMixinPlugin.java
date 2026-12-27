package io.github.heatwaveqc.tyr.utilities.compatgate;

import java.util.Map;

/** The only mixin targets native client code. Provider arbitration stays in client config. */
public final class FoliageMixinPlugin extends ExactProviderMixinPlugin {
    @Override protected Map<String, Map<String, String>> requirements() {
        return Map.ofEntries(
            Map.entry("FoliageAttackMixin", Map.of())
        );
    }
}

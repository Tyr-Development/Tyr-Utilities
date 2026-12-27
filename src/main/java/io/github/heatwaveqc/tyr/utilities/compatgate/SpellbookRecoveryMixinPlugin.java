package io.github.heatwaveqc.tyr.utilities.compatgate;

import java.util.Map;

/** Only the reviewed pair exposes this restoration helper and its active-slot semantics. */
public final class SpellbookRecoveryMixinPlugin extends ExactProviderMixinPlugin {
    @Override protected Map<String, Map<String, String>> requirements() {
        return Map.ofEntries(
            Map.entry("TombstoneSpellbookMixin", Map.of("tombstone", "9.5.6", "curios", "9.6.1+1.21.1"))
        );
    }
}

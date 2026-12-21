package io.github.heatwaveqc.tyr.utilities.compatgate;

import java.util.Map;

/** The book button and its owner must use the same reviewed client implementation. */
public final class InventoryBookMixinPlugin extends ExactProviderMixinPlugin {
    @Override protected Map<String, Map<String, String>> requirements() {
        return Map.ofEntries(
            Map.entry("InventoryBookAccess", Map.of("improvableskills", "21.0.2")),
            Map.entry("InventoryBookDrawMixin", Map.of("improvableskills", "21.0.2"))
        );
    }
}

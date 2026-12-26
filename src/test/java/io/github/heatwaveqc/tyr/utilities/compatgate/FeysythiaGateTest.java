package io.github.heatwaveqc.tyr.utilities.compatgate;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FeysythiaGateTest {
    @Test void requiresTheCompleteVerifiedCombination() {
        var gate = new FeysythiaMixinPlugin().requirements().get("FeysythiaMixin");
        var supported = Map.of("masterfulbotany", "1.0.3", "feywild", "5.6.4", "botania", "3.0.1");
        assertTrue(ExactProviderMixinPlugin.supports(gate, supported));
        for (var id : supported.keySet()) {
            var installed = new HashMap<>(supported);
            installed.remove(id);
            assertFalse(ExactProviderMixinPlugin.supports(gate, installed));
            installed.put(id, "unknown");
            assertFalse(ExactProviderMixinPlugin.supports(gate, installed));
        }
    }
}

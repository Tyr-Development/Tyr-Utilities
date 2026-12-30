package io.github.heatwaveqc.tyr.utilities.compatgate;

import static org.junit.jupiter.api.Assertions.*;
import java.util.Map;
import org.junit.jupiter.api.Test;

class HubGateTest {
    @Test void arsDispatchRejectsMissingAndUnknownProvider() {
        var gate = new HubMixinPlugin().requirements().get("HubPortalMixin");
        assertTrue(ExactProviderMixinPlugin.supports(gate, Map.of("ars_nouveau","5.14.0")));
        assertFalse(ExactProviderMixinPlugin.supports(gate, Map.of("ars_nouveau","5.14.1")));
        assertFalse(ExactProviderMixinPlugin.supports(gate, Map.of()));
    }
}

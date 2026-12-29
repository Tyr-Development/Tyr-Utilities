package io.github.heatwaveqc.tyr.utilities.compatgate;

import java.util.Map;

public final class PsiAssemblerMixinPlugin extends ExactProviderMixinPlugin {
    @Override protected Map<String, Map<String, String>> requirements() {
        return Map.ofEntries(
            Map.entry("PsiAssemblerMixin", Map.of("psi", "1.21.1-110")),
            Map.entry("PortablePsiAssemblerMixin", Map.of("psi", "1.21.1-110", "psitweaks", "1.21.1-0.10.10-hotfix")),
            Map.entry("PsiAssemblerOutputMixin", Map.of("psi", "1.21.1-110"))
        );
    }
}

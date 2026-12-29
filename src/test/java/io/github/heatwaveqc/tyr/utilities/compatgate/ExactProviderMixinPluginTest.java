package io.github.heatwaveqc.tyr.utilities.compatgate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ExactProviderMixinPluginTest {
    @Test void pastelBrushingDoesNotRequireLootrButTheLootrHookRequiresBoth() {
        var gates = new PastelMixinPlugin().requirements();
        var vanilla = gates.get("PastelBrushMixin");
        var lootr = gates.get("PastelLootrBrushMixin");
        var pastel = Map.of("pastel", "1.1.5.5");
        assertFalse(ExactProviderMixinPlugin.supports(vanilla, Map.of()));
        assertFalse(ExactProviderMixinPlugin.supports(vanilla, Map.of("pastel", "1.1.5.6")));
        assertTrue(ExactProviderMixinPlugin.supports(vanilla, pastel));
        assertFalse(ExactProviderMixinPlugin.supports(lootr, pastel));
        assertFalse(ExactProviderMixinPlugin.supports(lootr, Map.of("lootr", "1.21.1-1.11.38.127")));
        assertFalse(ExactProviderMixinPlugin.supports(lootr, Map.of("pastel", "1.1.5.5", "lootr", "unknown")));
        assertTrue(ExactProviderMixinPlugin.supports(lootr, Map.of("pastel", "1.1.5.5", "lootr", "1.21.1-1.11.38.127")));
    }

    @Test void providerConjunctionFailsClosed() {
        var required = Map.of("occultism", "1.227.0", "neovitae", "1.1.54");
        assertFalse(ExactProviderMixinPlugin.supports(required, Map.of()));
        assertFalse(ExactProviderMixinPlugin.supports(required, Map.of("occultism", "1.227.0")));
        assertFalse(ExactProviderMixinPlugin.supports(required, Map.of("occultism", "1.227.0", "neovitae", "1.1.55")));
        assertTrue(ExactProviderMixinPlugin.supports(required, Map.of("occultism", "1.227.0", "neovitae", "1.1.54", "unrelated", "9")));
        assertTrue(ExactProviderMixinPlugin.supports(Map.of(), Map.of()));
    }
    @Test void independentlyRegisteredFeatureAddsItsOwnPolicy() {
        ExactProviderMixinPlugin extension = new ExactProviderMixinPlugin() {
            @Override protected Map<String,Map<String,String>> requirements() { return Map.of("NewFeatureMixin", Map.of()); }
        };
        assertTrue(extension.shouldApplyMixin("example.Target", "example.NewFeatureMixin"));
        assertFalse(extension.shouldApplyMixin("example.Target", "example.UnknownMixin"));
        assertTrue(new FlasksMixinPlugin().requirements().containsKey("IronsAlchemistFlaskSafetyMixin"));
    }
    @Test void allDeclaredFeatureGatesRejectMissingOrDifferentVersions() {
        for (var plugin : java.util.List.of(new FlasksMixinPlugin(), new QshopMixinPlugin(),
                new StorageMixinPlugin(), new CharmsMixinPlugin(), new CaptureMixinPlugin(),
                new InventoryBookMixinPlugin(), new PearlMixinPlugin(), new AkashicMixinPlugin(),
                new SpellbookRecoveryMixinPlugin())) {
            for (var required : plugin.requirements().values()) {
                assertTrue(ExactProviderMixinPlugin.supports(required, required));
                for (String id : required.keySet()) {
                    var missing = new java.util.HashMap<>(required);
                    missing.remove(id);
                    assertFalse(ExactProviderMixinPlugin.supports(required, missing));
                    var wrong = new java.util.HashMap<>(required);
                    wrong.put(id, "unreviewed-version");
                    assertFalse(ExactProviderMixinPlugin.supports(required, wrong));
                }
            }
        }
    }
    @Test void spellbookRecoveryRequiresBothExactNativeProviders() {
        assertEquals(Map.of("TombstoneSpellbookMixin", Map.of("tombstone", "9.5.6", "curios", "9.6.1+1.21.1")),
            new SpellbookRecoveryMixinPlugin().requirements());
    }
    @Test void pearlHookOnlyAppliesToTheReviewedProvider() {
        assertEquals(Map.of("BackportPearlTicketMixin", Map.of("vanillabackport", "1.2.2")),
                new PearlMixinPlugin().requirements());
    }
    @Test void inventoryBookHooksRequireTheSameReviewedClientProvider() {
        var provider = Map.of("improvableskills", "21.0.2");
        assertEquals(Map.of("InventoryBookAccess", provider, "InventoryBookDrawMixin", provider),
                new InventoryBookMixinPlugin().requirements());
    }
    @Test void candidateCaptureAndFlaskGatesRejectLegacyVersions() {
        var capture = new CaptureMixinPlugin().requirements();
        for (var entry : capture.entrySet()) {
            var evil = entry.getKey().startsWith("EvilCraft");
            var id = evil ? "evilcraft" : "reliquary";
            var current = evil ? "1.2.103" : "2.0.87";
            var legacy = evil ? "1.2.102" : "2.0.85";
            assertEquals(Map.of(id, current), entry.getValue());
            assertFalse(ExactProviderMixinPlugin.supports(entry.getValue(), Map.of(id, legacy)));
        }
        var flasks = new FlasksMixinPlugin().requirements();
        var iron = flasks.get("IronsAlchemistFlaskSafetyMixin");
        assertEquals(Map.of("irons_spellbooks", "1.21.1-3.16.4", "neovitae", "1.1.55"), iron);
        assertFalse(ExactProviderMixinPlugin.supports(iron, Map.of("irons_spellbooks", "1.21.1-3.16.3", "neovitae", "1.1.55")));
        assertFalse(ExactProviderMixinPlugin.supports(iron, Map.of("irons_spellbooks", "1.21.1-3.16.4", "neovitae", "1.1.54")));
        assertEquals(Map.of("occultism", "1.227.0", "neovitae", "1.1.55"), flasks.get("OccultismPartnerFlaskSafetyMixin"));
    }
    @Test void botaniaStorageRequiresExactNewPair() {
        var storage = new StorageMixinPlugin().requirements();
        for (String mixin : java.util.List.of("PortableStorageBotaniaBackedInventoryMixin", "PortableStorageMiniHandbagMenuMixin")) {
            var required = storage.get(mixin);
            assertEquals(Map.of("botania", "3.0.1", "extrabotany", "1.0.4"), required);
            assertFalse(ExactProviderMixinPlugin.supports(required, Map.of("botania", "2.0.2", "extrabotany", "1.0.4")));
            assertFalse(ExactProviderMixinPlugin.supports(required, Map.of("botania", "3.0.1")));
        }
    }
    @Test void psiMenusRequireTheirOwnReviewedVersions() {
        var gates = new PsiAssemblerMixinPlugin().requirements();
        var nativePsi = Map.of("psi", "1.21.1-110");
        var both = Map.of("psi", "1.21.1-110", "psitweaks", "1.21.1-0.10.10-hotfix");
        for (var name : java.util.List.of("PsiAssemblerMixin", "PsiAssemblerOutputMixin", "PortablePsiAssemblerMixin")) {
            var required = gates.get(name);
            assertTrue(ExactProviderMixinPlugin.supports(required, both));
            assertFalse(ExactProviderMixinPlugin.supports(required, Map.of()));
            assertFalse(ExactProviderMixinPlugin.supports(required, Map.of("psi", "1.21.1-111", "psitweaks", both.get("psitweaks"))));
        }
        assertTrue(ExactProviderMixinPlugin.supports(gates.get("PsiAssemblerMixin"), nativePsi));
        assertTrue(ExactProviderMixinPlugin.supports(gates.get("PsiAssemblerOutputMixin"), nativePsi));
        var portable = gates.get("PortablePsiAssemblerMixin");
        assertFalse(ExactProviderMixinPlugin.supports(portable, nativePsi));
        assertFalse(ExactProviderMixinPlugin.supports(portable, Map.of("psi", nativePsi.get("psi"), "psitweaks", "unknown")));
    }
}

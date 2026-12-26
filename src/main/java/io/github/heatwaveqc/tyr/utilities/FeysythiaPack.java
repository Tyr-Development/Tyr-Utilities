package io.github.heatwaveqc.tyr.utilities;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AddPackFindersEvent;

public final class FeysythiaPack {
    private FeysythiaPack() {}

    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA || !CompatibilityConfig.feysythia()
                || !matches("masterfulbotany", "1.0.3") || !matches("feywild", "5.6.4")
                || !matches("botania", "3.0.1")) return;

        event.addPackFinders(ResourceLocation.fromNamespaceAndPath("tmm_safe_spawn", "resourcepacks/feysythia"),
                PackType.SERVER_DATA, Component.literal("Feysythia regular gem recipe"),
                PackSource.BUILT_IN, true, Pack.Position.TOP);
    }

    private static boolean matches(String id, String version) {
        return ModList.get().getModContainerById(id)
                .map(mod -> version.equals(mod.getModInfo().getVersion().toString())).orElse(false);
    }
}

package io.github.heatwaveqc.tyr.utilities;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AddPackFindersEvent;

public final class CultistLootPack {
    private CultistLootPack() {}

    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA
                || !supports(version("discerning_the_eldritch"), version("irons_spellbooks"))
                || !CompatibilityConfig.cultistOminousLoot()) return;

        event.addPackFinders(ResourceLocation.fromNamespaceAndPath("tmm_safe_spawn", "resourcepacks/cultist_loot"),
                PackType.SERVER_DATA, Component.literal("Cultist Base ominous loot"),
                PackSource.BUILT_IN, true, Pack.Position.TOP);
    }

    private static String version(String id) {
        return ModList.get().getModContainerById(id)
                .map(mod -> mod.getModInfo().getVersion().toString()).orElse("");
    }

    // Recheck the provider table and potion registry before extending this pair (Utilities #55).
    static boolean supports(String eldritch, String spells) {
        return "1.4.6-1.21".equals(eldritch) && "1.21.1-3.16.4".equals(spells);
    }
}

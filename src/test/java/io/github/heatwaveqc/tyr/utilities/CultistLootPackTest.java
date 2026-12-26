package io.github.heatwaveqc.tyr.utilities;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.storage.loot.LootTable;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CultistLootPackTest {
    @Test void requiresBothAffectedVersions() {
        assertTrue(CultistLootPack.supports("1.4.6-1.21", "1.21.1-3.16.4"));
        assertFalse(CultistLootPack.supports("", "1.21.1-3.16.4"));
        assertFalse(CultistLootPack.supports("1.4.6-1.21", ""));
        assertFalse(CultistLootPack.supports("1.4.7-1.21", "1.21.1-3.16.4"));
        assertFalse(CultistLootPack.supports("1.4.6-1.21", "1.21.1-3.16.5"));
    }

    @Test void tableDecodesWithVanillaEffectStandIns() throws IOException {
        String table = "/data/discerning_the_eldritch/loot_table/spawners/cultist_base/apothic_ominous_items.json";
        assertNull(getClass().getResource(table), "The override must not load as unconditional mod data");
        try (var stream = getClass().getResourceAsStream("/resourcepacks/cultist_loot" + table)) {
            assertNotNull(stream);
            // Iron's is optional. Substitute only effect IDs so a potion lookup still fails.
            String json = new String(stream.readAllBytes(), StandardCharsets.UTF_8)
                    .replace("irons_spellbooks:blight", "minecraft:wither")
                    .replace("irons_spellbooks:rend", "minecraft:mining_fatigue")
                    .replace("irons_spellbooks:hastened", "minecraft:haste");
            var registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
            LootTable.DIRECT_CODEC.parse(registries.createSerializationContext(JsonOps.INSTANCE),
                    JsonParser.parseString(json)).getOrThrow();
        }
    }
}

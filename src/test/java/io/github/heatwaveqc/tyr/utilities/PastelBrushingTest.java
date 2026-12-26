package io.github.heatwaveqc.tyr.utilities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PastelBrushingTest {
    private static ResourceKey<LootTable> key(String id) {
        return ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.parse(id));
    }

    @Test void interruptedBrushSurvivesNativeSaveAndPaysAtMostOnce() {
        var state = Blocks.SUSPICIOUS_SAND.defaultBlockState();
        var sand = new BrushableBlockEntity(BlockPos.ZERO, state);
        PastelBrushing.remember(sand.getPersistentData(), key("minecraft:archaeology/desert_well"));
        var registries = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(
                net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
        var saved = sand.saveWithoutMetadata(registries);
        var reloaded = new BrushableBlockEntity(BlockPos.ZERO, state);
        reloaded.loadWithComponents(saved, registries);
        assertTrue(PastelBrushing.take(reloaded.getPersistentData()));
        assertFalse(PastelBrushing.take(reloaded.getPersistentData()));
        assertFalse(PastelBrushing.eligible(key("other:archaeology/desert_well")));
        assertFalse(PastelBrushing.eligible(key("minecraft:gameplay/sniffer_digging")));
        assertFalse(PastelBrushing.eligible(null));
    }

    @Test void bonusIsUncommonAndFavorsSprouts() {
        var random = RandomSource.create(1199L);
        int bonuses = 0, sprigs = 0, doubles = 0;
        for (int i = 0; i < 20000; i++) {
            var stack = PastelBrushing.roll(random, Items.OAK_SAPLING, Items.WHEAT_SEEDS);
            if (stack.isEmpty()) continue;
            bonuses++;
            assertTrue(stack.getCount() == 1 || stack.getCount() == 2);
            if (stack.getCount() == 2) doubles++;
            if (stack.is(Items.OAK_SAPLING)) sprigs++;
            else assertTrue(stack.is(Items.WHEAT_SEEDS));
        }
        assertEquals(0.05, bonuses / 20000.0, 0.01);
        assertEquals(0.25, (double) sprigs / bonuses, 0.07);
        assertEquals(0.50, (double) doubles / bonuses, 0.08);
    }
}

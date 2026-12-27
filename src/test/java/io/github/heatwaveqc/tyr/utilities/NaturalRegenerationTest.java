package io.github.heatwaveqc.tyr.utilities;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NaturalRegenerationTest {
    @Test void optInAndKnownClaimPairOnly() {
        assertFalse(NaturalRegeneration.ENABLED.getDefault());
        assertTrue(NaturalRegeneration.supported("2101.1.24", "2101.1.40"));
        assertFalse(NaturalRegeneration.supported("2101.1.25", "2101.1.40"));
        assertFalse(NaturalRegeneration.supported("2101.1.24", ""));
    }

    @Test void stackedDispersalIsOptInAndBoundedByBothSeedsAndDistinctSites() {
        var center = new BlockPos(-16, 67, 31);
        assertEquals(List.of(center), NaturalRegeneration.sites(center, NaturalRegeneration.DISPERSAL_RADIUS.getDefault(), 64));
        for (int radius : List.of(1, 2)) {
            for (int count : List.of(0, 1, 6, 9, 64)) {
                var sites = NaturalRegeneration.sites(center, radius, count);
                assertEquals(Math.min(count, 9), sites.size());
                assertEquals(sites.size(), sites.stream().distinct().count());
                if (count > 0) assertEquals(center, sites.getFirst());
                for (var pos : sites) {
                    assertEquals(center.getY(), pos.getY());
                    assertEquals(pos.equals(center) ? 0 : radius, Math.max(
                            Math.abs(pos.getX() - center.getX()), Math.abs(pos.getZ() - center.getZ())));
                }
            }
        }
    }

    @Test void plantItemsKeepTheirNativeBlocks() {
        assertSame(Blocks.WHEAT, NaturalRegeneration.plant(new ItemStack(Items.WHEAT_SEEDS)));
        assertSame(Blocks.SWEET_BERRY_BUSH, NaturalRegeneration.plant(new ItemStack(Items.SWEET_BERRIES)));
        assertSame(Blocks.CAVE_VINES, NaturalRegeneration.plant(new ItemStack(Items.GLOW_BERRIES)));
        assertSame(Blocks.BAMBOO, NaturalRegeneration.plant(new ItemStack(Items.BAMBOO)));
        assertSame(Blocks.OAK_SAPLING, NaturalRegeneration.plant(new ItemStack(Items.OAK_SAPLING)));
        assertSame(Blocks.CHORUS_FLOWER, NaturalRegeneration.plant(new ItemStack(Items.CHORUS_FLOWER)));
    }

    @Test void tagsCannotAuthorizeBuildingsTallPlantsOrModifiedItems() {
        for (var item : List.of(Items.CHEST, Items.STONE, Items.SUNFLOWER, Items.WHEAT)) {
            assertNull(NaturalRegeneration.plant(new ItemStack(item)));
        }
        var sapling = new ItemStack(Items.OAK_SAPLING);
        sapling.set(DataComponents.CUSTOM_NAME, Component.literal("Keepsake"));
        assertNull(NaturalRegeneration.plant(sapling));
    }

    @Test void onlyAquaticPlantsCanReplaceSourceWaterAndNothingReplacesVegetation() {
        var water = Blocks.WATER.defaultBlockState();
        for (var block : List.of(Blocks.KELP, Blocks.SEAGRASS)) {
            assertTrue(NaturalRegeneration.vacant(block, water));
            assertFalse(NaturalRegeneration.vacant(block, water.setValue(LiquidBlock.LEVEL, 1)));
            assertFalse(NaturalRegeneration.vacant(block, Blocks.AIR.defaultBlockState()));
            assertFalse(NaturalRegeneration.vacant(block, Blocks.SEAGRASS.defaultBlockState()));
        }
        assertTrue(NaturalRegeneration.vacant(Blocks.CACTUS, Blocks.AIR.defaultBlockState()));
        assertFalse(NaturalRegeneration.vacant(Blocks.CACTUS, water));
        assertFalse(NaturalRegeneration.vacant(Blocks.WHEAT, Blocks.SHORT_GRASS.defaultBlockState()));
    }
}

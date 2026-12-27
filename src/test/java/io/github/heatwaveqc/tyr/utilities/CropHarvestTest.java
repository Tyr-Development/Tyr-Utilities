package io.github.heatwaveqc.tyr.utilities;

import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.PitcherCropBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CropHarvestTest {
    @Test void existingHarvestAndUnverifiedClaimsTakePrecedence() {
        assertFalse(CropHarvest.ENABLED.getDefault());
        assertTrue(CropHarvest.supports(false, null));
        assertTrue(CropHarvest.supports(false, "2101.1.24"));
        assertFalse(CropHarvest.supports(false, "2101.1.25"));
        assertFalse(CropHarvest.supports(true, null));
        assertFalse(CropHarvest.supports(true, "2101.1.24"));
    }

    @Test void onlyRipeCropsResetAndCocoaKeepsItsSupport() {
        for (var block : List.of(Blocks.WHEAT, Blocks.BEETROOTS, Blocks.CARROTS, Blocks.POTATOES)) {
            var crop = (CropBlock) block;
            assertNull(CropHarvest.replant(crop.getStateForAge(crop.getMaxAge() - 1)));
            assertEquals(crop.getStateForAge(0), CropHarvest.replant(crop.getStateForAge(crop.getMaxAge())));
        }
        var pod = Blocks.COCOA.defaultBlockState().setValue(CocoaBlock.FACING, Direction.WEST);
        assertNull(CropHarvest.replant(pod.setValue(CocoaBlock.AGE, 1)));
        assertEquals(pod, CropHarvest.replant(pod.setValue(CocoaBlock.AGE, 2)));
        var wart = Blocks.NETHER_WART.defaultBlockState();
        assertNull(CropHarvest.replant(wart.setValue(NetherWartBlock.AGE, 2)));
        assertEquals(wart, CropHarvest.replant(wart.setValue(NetherWartBlock.AGE, 3)));
        assertNull(CropHarvest.replant(Blocks.SWEET_BERRY_BUSH.defaultBlockState()));
    }

    @Test void onlyTheRipePitcherBaseCanBecomeASprout() {
        var sprout = Blocks.PITCHER_CROP.defaultBlockState();
        var ripe = sprout.setValue(PitcherCropBlock.AGE, PitcherCropBlock.MAX_AGE);
        assertNull(CropHarvest.replant(sprout.setValue(PitcherCropBlock.AGE, 3)));
        assertNull(CropHarvest.replant(ripe.setValue(PitcherCropBlock.HALF, DoubleBlockHalf.UPPER)));
        assertEquals(sprout, CropHarvest.replant(ripe));
    }

    @Test void preferMainHoeThenOffhandHoeAndOtherwiseMain() {
        var hoe = new ItemStack(Items.IRON_HOE);
        assertEquals(InteractionHand.MAIN_HAND, CropHarvest.harvestHand(hoe, hoe));
        assertEquals(InteractionHand.OFF_HAND, CropHarvest.harvestHand(ItemStack.EMPTY, hoe));
        assertEquals(InteractionHand.MAIN_HAND, CropHarvest.harvestHand(ItemStack.EMPTY, ItemStack.EMPTY));
    }

    @Test void listenersCanExtendOnlyTheRemainingPayout() {
        var seed = new ItemStack(Items.WHEAT_SEEDS);
        assertTrue(CropHarvest.payout(List.of(seed), seed.copy()).isEmpty());

        var plant = new ItemStack(Items.PITCHER_PLANT);
        var payout = CropHarvest.payout(List.of(plant), ItemStack.EMPTY);
        payout.add(plant.copy());
        assertEquals(2, payout.stream().mapToInt(ItemStack::getCount).sum());
    }

    @Test void chargeJustOneSeedEvenWithSplitDropsAndRareProduce() {
        var wheat = new ItemStack(Items.WHEAT, 3);
        var seed = new ItemStack(Items.WHEAT_SEEDS);
        var more = new ItemStack(Items.WHEAT_SEEDS, 2);
        var payout = CropHarvest.payout(List.of(wheat, seed, more), more.copy());
        assertEquals(List.of(wheat, more), payout);
        assertEquals(3, wheat.getCount());
        assertEquals(2, seed.getCount() + more.getCount());

        var rare = new ItemStack(Items.POISONOUS_POTATO);
        var potatoes = new ItemStack(Items.POTATO, 5);
        CropHarvest.payout(List.of(rare, potatoes), new ItemStack(Items.POTATO));
        assertEquals(1, rare.getCount());
        assertEquals(4, potatoes.getCount());
    }
}

package io.github.heatwaveqc.tyr.utilities;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FastLeafDecayTest {
    @Test void onlyTheFirstLossOfSupportAcceleratesDecay() {
        var oak = Blocks.OAK_LEAVES.defaultBlockState();
        var supported = oak.setValue(LeavesBlock.DISTANCE, 1);
        var edge = oak.setValue(LeavesBlock.DISTANCE, 6);
        var detached = oak.setValue(LeavesBlock.DISTANCE, 7);

        assertFalse(FastLeafDecay.ENABLED.getDefault());
        assertTrue(FastLeafDecay.newlyUnsupported(edge, detached));
        assertFalse(FastLeafDecay.newlyUnsupported(supported, edge));
        assertFalse(FastLeafDecay.newlyUnsupported(detached, supported));
        assertFalse(FastLeafDecay.newlyUnsupported(detached, detached));
        assertFalse(FastLeafDecay.newlyUnsupported(edge, detached.setValue(LeavesBlock.PERSISTENT, true)));
        assertFalse(FastLeafDecay.newlyUnsupported(edge, Blocks.AIR.defaultBlockState()));
        assertFalse(FastLeafDecay.newlyUnsupported(edge, Blocks.BIRCH_LEAVES.defaultBlockState()));
        assertTrue(FastLeafDecay.newlyUnsupported(edge.setValue(LeavesBlock.WATERLOGGED, true),
                detached.setValue(LeavesBlock.WATERLOGGED, true)));
    }
}

package io.github.heatwaveqc.tyr.utilities.client;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FoliageTargetTest {
    @Test void grassDoesNotHideAWallOrFluidBehindIt() {
        var eye = new Vec3(0.5, 0.4, 0.5);
        var target = new Vec3(3.25, 0.4, 0.5);
        var context = CollisionContext.empty();
        assertTrue(FoliageTarget.clear(new Lane(Blocks.FERN.defaultBlockState()), eye, target, context));
        var wall = new Lane(Blocks.STONE.defaultBlockState());
        assertFalse(FoliageTarget.clear(wall, eye, target, context));
        assertTrue(FoliageTarget.clear(wall, eye, new Vec3(1.9, 0.4, 0.5), context));
        assertFalse(FoliageTarget.clear(new Lane(Blocks.WATER.defaultBlockState()), eye, target, context));
        assertFalse(FoliageTarget.clear(new Lane(Blocks.LAVA.defaultBlockState()), eye, target, context));
    }

    private record Lane(BlockState behindGrass) implements BlockGetter {
        @Override public int getHeight() { return 16; }
        @Override public int getMinBuildHeight() { return 0; }
        @Override public BlockEntity getBlockEntity(BlockPos pos) { return null; }
        @Override public FluidState getFluidState(BlockPos pos) { return getBlockState(pos).getFluidState(); }

        @Override public BlockState getBlockState(BlockPos pos) {
            return switch (pos.getX()) {
                case 1 -> Blocks.SHORT_GRASS.defaultBlockState();
                case 2 -> behindGrass;
                default -> Blocks.AIR.defaultBlockState();
            };
        }
    }
}

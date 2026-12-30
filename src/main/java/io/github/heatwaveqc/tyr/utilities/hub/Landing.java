package io.github.heatwaveqc.tyr.utilities.hub;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

/** Tests only the interior of a ready chunk. Real generated biomes decide, not noise samples. */
final class Landing {
    static final String WARM = "minecraft:warm_ocean";
    static final String COAST = "minecraft:warm_ocean (dry coast)";
    private Landing() {}

    static String biome(ServerLevel level, BlockPos pos) {
        return level.getBiome(pos).unwrapKey().orElseThrow().location().toString();
    }

    static boolean clear(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir()
            && level.getWorldBorder().isWithinBounds(p);
    }

    private static boolean dry(ServerLevel level, BlockPos p) {
        var state = level.getBlockState(p.below());
        return clear(level,p) && state.isFaceSturdy(level,p.below(),Direction.UP)
            && state.getFluidState().isEmpty() && !state.hasBlockEntity()
            && !state.is(BlockTags.LEAVES) && !state.is(Blocks.MAGMA_BLOCK)
            && !state.is(Blocks.CACTUS) && !state.is(Blocks.POWDER_SNOW) && !state.is(BlockTags.CAMPFIRES);
    }

    static boolean ocean(ServerLevel level, BlockPos p) {
        return level.getBiome(p).is(BiomeTags.IS_OCEAN);
    }

    private static boolean water(ServerLevel level, BlockPos p) {
        var state = level.getBlockState(p.below());
        return state.is(Blocks.WATER) && state.getFluidState().isSource() && clear(level,p);
    }

    /** Reject edges, columns without a way out and unsafe adjacent cells. */
    static boolean safe(ServerLevel level, BlockPos p, String id, boolean cave, boolean creating) {
        if (p.getY() <= level.getMinBuildHeight() || p.getY()+1 >= level.getMaxBuildHeight()
            || !clear(level,p)) return false;
        boolean coast = id.equals(COAST);
        if (!coast && !id.equals(biome(level,p))) return false;
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, p.getX(), p.getZ());
        if (cave ? top <= p.getY()+2 : top != p.getY()) return false;
        boolean marine = ocean(level,p);
        if (coast && marine) return false;
        if (marine && !cave) {
            if (creating ? !water(level,p) : !level.getBlockState(p.below()).is(Blocks.BEDROCK)) return false;
            for (var dir : Direction.Plane.HORIZONTAL) {
                BlockPos n = p.relative(dir);
                if (!water(level,n) || !id.equals(biome(level,n.relative(dir)))) return false;
            }
            return true;
        }
        if (!dry(level,p)) return false;
        if (cave && (!id.equals(biome(level,p.above())) || !id.equals(biome(level,p.below())))) return false;
        boolean exit = false, warmShore = false;
        for (var dir : Direction.Plane.HORIZONTAL) {
            BlockPos n = p.relative(dir);
            BlockPos next = n.relative(dir);
            if (coast && water(level,n) && WARM.equals(biome(level,n))) {
                warmShore = true;
                continue;
            }
            if (!dry(level,n) || (!coast && (!id.equals(biome(level,n)) || !id.equals(biome(level,next))))) return false;
            if (dry(level,next)) exit = true;
            if (coast && water(level,next) && WARM.equals(biome(level,next))) warmShore = true;
        }
        return exit && (!coast || warmShore);
    }
}

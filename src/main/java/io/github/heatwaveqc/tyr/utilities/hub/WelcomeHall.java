package io.github.heatwaveqc.tyr.utilities.hub;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Air-only procedural template. Only runs on a fresh world's already generated spawn chunks. */
final class WelcomeHall {
    private WelcomeHall() {}

    static BlockPos anchor(ServerLevel level, int radius) {
        BlockPos spawn = level.getSharedSpawnPos();
        int[][] offsets = {{0,0}, {8,0}, {-8,0}, {0,8}, {0,-8}};
        candidate: for (int[] offset : offsets) {
            int x = spawn.getX() + offset[0], z = spawn.getZ() + offset[1];
            int y = Math.max(level.getSeaLevel(), 1);
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (!level.getWorldBorder().isWithinBounds(new BlockPos(x+dx,y,z+dz))
                        || level.getChunkSource().getChunkNow((x+dx)>>4, (z+dz)>>4) == null) continue candidate;
                    y = Math.max(y, level.getHeight(Heightmap.Types.WORLD_SURFACE, x+dx, z+dz));
                }
            }
            if (y + 5 + HallPlan.ROOF + 4 < level.getMaxBuildHeight()) return new BlockPos(x, y+5, z);
        }
        throw new IllegalStateException("No clear loaded site near spawn");
    }

    static BlockPos feet(BlockPos center, HallPlan.Bay bay) {
        return center.offset(bay.x(), bay.floor()+1, bay.z());
    }

    static void build(ServerLevel level, BlockPos origin, HallPlan plan, HubOptions options) {
        BlockState wall = HubOptions.material(options.shell()).defaultBlockState();
        BlockState icing = HubOptions.material(options.icing()).defaultBlockState();
        BlockState trim = HubOptions.material(options.trim()).defaultBlockState();
        BlockState floor = HubOptions.material(options.interior()).defaultBlockState();
        BlockState light = Blocks.SEA_LANTERN.defaultBlockState();
        BlockState frame = HubOptions.material("ars_nouveau:sourcestone").defaultBlockState();
        if (!frame.is(TagKey.create(Registries.BLOCK, ResourceLocation.parse("ars_nouveau:an_decorative"))))
            throw new IllegalStateException("Ars frame tag missing");

        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        for (int i = 0; i < HallPlan.FLOORS.length; i++) {
            int start = HallPlan.FLOORS[i];
            int end = i == 4 ? HallPlan.ROOF : HallPlan.FLOORS[i+1];
            int r = plan.radius() - Math.max(0,i-1);
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                boolean edge = Math.max(Math.abs(x), Math.abs(z)) == r;
                BlockPos p = origin.offset(x, start, z);
                blocks.put(p, edge ? trim : (x%4 == 0 && z%4 == 0 ? light : floor));
                if (edge) {
                    for (int y = 1; y < end-start; y++) {
                        boolean drip = end-start-y == 3 && (x+z)%3 == 0;
                        blocks.put(p.above(y), y >= end-start-2 || drip ? icing : wall);
                    }
                }
                // Finish projecting ledges and the roof above the last gallery.
                if (edge || i == 4) blocks.put(origin.offset(x,end,z), edge ? icing : floor);
                if (edge && i == 4) blocks.put(origin.offset(x,end+1,z), (x+z)%3 == 0 ? light : trim);
            }
        }
        // Vertical access outside the 5x5 foyer. Solid backstop, each floor opens onto a ladder.
        for (int y = 1; y <= HallPlan.ROOF; y++) {
            blocks.put(origin.offset(2,y,1), y%4 == 0 ? light : floor);
            blocks.put(origin.offset(2,y,2), Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        }
        BlockPos beacon = origin.offset(2,HallPlan.ROOF+2,1);
        blocks.put(beacon.below(), trim);
        blocks.put(beacon, light);
        blocks.put(beacon.south(),Blocks.OAK_WALL_SIGN.defaultBlockState().setValue(WallSignBlock.FACING, Direction.SOUTH));
        for (HallPlan.Bay bay : plan.bays()) {
            BlockPos p = feet(origin, bay);
            blocks.put(p.below(), frame);
            blocks.put(p.above(2), frame);
            for (int side : new int[]{-1,1}) {
                BlockPos pillar = p.offset(bay.inwardZ()*side, 0, bay.inwardX()*side);
                blocks.put(pillar, frame);
                blocks.put(pillar.above(), frame);
                blocks.put(pillar.above(2), light);
            }
            Direction toward = Direction.fromDelta(bay.inwardX(), 0, bay.inwardZ());
            blocks.put(p.above(3), Blocks.OAK_WALL_SIGN.defaultBlockState()
                .setValue(WallSignBlock.FACING, toward));
        }
        for (BlockPos p : blocks.keySet()) {
            if (!level.getBlockState(p).isAir()) throw new IllegalStateException("Obstructed at " + p);
        }
        try {
            for (var entry : blocks.entrySet()) {
                if (!level.setBlock(entry.getKey(), entry.getValue(), 18))
                    throw new IllegalStateException("Failed placement at " + entry.getKey());
            }
            for (var bay : plan.bays()) label(level, origin, bay, "Searching");
            if (level.getBlockEntity(beacon.south()) instanceof SignBlockEntity warning) {
                warning.setText(new SignText().setMessage(0,Component.literal("Launch deck"))
                    .setMessage(1, Component.literal("Fall hazard"))
                    .setMessage(2, Component.literal("No wings?"))
                    .setMessage(3, Component.literal("Use portals")),true);
                warning.setWaxed(true);
                warning.setChanged();
            }
        } catch (RuntimeException failure) {
            // Every reserved point was air when this server-thread transaction began.
            for (BlockPos p : blocks.keySet()) level.setBlock(p, Blocks.AIR.defaultBlockState(), 18);
            throw failure;
        }
    }

    static void label(ServerLevel level, BlockPos origin, HallPlan.Bay bay, String state) {
        BlockPos p = feet(origin, bay).above(3);
        if (!(level.getBlockEntity(p) instanceof SignBlockEntity sign))
            throw new IllegalStateException("Missing doorway sign at " + p);
        String id = bay.id();
        SignText text = new SignText().setColor(net.minecraft.world.item.DyeColor.WHITE).setHasGlowingText(true);
        for (int i = 0; i < 3; i++) {
            String line = id.substring(Math.min(i*13,id.length()),Math.min(i*13+13,id.length()));
            text = text.setMessage(i,Component.literal(line));
        }
        sign.setText(text.setMessage(3,Component.literal(state)),true);
        sign.setWaxed(true);
        sign.setChanged();
        level.sendBlockUpdated(p, sign.getBlockState(), sign.getBlockState(), Block.UPDATE_CLIENTS);
    }
}

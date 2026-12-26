package io.github.heatwaveqc.tyr.utilities;

import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

@Mod("tmm_safe_spawn")
public final class FastLeafDecay {
    static final ModConfigSpec SPEC;
    static final ModConfigSpec.BooleanValue ENABLED;

    static {
        var builder = new ModConfigSpec.Builder();
        ENABLED = builder.comment("Decay natural leaves when their scheduled update confirms loss of support.")
                .define("enabled", false);
        SPEC = builder.build();
    }

    public FastLeafDecay(ModContainer container) {
        if (!ModList.get().isLoaded("leavesbegone")) {
            container.registerConfig(ModConfig.Type.SERVER, SPEC, "tyr-utilities-leaves-server.toml");
        }
    }

    public static boolean enabled() {
        return SPEC.isLoaded() && ENABLED.get();
    }

    public static boolean newlyUnsupported(BlockState before, BlockState after) {
        // Leave modded leaves with unrelated ongoing random ticks on their own schedule.
        return !before.isRandomlyTicking() && after.is(before.getBlock()) && after.isRandomlyTicking()
                && !after.getValue(LeavesBlock.PERSISTENT)
                && after.getValue(LeavesBlock.DISTANCE) == LeavesBlock.DECAY_DISTANCE;
    }
}

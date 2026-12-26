package io.github.heatwaveqc.tyr.utilities.mixin;

import io.github.heatwaveqc.tyr.utilities.FastLeafDecay;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LeavesBlock.class)
abstract class FastLeafDecayMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void tyr$decayAfterDistanceUpdate(BlockState before, ServerLevel level, BlockPos pos,
            RandomSource random, CallbackInfo ci) {
        if (!FastLeafDecay.enabled()) return;
        var after = level.getBlockState(pos);
        if (FastLeafDecay.newlyUnsupported(before, after) && level.getGameRules().getInt(GameRules.RULE_RANDOMTICKING) > 0) {
            after.randomTick(level, pos, random);
        }
    }
}

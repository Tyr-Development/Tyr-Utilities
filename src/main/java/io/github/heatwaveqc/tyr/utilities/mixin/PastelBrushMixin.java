package io.github.heatwaveqc.tyr.utilities.mixin;

import io.github.heatwaveqc.tyr.utilities.CompatibilityConfig;
import io.github.heatwaveqc.tyr.utilities.PastelBrushing;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BrushableBlockEntity.class)
abstract class PastelBrushMixin {
    @Shadow private ResourceKey<LootTable> lootTable;

    @Inject(method = "unpackLootTable", at = @At("HEAD"))
    private void tyr$rememberTable(Player player, CallbackInfo ci) {
        if (lootTable != null && player instanceof ServerPlayer && CompatibilityConfig.pastelBrushing()) {
            PastelBrushing.remember(((BlockEntity)(Object)this).getPersistentData(), lootTable);
        }
    }

    @Inject(method = "brush", at = @At("RETURN"))
    private void tyr$finishBrush(long time, Player player, Direction face, CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValueZ() || !(player instanceof ServerPlayer server)) return;
        var block = (BlockEntity)(Object)this;
        if (PastelBrushing.take(block.getPersistentData())) PastelBrushing.reward(server, block.getBlockPos(), face);
    }
}

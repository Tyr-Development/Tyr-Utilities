package io.github.heatwaveqc.tyr.utilities.mixin;

import io.github.heatwaveqc.tyr.utilities.keep.DeathRetention;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Prevent a second XP restore or PvP award. Corail still owns its effects and other data. */
@Pseudo
@Mixin(targets = "ovh.corail.tombstone.helper.DeathHandler", remap = false)
abstract class KeepExperienceMixin {
    @Inject(method = "storeExperience(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/damagesource/DamageSource;ZLnet/minecraft/nbt/CompoundTag;)V",
            at = @At("HEAD"), cancellable = true, remap = false)
    private void tyr$keepMatchedXp(ServerPlayer player, DamageSource source, boolean preserved,
                                    CompoundTag data, CallbackInfo ci) {
        if (DeathRetention.of(player) == DeathRetention.ITEMS_AND_XP) ci.cancel();
    }
}

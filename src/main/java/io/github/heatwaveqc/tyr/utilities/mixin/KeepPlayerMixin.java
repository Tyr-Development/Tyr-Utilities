package io.github.heatwaveqc.tyr.utilities.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.heatwaveqc.tyr.utilities.keep.DeathRetention;
import io.github.heatwaveqc.tyr.utilities.keep.KeepRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Decide before Corail accounts for XP. A canceled death leaves no new entitlement. */
@Mixin(ServerPlayer.class)
abstract class KeepPlayerMixin implements DeathRetention.Subject {
    @Unique private DeathRetention tyr$decision = DeathRetention.NONE;

    @Override public DeathRetention tyr$retention() { return tyr$decision; }

    @WrapOperation(method = "die", at = @At(value = "INVOKE", remap = false,
            target = "Lnet/neoforged/neoforge/common/CommonHooks;onLivingDeath(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;)Z"))
    private boolean tyr$startDeath(LivingEntity entity, DamageSource source, Operation<Boolean> event) {
        var previous = tyr$decision;
        tyr$decision = KeepRules.decide((ServerPlayer) entity, source);
        boolean canceled = true;
        try {
            canceled = event.call(entity, source);
            return canceled;
        } finally {
            if (canceled) tyr$decision = previous;
        }
    }

    @ModifyExpressionValue(method = "restoreFrom", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean tyr$respawn(boolean vanilla, ServerPlayer oldPlayer, boolean alive) {
        if (vanilla || alive || oldPlayer.isSpectator()) return vanilla;
        var decision = DeathRetention.of(oldPlayer);
        if (decision == DeathRetention.ITEMS_AND_XP) return true;
        if (decision == DeathRetention.ITEMS) {
            // The native true branch copies both inventory and XP. Copy only its inventory step
            // here, before NeoForge's clone event, so other XP providers remain authoritative.
            ((ServerPlayer) (Object) this).getInventory().replaceWith(oldPlayer.getInventory());
        }
        return false;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("RETURN"))
    private void tyr$saveDeath(CompoundTag player, CallbackInfo ci) {
        if (((ServerPlayer) (Object) this).isDeadOrDying()) tyr$decision.save(player);
    }

    @Inject(method = "readAdditionalSaveData", at = @At("RETURN"))
    private void tyr$loadDeath(CompoundTag player, CallbackInfo ci) {
        if (((ServerPlayer) (Object) this).isDeadOrDying() && KeepRules.enabled())
            tyr$decision = DeathRetention.read(player);
    }
}

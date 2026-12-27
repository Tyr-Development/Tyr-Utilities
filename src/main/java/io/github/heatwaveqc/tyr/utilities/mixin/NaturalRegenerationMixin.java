package io.github.heatwaveqc.tyr.utilities.mixin;

import io.github.heatwaveqc.tyr.utilities.NaturalRegeneration;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Observe only the expiration discard after every ItemExpireEvent listener has run. */
@Mixin(ItemEntity.class)
abstract class NaturalRegenerationMixin {
    @Inject(method = "tick", slice = @Slice(from = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/event/EventHooks;onItemExpire(Lnet/minecraft/world/entity/item/ItemEntity;)I")),
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;discard()V", ordinal = 0))
    private void tyr$takeRoot(CallbackInfo ci) {
        NaturalRegeneration.onExpiry((ItemEntity) (Object) this);
    }
}

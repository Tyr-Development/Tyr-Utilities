package io.github.heatwaveqc.tyr.utilities.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.heatwaveqc.tyr.utilities.keep.DeathRetention;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Match Corail's native keep-inventory paths for soulbound and grave processing. */
@Pseudo
@Mixin(targets = "ovh.corail.tombstone.event.EventHandler", remap = false)
abstract class KeepGraveMixin {
    @ModifyExpressionValue(method = {"onHandleSoulbound", "onDrops"}, at = @At(value = "INVOKE",
            target = "Lovh/corail/tombstone/helper/Helper;isRuleKeepInventory(Lnet/minecraft/world/entity/Entity;)Z"), require = 2)
    private static boolean tyr$grave(boolean vanilla, LivingDropsEvent event) {
        return vanilla || DeathRetention.of(event.getEntity()) != DeathRetention.NONE;
    }
}

package io.github.heatwaveqc.tyr.utilities.mixin;

import io.github.heatwaveqc.tyr.utilities.CompatibilityConfig;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Tick, dimension transfer and login all call this provider-local ticket helper.
 * Preserve the normal renewal interval and leave ownership and teleportation alone. */
@Mixin(targets = "com.blackgear.vanillabackport.common.api.modules.ender_pearl_persistance.EnderPearlLoaderModule", remap = false)
public abstract class BackportPearlTicketMixin {
    @Shadow @Final public static TicketType<ChunkPos> ENDER_PEARL;

    @Inject(method = "placeEnderPearlTicket(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/ChunkPos;)J",
            at = @At("HEAD"), cancellable = true, require = 1)
    private static void tyr$skipPearlTicket(CallbackInfoReturnable<Long> result) {
        if (CompatibilityConfig.disableBackportPearlTickets()) {
            result.setReturnValue(ENDER_PEARL.timeout());
        }
    }
}

package io.github.heatwaveqc.tyr.utilities.mixin;

import io.github.heatwaveqc.tyr.utilities.hub.WelcomeHub;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Only the absence of saved player data licenses a first arrival. */
@Mixin(PlayerList.class)
abstract class HubArrivalMixin {
    @Inject(method="load(Lnet/minecraft/server/level/ServerPlayer;)Ljava/util/Optional;", at=@At("RETURN"))
    private void tyr$firstArrival(ServerPlayer player, CallbackInfoReturnable<Optional<CompoundTag>> info) {
        if (info.getReturnValue().isEmpty()) WelcomeHub.firstArrival(player);
    }
}

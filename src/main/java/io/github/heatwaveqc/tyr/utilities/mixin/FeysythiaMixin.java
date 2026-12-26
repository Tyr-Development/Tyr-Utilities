package io.github.heatwaveqc.tyr.utilities.mixin;

import io.github.heatwaveqc.tyr.utilities.CompatibilityConfig;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "velrondevs.masterfulbotany.common.block.block_entity.flower.Feysythia", remap = false)
abstract class FeysythiaMixin {
    // One dust fills the entire buffer. Leave the native item update and parent transfer intact.
    @Inject(method = "tickFlower", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
            target = "Lvelrondevs/masterfulbotany/common/block/block_entity/flower/Feysythia;didWork:Z",
            shift = At.Shift.AFTER), cancellable = true, remap = false)
    private void tyr$stopAfterFill(CallbackInfo callback) {
        if (CompatibilityConfig.feysythia()) callback.cancel();
    }
}

package io.github.heatwaveqc.tyr.utilities.mixin;

import io.github.heatwaveqc.tyr.utilities.CompatibilityConfig;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.Slice;
import vazkii.psi.common.block.tile.container.slot.ValidatorSlot;

@Pseudo
@Mixin(targets = "com.moratan251.psitweaks.common.menu.PortableCADAssemblerMenu", remap = false)
abstract class PortablePsiAssemblerMixin {
    // Only the component row between output and socketable. Leave player and bullet slots alone.
    @Redirect(method = "<init>", require = 5, allow = 5,
            slice = @Slice(
                    from = @At(value = "NEW", target = "vazkii/psi/common/block/tile/container/slot/SlotCADOutput"),
                    to = @At(value = "NEW", target = "vazkii/psi/common/block/tile/container/slot/SlotSocketable")),
            at = @At(value = "NEW", target = "net/minecraft/world/inventory/Slot"))
    private static Slot tyr$componentSlot(Container inventory, int index, int x, int y) {
        return CompatibilityConfig.psiAssembler() ? new ValidatorSlot(inventory, index, x, y)
                : new Slot(inventory, index, x, y);
    }
}

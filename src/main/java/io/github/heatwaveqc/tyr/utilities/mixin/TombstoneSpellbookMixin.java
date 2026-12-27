package io.github.heatwaveqc.tyr.utilities.mixin;

import io.github.heatwaveqc.tyr.utilities.CompatibilityConfig;
import io.github.heatwaveqc.tyr.utilities.compat.SpellbookRecovery;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

/** Keep Corail in charge of retrieval, fallback, grave clearing and tag selection. */
@Pseudo
@Mixin(targets = "ovh.corail.tombstone.compatibility.CompatibilityCurio", remap = false)
abstract class TombstoneSpellbookMixin {
    @Unique private static final TagKey<Item> tyr$books =
        TagKey.create(Registries.ITEM, ResourceLocation.parse("curios:spellbook"));

    @Inject(method = "autoEquip(Ltop/theillusivec4/curios/api/type/inventory/ICurioStacksHandler;Lnet/minecraft/world/item/ItemStack;)Z",
        at = @At("HEAD"), cancellable = true, remap = false)
    private void tyr$recoverSpellbook(ICurioStacksHandler handler, ItemStack stack,
                                      CallbackInfoReturnable<Boolean> result) {
        if (!CompatibilityConfig.spellbookRecovery() || !"spellbook".equals(handler.getIdentifier())
                || !stack.is(tyr$books)) return;
        var slots = handler.getStacks();
        // False leaves Corail's grave entry untouched for its normal fallback.
        result.setReturnValue(SpellbookRecovery.place(handler.getSlots(), index -> {
            var active = handler.getActiveStates();
            return index < active.size() && Boolean.TRUE.equals(active.get(index))
                && handler.getStacks() == slots && index < slots.getSlots()
                && stack.getCount() == 1 && slots.getSlotLimit(index) >= 1
                && slots.getStackInSlot(index).isEmpty();
        }, index -> slots.isItemValid(index, stack), index -> slots.setStackInSlot(index, stack.copy())));
    }
}

package io.github.heatwaveqc.tyr.utilities.client;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

final class DurabilityTooltip {
    private static final String KEY = "item.durability";

    static void addDurability(ItemTooltipEvent event) {
        var stack = event.getItemStack();
        var lines = event.getToolTip();
        if (stack.isEmpty() || !stack.isDamageableItem() || lines.isEmpty()
                || stack.has(DataComponents.HIDE_TOOLTIP) || stack.has(DataComponents.HIDE_ADDITIONAL_TOOLTIP)) {
            return;
        }

        // Advanced tooltips only include vanilla durability when the stack is damaged.
        for (var line : lines) {
            if (hasDurability(line)) return;
        }
        int max = stack.getMaxDamage();
        if (max > 0) {
            lines.add(Component.translatable(KEY, max - stack.getDamageValue(), max)
                    .withColor(stack.getBarColor()));
        }
    }

    private static boolean hasDurability(Component line) {
        if (line.getContents() instanceof TranslatableContents translation) {
            if (KEY.equals(translation.getKey())) return true;
            for (var arg : translation.getArgs()) {
                if (arg instanceof Component nested && hasDurability(nested)) return true;
            }
        }
        for (var sibling : line.getSiblings()) {
            if (hasDurability(sibling)) return true;
        }
        return false;
    }
}

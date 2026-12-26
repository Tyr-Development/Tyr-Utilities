package io.github.heatwaveqc.tyr.utilities.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Unbreakable;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DurabilityTooltipTest {
    @Test void normalAndAdvancedHoversShowOneActualCountEvenWithoutAPlayer() {
        var tool = new ItemStack(Items.IRON_PICKAXE);
        tool.set(DataComponents.MAX_DAMAGE, 73);
        for (int damage : new int[]{0, 17, 73}) {
            tool.setDamageValue(damage);
            for (var flag : List.of(TooltipFlag.NORMAL, TooltipFlag.ADVANCED)) {
                var lines = tool.getTooltipLines(Item.TooltipContext.EMPTY, null, flag);
                var original = List.copyOf(lines);
                hover(tool, lines, flag);
                assertTrue(lines.containsAll(original));
                var counts = lines.stream().map(Component::getContents)
                        .filter(TranslatableContents.class::isInstance).map(TranslatableContents.class::cast)
                        .filter(t -> t.getKey().equals("item.durability")).toList();
                assertEquals(1, counts.size());
                assertArrayEquals(new Object[]{73 - damage, 73}, counts.getFirst().getArgs());
            }
        }
    }

    @Test void leavesWrappedProviderLineAndOtherInformationIntact() {
        var armor = new ItemStack(Items.IRON_HELMET);
        var provider = Component.empty().append(Component.translatable("item.durability", 165, 165));
        var original = List.of(armor.getHoverName(), provider, Component.literal("Extra information"));
        var lines = new ArrayList<>(original);
        hover(armor, lines, TooltipFlag.NORMAL);
        assertEquals(original, lines);
    }

    @Test void skipsHiddenUnbreakableAndNonDamageableItems() {
        var unbreakable = new ItemStack(Items.IRON_HELMET);
        unbreakable.set(DataComponents.UNBREAKABLE, new Unbreakable(true));
        var hidden = new ItemStack(Items.IRON_SWORD);
        hidden.set(DataComponents.HIDE_TOOLTIP, Unit.INSTANCE);
        var name = Component.literal("Name");
        for (var stack : List.of(ItemStack.EMPTY, new ItemStack(Items.DIRT), unbreakable, hidden)) {
            var lines = new ArrayList<Component>(List.of(name));
            hover(stack, lines, TooltipFlag.NORMAL);
            assertEquals(List.of(name), lines);
        }
    }

    private static void hover(ItemStack stack, List<Component> lines, TooltipFlag flag) {
        DurabilityTooltip.addDurability(new ItemTooltipEvent(stack, null, lines, flag, Item.TooltipContext.EMPTY));
    }
}

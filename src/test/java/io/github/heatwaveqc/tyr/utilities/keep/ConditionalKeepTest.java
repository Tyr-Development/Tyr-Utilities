package io.github.heatwaveqc.tyr.utilities.keep;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import org.junit.jupiter.api.Test;
import static io.github.heatwaveqc.tyr.utilities.keep.DeathRetention.*;
import static org.junit.jupiter.api.Assertions.*;

class ConditionalKeepTest {
    private static KeepRules.Rule parse(String json) {
        return KeepRules.Rule.parse(JsonOps.INSTANCE, JsonParser.parseString(json));
    }

    @Test void readPackRulesAndRespectDisabledBossOverride() {
        var newbie = parse("""
                {"player": {"nbt": "{Tags:['tmm_newbie']}"}, "keepExperience": true}
                """);
        assertTrue(newbie.player().isPresent());
        assertTrue(newbie.keepExperience());
        assertFalse(newbie.disabled());
        var bosses = parse("{\"disabled\":true}");
        assertFalse(bosses.matches(null, null, null));
        var killer = parse("{\"killer\":{}}");
        assertTrue(killer.keepExperience());
        assertFalse(killer.matches(null, null, null));
        assertFalse(parse("{\"damage\":{},\"keepExperience\":false}").keepExperience());
    }

    @Test void malformedPredicateDoesNotBecomeUniversal() {
        assertThrows(IllegalArgumentException.class, () -> parse("{}"));
        assertThrows(IllegalArgumentException.class, () -> parse("{\"playre\":{}}"));
        assertThrows(IllegalStateException.class, () -> parse("{\"player\":7}"));
    }

    @Test void standDownForSmartKeepOrIncompatibleHandlers() {
        for (var smart : new boolean[]{true, false}) {
            for (var corail : new String[]{null, "9.5.6", "9.5.7"}) {
                for (var curios : new String[]{null, "9.6.1+1.21.1", "9.6.2+1.21.1"}) {
                    boolean expect = !smart && !"9.5.7".equals(corail) && !"9.6.2+1.21.1".equals(curios);
                    assertEquals(expect, KeepRules.supported(smart, corail, curios));
                }
            }
        }
    }

    @Test void readExistingSaveWithoutInventingAnInventoryEntitlement() {
        var data = new CompoundTag();
        var contexts = new ListTag();
        data.put("smart_keep_inventory:deathData", contexts);
        contexts.add(StringTag.valueOf("smart_keep_inventory:experience"));
        assertEquals(NONE, read(data));
        contexts.add(StringTag.valueOf("smart_keep_inventory:inventory"));
        assertEquals(ITEMS_AND_XP, read(data));
    }

    @Test void mixedVictimsKeepIndependentSnapshots() {
        for (var first : values()) {
            for (var second : values()) {
                var old = new CompoundTag();
                var other = new CompoundTag();
                first.save(old);
                second.save(other);
                assertEquals(first, read(old));
                assertEquals(second, read(other));
                assertEquals(first, of((DeathRetention.Subject) () -> first));
                assertEquals(second, of((DeathRetention.Subject) () -> second));
                assertEquals(NONE, of(new Object()));
                assertEquals(first == NONE, old.isEmpty());
            }
        }
    }
}

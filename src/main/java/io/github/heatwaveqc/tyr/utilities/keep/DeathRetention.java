package io.github.heatwaveqc.tyr.utilities.keep;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

/** One victim's decision, retained on the dead player only, never the respawned clone. */
public enum DeathRetention {
    NONE, ITEMS, ITEMS_AND_XP;

    public interface Subject {
        DeathRetention tyr$retention();
    }

    public static DeathRetention of(Object player) {
        return player instanceof Subject subject ? subject.tyr$retention() : NONE;
    }

    // Smart Keep 1.0.1 persists a list of context IDs. Preserve an in-flight
    // respawn in either direction without serializing inventory or XP twice.
    private static final String KEY = "smart_keep_inventory:deathData";
    private static final StringTag INVENTORY = StringTag.valueOf("smart_keep_inventory:inventory");
    private static final StringTag EXPERIENCE = StringTag.valueOf("smart_keep_inventory:experience");

    public static DeathRetention read(CompoundTag player) {
        var contexts = player.getList(KEY, Tag.TAG_STRING);
        if (!contexts.contains(INVENTORY)) return NONE;
        return contexts.contains(EXPERIENCE) ? ITEMS_AND_XP : ITEMS;
    }

    public void save(CompoundTag player) {
        if (this == NONE) return;
        var contexts = new ListTag();
        contexts.add(INVENTORY);
        if (this == ITEMS_AND_XP) contexts.add(EXPERIENCE);
        player.put(KEY, contexts);
    }
}

package io.github.heatwaveqc.tyr.utilities.hub;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.saveddata.SavedData;

/** Overworld-owned checkpoint. Changing the roster never reassigns an occupied doorway. */
final class HubData extends SavedData {
    static final Factory<HubData> FACTORY = new Factory<>(HubData::new, HubData::load, null);
    static final String KEY = "tyr_welcome_hub";
    BlockPos center;
    String generator;
    long seed;
    int radius, frontier, chunks, timeouts;
    long probes, workNanos, maxNanos;
    List<String> roster;
    final java.util.Set<String> platforms = new java.util.HashSet<>();
    final Map<String, BlockPos> destinations = new HashMap<>();

    private static HubData load(CompoundTag tag, HolderLookup.Provider lookup) {
        HubData data = new HubData();
        data.center = BlockPos.of(tag.getLong("center"));
        data.seed = tag.getLong("seed");
        data.generator = tag.getString("generator");
        data.radius = tag.getInt("radius");
        data.frontier = tag.getInt("frontier");
        data.chunks = tag.getInt("chunks");
        data.timeouts = tag.getInt("timeouts");
        data.probes = tag.getLong("probes");
        data.workNanos = tag.getLong("workNanos");
        data.maxNanos = tag.getLong("maxNanos");
        data.roster = tag.getList("roster", Tag.TAG_STRING).stream().map(Tag::getAsString).toList();
        for (var id : tag.getList("platforms", Tag.TAG_STRING)) data.platforms.add(id.getAsString());
        var found = tag.getCompound("destinations");
        for (String id : found.getAllKeys()) data.destinations.put(id, BlockPos.of(found.getLong(id)));
        return data;
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        tag.putLong("center", center.asLong());
        tag.putLong("seed", seed);
        tag.putString("generator", generator);
        tag.putInt("radius", radius);
        tag.putInt("frontier", frontier);
        tag.putInt("chunks", chunks);
        tag.putInt("timeouts", timeouts);
        tag.putLong("probes", probes);
        tag.putLong("workNanos", workNanos);
        tag.putLong("maxNanos", maxNanos);
        var names = new ListTag();
        roster.forEach(id -> names.add(StringTag.valueOf(id)));
        tag.put("roster", names);
        var ocean = new ListTag();
        platforms.forEach(id -> ocean.add(StringTag.valueOf(id)));
        tag.put("platforms", ocean);
        var found = new CompoundTag();
        destinations.forEach((id, pos) -> found.putLong(id, pos.asLong()));
        tag.put("destinations", found);
        return tag;
    }
}

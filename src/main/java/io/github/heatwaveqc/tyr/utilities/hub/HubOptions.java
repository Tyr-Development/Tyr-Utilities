package io.github.heatwaveqc.tyr.utilities.hub;

import com.google.gson.Gson;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.loading.FMLPaths;

/** A missing profile never opts a world in. Loaded once before accepting players. */
record HubOptions(boolean enabled, String shell, String icing, String trim, String interior,
                  Set<String> caves, int maxRadius, int rings, int strideChunks, int maxChunks,
                  int probesPerTick, int microsPerTick) {
    static HubOptions read() throws IOException {
        var path = FMLPaths.CONFIGDIR.get().resolve("tyr-welcome-hub.json");
        if (!Files.isRegularFile(path)) return null;
        try (var reader = Files.newBufferedReader(path)) {
            var p = new Gson().fromJson(reader, HubOptions.class);
            if (p == null || !p.enabled) return null;
            if (p.caves == null || p.maxRadius < 8 || p.maxRadius > 16 ||
                p.rings < 1 || p.rings > 128 || p.strideChunks < 2 || p.strideChunks > 16 ||
                p.maxChunks < 1 || p.maxChunks > 1024 || p.probesPerTick < 1 ||
                p.probesPerTick > 128 || p.microsPerTick < 50 || p.microsPerTick > 5000)
                throw new IllegalArgumentException("Invalid hub limits or cave list");
            return p;
        }
    }

    static Block material(String id) {
        Block block = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id))
            .orElseThrow(() -> new IllegalArgumentException("Unknown hub block " + id));
        if (!block.defaultBlockState().isSolidRender(net.minecraft.world.level.EmptyBlockGetter.INSTANCE,
                net.minecraft.core.BlockPos.ZERO) || block.defaultBlockState().hasBlockEntity())
            throw new IllegalArgumentException("Expected an opaque solid hub block without a block entity: " + id);
        return block;
    }
}

package io.github.heatwaveqc.tyr.utilities.worldgen;

import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;
import java.util.zip.ZipFile;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.ServerPacksSource;
import static io.github.heatwaveqc.tyr.utilities.worldgen.InfinityRouter.*;

/** Opt-in 1.21.1 tall terrain trial. Rebuild the independent cave climate from
 * the vanilla pack before Lithosphere can override shared density keys. */
final class LithosphereRouter {
    static final String SHA512="7dc6b4d03091c63dcaf238948120236c72c67167516ae0148c31d371e7d8776c6e62da5e6e8549397b20f78c39f8a4f4c77057eecf4bf135c1bf8da574b0444a";
    static final ResourceLocation DIMENSION=ResourceLocation.parse("minecraft:dimension_type/overworld.json");
    private static final String PREFIX="tyr_utilities:infinity/";
    private static final String TEMPERATURE="tyr_utilities:infinity_temperature";
    private static final String DENSITY="worldgen/density_function/";
    private final Map<ResourceLocation,byte[]> files=new HashMap<>();
    private final PackResources vanilla;

    private LithosphereRouter(PackResources vanilla) { this.vanilla=vanilla; }

    static Map<ResourceLocation,byte[]> generate(JsonObject contract,Map<String,Path> installed,
                                                 Set<String> ids) throws IOException {
        require(ids.contains("mr_lithosphere")&&!ids.contains("tectonic"),"expected Lithosphere alone");
        var paths=verifiedProviders(contract,installed,ids,"lithosphere");
        for(var item:contract.getAsJsonArray("providers")) {
            var row=item.getAsJsonObject();
            if(row.get("slug").getAsString().equals("lithosphere"))
                require(SHA512.equals(row.get("sha512").getAsString()),"unreviewed Lithosphere version");
        }
        try(var cave=new ZipFile(paths.get("infinity-cave").toFile());
            var terrain=new ZipFile(paths.get("lithosphere").toFile());
            var original=ServerPacksSource.createVanillaPackSource()) {
            return new LithosphereRouter(original).compose(contract,
                read(cave,"resourcepacks/infinity_cave/"+TARGET),
                read(cave,"resourcepacks/infinity_cave/data/minecraft/dimension_type/overworld.json"),
                read(terrain,"data/minecraft/worldgen/noise_settings/overworld.json"));
        }
    }

    private Map<ResourceLocation,byte[]> compose(JsonObject contract,JsonObject deep,JsonObject dimension,
                                                 JsonObject upper) throws IOException {
        require(dimension.get("min_y").getAsInt()==-128 && dimension.get("height").getAsInt()==448
                && dimension.get("logical_height").getAsInt()==448,"unexpected cave dimension");
        require(upper.get("noise").equals(obj("min_y",-64,"height",576,"size_horizontal",1,"size_vertical",2))
                && upper.getAsJsonObject("noise_router").keySet().equals(deep.getAsJsonObject("noise_router").keySet()),
                "unreviewed Lithosphere router");
        var climate=deep.getAsJsonObject("noise_router");
        for(String field:List.of("continents","erosion","ridges","depth","temperature"))
            climate.add(field,isolate(climate.get(field),field));
        put(ResourceLocation.parse("tyr_utilities:worldgen/noise/infinity_temperature.json"),
                original("worldgen/noise/temperature.json"));

        // Normalize only the fields checked separately above for the existing C3 splice.
        var spawn=upper.get("spawn_target");
        upper.add("spawn_target",deep.get("spawn_target"));
        upper.getAsJsonObject("noise").addProperty("height",384);
        upper.getAsJsonObject("noise_router").add("preliminary_surface_level",JsonNull.INSTANCE);
        var result=makeSettings(deep,upper);
        result.add("spawn_target",spawn);
        result.getAsJsonObject("noise").addProperty("height",640);
        dimension.addProperty("height",640);
        dimension.addProperty("logical_height",640);
        put(DIMENSION,dimension);
        files.put(InfinityRouterPack.RESOURCE,checkedBytes(contract,result));
        return Map.copyOf(files);
    }

    private void put(ResourceLocation key,JsonElement json) {
        files.put(key,json.toString().getBytes(StandardCharsets.UTF_8));
    }

    private JsonElement original(String path) throws IOException {
        var input=vanilla.getResource(PackType.SERVER_DATA,ResourceLocation.fromNamespaceAndPath("minecraft",path));
        require(input!=null,"missing vanilla climate resource "+path);
        try(var reader=new InputStreamReader(input.get(),StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader);
        }
    }

    private JsonElement isolate(JsonElement value,String field) throws IOException {
        if(value.isJsonObject()) {
            var copy=new JsonObject();
            for(var entry:value.getAsJsonObject().entrySet())
                copy.add(entry.getKey(),isolate(entry.getValue(),entry.getKey()));
            return copy;
        }
        if(value.isJsonArray()) {
            var copy=new JsonArray();
            for(var child:value.getAsJsonArray()) copy.add(isolate(child,field));
            return copy;
        }
        if(!value.isJsonPrimitive()||!value.getAsJsonPrimitive().isString()) return value;
        String id=value.getAsString();
        if("noise".equals(field)) return id.equals("minecraft:temperature") ? new JsonPrimitive(TEMPERATURE) : value;
        if(!id.startsWith("minecraft:")||"type".equals(field)) return value;
        String suffix=id.substring("minecraft:".length());
        // Some arguments (notably shift_a/shift_b's minecraft:offset) are noise
        // keys. Only clone entries actually present in the density registry.
        var source=ResourceLocation.fromNamespaceAndPath("minecraft",DENSITY+suffix+".json");
        if(vanilla.getResource(PackType.SERVER_DATA,source)==null) return value;
        var dest=ResourceLocation.parse("tyr_utilities:"+DENSITY+"infinity/"+suffix+".json");
        if(!files.containsKey(dest)) put(dest,isolate(original(DENSITY+suffix+".json"),""));
        return new JsonPrimitive(PREFIX+suffix);
    }
}

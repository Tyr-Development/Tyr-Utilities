package io.github.heatwaveqc.tyr.utilities.candles;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;

/** No behavior until a data pack opts in by defining a candle ritual. */
@Mod("tmm_safe_spawn")
public final class CandleCompatibility {
    public CandleCompatibility(IEventBus bus) {
        var mods = ModList.get();
        var occultism = mods.getModContainerById("occultism");
        var hexerei = mods.getModContainerById("hexerei");
        if (occultism.isEmpty() || hexerei.isEmpty()) return;
        var hex = hexerei.get().getModInfo();
        if (supports(occultism.get().getModInfo().getVersion().toString(), hex.getVersion().toString(),
                hex.getOwningFile().getFile().getFileName())) {
            CandleRitual.register(bus);
        }
    }

    static boolean supports(String occultism, String hexerei, String file) {
        // Hexerei 0.5.0.3 reports only 0.5 to the loader.
        return "1.227.0".equals(occultism) && "0.5".equals(hexerei) && "hexerei-0.5.0.3.jar".equals(file);
    }
}

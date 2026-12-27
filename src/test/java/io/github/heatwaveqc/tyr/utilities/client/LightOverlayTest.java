package io.github.heatwaveqc.tyr.utilities.client;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LightOverlayTest {
    @Test void differentiateSkyExposureOnlyOnUnlitSpawnableGround() {
        var stone = Blocks.STONE.defaultBlockState();
        var air = Blocks.AIR.defaultBlockState();
        int dark = marker(stone, air, 0, 0);
        int skylit = marker(stone, air, 0, 15);
        assertNotEquals(0, dark);
        assertNotEquals(0, skylit);
        assertNotEquals(dark, skylit);
        assertEquals(0, marker(stone, air, 1, 0));
        assertEquals(0, marker(air, air, 0, 0));
        assertEquals(0, marker(stone, stone, 0, 0));
        assertEquals(0, marker(stone, Blocks.WATER.defaultBlockState(), 0, 0));
    }

    // Supply only the world data. The game evaluates the zombie placement rule.
    private static int marker(BlockState floor, BlockState above, int block, int sky) {
        var level = (LevelReader) Proxy.newProxyInstance(LevelReader.class.getClassLoader(),
                new Class<?>[]{LevelReader.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "getWorldBorder" -> new WorldBorder();
                    case "getBrightness" -> args[0] == LightLayer.BLOCK ? block : sky;
                    case "getBlockState" -> switch (((BlockPos) args[0]).getY()) {
                        case -1 -> floor;
                        case 1 -> above;
                        default -> Blocks.AIR.defaultBlockState();
                    };
                    case "getFluidState" -> ((LevelReader) proxy).getBlockState((BlockPos) args[0]).getFluidState();
                    default -> InvocationHandler.invokeDefault(proxy, method, args);
                });
        return LightOverlay.groundLight(level, BlockPos.ZERO);
    }
}

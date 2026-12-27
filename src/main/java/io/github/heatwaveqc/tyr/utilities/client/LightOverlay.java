package io.github.heatwaveqc.tyr.utilities.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.lwjgl.glfw.GLFW;

/** Marks unlit zombie ground sites. Sky exposure is independent of time and client brightness. */
final class LightOverlay {
    private record Mark(BlockPos pos, int color) {}

    private final List<Mark> marks = new ArrayList<>();
    private boolean visible;
    private int refresh;

    static void register(ModConfigSpec.Builder builder, IEventBus bus) {
        var enabled = builder.comment("Allow the light overlay key to show unlit ground. Restart after changing.")
                .define("enableLightOverlay", false);
        var radius = builder.comment("Horizontal range in blocks. Checks three blocks above and below.")
                .defineInRange("lightOverlayRadius", 8, 1, 16);
        if (ModList.get().isLoaded("moreoverlays")) return;
        bus.addListener(RegisterKeyMappingsEvent.class, event -> {
            if (!enabled.get()) return;
            var key = new KeyMapping("key.tyr_utilities.light", KeyConflictContext.IN_GAME,
                    InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F7, "key.categories.gameplay");
            event.register(key);
            var overlay = new LightOverlay();
            NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, tick -> {
                var game = Minecraft.getInstance();
                if (game.player == null || game.level == null) return;
                while (key.consumeClick()) {
                    overlay.visible = !overlay.visible;
                    game.player.displayClientMessage(Component.translatable(overlay.visible
                            ? "message.tyr_utilities.light.legend" : "message.tyr_utilities.light.off"), true);
                    overlay.refresh = 0;
                }
                if (!overlay.visible || game.isPaused()) return;
                if (overlay.refresh-- <= 0) {
                    overlay.scan(game.level, game.player.blockPosition(), radius.get());
                    overlay.refresh = 9;
                }
            });
            NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.class, overlay::render);
            NeoForge.EVENT_BUS.addListener(LevelEvent.Unload.class, unload -> {
                if (unload.getLevel().isClientSide()) {
                    overlay.visible = false;
                    overlay.marks.clear();
                }
            });
        });
    }

    private void scan(LevelReader level, BlockPos center, int radius) {
        marks.clear();
        var pos = new BlockPos.MutableBlockPos();
        int bottom = Math.max(level.getMinBuildHeight() + 1, center.getY() - 3);
        int top = Math.min(level.getMaxBuildHeight() - 2, center.getY() + 3);
        for (int x = center.getX() - radius; x <= center.getX() + radius; x++) {
            for (int z = center.getZ() - radius; z <= center.getZ() + radius; z++) {
                var chunk = level.getChunk(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z),
                        ChunkStatus.FULL, false);
                if (chunk == null) continue;
                for (int y = bottom; y <= top; y++) {
                    pos.set(x, y, z);
                    if (!chunk.getBlockState(pos).isAir() || chunk.getBlockState(pos.below()).isAir()) continue;
                    int color = groundLight(level, pos);
                    if (color != 0) marks.add(new Mark(pos.immutable(), color));
                }
            }
        }
    }

    static int groundLight(LevelReader level, BlockPos pos) {
        if (level.getBrightness(LightLayer.BLOCK, pos) != 0
                || !SpawnPlacementTypes.ON_GROUND.isSpawnPositionOk(level, pos, EntityType.ZOMBIE)) return 0;
        return level.getBrightness(LightLayer.SKY, pos) == 0 ? 0xffff4040 : 0xffffdf30;
    }

    private void render(RenderLevelStageEvent event) {
        if (!visible || marks.isEmpty() || event.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES
                || Minecraft.getInstance().options.hideGui) return;
        var camera = event.getCamera().getPosition();
        var pose = event.getPoseStack().last();
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        var lines = buffers.getBuffer(RenderType.lines());
        for (var mark : marks) {
            float x = (float) (mark.pos.getX() + 0.5 - camera.x);
            float y = (float) (mark.pos.getY() + 0.015 - camera.y);
            float z = (float) (mark.pos.getZ() + 0.5 - camera.z);
            diagonal(lines, pose, x, y, z, 1, mark.color);
            diagonal(lines, pose, x, y, z, -1, mark.color);
        }
        buffers.endBatch(RenderType.lines());
    }

    private static void diagonal(VertexConsumer lines, PoseStack.Pose pose, float x, float y, float z, int sign, int color) {
        lines.addVertex(pose, x - 0.35f, y, z - sign * 0.35f).setColor(color).setNormal(pose, 0.707f, 0, sign * 0.707f);
        lines.addVertex(pose, x + 0.35f, y, z + sign * 0.35f).setColor(color).setNormal(pose, 0.707f, 0, sign * 0.707f);
    }
}

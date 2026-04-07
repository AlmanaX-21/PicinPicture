package me.almana.picinpicture;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import java.lang.reflect.Field;
import java.util.UUID;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import org.lwjgl.opengl.GL11;

public class PipWorldCapture {

    static boolean capturing = false;
    static UUID hiddenPlayerUUID = null;
    private static Field mainRenderTargetField;

    // find render target field via reflection
    static {
        for (Field f : Minecraft.class.getDeclaredFields()) {
            if (f.getType() == RenderTarget.class) {
                mainRenderTargetField = f;
                mainRenderTargetField.setAccessible(true);
                break;
            }
        }
    }

    public static void onRenderTickStart(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.START) return;
        if (capturing) return;
        if (!PipPlayerTracker.enabled) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        float partialTick = event.renderTickTime;

        for (PipState pip : PipPlayerTracker.watched) {
            if (!pip.visible) continue;

            int freq = PipConfig.INSTANCE.updateFrequency.get();
            if (freq > 0 && pip.ticksSinceCapture++ < freq) continue;
            pip.ticksSinceCapture = 0;

            capturePlayerView(mc, pip, partialTick);
        }
    }

    private static void capturePlayerView(Minecraft mc, PipState pip, float partialTick) {
        if (mainRenderTargetField == null) return;

        AbstractClientPlayer localTarget = PipPlayerTracker.findPlayer(pip.playerName);

        boolean useLocalEntity = localTarget != null;
        boolean useSyncData = pip.hasSyncData && !pip.isSyncStale();

        if (!useLocalEntity && !useSyncData) return;

        double targetX, targetZ;
        if (useLocalEntity) {
            targetX = localTarget.getX();
            targetZ = localTarget.getZ();
        } else {
            targetX = pip.syncedX;
            targetZ = pip.syncedZ;
        }

        // skip if beyond render distance
        int renderDist = mc.options.renderDistance().get() * 16;
        double dx = mc.player.getX() - targetX;
        double dz = mc.player.getZ() - targetZ;
        if (dx * dx + dz * dz > (double) renderDist * renderDist) {
            pip.chunksUnloaded = true;
            return;
        }
        pip.chunksUnloaded = false;

        int fbWidth = mc.getWindow().getWidth();
        int fbHeight = mc.getWindow().getHeight();
        pip.ensureFramebuffer(fbWidth, fbHeight);

        Entity savedCamera = mc.getCameraEntity();
        CameraType savedCameraType = mc.options.getCameraType();
        boolean savedHideGui = mc.options.hideGui;
        RenderTarget mainTarget = mc.getMainRenderTarget();

        int[] savedViewport = new int[4];
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, savedViewport);

        // swap to pip framebuffer and camera
        capturing = true;
        try {
            setMainRenderTarget(mc, pip.framebuffer);

            if (useLocalEntity) {
                mc.setCameraEntity(localTarget);
                // hide player model in first person
                if (pip.viewMode == 0) {
                    hiddenPlayerUUID = localTarget.getUUID();
                }
            } else {
                mc.setCameraEntity(mc.player);
                if (pip.viewMode == 0) {
                    hiddenPlayerUUID = mc.player.getUUID();
                }
            }

            mc.options.setCameraType(CameraType.values()[pip.viewMode]);
            mc.options.hideGui = true;

            pip.framebuffer.clear(Minecraft.ON_OSX);
            pip.framebuffer.bindWrite(true);

            mc.gameRenderer.renderLevel(partialTick, net.minecraft.Util.getNanos(), new com.mojang.blaze3d.vertex.PoseStack());
        } finally {
            // restore original state
            hiddenPlayerUUID = null;
            mc.setCameraEntity(savedCamera);
            mc.options.setCameraType(savedCameraType);
            mc.options.hideGui = savedHideGui;

            setMainRenderTarget(mc, mainTarget);
            mainTarget.bindWrite(true);

            RenderSystem.viewport(savedViewport[0], savedViewport[1], savedViewport[2], savedViewport[3]);

            capturing = false;
        }
    }

    private static void setMainRenderTarget(Minecraft mc, RenderTarget target) {
        try {
            mainRenderTargetField.set(mc, target);
        } catch (IllegalAccessException ignored) {
        }
    }

    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        if (hiddenPlayerUUID != null
                && event.getEntity().getUUID().equals(hiddenPlayerUUID)) {
            event.setCanceled(true);
        }
    }
}

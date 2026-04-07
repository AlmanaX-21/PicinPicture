package me.almana.picinpicture;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import net.minecraft.client.Minecraft;

public class PipState {

    public final String playerName;

    public int viewMode;
    public int animationTick;
    public boolean visible;
    public RenderTarget framebuffer;
    public int ticksSinceCapture;

    public int posX;
    public int posY;
    public int width;
    public int height;
    public boolean customPosition;

    public double syncedX, syncedY, syncedZ;
    public float syncedYaw, syncedPitch, syncedHeadYaw;
    public boolean syncedSneaking, syncedSprinting;
    public String syncedDimension = "";
    public long lastSyncTick;
    public boolean hasSyncData;

    public double prevSyncedX, prevSyncedY, prevSyncedZ;
    public float prevSyncedYaw, prevSyncedPitch;

    public boolean serverApproved;
    public boolean pendingRequest;
    public String denyReason = "";
    public boolean chunksUnloaded;
    public boolean wasVisible;

    public boolean feedbackVisibleSent;
    public boolean feedbackInvisibleSent;
    public boolean feedbackApprovedSent;

    public PipState(String playerName) {
        this.playerName = playerName;
        this.viewMode = PipConfig.INSTANCE.defaultView.get();
    }

    public void applySyncData(double x, double y, double z,
                              float yaw, float pitch, float headYaw,
                              boolean sneaking, boolean sprinting, String dimension) {
        prevSyncedX = syncedX;
        prevSyncedY = syncedY;
        prevSyncedZ = syncedZ;
        prevSyncedYaw = syncedYaw;
        prevSyncedPitch = syncedPitch;

        syncedX = x;
        syncedY = y;
        syncedZ = z;
        syncedYaw = yaw;
        syncedPitch = pitch;
        syncedHeadYaw = headYaw;
        syncedSneaking = sneaking;
        syncedSprinting = sprinting;
        syncedDimension = dimension;
        lastSyncTick = System.currentTimeMillis();
        hasSyncData = true;
    }

    public double lerpX(float partialTick) {
        if (!hasSyncData) return syncedX;
        return prevSyncedX + (syncedX - prevSyncedX) * partialTick;
    }

    public double lerpY(float partialTick) {
        if (!hasSyncData) return syncedY;
        return prevSyncedY + (syncedY - prevSyncedY) * partialTick;
    }

    public double lerpZ(float partialTick) {
        if (!hasSyncData) return syncedZ;
        return prevSyncedZ + (syncedZ - prevSyncedZ) * partialTick;
    }

    // wrap angle to shortest path
    public float lerpYaw(float partialTick) {
        if (!hasSyncData) return syncedYaw;
        float diff = syncedYaw - prevSyncedYaw;
        while (diff > 180) diff -= 360;
        while (diff < -180) diff += 360;
        return prevSyncedYaw + diff * partialTick;
    }

    public float lerpPitch(float partialTick) {
        if (!hasSyncData) return syncedPitch;
        return prevSyncedPitch + (syncedPitch - prevSyncedPitch) * partialTick;
    }

    public void ensureFramebuffer(int w, int h) {
        if (w < 64) w = 64;
        if (h < 36) h = 36;

        if (framebuffer == null) {
            framebuffer = new TextureTarget(w, h, true, Minecraft.ON_OSX);
            return;
        }

        if (framebuffer.width != w || framebuffer.height != h) {
            framebuffer.resize(w, h, Minecraft.ON_OSX);
        }
    }

    public void destroyFramebuffer() {
        if (framebuffer != null) {
            framebuffer.destroyBuffers();
            framebuffer = null;
        }
    }

    public float computeOpacity(boolean selected) {
        int transparency = PipConfig.INSTANCE.transparency.get();
        int mode = PipConfig.INSTANCE.transparencyMode.get();

        // 0=constant, 1=opaque when selected, 2=inverse
        float base = transparency / 100f;
        float alpha;
        if (mode == 1) {
            alpha = selected ? 1.0f : base;
        } else if (mode == 2) {
            alpha = selected ? base : 1.0f;
        } else {
            alpha = base;
        }

        // sqrt easing for fade in
        if (PipConfig.INSTANCE.showAnimation.get() && animationTick < 10) {
            float progress = animationTick / 10f;
            alpha *= (float) Math.sqrt(progress);
        }

        return alpha;
    }

    public void tickAnimation() {
        if (PipPlayerTracker.enabled && visible) {
            if (animationTick < 10) animationTick++;
        } else if (!PipPlayerTracker.enabled) {
            if (animationTick > 0) animationTick--;
        }
    }

    public boolean isSyncStale() {
        return System.currentTimeMillis() - lastSyncTick > 5000;
    }
}

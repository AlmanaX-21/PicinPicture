package me.almana.picinpicture;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.TickEvent;
import org.joml.Matrix4f;

public class PipOverlayRenderer {

    private static final int GAP = 4;
    private static final float MARGIN_RATIO = 0.02f;
    static final int RESIZE_HANDLE = 8;

    public static void onRenderTickEnd(TickEvent.RenderTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (PipWorldCapture.capturing) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        boolean enabled = PipPlayerTracker.enabled;
        boolean showIcons = PipConfig.INSTANCE.showIconsWhenDisabled.get();
        if (!enabled && !showIcons) return;
        if (PipPlayerTracker.watched.isEmpty()) return;

        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();

        computeDefaultLayout(screenW, screenH);
        PipInteraction.tickDrag();

        GuiGraphics graphics = new GuiGraphics(mc, mc.renderBuffers().bufferSource());

        for (int i = 0; i < PipPlayerTracker.watched.size(); i++) {
            PipState pip = PipPlayerTracker.watched.get(i);
            boolean selected = (i == PipPlayerTracker.selectedIndex) && enabled;
            float alpha = pip.computeOpacity(selected);
            if (alpha <= 0.01f) continue;

            drawPip(graphics, pip, selected, alpha, screenW, screenH);
        }

        graphics.flush();
    }

    private static void drawPip(GuiGraphics graphics, PipState pip, boolean selected, float alpha, int screenW, int screenH) {
        int x = pip.posX;
        int y = pip.posY;
        int w = pip.width;
        int h = pip.height;

        int border = PipConfig.INSTANCE.borderThickness.get();
        int borderRgb = selected ? PipConfig.INSTANCE.borderColorSelected.get() : PipConfig.INSTANCE.borderColor.get();
        int borderAlpha = (int) (alpha * 255) << 24;
        int bc = (borderRgb & 0x00FFFFFF) | borderAlpha;

        graphics.fill(x - border, y - border, x + w + border, y, bc);
        graphics.fill(x - border, y + h, x + w + border, y + h + border, bc);
        graphics.fill(x - border, y, x, y + h, bc);
        graphics.fill(x + w, y, x + w + border, y + h, bc);

        if (pip.chunksUnloaded && pip.visible) {
            int bgAlpha = (int) (alpha * 255) << 24;
            graphics.fill(x, y, x + w, y + h, 0xFFFFFF | bgAlpha);
            drawUnloadedPlaceholder(graphics, pip, x, y, w, h, alpha);
        } else if (pip.framebuffer != null && pip.visible) {
            drawFramebufferTexture(pip, x, y, w, h, alpha);
        } else {
            int bgAlpha = (int) (alpha * 180) << 24;
            graphics.fill(x, y, x + w, y + h, bgAlpha);
            drawStatusText(graphics, pip, x, y, w, h, alpha);
        }

        if (PipConfig.INSTANCE.showPlayerName.get()) {
            Font font = Minecraft.getInstance().font;
            Component name = Component.literal(pip.playerName);
            int textWidth = font.width(name);
            int textX = x + (w - textWidth) / 2;
            int textY = y + h + border + 1;
            int textAlpha = (int) (alpha * 255) << 24;
            graphics.drawString(font, name, textX, textY, 0xFFFFFF | textAlpha, true);
        }

        if (selected || PipKeybinds.editMode) {
            drawResizeHandle(graphics, x + w - RESIZE_HANDLE, y + h - RESIZE_HANDLE, RESIZE_HANDLE, alpha);
        }
    }

    private static void drawStatusText(GuiGraphics graphics, PipState pip, int x, int y, int w, int h, float alpha) {
        Font font = Minecraft.getInstance().font;
        int textAlpha = (int) (alpha * 255) << 24;
        int color = 0xAAAAAA | textAlpha;

        Component status;
        if (pip.pendingRequest) {
            status = Component.translatable("pip.overlay.connecting");
        } else if (!pip.serverApproved && PipPlayerTracker.serverConnected && !pip.denyReason.isEmpty()) {
            status = Component.translatable("pip.overlay.denied");
            color = 0xFF5555 | textAlpha;
        } else if (pip.hasSyncData && !pip.syncedDimension.isEmpty()) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                String clientDim = mc.level.dimension().location().toString();
                if (!clientDim.equals(pip.syncedDimension)) {
                    status = Component.translatable("pip.overlay.otherDimension");
                    color = 0xFFAA00 | textAlpha;
                } else {
                    status = Component.translatable("pip.overlay.outOfRange");
                }
            } else {
                status = Component.translatable("pip.overlay.offline");
            }
        } else {
            status = Component.translatable("pip.overlay.offline");
        }

        int textWidth = font.width(status);
        int textX = x + (w - textWidth) / 2;
        int textY = y + (h - font.lineHeight) / 2;
        graphics.drawString(font, status, textX, textY, color, false);
    }

    private static void drawUnloadedPlaceholder(GuiGraphics graphics, PipState pip, int x, int y, int w, int h, float alpha) {
        Font font = Minecraft.getInstance().font;
        int textAlpha = (int) (alpha * 255) << 24;

        Component label = Component.translatable("pip.overlay.tooFar");
        int labelW = font.width(label);
        int labelX = x + (w - labelW) / 2;
        int labelY = y + (h - font.lineHeight) / 2;
        graphics.drawString(font, label, labelX, labelY, 0x000000 | textAlpha, false);
    }

    private static void drawFramebufferTexture(PipState pip, int x, int y, int w, int h, float alpha) {
        int bgAlpha = (int) (alpha * 255) << 24;
        GuiGraphics bgGraphics = new GuiGraphics(Minecraft.getInstance(), Minecraft.getInstance().renderBuffers().bufferSource());
        bgGraphics.fill(x, y, x + w, y + h, bgAlpha);
        bgGraphics.flush();

        RenderSystem.setShaderTexture(0, pip.framebuffer.getColorTextureId());
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1f, 1f, 1f, alpha);

        // ortho projection matching gui scale
        Matrix4f matrix = new Matrix4f().setOrtho(0,
                Minecraft.getInstance().getWindow().getGuiScaledWidth(),
                Minecraft.getInstance().getWindow().getGuiScaledHeight(),
                0, 1000, 3000);
        RenderSystem.setProjectionMatrix(matrix, VertexSorting.ORTHOGRAPHIC_Z);

        // UVs flipped vertically for framebuffer
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.vertex(x, y + h, -2000).uv(0, 0).endVertex();
        buffer.vertex(x + w, y + h, -2000).uv(1, 0).endVertex();
        buffer.vertex(x + w, y, -2000).uv(1, 1).endVertex();
        buffer.vertex(x, y, -2000).uv(0, 1).endVertex();
        BufferUploader.drawWithShader(buffer.end());

        RenderSystem.setShaderColor(1f, 1f, 1f, 1f);
        RenderSystem.disableBlend();
    }

    private static void drawResizeHandle(GuiGraphics graphics, int x, int y, int size, float alpha) {
        int color = (int) (alpha * 200) << 24 | 0xCCCCCC;
        for (int i = 0; i < 3; i++) {
            int offset = i * 3;
            graphics.fill(x + size - 1 - offset, y + size - 1, x + size - offset, y + offset, color);
        }
    }

    static void computeDefaultLayout(int screenW, int screenH) {
        int count = PipPlayerTracker.watched.size();
        if (count == 0) return;

        int pictureSize = PipConfig.INSTANCE.pictureSize.get();
        int corner = PipConfig.INSTANCE.corner.get();
        int alignment = PipConfig.INSTANCE.alignment.get();
        int marginX = (int) (screenW * MARGIN_RATIO);
        int marginY = (int) (screenH * MARGIN_RATIO);

        int baseW = Math.min(screenW, screenH) * pictureSize / 100;
        int baseH = baseW * 9 / 16;

        if (alignment == 1) {
            int totalW = count * baseW + (count - 1) * GAP;
            if (totalW > screenW * 0.96) {
                baseW = (int) ((screenW * 0.96 - (count - 1) * GAP) / count);
                baseH = baseW * 9 / 16;
            }
        } else {
            int totalH = count * baseH + (count - 1) * GAP;
            if (totalH > screenH * 0.96) {
                baseH = (int) ((screenH * 0.96 - (count - 1) * GAP) / count);
                baseW = baseH * 16 / 9;
            }
        }

        if (baseW < 64) baseW = 64;
        if (baseH < 36) baseH = 36;

        int totalW = alignment == 1 ? count * baseW + (count - 1) * GAP : baseW;
        int totalH = alignment == 2 ? count * baseH + (count - 1) * GAP : baseH;

        // numpad layout to grid position
        int anchorX, anchorY;
        int col = ((corner - 1) % 3);
        int row = ((corner - 1) / 3);

        if (col == 0) anchorX = marginX;
        else if (col == 1) anchorX = (screenW - totalW) / 2;
        else anchorX = screenW - totalW - marginX;

        if (row == 0) anchorY = screenH - totalH - marginY;
        else if (row == 1) anchorY = (screenH - totalH) / 2;
        else anchorY = marginY;

        for (int i = 0; i < count; i++) {
            PipState pip = PipPlayerTracker.watched.get(i);
            if (pip.customPosition) continue;

            pip.width = baseW;
            pip.height = baseH;

            if (alignment == 1) {
                pip.posX = anchorX + i * (baseW + GAP);
                pip.posY = anchorY;
            } else {
                pip.posX = anchorX;
                pip.posY = anchorY + i * (baseH + GAP);
            }
        }
    }
}

package me.almana.picinpicture;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class PipEditScreen extends Screen {

    private PipState dragging;
    private PipState resizing;
    private double dragOffsetX, dragOffsetY;
    private long lastClickTime;
    private PipState lastClickedPip;

    public PipEditScreen() {
        super(Component.translatable("pip.editMode.title"));
    }

    @Override
    protected void init() {
        PipKeybinds.editMode = true;
        if (!PipPlayerTracker.enabled) {
            PipPlayerTracker.enabled = true;
            if (PipPlayerTracker.selectedIndex < 0 && !PipPlayerTracker.watched.isEmpty()) {
                PipPlayerTracker.selectedIndex = 0;
            }
        }
    }

    @Override
    public void removed() {
        PipKeybinds.editMode = false;
        dragging = null;
        resizing = null;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        Component hint = Component.translatable("pip.editMode.hint");
        int textWidth = font.width(hint);
        graphics.drawString(font, hint, (width - textWidth) / 2, 4, 0xAAFFFFFF, true);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) return super.mouseClicked(mouseX, mouseY, button);

        for (int i = PipPlayerTracker.watched.size() - 1; i >= 0; i--) {
            PipState pip = PipPlayerTracker.watched.get(i);
            if (pip.animationTick <= 0) continue;

            if (!PipInteraction.isInside(mouseX, mouseY, pip.posX, pip.posY, pip.width, pip.height))
                continue;

            PipPlayerTracker.selectedIndex = i;

            long now = System.currentTimeMillis();
            if (lastClickedPip == pip && (now - lastClickTime) < PipInteraction.DOUBLE_CLICK_MS) {
                pip.customPosition = false;
                lastClickedPip = null;
                return true;
            }
            lastClickTime = now;
            lastClickedPip = pip;

            if (PipInteraction.isInResizeHandle(mouseX, mouseY, pip)) {
                resizing = pip;
            } else {
                dragging = pip;
                dragOffsetX = mouseX - pip.posX;
                dragOffsetY = mouseY - pip.posY;
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);

        if (dragging != null) {
            dragging.posX = PipInteraction.clamp((int) (mouseX - dragOffsetX), 0, width - dragging.width);
            dragging.posY = PipInteraction.clamp((int) (mouseY - dragOffsetY), 0, height - dragging.height);
            dragging.customPosition = true;
            return true;
        }

        if (resizing != null) {
            int newW = Math.max(PipInteraction.MIN_WIDTH, (int) (mouseX - resizing.posX));
            int maxW = (int) (width * 0.9);
            if (newW > maxW) newW = maxW;

            int newH = newW * 9 / 16;
            if (newH < PipInteraction.MIN_HEIGHT) {
                newH = PipInteraction.MIN_HEIGHT;
                newW = newH * 16 / 9;
            }

            resizing.width = newW;
            resizing.height = newH;
            resizing.customPosition = true;
            resizing.ensureFramebuffer(newW, newH);
            return true;
        }

        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            dragging = null;
            resizing = null;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        for (int i = PipPlayerTracker.watched.size() - 1; i >= 0; i--) {
            PipState pip = PipPlayerTracker.watched.get(i);
            if (!PipInteraction.isInside(mouseX, mouseY, pip.posX, pip.posY, pip.width, pip.height))
                continue;

            // scale in steps keeping 16:9
            int step = delta > 0 ? 16 : -16;
            int newW = PipInteraction.clamp(pip.width + step, PipInteraction.MIN_WIDTH, (int) (width * 0.9));
            int newH = newW * 9 / 16;
            if (newH < PipInteraction.MIN_HEIGHT) {
                newH = PipInteraction.MIN_HEIGHT;
                newW = newH * 16 / 9;
            }

            pip.width = newW;
            pip.height = newH;
            pip.customPosition = true;
            pip.ensureFramebuffer(newW, newH);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (PipKeybinds.editModeKey != null && keyCode == PipKeybinds.editModeKey.getKey().getValue()) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}

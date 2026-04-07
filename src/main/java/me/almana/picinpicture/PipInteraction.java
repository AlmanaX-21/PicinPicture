package me.almana.picinpicture;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.InputEvent;
import org.lwjgl.glfw.GLFW;

public class PipInteraction {

    static final int RESIZE_HANDLE = 8;
    static final long DOUBLE_CLICK_MS = 400;
    static final int MIN_WIDTH = 64;
    static final int MIN_HEIGHT = 36;

    static PipState draggingPip = null;
    static PipState resizingPip = null;
    static double dragOffsetX, dragOffsetY;
    static long lastClickTime = 0;
    static PipState lastClickedPip = null;

    public static void onMouseButton(InputEvent.MouseButton.Pre event) {
        if (PipWorldCapture.capturing) return;
        if (!PipKeybinds.toggleKeyHeld || !PipPlayerTracker.enabled) return;
        if (event.getButton() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null) return;

        double mouseX = scaledMouseX(mc);
        double mouseY = scaledMouseY(mc);

        if (event.getAction() == GLFW.GLFW_PRESS) {
            handlePress(mouseX, mouseY);
        } else if (event.getAction() == GLFW.GLFW_RELEASE) {
            draggingPip = null;
            resizingPip = null;
        }
    }

    public static void tickDrag() {
        if (draggingPip == null && resizingPip == null) return;

        Minecraft mc = Minecraft.getInstance();
        double mouseX = scaledMouseX(mc);
        double mouseY = scaledMouseY(mc);
        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();

        if (draggingPip != null) {
            draggingPip.posX = clamp((int) (mouseX - dragOffsetX), 0, screenW - draggingPip.width);
            draggingPip.posY = clamp((int) (mouseY - dragOffsetY), 0, screenH - draggingPip.height);
            draggingPip.customPosition = true;
        }

        // resize keeping 16:9 ratio
        if (resizingPip != null) {
            int newW = Math.max(MIN_WIDTH, (int) (mouseX - resizingPip.posX));
            int maxW = (int) (screenW * 0.9);
            if (newW > maxW) newW = maxW;

            int newH = newW * 9 / 16;
            if (newH < MIN_HEIGHT) {
                newH = MIN_HEIGHT;
                newW = newH * 16 / 9;
            }

            resizingPip.width = newW;
            resizingPip.height = newH;
            resizingPip.customPosition = true;

            resizingPip.ensureFramebuffer(newW, newH);
        }
    }

    static void handlePress(double mouseX, double mouseY) {
        for (int i = PipPlayerTracker.watched.size() - 1; i >= 0; i--) {
            PipState pip = PipPlayerTracker.watched.get(i);
            if (pip.animationTick <= 0) continue;

            if (!isInside(mouseX, mouseY, pip.posX, pip.posY, pip.width, pip.height)) continue;

            PipPlayerTracker.selectedIndex = i;

            // double click resets position
            long now = System.currentTimeMillis();
            if (lastClickedPip == pip && (now - lastClickTime) < DOUBLE_CLICK_MS) {
                pip.customPosition = false;
                lastClickedPip = null;
                return;
            }
            lastClickTime = now;
            lastClickedPip = pip;

            if (isInResizeHandle(mouseX, mouseY, pip)) {
                resizingPip = pip;
            } else {
                draggingPip = pip;
                dragOffsetX = mouseX - pip.posX;
                dragOffsetY = mouseY - pip.posY;
            }
            return;
        }
    }

    static boolean isInside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    static boolean isInResizeHandle(double mx, double my, PipState pip) {
        int hx = pip.posX + pip.width - RESIZE_HANDLE;
        int hy = pip.posY + pip.height - RESIZE_HANDLE;
        return mx >= hx && my >= hy && mx <= pip.posX + pip.width && my <= pip.posY + pip.height;
    }

    // raw pixel to gui scaled coords
    static double scaledMouseX(Minecraft mc) {
        double[] x = new double[1];
        double[] y = new double[1];
        GLFW.glfwGetCursorPos(mc.getWindow().getWindow(), x, y);
        return x[0] * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getWidth();
    }

    static double scaledMouseY(Minecraft mc) {
        double[] x = new double[1];
        double[] y = new double[1];
        GLFW.glfwGetCursorPos(mc.getWindow().getWindow(), x, y);
        return y[0] * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getHeight();
    }

    static int clamp(int val, int min, int max) {
        return Math.max(min, Math.min(max, val));
    }
}

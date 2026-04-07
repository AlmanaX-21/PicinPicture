package me.almana.picinpicture;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import org.lwjgl.glfw.GLFW;

public class PipKeybinds {

    private static final String CATEGORY = "key.categories.picinpicture";

    static KeyMapping toggleKey;
    static KeyMapping cycleViewKey;
    static KeyMapping editModeKey;
    static KeyMapping guiKey;
    static boolean toggleKeyHeld = false;
    static boolean editMode = false;

    public static void register(RegisterKeyMappingsEvent event) {
        toggleKey = new KeyMapping(
                "key.picinpicture.toggle",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_LEFT_BRACKET,
                CATEGORY
        );
        cycleViewKey = new KeyMapping(
                "key.picinpicture.cycleView",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_G,
                CATEGORY
        );
        editModeKey = new KeyMapping(
                "key.picinpicture.editMode",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_RIGHT_BRACKET,
                CATEGORY
        );
        guiKey = new KeyMapping(
                "key.picinpicture.gui",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_APOSTROPHE,
                CATEGORY
        );
        event.register(toggleKey);
        event.register(cycleViewKey);
        event.register(editModeKey);
        event.register(guiKey);
    }

    public static void onKeyInput(InputEvent.Key event) {
        if (PipWorldCapture.capturing) return;
        if (toggleKey == null) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        // track held even with gui open
        if (event.getKey() == toggleKey.getKey().getValue()) {
            if (event.getAction() == GLFW.GLFW_RELEASE) {
                toggleKeyHeld = false;
            }
        }

        // skip keybinds if gui is open
        if (mc.screen != null) return;

        while (toggleKey.consumeClick()) {
            toggleKeyHeld = true;
            PipPlayerTracker.enabled = !PipPlayerTracker.enabled;
            if (PipPlayerTracker.enabled && PipPlayerTracker.selectedIndex < 0
                    && !PipPlayerTracker.watched.isEmpty()) {
                PipPlayerTracker.selectedIndex = 0;
            }
            String key = PipPlayerTracker.enabled ? "pip.feedback.enabled" : "pip.feedback.disabled";
            mc.player.displayClientMessage(Component.translatable(key), false);
        }

        while (cycleViewKey.consumeClick()) {
            if (toggleKeyHeld) {
                PipPlayerTracker.cycleViewMode();
            }
        }

        while (editModeKey.consumeClick()) {
            mc.setScreen(new PipEditScreen());
        }

        while (guiKey.consumeClick()) {
            mc.setScreen(new PipPlayerScreen());
        }
    }

    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        if (PipWorldCapture.capturing) return;
        if (!toggleKeyHeld || !PipPlayerTracker.enabled) return;
        if (PipPlayerTracker.watched.isEmpty()) return;

        int direction = event.getScrollDelta() > 0 ? -1 : 1;
        PipPlayerTracker.cycleSelected(direction);
        event.setCanceled(true);
    }
}

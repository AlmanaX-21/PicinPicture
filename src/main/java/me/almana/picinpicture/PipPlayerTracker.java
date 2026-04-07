package me.almana.picinpicture;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import me.almana.picinpicture.network.PipPackets;
import me.almana.picinpicture.network.StopWatchingPacket;
import me.almana.picinpicture.network.WatchRequestPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;

public class PipPlayerTracker {

    static final List<PipState> watched = new CopyOnWriteArrayList<>();
    static boolean enabled = false;
    static int selectedIndex = -1;
    static boolean serverConnected = false;

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (PipWorldCapture.capturing) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        syncWithConfig();

        String clientDim = mc.level.dimension().location().toString();

        for (PipState pip : watched) {
            if (serverConnected && pip.serverApproved) {
                boolean sameDim = clientDim.equals(pip.syncedDimension);
                pip.visible = pip.hasSyncData && !pip.isSyncStale() && sameDim;
            } else if (!serverConnected) {
                AbstractClientPlayer target = findPlayer(pip.playerName);
                if (target != null) {
                    int maxRange = PipConfig.INSTANCE.range.get();
                    if (maxRange > 0) {
                        double distSq = mc.player.distanceToSqr(target);
                        double maxRangeSq = (double) maxRange * maxRange;
                        pip.visible = distSq <= maxRangeSq;
                    } else {
                        pip.visible = true;
                    }
                } else {
                    pip.visible = false;
                }
            } else {
                pip.visible = false;
            }

            boolean effectivelyVisible = pip.visible && !pip.chunksUnloaded;

            if (effectivelyVisible && !pip.feedbackVisibleSent) {
                sendFeedback("pip.feedback.nowViewing", pip.playerName);
                pip.feedbackVisibleSent = true;
                pip.feedbackInvisibleSent = false;
            }

            if (!effectivelyVisible && pip.feedbackVisibleSent && !pip.feedbackInvisibleSent) {
                if (pip.chunksUnloaded) {
                    sendFeedback("pip.feedback.outOfRange", pip.playerName);
                } else if (pip.hasSyncData && !clientDim.equals(pip.syncedDimension)) {
                    sendFeedback("pip.feedback.differentDimension", pip.playerName);
                } else if (pip.isSyncStale()) {
                    sendFeedback("pip.feedback.syncLost", pip.playerName);
                } else if (!pip.hasSyncData) {
                    sendFeedback("pip.feedback.offline", pip.playerName);
                } else {
                    sendFeedback("pip.feedback.stopped", pip.playerName);
                }
                pip.feedbackInvisibleSent = true;
                pip.feedbackVisibleSent = false;
            }

            pip.wasVisible = effectivelyVisible;
            pip.tickAnimation();
        }
    }

    public static void onLoggedIn(ClientPlayerNetworkEvent.LoggingIn event) {
        serverConnected = false;
        refresh();

        // probe server for mod presence
        Minecraft.getInstance().tell(() -> {
            try {
                PipPackets.CHANNEL.sendToServer(new WatchRequestPacket(""));
                serverConnected = true;
                PipPackets.serverPresent = true;

                for (PipState pip : watched) {
                    pip.pendingRequest = true;
                    pip.feedbackApprovedSent = false;
                    pip.feedbackVisibleSent = false;
                    pip.feedbackInvisibleSent = false;
                    PipPackets.CHANNEL.sendToServer(new WatchRequestPacket(pip.playerName));
                }
            } catch (Exception e) {
                serverConnected = false;
                PipPackets.serverPresent = false;
            }
        });
    }

    public static void onLoggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
        for (PipState pip : watched) {
            pip.destroyFramebuffer();
        }
        watched.clear();
        enabled = false;
        selectedIndex = -1;
        serverConnected = false;
        PipPackets.serverPresent = false;
    }

    public static void handleWatchResponse(String targetName, boolean approved, String reason) {
        for (PipState pip : watched) {
            if (pip.playerName.equalsIgnoreCase(targetName)) {
                pip.serverApproved = approved;
                pip.pendingRequest = false;
                pip.denyReason = reason;

                if (approved && !pip.feedbackApprovedSent) {
                    sendFeedback("pip.feedback.approved", targetName);
                    pip.feedbackApprovedSent = true;
                } else if (!approved) {
                    if (reason.startsWith("pip.")) {
                        sendFeedback(reason, targetName);
                    } else {
                        String msg = reason.isEmpty() ? "Denied" : reason;
                        sendFeedback("pip.feedback.denied", targetName, msg);
                    }
                }
                return;
            }
        }
    }

    public static void handlePlayerSync(String targetName, double x, double y, double z,
                                         float yaw, float pitch, float headYaw,
                                         boolean sneaking, boolean sprinting, String dimension) {
        for (PipState pip : watched) {
            if (pip.playerName.equalsIgnoreCase(targetName)) {
                pip.applySyncData(x, y, z, yaw, pitch, headYaw, sneaking, sprinting, dimension);
                return;
            }
        }
    }

    public static void handleTargetDisconnected(String targetName) {
        for (PipState pip : watched) {
            if (pip.playerName.equalsIgnoreCase(targetName)) {
                pip.hasSyncData = false;
                pip.visible = false;
                pip.serverApproved = false;
                sendFeedback("pip.feedback.disconnected", targetName);
                pip.feedbackVisibleSent = false;
                pip.feedbackInvisibleSent = true;
                pip.feedbackApprovedSent = false;
                return;
            }
        }
    }

    public static boolean addPlayer(String name) {
        List<? extends String> current = PipConfig.INSTANCE.playerNames.get();
        for (String existing : current) {
            if (existing.equalsIgnoreCase(name)) return false;
        }

        java.util.List<String> updated = new java.util.ArrayList<>(current);
        updated.add(name);
        PipConfig.INSTANCE.playerNames.set(updated);
        refresh();
        enabled = true;
        if (selectedIndex < 0) selectedIndex = 0;
        requestWatch(name);
        return true;
    }

    public static boolean removePlayer(String name) {
        List<? extends String> current = PipConfig.INSTANCE.playerNames.get();

        java.util.List<String> updated = new java.util.ArrayList<>();
        boolean found = false;
        for (String existing : current) {
            if (existing.equalsIgnoreCase(name)) {
                found = true;
            } else {
                updated.add(existing);
            }
        }

        if (!found) return false;

        requestStopWatching(name);
        PipConfig.INSTANCE.playerNames.set(updated);
        refresh();
        return true;
    }

    public static void requestWatch(String name) {
        if (serverConnected) {
            PipPackets.CHANNEL.sendToServer(new WatchRequestPacket(name));
        }
    }

    public static void requestStopWatching(String name) {
        if (serverConnected) {
            PipPackets.CHANNEL.sendToServer(new StopWatchingPacket(name));
        }
    }

    public static void refresh() {
        List<? extends String> names = PipConfig.INSTANCE.playerNames.get();

        for (int i = watched.size() - 1; i >= 0; i--) {
            if (!names.contains(watched.get(i).playerName)) {
                watched.get(i).destroyFramebuffer();
                watched.remove(i);
            }
        }

        for (String name : names) {
            boolean exists = false;
            for (PipState pip : watched) {
                if (pip.playerName.equals(name)) {
                    exists = true;
                    break;
                }
            }
            if (!exists) {
                watched.add(new PipState(name));
            }
        }

        if (selectedIndex >= watched.size()) {
            selectedIndex = watched.isEmpty() ? -1 : watched.size() - 1;
        }
    }

    public static AbstractClientPlayer findPlayer(String name) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return null;

        for (AbstractClientPlayer player : mc.level.players()) {
            if (player.getGameProfile().getName().equalsIgnoreCase(name)) {
                return player;
            }
        }
        return null;
    }

    public static void cycleSelected(int direction) {
        if (watched.isEmpty()) return;
        selectedIndex += direction;
        if (selectedIndex < 0) selectedIndex = watched.size() - 1;
        if (selectedIndex >= watched.size()) selectedIndex = 0;
    }

    public static void cycleViewMode() {
        if (selectedIndex < 0 || selectedIndex >= watched.size()) return;
        PipState pip = watched.get(selectedIndex);
        pip.viewMode = (pip.viewMode + 1) % 3;
    }

    private static void sendFeedback(String translationKey, Object... args) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.displayClientMessage(Component.translatable(translationKey, args), false);
        }
    }

    private static void syncWithConfig() {
        List<? extends String> names = PipConfig.INSTANCE.playerNames.get();
        boolean needsRefresh = false;

        if (names.size() != watched.size()) {
            needsRefresh = true;
        } else {
            for (int i = 0; i < names.size(); i++) {
                if (!names.get(i).equals(watched.get(i).playerName)) {
                    needsRefresh = true;
                    break;
                }
            }
        }

        if (needsRefresh) refresh();
    }
}

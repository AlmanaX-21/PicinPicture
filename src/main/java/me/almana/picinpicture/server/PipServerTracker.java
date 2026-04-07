package me.almana.picinpicture.server;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import me.almana.picinpicture.network.PipPackets;
import me.almana.picinpicture.network.PlayerSyncPacket;
import me.almana.picinpicture.network.TargetDisconnectedPacket;
import me.almana.picinpicture.network.WatchResponsePacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.network.PacketDistributor;

public class PipServerTracker {

    private static final Map<UUID, List<String>> watchPairs = new HashMap<>();
    private static int tickCounter = 0;

    public static void handleWatchRequest(ServerPlayer sender, String targetName) {
        if (targetName.isEmpty()) return;

        if (!PipServerConfig.INSTANCE.allowPip.get()) {
            sendResponse(sender, targetName, false, "pip.server.disabled");
            return;
        }

        if (PipServerConfig.INSTANCE.requireOp.get() && !sender.hasPermissions(2)) {
            sendResponse(sender, targetName, false, "pip.server.noPermission");
            return;
        }

        MinecraftServer server = sender.getServer();
        if (server == null) return;

        ServerPlayer target = server.getPlayerList().getPlayerByName(targetName);
        if (target == null) {
            sendResponse(sender, targetName, false, "pip.server.playerNotFound");
            return;
        }

        if (target.getUUID().equals(sender.getUUID())) {
            sendResponse(sender, targetName, false, "pip.server.cannotWatchSelf");
            return;
        }

        List<String> watching = watchPairs.computeIfAbsent(sender.getUUID(), k -> new ArrayList<>());

        int max = PipServerConfig.INSTANCE.maxWatchedPlayers.get();
        if (watching.size() >= max) {
            sendResponse(sender, targetName, false, "pip.server.maxReached");
            return;
        }

        for (String name : watching) {
            if (name.equalsIgnoreCase(targetName)) {
                sendResponse(sender, targetName, false, "pip.server.alreadyWatching");
                return;
            }
        }

        watching.add(target.getGameProfile().getName());
        sendResponse(sender, targetName, true, "");
    }

    public static void handleStopWatching(ServerPlayer sender, String targetName) {
        List<String> watching = watchPairs.get(sender.getUUID());
        if (watching == null) return;
        watching.removeIf(name -> name.equalsIgnoreCase(targetName));
        if (watching.isEmpty()) watchPairs.remove(sender.getUUID());
    }

    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        int syncRate = PipServerConfig.INSTANCE.syncRate.get();
        tickCounter++;
        if (tickCounter < syncRate) return;
        tickCounter = 0;

        int maxRange = PipServerConfig.INSTANCE.maxRange.get();
        // precompute squared range for distance checks
        double maxRangeSq = maxRange > 0 ? (double) maxRange * maxRange : Double.MAX_VALUE;

        for (Map.Entry<UUID, List<String>> entry : watchPairs.entrySet()) {
            ServerPlayer watcher = getPlayer(entry.getKey());
            if (watcher == null) continue;

            for (String targetName : entry.getValue()) {
                ServerPlayer target = getPlayerByName(watcher.getServer(), targetName);
                if (target == null) continue;

                if (maxRange > 0 && watcher.level() == target.level()) {
                    if (watcher.distanceToSqr(target) > maxRangeSq) continue;
                }

                String dim = target.level().dimension().location().toString();

                PlayerSyncPacket sync = new PlayerSyncPacket(
                        targetName,
                        target.getX(), target.getY(), target.getZ(),
                        target.getYRot(), target.getXRot(), target.getYHeadRot(),
                        target.isShiftKeyDown(), target.isSprinting(),
                        dim
                );

                PipPackets.CHANNEL.send(PacketDistributor.PLAYER.with(() -> watcher), sync);
            }
        }
    }

    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        UUID left = event.getEntity().getUUID();
        String leftName = event.getEntity().getGameProfile().getName();

        watchPairs.remove(left);

        // notify watchers that target left
        for (Map.Entry<UUID, List<String>> entry : watchPairs.entrySet()) {
            Iterator<String> it = entry.getValue().iterator();
            boolean removed = false;
            while (it.hasNext()) {
                if (it.next().equalsIgnoreCase(leftName)) {
                    it.remove();
                    removed = true;
                }
            }

            if (removed) {
                ServerPlayer watcher = getPlayer(entry.getKey());
                if (watcher != null) {
                    PipPackets.CHANNEL.send(
                            PacketDistributor.PLAYER.with(() -> watcher),
                            new TargetDisconnectedPacket(leftName)
                    );
                }
            }
        }

        watchPairs.values().removeIf(List::isEmpty);
    }

    private static void sendResponse(ServerPlayer player, String targetName, boolean approved, String reason) {
        PipPackets.CHANNEL.send(
                PacketDistributor.PLAYER.with(() -> player),
                new WatchResponsePacket(targetName, approved, reason)
        );
    }

    private static MinecraftServer cachedServer = null;

    private static ServerPlayer getPlayer(UUID uuid) {
        if (cachedServer == null) return null;
        return cachedServer.getPlayerList().getPlayer(uuid);
    }

    private static ServerPlayer getPlayerByName(MinecraftServer server, String name) {
        if (server == null) return null;
        return server.getPlayerList().getPlayerByName(name);
    }

    public static void setServer(MinecraftServer server) {
        cachedServer = server;
        if (server == null) {
            watchPairs.clear();
            tickCounter = 0;
        }
    }
}

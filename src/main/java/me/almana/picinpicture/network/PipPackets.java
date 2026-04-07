package me.almana.picinpicture.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import me.almana.picinpicture.Picinpicture;

public class PipPackets {

    private static final String PROTOCOL = "1";
    // accept any version for vanilla compat
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Picinpicture.MODID, "main"),
            () -> PROTOCOL,
            s -> true,
            s -> true
    );

    private static int id = 0;

    public static void register() {
        CHANNEL.messageBuilder(WatchRequestPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(WatchRequestPacket::encode)
                .decoder(WatchRequestPacket::new)
                .consumerMainThread(WatchRequestPacket::handle)
                .add();

        CHANNEL.messageBuilder(StopWatchingPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(StopWatchingPacket::encode)
                .decoder(StopWatchingPacket::new)
                .consumerMainThread(StopWatchingPacket::handle)
                .add();

        CHANNEL.messageBuilder(WatchResponsePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(WatchResponsePacket::encode)
                .decoder(WatchResponsePacket::new)
                .consumerMainThread(WatchResponsePacket::handle)
                .add();

        CHANNEL.messageBuilder(PlayerSyncPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PlayerSyncPacket::encode)
                .decoder(PlayerSyncPacket::new)
                .consumerMainThread(PlayerSyncPacket::handle)
                .add();

        CHANNEL.messageBuilder(TargetDisconnectedPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TargetDisconnectedPacket::encode)
                .decoder(TargetDisconnectedPacket::new)
                .consumerMainThread(TargetDisconnectedPacket::handle)
                .add();
    }

    public static boolean isServerPresent() {
        return serverPresent;
    }

    public static boolean serverPresent = false;
}

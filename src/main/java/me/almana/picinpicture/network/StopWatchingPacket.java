package me.almana.picinpicture.network;

import java.util.function.Supplier;
import me.almana.picinpicture.server.PipServerTracker;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public class StopWatchingPacket {

    private final String targetName;

    public StopWatchingPacket(String targetName) {
        this.targetName = targetName;
    }

    public StopWatchingPacket(FriendlyByteBuf buf) {
        this.targetName = buf.readUtf(64);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(targetName, 64);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender == null) return;
        PipServerTracker.handleStopWatching(sender, targetName);
        ctx.get().setPacketHandled(true);
    }
}

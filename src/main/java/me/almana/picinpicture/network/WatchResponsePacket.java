package me.almana.picinpicture.network;

import java.util.function.Supplier;
import me.almana.picinpicture.PipPlayerTracker;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public class WatchResponsePacket {

    private final String targetName;
    private final boolean approved;
    private final String reason;

    public WatchResponsePacket(String targetName, boolean approved, String reason) {
        this.targetName = targetName;
        this.approved = approved;
        this.reason = reason;
    }

    public WatchResponsePacket(FriendlyByteBuf buf) {
        this.targetName = buf.readUtf(64);
        this.approved = buf.readBoolean();
        this.reason = buf.readUtf(256);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(targetName, 64);
        buf.writeBoolean(approved);
        buf.writeUtf(reason, 256);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        PipPlayerTracker.handleWatchResponse(targetName, approved, reason);
        ctx.get().setPacketHandled(true);
    }
}

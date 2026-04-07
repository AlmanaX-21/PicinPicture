package me.almana.picinpicture.network;

import java.util.function.Supplier;
import me.almana.picinpicture.PipPlayerTracker;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public class TargetDisconnectedPacket {

    private final String targetName;

    public TargetDisconnectedPacket(String targetName) {
        this.targetName = targetName;
    }

    public TargetDisconnectedPacket(FriendlyByteBuf buf) {
        this.targetName = buf.readUtf(64);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(targetName, 64);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        PipPlayerTracker.handleTargetDisconnected(targetName);
        ctx.get().setPacketHandled(true);
    }
}

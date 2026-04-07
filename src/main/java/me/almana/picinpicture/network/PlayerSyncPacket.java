package me.almana.picinpicture.network;

import java.util.function.Supplier;
import me.almana.picinpicture.PipPlayerTracker;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

public class PlayerSyncPacket {

    private final String targetName;
    private final double x, y, z;
    private final float yaw, pitch, headYaw;
    private final boolean sneaking;
    private final boolean sprinting;
    private final String dimension;

    public PlayerSyncPacket(String targetName, double x, double y, double z,
                            float yaw, float pitch, float headYaw,
                            boolean sneaking, boolean sprinting, String dimension) {
        this.targetName = targetName;
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        this.headYaw = headYaw;
        this.sneaking = sneaking;
        this.sprinting = sprinting;
        this.dimension = dimension;
    }

    public PlayerSyncPacket(FriendlyByteBuf buf) {
        this.targetName = buf.readUtf(64);
        this.x = buf.readDouble();
        this.y = buf.readDouble();
        this.z = buf.readDouble();
        this.yaw = buf.readFloat();
        this.pitch = buf.readFloat();
        this.headYaw = buf.readFloat();
        this.sneaking = buf.readBoolean();
        this.sprinting = buf.readBoolean();
        this.dimension = buf.readUtf(256);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(targetName, 64);
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
        buf.writeFloat(yaw);
        buf.writeFloat(pitch);
        buf.writeFloat(headYaw);
        buf.writeBoolean(sneaking);
        buf.writeBoolean(sprinting);
        buf.writeUtf(dimension, 256);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        PipPlayerTracker.handlePlayerSync(targetName, x, y, z, yaw, pitch, headYaw,
                sneaking, sprinting, dimension);
        ctx.get().setPacketHandled(true);
    }
}

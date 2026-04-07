package me.almana.picinpicture.server;

import net.minecraftforge.common.ForgeConfigSpec;

public class PipServerConfig {

    public static final ForgeConfigSpec SPEC;
    public static final PipServerConfig INSTANCE;

    public final ForgeConfigSpec.BooleanValue allowPip;
    public final ForgeConfigSpec.BooleanValue requireOp;
    public final ForgeConfigSpec.IntValue maxWatchedPlayers;
    public final ForgeConfigSpec.IntValue syncRate;
    public final ForgeConfigSpec.IntValue maxRange;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("server");

        PipServerConfig instance = new PipServerConfig(builder);

        builder.pop();

        SPEC = builder.build();
        INSTANCE = instance;
    }

    private PipServerConfig(ForgeConfigSpec.Builder builder) {
        allowPip = builder
                .comment("Allow players to use PiP on this server")
                .define("allowPip", true);

        requireOp = builder
                .comment("Require operator status to use PiP")
                .define("requireOp", false);

        maxWatchedPlayers = builder
                .comment("Max players a single client can watch (1-10)")
                .defineInRange("maxWatchedPlayers", 3, 1, 10);

        syncRate = builder
                .comment("Ticks between sync packets per watched player (1-10, lower = smoother)")
                .defineInRange("syncRate", 2, 1, 10);

        maxRange = builder
                .comment("Max distance in blocks to allow watching (0 = unlimited)")
                .defineInRange("maxRange", 0, 0, 10000);
    }
}

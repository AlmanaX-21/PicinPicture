package me.almana.picinpicture;

import java.util.ArrayList;
import java.util.List;
import net.minecraftforge.common.ForgeConfigSpec;

public class PipConfig {

    public static final ForgeConfigSpec SPEC;
    public static final PipConfig INSTANCE;

    public final ForgeConfigSpec.ConfigValue<List<? extends String>> playerNames;
    public final ForgeConfigSpec.IntValue updateFrequency;
    public final ForgeConfigSpec.IntValue pictureSize;
    public final ForgeConfigSpec.IntValue corner;
    public final ForgeConfigSpec.IntValue alignment;
    public final ForgeConfigSpec.IntValue defaultView;
    public final ForgeConfigSpec.IntValue transparency;
    public final ForgeConfigSpec.IntValue transparencyMode;
    public final ForgeConfigSpec.IntValue range;
    public final ForgeConfigSpec.BooleanValue showPlayerName;
    public final ForgeConfigSpec.BooleanValue showAnimation;
    public final ForgeConfigSpec.IntValue borderThickness;
    public final ForgeConfigSpec.IntValue borderColor;
    public final ForgeConfigSpec.IntValue borderColorSelected;
    public final ForgeConfigSpec.BooleanValue showIconsWhenDisabled;

    // self registering config pattern
    static {
        var pair = new ForgeConfigSpec.Builder().configure(PipConfig::new);
        SPEC = pair.getRight();
        INSTANCE = pair.getLeft();
    }

    private PipConfig(ForgeConfigSpec.Builder builder) {
        builder.push("general");

        playerNames = builder
                .comment("List of player names to watch")
                .defineList("playerNames", ArrayList::new, o -> o instanceof String);

        updateFrequency = builder
                .comment("Update frequency in ticks (0 = every render tick)")
                .defineInRange("updateFrequency", 0, 0, 100);

        pictureSize = builder
                .comment("Max PiP size as percentage of screen")
                .defineInRange("pictureSize", 40, 10, 90);

        corner = builder
                .comment("Screen corner (numpad layout: 7=TL, 8=TC, 9=TR, 4=ML, 5=MC, 6=MR, 1=BL, 2=BC, 3=BR)")
                .defineInRange("corner", 9, 1, 9);

        alignment = builder
                .comment("Multi-PiP alignment (1=horizontal, 2=vertical)")
                .defineInRange("alignment", 2, 1, 2);

        defaultView = builder
                .comment("Default view mode (0=first-person, 1=third-back, 2=third-front)")
                .defineInRange("defaultView", 0, 0, 2);

        transparency = builder
                .comment("Opacity level (0=transparent, 100=opaque)")
                .defineInRange("transparency", 70, 0, 100);

        transparencyMode = builder
                .comment("Transparency behavior (0=constant, 1=opaque when active, 2=opaque when inactive)")
                .defineInRange("transparencyMode", 1, 0, 2);

        range = builder
                .comment("Max player tracking range (0=unlimited)")
                .defineInRange("range", 0, 0, 256);

        borderThickness = builder
                .comment("Border thickness in pixels")
                .defineInRange("borderThickness", 2, 0, 8);

        borderColor = builder
                .comment("Border color (RGB hex, e.g. 0x333333)")
                .defineInRange("borderColor", 0x333333, 0x000000, 0xFFFFFF);

        borderColorSelected = builder
                .comment("Border color when selected (RGB hex)")
                .defineInRange("borderColorSelected", 0xFFFFFF, 0x000000, 0xFFFFFF);

        showPlayerName = builder
                .comment("Show player name on PiP overlay")
                .define("showPlayerName", true);

        showAnimation = builder
                .comment("Enable fade-in/fade-out animation")
                .define("showAnimation", true);

        showIconsWhenDisabled = builder
                .comment("Show PiP placeholders when disabled")
                .define("showIconsWhenDisabled", true);

        builder.pop();
    }
}

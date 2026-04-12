package me.almana.picinpicture;

import me.almana.picinpicture.network.PipPackets;
import me.almana.picinpicture.server.PipServerConfig;
import me.almana.picinpicture.server.PipServerTracker;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(Picinpicture.MODID)
public class Picinpicture {

    public static final String MODID = "picinpicture";

    public Picinpicture() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, PipConfig.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, PipServerConfig.SPEC);

        PipPackets.register();

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        IEventBus forgeBus = MinecraftForge.EVENT_BUS;

        forgeBus.addListener(PipServerTracker::onServerTick);
        forgeBus.addListener(PipServerTracker::onPlayerLogout);
        forgeBus.addListener(this::onServerStarting);
        forgeBus.addListener(this::onServerStopped);

        // client only event registration
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> registerClient(modBus, forgeBus));
    }

    private void registerClient(IEventBus modBus, IEventBus forgeBus) {
        modBus.addListener(PipKeybinds::register);

        forgeBus.addListener(PipPlayerTracker::onClientTick);
        forgeBus.addListener(PipPlayerTracker::onLoggedIn);
        forgeBus.addListener(PipPlayerTracker::onLoggedOut);
        forgeBus.addListener(PipKeybinds::onKeyInput);
        forgeBus.addListener(PipKeybinds::onMouseScroll);
        forgeBus.addListener(PipCommand::onRegisterCommands);
        forgeBus.addListener(PipWorldCapture::onRenderTickStart);
        forgeBus.addListener(PipWorldCapture::onRenderPlayer);
        forgeBus.addListener(PipWorldCapture::onComputeFov);
        forgeBus.addListener(PipOverlayRenderer::onRenderTickEnd);
        forgeBus.addListener(PipInteraction::onMouseButton);
    }

    private void onServerStarting(ServerStartingEvent event) {
        PipServerTracker.setServer(event.getServer());
    }

    private void onServerStopped(ServerStoppedEvent event) {
        PipServerTracker.setServer(null);
    }
}

package me.almana.picinpicture;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class PipPlayerScreen extends Screen {

    private PlayerList onlineList;
    private WatchList watchList;
    private int lastOnlineCount;
    private int lastWatchedCount;

    public PipPlayerScreen() {
        super(Component.translatable("pip.gui.title"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        int halfW = width / 2 - 5;

        onlineList = new PlayerList(minecraft, 5, halfW, 30, height - 5);
        watchList = new WatchList(minecraft, width / 2 + 5, halfW, 30, height - 5);

        addWidget(onlineList);
        addWidget(watchList);

        rebuildLists();
    }

    @Override
    public void tick() {
        int onlineCount = minecraft.getConnection() != null
                ? minecraft.getConnection().getOnlinePlayers().size() : 0;
        int watchedCount = PipPlayerTracker.watched.size();
        if (onlineCount != lastOnlineCount || watchedCount != lastWatchedCount) {
            lastOnlineCount = onlineCount;
            lastWatchedCount = watchedCount;
            rebuildLists();
        }
    }

    private void rebuildLists() {
        onlineList.children().clear();
        watchList.children().clear();

        List<String> watchedNames = new ArrayList<>();
        for (PipState pip : PipPlayerTracker.watched) {
            watchedNames.add(pip.playerName.toLowerCase());
        }

        Collection<PlayerInfo> players = minecraft.getConnection() != null
                ? minecraft.getConnection().getOnlinePlayers()
                : List.of();

        String selfName = minecraft.player != null ? minecraft.player.getGameProfile().getName() : "";

        for (PlayerInfo info : players) {
            String name = info.getProfile().getName();
            if (name.equalsIgnoreCase(selfName)) continue;
            if (watchedNames.contains(name.toLowerCase())) continue;

            ResourceLocation skin = info.getSkinLocation();
            onlineList.children().add(new OnlineEntry(name, skin));
        }

        for (PipState pip : PipPlayerTracker.watched) {
            ResourceLocation skin = findSkin(pip.playerName);
            watchList.children().add(new WatchEntry(pip, skin));
        }
    }

    private ResourceLocation findSkin(String name) {
        if (minecraft.getConnection() == null) return null;
        for (PlayerInfo info : minecraft.getConnection().getOnlinePlayers()) {
            if (info.getProfile().getName().equalsIgnoreCase(name)) {
                return info.getSkinLocation();
            }
        }
        return null;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);

        onlineList.render(graphics, mouseX, mouseY, partialTick);
        watchList.render(graphics, mouseX, mouseY, partialTick);

        graphics.drawCenteredString(font, Component.translatable("pip.gui.online"),
                5 + (width / 2 - 5) / 2, 14, 0xFFFFFF);
        graphics.drawCenteredString(font, Component.translatable("pip.gui.watching"),
                width / 2 + 5 + (width / 2 - 5) / 2, 14, 0xFFFFFF);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    // Online players list 

    class PlayerList extends ContainerObjectSelectionList<OnlineEntry> {
        private final int listX;
        private final int listW;

        public PlayerList(Minecraft mc, int x, int w, int top, int bottom) {
            super(mc, w, bottom - top, top, bottom, 28);
            this.listX = x;
            this.listW = w;
            this.setLeftPos(x);
        }

        @Override
        public int getRowWidth() {
            return listW - 6;
        }

        @Override
        protected int getScrollbarPosition() {
            return listX + listW - 6;
        }
    }

    class OnlineEntry extends ContainerObjectSelectionList.Entry<OnlineEntry> {
        private final String name;
        private final ResourceLocation skin;
        private final Button watchButton;

        OnlineEntry(String name, ResourceLocation skin) {
            this.name = name;
            this.skin = skin;
            this.watchButton = Button.builder(Component.translatable("pip.gui.watch"), btn -> {
                PipPlayerTracker.addPlayer(name);
                rebuildLists();
            }).width(40).build();
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                           int mouseX, int mouseY, boolean hovered, float partialTick) {
            if (skin != null) {
                PlayerFaceRenderer.draw(graphics, skin, left + 2, top + 2, 20);
            }
            graphics.drawString(font, name, left + 26, top + 6, 0xFFFFFF, false);

            watchButton.setX(left + width - 44);
            watchButton.setY(top + 2);
            watchButton.render(graphics, mouseX, mouseY, partialTick);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of(watchButton);
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of(watchButton);
        }
    }

    // Watch list

    class WatchList extends ContainerObjectSelectionList<WatchEntry> {
        private final int listX;
        private final int listW;

        public WatchList(Minecraft mc, int x, int w, int top, int bottom) {
            super(mc, w, bottom - top, top, bottom, 28);
            this.listX = x;
            this.listW = w;
            this.setLeftPos(x);
        }

        @Override
        public int getRowWidth() {
            return listW - 6;
        }

        @Override
        protected int getScrollbarPosition() {
            return listX + listW - 6;
        }
    }

    class WatchEntry extends ContainerObjectSelectionList.Entry<WatchEntry> {
        private final PipState pip;
        private final ResourceLocation skin;
        private final Button removeButton;

        WatchEntry(PipState pip, ResourceLocation skin) {
            this.pip = pip;
            this.skin = skin;
            this.removeButton = Button.builder(Component.translatable("pip.gui.remove"), btn -> {
                PipPlayerTracker.removePlayer(pip.playerName);
                rebuildLists();
            }).width(50).build();
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                           int mouseX, int mouseY, boolean hovered, float partialTick) {
            if (skin != null) {
                PlayerFaceRenderer.draw(graphics, skin, left + 2, top + 2, 20);
            }

            int dotColor = getStatusColor();
            graphics.fill(left + 26, top + 9, left + 32, top + 15, dotColor);

            graphics.drawString(font, pip.playerName, left + 36, top + 6, 0xFFFFFF, false);

            removeButton.setX(left + width - 54);
            removeButton.setY(top + 2);
            removeButton.render(graphics, mouseX, mouseY, partialTick);
        }

        private int getStatusColor() {
            if (pip.visible) return 0xFF55FF55;
            if (pip.pendingRequest) return 0xFFFFFF55;
            if (!pip.denyReason.isEmpty()) return 0xFFFF5555;
            if (pip.hasSyncData && !pip.syncedDimension.isEmpty()) {
                Minecraft mc = Minecraft.getInstance();
                if (mc.level != null) {
                    String clientDim = mc.level.dimension().location().toString();
                    if (!clientDim.equals(pip.syncedDimension)) return 0xFFFFAA00;
                }
            }
            return 0xFF888888;
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of(removeButton);
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of(removeButton);
        }
    }
}

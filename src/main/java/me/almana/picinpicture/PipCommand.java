package me.almana.picinpicture;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;

public class PipCommand {

    public static void onRegisterCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("pip")
                        .then(Commands.literal("list").executes(PipCommand::listPlayers))
                        .then(Commands.literal("add")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(PipCommand::addPlayer)))
                        .then(Commands.literal("remove")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(PipCommand::removePlayer)))
                        .then(Commands.literal("gui").executes(PipCommand::openGui))
        );
    }

    private static int listPlayers(CommandContext<CommandSourceStack> ctx) {
        List<? extends String> names = PipConfig.INSTANCE.playerNames.get();
        if (names.isEmpty()) {
            ctx.getSource().sendSystemMessage(Component.translatable("pip.command.list.empty"));
        } else {
            ctx.getSource().sendSystemMessage(
                    Component.translatable("pip.command.list", String.join(", ", names)));
        }
        return 1;
    }

    private static int addPlayer(CommandContext<CommandSourceStack> ctx) {
        String name = StringArgumentType.getString(ctx, "name");
        if (!PipPlayerTracker.addPlayer(name)) {
            ctx.getSource().sendSystemMessage(
                    Component.translatable("pip.command.add.exists", name));
            return 0;
        }
        ctx.getSource().sendSystemMessage(
                Component.translatable("pip.command.add.success", name));
        return 1;
    }

    private static int removePlayer(CommandContext<CommandSourceStack> ctx) {
        String name = StringArgumentType.getString(ctx, "name");
        if (!PipPlayerTracker.removePlayer(name)) {
            ctx.getSource().sendSystemMessage(
                    Component.translatable("pip.command.remove.notfound", name));
            return 0;
        }
        ctx.getSource().sendSystemMessage(
                Component.translatable("pip.command.remove.success", name));
        return 1;
    }

    private static int openGui(CommandContext<CommandSourceStack> ctx) {
        Minecraft.getInstance().tell(() -> Minecraft.getInstance().setScreen(new PipPlayerScreen()));
        return 1;
    }
}

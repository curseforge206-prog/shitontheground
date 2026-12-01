package com.toiletsurvival.server;

import com.mojang.brigadier.arguments.FloatArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** /toiletsurvival intestine <0-100>  (solo operatori) - utile per provare la mod. */
public class ModCommands {
    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("toiletsurvival")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("intestine")
                        .then(Commands.argument("value", FloatArgumentType.floatArg(0f, 100f))
                                .executes(ctx -> {
                                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                                    float v = FloatArgumentType.getFloat(ctx, "value");
                                    ServerGameHandler.setBarCommand(p, v);
                                    ctx.getSource().sendSuccess(() -> Component.literal("Barra intestinale: " + v + "%"), true);
                                    return 1;
                                }))));
    }
}

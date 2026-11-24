package dev.corzlite;

import com.mojang.brigadier.arguments.BoolArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class CorzLiteClient implements ClientModInitializer {
    public static boolean showFps = true;
    public static boolean showCoordinates = true;
    public static boolean sprintAssist = false;

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(ClientCommandManager.literal("corz")
                .executes(context -> {
                    Minecraft.getInstance().setScreen(new CorzScreen());
                    return 1;
                })
                .then(ClientCommandManager.literal("fps")
                    .then(ClientCommandManager.argument("enabled", BoolArgumentType.bool())
                        .executes(context -> {
                            showFps = BoolArgumentType.getBool(context, "enabled");
                            context.getSource().sendFeedback(Component.literal("Corz Lite FPS: " + showFps));
                            return 1;
                        })))
                .then(ClientCommandManager.literal("coords")
                    .then(ClientCommandManager.argument("enabled", BoolArgumentType.bool())
                        .executes(context -> {
                            showCoordinates = BoolArgumentType.getBool(context, "enabled");
                            context.getSource().sendFeedback(Component.literal("Corz Lite coordinates: " + showCoordinates));
                            return 1;
                        })))
            )
        );
    }
}

package com.auctionhud;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public class AuctionHudClient implements ClientModInitializer {
    public static final String MOD_ID = "auctionhud";
    public static volatile boolean pendingOpen;

    private static KeyMapping openKey;
    private static KeyMapping hudKey;

    @Override
    public void onInitializeClient() {
        AuctionManager.I.init(ConfigIO.load());

        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
        openKey = KeyBindingHelper.registerKeyBinding(
            new KeyMapping("key.auctionhud.open", InputConstants.Type.KEYSYM, InputConstants.KEY_K, category));
        hudKey = KeyBindingHelper.registerKeyBinding(
            new KeyMapping("key.auctionhud.toggle", InputConstants.Type.KEYSYM, InputConstants.KEY_J, category));

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
            Identifier.fromNamespaceAndPath(MOD_ID, "panel"), HudRenderer::extract);

        ClientTickEvents.END_CLIENT_TICK.register(AuctionHudClient::onTick);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> AuctionManager.I.onGameMessage(message));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> Commands.register(dispatcher));
    }

    private static void onTick(Minecraft client) {
        AuctionManager.I.tick();
        while (openKey.consumeClick()) pendingOpen = true;
        while (hudKey.consumeClick()) {
            AuctionManager.I.cfg.hudVisible = !AuctionManager.I.cfg.hudVisible;
            ConfigIO.save(AuctionManager.I.cfg);
        }
        // opened one tick later so the chat screen cannot close it again after a command
        if (pendingOpen && client.screen == null) {
            pendingOpen = false;
            client.setScreen(new SetupScreen(null));
        }
    }
}

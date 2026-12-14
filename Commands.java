package com.auctionhud;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.network.chat.Component;

/** /auctionhud (alias /ahud). Client side only: the server never sees these commands. */
public final class Commands {
    private Commands() {}

    public static void register(CommandDispatcher<FabricClientCommandSource> d) {
        LiteralCommandNode<FabricClientCommandSource> root = d.register(
            ClientCommandManager.literal("auctionhud")
                .executes(c -> { AuctionHudClient.pendingOpen = true; return 1; })
                .then(ClientCommandManager.literal("stop").executes(c -> {
                    AuctionManager.I.stop();
                    return 1;
                }))
                .then(ClientCommandManager.literal("status").executes(c -> {
                    for (String s : AuctionManager.I.statusLines()) c.getSource().sendFeedback(Component.literal(s));
                    return 1;
                }))
                .then(ClientCommandManager.literal("hud").executes(c -> {
                    AuctionManager.I.cfg.hudVisible = !AuctionManager.I.cfg.hudVisible;
                    ConfigIO.save(AuctionManager.I.cfg);
                    c.getSource().sendFeedback(Component.literal("Auction HUD: " + (AuctionManager.I.cfg.hudVisible ? "on" : "off")));
                    return 1;
                }))
                .then(ClientCommandManager.literal("test").executes(c -> {
                    AuctionManager.I.startDemo();
                    return 1;
                }))
                .then(ClientCommandManager.literal("clear").executes(c -> {
                    AuctionManager.I.lingerUntil = 0;
                    return 1;
                }))
                .then(ClientCommandManager.literal("bid")
                    .then(ClientCommandManager.argument("player", StringArgumentType.word())
                        .then(ClientCommandManager.argument("amount", StringArgumentType.word()).executes(c -> {
                            String player = StringArgumentType.getString(c, "player");
                            long amount = Money.parse(StringArgumentType.getString(c, "amount"));
                            if (amount <= 0) {
                                c.getSource().sendError(Component.literal("Invalid amount (use 5m, 250k ...)"));
                                return 0;
                            }
                            if (!AuctionManager.I.running()) {
                                c.getSource().sendError(Component.literal("No auction is running."));
                                return 0;
                            }
                            Auction.Result r = AuctionManager.I.onPayment(player, amount);
                            if (r != Auction.Result.ACCEPTED) c.getSource().sendFeedback(Component.literal("Bid not accepted: " + r));
                            return 1;
                        }))))
        );
        d.register(ClientCommandManager.literal("ahud").redirect(root));
    }
}

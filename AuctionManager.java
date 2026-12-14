package com.auctionhud;

import net.minecraft.network.chat.Component;

import java.util.ArrayDeque;
import java.util.List;
import java.util.Locale;

/** Holds the running auction, reads payment messages and ends the auction on time. */
public final class AuctionManager {
    public static final AuctionManager I = new AuctionManager();

    public AuctionConfig cfg = new AuctionConfig();
    public Auction current;
    public long lingerUntil;
    private PaymentParser parser = PaymentParser.safe(null);

    private record DemoBid(long atMs, String name, long amount) {}
    private final ArrayDeque<DemoBid> demo = new ArrayDeque<>();
    private long demoStart;

    private AuctionManager() {}

    public void init(AuctionConfig c) {
        cfg = c;
        parser = PaymentParser.safe(c.paymentRegex);
    }

    public Auction.BidMode mode() {
        try { return Auction.BidMode.valueOf(cfg.bidMode.toUpperCase(Locale.ROOT)); }
        catch (Exception e) { return Auction.BidMode.HIGHEST; }
    }

    public boolean running() { return current != null && current.status == Auction.Status.RUNNING; }

    public void start(Auction a) {
        demo.clear();
        current = a;
        lingerUntil = 0;
        a.start(System.currentTimeMillis());
        Notify.local("§6[Auction] §fStarted: §e" + a.displayTitle() + " §7(start " + Money.format(a.startPrice)
            + ", " + Durations.format(a.durationMs / 1000) + ")");
        Notify.ding(1.3f);
    }

    public void stop() {
        if (running()) {
            current.cancel();
            lingerUntil = 0;
            demo.clear();
            Notify.local("§6[Auction] §fStopped.");
        }
    }

    public void tick() {
        long now = System.currentTimeMillis();
        while (!demo.isEmpty() && now - demoStart >= demo.peek().atMs()) {
            DemoBid d = demo.poll();
            onPayment(d.name(), d.amount());
        }
        if (current != null && current.tick(now)) {
            lingerUntil = now + cfg.endedLingerSeconds * 1000L;
            if (current.winnerName.isEmpty()) {
                Notify.local("§6[Auction] §fEnded with no bids.");
            } else {
                Notify.local("§6[Auction] §fSold! Winner: §b" + current.winnerName + " §ffor §a" + Money.format(current.winnerAmount));
            }
            Notify.ding(0.8f);
        }
    }

    /** Called for every system message the client receives. */
    public void onGameMessage(Component msg) {
        if (!running()) return;
        PaymentParser.Payment p = parser.parse(msg.getString());
        if (p != null) onPayment(p.user(), p.amount());
    }

    public Auction.Result onPayment(String user, long amount) {
        if (!running()) return Auction.Result.REJECTED_ENDED;
        Auction.Result r = current.placeBid(user, amount, System.currentTimeMillis());
        if (r == Auction.Result.ACCEPTED) {
            Notify.local("§6[Auction] §fNew top bid: §a" + Money.format(current.currentPrice()) + " §fby §b" + user);
            Notify.ding(1.0f + Math.min(0.9f, current.bidCount() * 0.1f));
        }
        return r;
    }

    /** Preview for testing the HUD without a server. */
    public void startDemo() {
        Auction a = new Auction("minecraft:diamond_sword", 1, ItemLookup.nameOf("minecraft:diamond_sword"), "Demo auction",
            "Fully enchanted sword, great for PvP!", 1_000_000, 50_000_000, 100_000, 90, 5, mode());
        start(a);
        demoStart = System.currentTimeMillis();
        long[] t = {2000, 4500, 7000, 9500, 12000, 15000, 18000};
        String[] n = {"Notch", "Steve", "Alex", "Notch", "Herobrine", "Steve", "Alex"};
        long[] amt = {1_000_000, 1_500_000, 2_000_000, 2_600_000, 5_000_000, 6_200_000, 12_500_000};
        for (int i = 0; i < t.length; i++) demo.add(new DemoBid(t[i], n[i], amt[i]));
    }

    public List<String> statusLines() {
        if (current == null) return List.of("No auction yet. Open the setup with /auctionhud");
        long now = System.currentTimeMillis();
        List<String> out = new java.util.ArrayList<>();
        out.add("Item: " + current.displayTitle() + " x" + current.count + "  (" + current.status + ")");
        out.add("Time left: " + Durations.format(current.remainingMs(now) / 1000) + "   Price: " + Money.format(current.currentPrice()));
        int i = 1;
        for (Auction.Bid b : current.ranking(3)) out.add((i++) + ". " + b.name + " " + Money.format(b.amount));
        return out;
    }
}

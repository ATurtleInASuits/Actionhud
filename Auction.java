package com.auctionhud;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Pure auction logic (no Minecraft classes) so it can be unit tested. */
public final class Auction {
    public enum Status { RUNNING, ENDED, STOPPED }
    public enum BidMode { HIGHEST, CUMULATIVE }
    public enum Result { ACCEPTED, REJECTED_LOW, REJECTED_START, REJECTED_ENDED }

    public static final class Bid {
        public final String name;
        public long amount;
        public long at;
        public int seq;
        Bid(String name, long amount, long at, int seq) { this.name = name; this.amount = amount; this.at = at; this.seq = seq; }
    }

    // ---- settings (chosen by the host)
    public final String itemId;
    public final int count;
    public final String itemName;
    public final String title;
    public final String description;
    public final long startPrice;
    public final long worth;
    public final long minRaise;
    public final long durationMs;
    public final int antiSnipeSec;
    public final BidMode mode;

    // ---- state
    public Status status = Status.STOPPED;
    public long startedAt;
    public long endAt;
    public long lastBidAt;
    public String lastBidder = "";
    public String winnerName = "";
    public long winnerAmount;
    private int seq;
    private final Map<String, Bid> bids = new LinkedHashMap<>();
    private final Map<String, Long> paid = new HashMap<>();

    public Auction(String itemId, int count, String itemName, String title, String description,
                   long startPrice, long worth, long minRaise, long durationSec, int antiSnipeSec, BidMode mode) {
        this.itemId = itemId;
        this.count = Math.max(1, count);
        this.itemName = itemName == null ? "" : itemName;
        this.title = title == null ? "" : title.trim();
        this.description = description == null ? "" : description.trim();
        this.startPrice = Math.max(0, startPrice);
        this.worth = Math.max(0, worth);
        this.minRaise = Math.max(0, minRaise);
        this.durationMs = Math.max(1, durationSec) * 1000L;
        this.antiSnipeSec = Math.max(0, antiSnipeSec);
        this.mode = mode == null ? BidMode.HIGHEST : mode;
    }

    public String displayTitle() { return title.isEmpty() ? itemName : title; }

    public void start(long now) {
        status = Status.RUNNING;
        startedAt = now;
        endAt = now + durationMs;
        lastBidAt = 0;
    }

    public void cancel() { status = Status.STOPPED; }

    public Bid top() {
        Bid best = null;
        for (Bid b : bids.values()) {
            if (best == null || b.amount > best.amount || (b.amount == best.amount && b.seq < best.seq)) best = b;
        }
        return best;
    }

    public long currentPrice() {
        Bid t = top();
        return t == null ? startPrice : t.amount;
    }

    /** Smallest amount that would become the new top bid. */
    public long nextMinBid() {
        Bid t = top();
        return t == null ? startPrice : t.amount + Math.max(1, minRaise);
    }

    /** Top N bids, best first. */
    public List<Bid> ranking(int n) {
        List<Bid> l = new ArrayList<>(bids.values());
        l.sort((a, b) -> a.amount != b.amount ? Long.compare(b.amount, a.amount) : Long.compare(a.seq, b.seq));
        return l.size() > n ? new ArrayList<>(l.subList(0, n)) : l;
    }

    public int bidCount() { return bids.size(); }

    public Result placeBid(String name, long amount, long now) {
        if (status != Status.RUNNING || now >= endAt) return Result.REJECTED_ENDED;
        if (name == null || name.isEmpty() || amount <= 0) return Result.REJECTED_LOW;
        String key = name.toLowerCase(Locale.ROOT);
        Bid prev = bids.get(key);
        long total = paid.merge(key, amount, Long::sum);
        long candidate = mode == BidMode.CUMULATIVE ? total : Math.max(prev == null ? 0 : prev.amount, amount);
        if (prev != null && candidate <= prev.amount) return Result.REJECTED_LOW;
        Bid top = top();
        long need;
        if (top == null) {
            if (candidate < startPrice) return Result.REJECTED_START;
            need = startPrice;
        } else if (top.name.equalsIgnoreCase(name)) {
            need = top.amount + 1;
        } else {
            need = top.amount + Math.max(1, minRaise);
        }
        if (candidate < need) return Result.REJECTED_LOW;
        if (prev == null) {
            prev = new Bid(name, candidate, now, seq++);
            bids.put(key, prev);
        } else {
            prev.amount = candidate;
            prev.at = now;
            prev.seq = seq++;
        }
        lastBidAt = now;
        lastBidder = name;
        if (antiSnipeSec > 0 && endAt - now < antiSnipeSec * 1000L) endAt = now + antiSnipeSec * 1000L;
        return Result.ACCEPTED;
    }

    /** @return true if the auction just ended. */
    public boolean tick(long now) {
        if (status == Status.RUNNING && now >= endAt) {
            Bid t = top();
            winnerName = t == null ? "" : t.name;
            winnerAmount = t == null ? 0 : t.amount;
            status = Status.ENDED;
            return true;
        }
        return false;
    }

    public long remainingMs(long now) { return Math.max(0, endAt - now); }

    public float progress(long now) {
        long total = Math.max(durationMs, endAt - startedAt);
        return Math.max(0f, Math.min(1f, remainingMs(now) / (float) total));
    }
}

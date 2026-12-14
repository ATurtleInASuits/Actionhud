package com.auctionhud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Draws the auction panel at the top centre of the screen. */
public final class HudRenderer {
    private static final int W = 236;
    private static final int GOLD = 0xFFFFD34D, SILVER = 0xFFD7DCE5, BRONZE = 0xFFD9893D;
    private static final int GRAY = 0xFF9AA3B8, WHITE = 0xFFFFFFFF, GREEN = 0xFF6BFF8E, YELLOW = 0xFFFFE066, RED = 0xFFFF5C5C;
    private static Auction cachedFor;
    private static ItemStack cachedStack = ItemStack.EMPTY;

    private HudRenderer() {}

    public static void extract(GuiGraphics g, DeltaTracker tickDelta) {
        AuctionManager m = AuctionManager.I;
        Auction a = m.current;
        if (a == null || !m.cfg.hudVisible) return;
        long now = System.currentTimeMillis();
        boolean running = a.status == Auction.Status.RUNNING;
        boolean ended = a.status == Auction.Status.ENDED && now < m.lingerUntil;
        if (!running && !ended) return;

        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        if (cachedFor != a) {
            cachedFor = a;
            cachedStack = ItemLookup.stack(a.itemId, a.count);
        }
        int x = (mc.getWindow().getGuiScaledWidth() - W) / 2;
        int y = m.cfg.hudTopOffset;

        List<String> desc = wrap(font, a.description, W - 16, 2);
        int descH = desc.isEmpty() ? 0 : desc.size() * 10 + 4;
        int h = 32 + descH + 4 + 3 * 12 + 4 + 12 + 4;

        // ---- panel
        g.fill(x + 1, y + 1, x + W + 1, y + h + 1, 0x66000000);
        g.fill(x, y, x + W, y + h, 0xD00E1220);
        g.fillGradient(x, y, x + W, y + 30, 0xE02B3350, 0xE0151B2E);
        g.renderOutline(x, y, W, h, 0xFFC9962E);
        g.fill(x + 1, y + 30, x + W - 1, y + 31, 0x44FFFFFF);

        // ---- header: icon, title, worth, timer
        g.fill(x + 6, y + 6, x + 26, y + 26, 0xAA000000);
        g.renderOutline(x + 6, y + 6, 20, 20, 0xFF5A6280);
        g.renderItem(cachedStack, x + 8, y + 8);

        String title = a.displayTitle() + (a.count > 1 ? "  x" + a.count : "");
        text(g, font, ellipsize(font, title, W - 36 - 62), x + 32, y + 7, WHITE);
        String sub = a.worth > 0 ? "Worth " + Money.format(a.worth) : "Start " + Money.format(a.startPrice);
        text(g, font, sub, x + 32, y + 18, a.worth > 0 ? GOLD : GRAY);

        long secs = (long) Math.ceil(a.remainingMs(now) / 1000.0);
        int timeCol = secs > 60 ? GREEN : secs > 15 ? YELLOW : RED;
        if (running && secs <= 5 && (now / 250) % 2 == 0) timeCol = 0xFFFFFFFF;
        String timer = running ? Durations.format(secs) : "ENDED";
        text(g, font, timer, x + W - 8 - font.width(timer), y + 11, running ? timeCol : GRAY);
        if (running) {
            int barW = (int) ((W - 2) * a.progress(now));
            g.fill(x + 1, y + 28, x + W - 1, y + 30, 0x88000000);
            g.fill(x + 1, y + 28, x + 1 + barW, y + 30, 0xFF000000 | (timeCol & 0xFFFFFF));
        }

        // ---- description
        int cy = y + 34;
        for (String line : desc) {
            text(g, font, line, x + 8, cy, 0xFFB8C0D6);
            cy += 10;
        }
        if (!desc.isEmpty()) cy += 4;

        // ---- leaderboard
        g.fill(x + 6, cy - 2, x + W - 6, cy - 1, 0x33FFFFFF);
        cy += 2;
        List<Auction.Bid> top = a.ranking(3);
        String[] ord = {"1st", "2nd", "3rd"};
        int[] cols = {GOLD, SILVER, BRONZE};
        long since = now - a.lastBidAt;
        for (int i = 0; i < 3; i++) {
            int ry = cy + i * 12;
            if (i == 0 && a.lastBidAt > 0 && since < 1000) {
                int alpha = (int) ((1f - since / 1000f) * 90);
                g.fill(x + 4, ry - 1, x + W - 4, ry + 10, (alpha << 24) | 0x00FFD34D);
            }
            text(g, font, ord[i], x + 8, ry, cols[i]);
            if (i < top.size()) {
                Auction.Bid b = top.get(i);
                text(g, font, ellipsize(font, b.name, 110), x + 34, ry, i == 0 ? WHITE : 0xFFC9CFDD);
                String amt = Money.format(b.amount);
                text(g, font, amt, x + W - 8 - font.width(amt), ry, cols[i]);
            } else {
                text(g, font, i == 0 ? "No bids yet" : "-", x + 34, ry, GRAY);
                if (i == 0) {
                    String s = "from " + Money.format(a.startPrice);
                    text(g, font, s, x + W - 8 - font.width(s), ry, GRAY);
                }
            }
        }

        // ---- footer
        int fy = cy + 3 * 12 + 4;
        if (running) {
            String next = "Next bid: " + Money.format(a.nextMinBid());
            text(g, font, next, x + 8, fy, GRAY);
            String bids = a.bidCount() + (a.bidCount() == 1 ? " bidder" : " bidders");
            text(g, font, bids, x + W - 8 - font.width(bids), fy, GRAY);
        } else if (a.winnerName.isEmpty()) {
            text(g, font, "No bids - not sold", x + 8, fy, RED);
        } else {
            text(g, font, ellipsize(font, "SOLD to " + a.winnerName + " for " + Money.format(a.winnerAmount), W - 16), x + 8, fy, GREEN);
        }
    }

    private static void text(GuiGraphics g, Font font, String s, int x, int y, int color) {
        g.drawString(font, s, x, y, color, true);
    }

    private static String ellipsize(Font font, String s, int maxW) {
        if (font.width(s) <= maxW) return s;
        String e = "...";
        while (s.length() > 1 && font.width(s + e) > maxW) s = s.substring(0, s.length() - 1);
        return s + e;
    }

    private static List<String> wrap(Font font, String s, int maxW, int maxLines) {
        List<String> out = new ArrayList<>();
        if (s == null || s.isBlank()) return out;
        StringBuilder cur = new StringBuilder();
        for (String word : s.trim().split("\\s+")) {
            String test = cur.length() == 0 ? word : cur + " " + word;
            if (font.width(test) <= maxW) {
                cur = new StringBuilder(test);
            } else {
                if (cur.length() > 0) out.add(cur.toString());
                cur = new StringBuilder(word);
                if (out.size() == maxLines) break;
            }
        }
        if (out.size() < maxLines && cur.length() > 0) out.add(cur.toString());
        if (out.size() > maxLines) out = new ArrayList<>(out.subList(0, maxLines));
        // if the text was longer than what we show, mark the last line
        String all = String.join(" ", out);
        if (all.length() < s.trim().replaceAll("\\s+", " ").length() && !out.isEmpty()) {
            int last = out.size() - 1;
            out.set(last, ellipsize(font, out.get(last) + "...", maxW));
        }
        for (int i = 0; i < out.size(); i++) out.set(i, ellipsize(font, out.get(i), maxW));
        return out;
    }
}

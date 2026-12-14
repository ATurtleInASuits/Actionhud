package com.auctionhud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/** Where the host picks the item, price, time and text, then starts the auction. */
public class SetupScreen extends Screen {
    private static final int PW = 340;
    private static final String[] LABELS = {
        "Item", "Title (optional)", "Description", "Start price", "Worth (value)", "Duration", "Min. raise", "Anti-snipe (sec)"
    };

    private final Screen parent;
    private String itemId, countS, titleS, descS, priceS, worthS, durS, raiseS, snipeS;
    private String error = "";
    private int left, top;

    public SetupScreen(Screen parent) {
        super(Component.literal("Auction Setup"));
        this.parent = parent;
        AuctionConfig c = AuctionManager.I.cfg;
        itemId = c.lastItem;
        countS = String.valueOf(c.lastCount);
        titleS = c.lastTitle;
        descS = c.lastDescription;
        priceS = c.lastStartPrice;
        worthS = c.lastWorth;
        durS = c.lastDuration;
        raiseS = c.lastMinRaise;
        snipeS = String.valueOf(c.antiSnipeSeconds);
    }

    private EditBox box(int x, int y, int w, String value, String hint, int max, Consumer<String> setter) {
        EditBox b = new EditBox(this.font, x, y, w, 20, Component.literal(hint));
        b.setMaxLength(max);
        b.setHint(Component.literal(hint));
        b.setValue(value == null ? "" : value);
        b.setResponder(setter);
        this.addRenderableWidget(b);
        return b;
    }

    @Override
    protected void init() {
        left = (this.width - PW) / 2;
        top = Math.max(26, (this.height - (24 * 9 + 20)) / 2 + 10);
        int fx = left + 112, fw = PW - 112;

        // row 0: item button + count
        String name = ItemLookup.nameOf(itemId);
        this.addRenderableWidget(Button.builder(Component.literal(name),
                b -> this.minecraft.setScreen(new ItemPickerScreen(this, id -> itemId = id)))
            .bounds(fx + 22, top, fw - 22 - 72, 20).build());
        box(fx + fw - 66, top, 66, countS, "Count", 5, s -> countS = s);

        box(fx, top + 24, fw, titleS, "e.g. Base for sale", 40, s -> titleS = s);
        box(fx, top + 48, fw, descS, "What is this auction about?", 120, s -> descS = s);
        box(fx, top + 72, fw, priceS, "5m, 250k, 1.5b", 12, s -> priceS = s);
        box(fx, top + 96, fw, worthS, "Value shown on the HUD", 12, s -> worthS = s);
        box(fx, top + 120, fw, durS, "90, 5m, 1h30m, 2:30", 10, s -> durS = s);
        box(fx, top + 144, fw, raiseS, "Min. increase per bid (0 = any)", 12, s -> raiseS = s);
        box(fx, top + 168, fw, snipeS, "Extend time on late bids (0 = off)", 4, s -> snipeS = s);

        int by = top + 198;
        this.addRenderableWidget(Button.builder(Component.literal("Start auction"), b -> tryStart())
            .bounds(left, by, 112, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Stop auction"), b -> { AuctionManager.I.stop(); })
            .bounds(left + 114, by, 112, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Close"), b -> onClose())
            .bounds(left + 228, by, 112, 20).build());
    }

    private static int parseInt(String s, int def, int min, int max) {
        try {
            int v = Integer.parseInt(s.trim());
            return Math.max(min, Math.min(max, v));
        } catch (Exception e) {
            return def;
        }
    }

    private void tryStart() {
        long price = Money.parse(priceS);
        if (price < 0) { error = "Start price is not valid (use 5m, 250k, 1.5b)"; return; }
        long worth = worthS.isBlank() ? 0 : Money.parse(worthS);
        if (worth < 0) { error = "Worth is not valid (use 50m, 2b ...)"; return; }
        long raise = raiseS.isBlank() ? 0 : Money.parse(raiseS);
        if (raise < 0) { error = "Min. raise is not valid"; return; }
        long dur = Durations.parseSeconds(durS);
        if (dur < 0) { error = "Duration is not valid (use 90, 5m, 1h30m, 2:30)"; return; }
        int count = parseInt(countS, 1, 1, 99999);
        int snipe = snipeS.isBlank() ? 0 : parseInt(snipeS, 0, 0, 600);

        AuctionConfig c = AuctionManager.I.cfg;
        c.lastItem = itemId; c.lastCount = count; c.lastTitle = titleS; c.lastDescription = descS;
        c.lastStartPrice = priceS; c.lastWorth = worthS; c.lastDuration = durS; c.lastMinRaise = raiseS;
        c.antiSnipeSeconds = snipe;
        ConfigIO.save(c);

        Auction a = new Auction(itemId, count, ItemLookup.nameOf(itemId), titleS, descS, price, worth, raise, dur, snipe,
            AuctionManager.I.mode());
        AuctionManager.I.start(a);
        this.minecraft.setScreen(null);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        String head = "Auction Setup";
        g.drawString(this.font, head, (this.width - this.font.width(head)) / 2, top - 18, 0xFFFFD34D, true);
        for (int i = 0; i < LABELS.length; i++) {
            g.drawString(this.font, LABELS[i], left, top + i * 24 + 6, 0xFFDDDDDD, true);
        }
        g.renderItem(ItemLookup.stack(itemId, 1), left + 112, top + 2);
        int ty = top + 198 + 26;
        if (!error.isEmpty()) g.drawString(this.font, error, left, ty, 0xFFFF6B6B, true);
        else g.drawString(this.font, "Amounts: 5m, 250k, 1.5b   Time: 90, 5m, 1h30m, 2:30", left, ty, 0xFF8890A8, false);
        g.drawString(this.font, "Bids are read from \"<name> paid you $...\" messages.", left, ty + 11, 0xFF8890A8, false);
    }
}

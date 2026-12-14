package com.auctionhud;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/** Searchable grid with every item in the game. Click an item to pick it. */
public class ItemPickerScreen extends Screen {
    private static final int CELL = 20;

    private final Screen parent;
    private final Consumer<String> onPick;
    private String query = "";
    private int page = 0;
    private EditBox search;
    private Button prev, next;
    private final List<Button> cells = new ArrayList<>();
    private final List<Item> shown = new ArrayList<>();
    private List<Item> filtered = new ArrayList<>();
    private int cols, rows, gridLeft, gridTop;

    public ItemPickerScreen(Screen parent, Consumer<String> onPick) {
        super(Component.literal("Pick an item"));
        this.parent = parent;
        this.onPick = onPick;
    }

    @Override
    protected void init() {
        search = new EditBox(this.font, this.width / 2 - 110, 16, 220, 18, Component.literal("Search"));
        search.setMaxLength(40);
        search.setHint(Component.literal("Search all items..."));
        search.setValue(query);
        search.setResponder(s -> { query = s; page = 0; refresh(); });
        this.addRenderableWidget(search);

        prev = this.addRenderableWidget(Button.builder(Component.literal("<"), b -> { page--; refresh(); })
            .bounds(this.width / 2 - 120, this.height - 26, 40, 20).build());
        next = this.addRenderableWidget(Button.builder(Component.literal(">"), b -> { page++; refresh(); })
            .bounds(this.width / 2 + 80, this.height - 26, 40, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Back"), b -> onClose())
            .bounds(this.width / 2 - 30, this.height - 26, 60, 20).build());
        cells.clear();
        refresh();
    }

    private void refresh() {
        for (Button b : cells) this.removeWidget(b);
        cells.clear();
        shown.clear();

        String q = query.trim().toLowerCase(Locale.ROOT);
        filtered = new ArrayList<>();
        for (Item it : ItemLookup.all()) {
            if (q.isEmpty() || ItemLookup.name(it).toLowerCase(Locale.ROOT).contains(q)
                || ItemLookup.id(it).toLowerCase(Locale.ROOT).contains(q)) filtered.add(it);
        }

        cols = Math.max(4, Math.min(24, (this.width - 20) / CELL));
        gridTop = 44;
        rows = Math.max(1, (this.height - gridTop - 34) / CELL);
        gridLeft = (this.width - cols * CELL) / 2;
        int perPage = cols * rows;
        int pages = Math.max(1, (filtered.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(page, pages - 1));

        int start = page * perPage;
        for (int i = 0; i < perPage && start + i < filtered.size(); i++) {
            Item item = filtered.get(start + i);
            int cx = gridLeft + (i % cols) * CELL;
            int cy = gridTop + (i / cols) * CELL;
            Button cell = Button.builder(Component.empty(), b -> pick(item)).bounds(cx, cy, CELL, CELL).build();
            this.addRenderableWidget(cell);
            cells.add(cell);
            shown.add(item);
        }
        prev.active = page > 0;
        next.active = page < pages - 1;
    }

    private void pick(Item item) {
        onPick.accept(ItemLookup.id(item));
        this.minecraft.setScreen(parent);
    }

    @Override
    public void onClose() {
        this.minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        int perPage = cols * rows;
        int pages = Math.max(1, (filtered.size() + perPage - 1) / perPage);
        g.drawString(this.font, "Page " + (page + 1) + "/" + pages + "   (" + filtered.size() + " items)",
            this.width / 2 - 68, this.height - 20, 0xFFAAAAAA, true);

        Item hovered = null;
        int hx = 0, hy = 0;
        for (int i = 0; i < shown.size(); i++) {
            int cx = gridLeft + (i % cols) * CELL;
            int cy = gridTop + (i / cols) * CELL;
            g.renderItem(new ItemStack(shown.get(i)), cx + 2, cy + 2);
            if (mouseX >= cx && mouseX < cx + CELL && mouseY >= cy && mouseY < cy + CELL) {
                hovered = shown.get(i);
                hx = cx;
                hy = cy;
            }
        }
        if (hovered != null) {
            String name = ItemLookup.name(hovered);
            String id = ItemLookup.id(hovered);
            int w = Math.max(this.font.width(name), this.font.width(id)) + 8;
            int tx = Math.min(hx + CELL, this.width - w - 2);
            int ty = Math.min(hy + CELL + 2, this.height - 30);
            g.fill(tx, ty, tx + w, ty + 22, 0xF0100010);
            g.renderOutline(tx, ty, w, 22, 0xFF5000A0);
            g.drawString(this.font, name, tx + 4, ty + 3, 0xFFFFFFFF, true);
            g.drawString(this.font, id, tx + 4, ty + 12, 0xFF8888AA, false);
        }
    }
}

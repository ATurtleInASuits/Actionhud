package com.auctionhud;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Every item in the game (vanilla and from other mods), with names and textures through ItemStack. */
public final class ItemLookup {
    private static List<Item> all;
    private static final Map<String, Item> BY_ID = new HashMap<>();
    private static final Map<Item, String> NAMES = new HashMap<>();
    private static final Map<Item, String> IDS = new HashMap<>();

    private ItemLookup() {}

    private static void init() {
        if (all != null) return;
        List<Item> l = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) continue;
            String id = BuiltInRegistries.ITEM.getKey(item).toString();
            l.add(item);
            BY_ID.put(id, item);
            IDS.put(item, id);
            NAMES.put(item, new ItemStack(item).getHoverName().getString());
        }
        l.sort(Comparator.comparing((Item i) -> NAMES.get(i)).thenComparing(i -> IDS.get(i)));
        all = l;
    }

    public static List<Item> all() { init(); return all; }
    public static String id(Item item) { init(); return IDS.get(item); }
    public static String name(Item item) { init(); return NAMES.getOrDefault(item, "?"); }

    public static Item item(String id) {
        init();
        Item it = BY_ID.get(id);
        return it != null ? it : Items.DIAMOND_SWORD;
    }

    public static String nameOf(String id) { return name(item(id)); }
    public static ItemStack stack(String id, int count) { return new ItemStack(item(id), Math.max(1, Math.min(99, count))); }
}

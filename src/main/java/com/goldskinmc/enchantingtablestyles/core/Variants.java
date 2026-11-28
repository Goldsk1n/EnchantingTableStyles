package com.goldskinmc.enchantingtablestyles.core;

import java.util.List;

/**
 * Crafted looks (owner, Nov 26: "variant items, vanilla block"): a vanilla block's item carrying paint, under the
 * vanilla name and not in any creative tab (owner, Nov 28: no other part renames the table; styled tables are crafted, as
 * armour trims are, and JEI and EMI list the crafts). What is placed stays the vanilla block. The enchanting table in every masonry block but obsidian (its own look), its base filled with that stone's
 * texture; in survival a table crafted with one stone block (owner, Nov 27; common.DyeParts.craft, the "part" recipe),
 * which keeps its cloth, corners and book. Pure Java.
 */
public final class Variants {
    /** The area a stone variant fills. */
    public static final String BASE_AREA = "obsidian";

    private Variants() {
    }

    /** The stones an enchanting table can be crafted in, by vanilla block id. */
    public static List<String> enchantingTableStones() {
        return Paint.MASONRY.stream().filter(stone -> !stone.equals("obsidian")).toList();
    }

    /** The paint an enchanting table in this stone carries: six bare faces and its base filled. */
    public static int[] enchantingTable(String stone) {
        return Paint.withArea(null, Paint.areaKey(BASE_AREA), Paint.material(stone));
    }
}

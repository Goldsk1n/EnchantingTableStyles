package com.goldskinmc.paintworks.core;

import java.util.List;

/**
 * Crafted looks (owner, Nov 26: "variant items, vanilla block"): a vanilla block's item carrying paint, made by a recipe and
 * listed in the creative tab, so players find and craft them as they do variant blocks. What is placed stays the vanilla
 * block. The enchanting table in every masonry block but obsidian (its own look), its base filled with that stone's texture.
 * Pure Java: the recipes in data/paintworks/recipe are generated from this list and checked against it (VariantsTest).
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

    /**
     * The masonry a crafted look is named after: a paint with bare faces and exactly one area, filled with masonry; else
     * null (hand-painted blocks keep their own name).
     */
    public static String namedStone(int[] paint) {
        if (paint == null || paint.length != Paint.FACES + 2) {
            return null;
        }
        for (int i = 0; i < Paint.FACES; i++) {
            if (Paint.present(paint[i])) {
                return null;
            }
        }
        int area = paint[Paint.FACES + 1];
        return Paint.isMasonry(area) ? Paint.materialName(area) : null;
    }
}

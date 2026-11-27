package com.goldskinmc.enchantingtablestyles.core;

import java.util.List;

/**
 * Crafted looks (owner, Nov 26: "variant items, vanilla block"): a vanilla block's item carrying paint, named after its
 * stone and listed in the creative tab. What is placed stays the vanilla block. The enchanting table in every masonry block
 * but obsidian (its own look), its base filled with that stone's texture; in survival a table crafted with one stone block
 * (owner, Nov 27; common.DyeParts.craft, the "part" recipe), which keeps its cloth, corners and book. Pure Java.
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
     * The masonry a crafted look is named after: a paint with bare faces, exactly one area filled with masonry, and any
     * other areas dyed or in a material (a deepslate table with blue cloth and gold corners is still a Deepslate Enchanting
     * Table); else null (hand-painted blocks keep their own name).
     */
    public static String namedStone(int[] paint) {
        if (paint == null || paint.length < Paint.FACES + 2) {
            return null;
        }
        for (int i = 0; i < Paint.FACES; i++) {
            if (Paint.present(paint[i])) {
                return null;
            }
        }
        String stone = null;
        for (int i = Paint.FACES + 1; i < paint.length; i += 2) {
            int area = paint[i];
            if (Paint.isMasonry(area) && stone == null) {
                stone = Paint.materialName(area);
            } else if (Paint.finish(area) != Paint.Finish.MATERIAL || Paint.isMasonry(area)) {
                // Only what survival crafting gives keeps the name: dyes and materials; free colours do not
                return null;
            }
        }
        return stone;
    }
}

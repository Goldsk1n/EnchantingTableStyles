package com.goldskinmc.enchantingtablestyles.core;

import java.util.List;

/**
 * The parts of blocks a material swaps in survival (owner, Nov 26): a block item crafted with one item of a material (an
 * ingot, gem, shard...; one, as a dye) takes that material on the part, keeping its other paint. Not on a click: lapis is
 * the enchanting table's fuel and ingots are often in hand, and both must still open its menu. The part's own material
 * gives it as drawn, so that one takes the paint off. Pure Java.
 */
public final class MaterialParts {
    /** A block's area made of a material ({@link Paint#MATERIALS}) and the material it is drawn in. */
    public record Part(String block, String area, String ownMaterial) {
        public int key() {
            return Paint.areaKey(area);
        }
    }

    public static final List<Part> PARTS = List.of(new Part("enchanting_table", "corners", "diamond"));

    /** The vanilla item (path) that stands for each material in crafting, in {@link Paint#MATERIALS} order. */
    public static final List<String> ITEMS = List.of("amethyst_shard", "copper_ingot", "diamond", "emerald", "gold_ingot", "iron_ingot",
            "lapis_lazuli", "netherite_ingot", "quartz", "redstone");

    /**
     * The parts a stone block swaps (owner, Nov 27: one block, as a dye): the enchanting table's base, drawn in obsidian,
     * filled with any masonry block's texture ({@link Paint#MASONRY}); obsidian gives it back as drawn.
     */
    public static final List<Part> STONE_PARTS = List.of(new Part("enchanting_table", Variants.BASE_AREA, "obsidian"));

    private MaterialParts() {
    }

    /** The masonry a vanilla block item (path) stands for: the masonry blocks are named as their items. */
    public static String stoneOf(String item) {
        return Paint.MASONRY.contains(item) ? item : null;
    }

    /** The part a stone goes on for a vanilla block id's path, or null. */
    public static Part stonePartOf(String block) {
        for (Part part : STONE_PARTS) {
            if (part.block().equals(block)) {
                return part;
            }
        }
        return null;
    }

    /** The part a material goes on for a vanilla block id's path, or null. */
    public static Part of(String block) {
        for (Part part : PARTS) {
            if (part.block().equals(block)) {
                return part;
            }
        }
        return null;
    }

    /** The material a vanilla item (path) stands for, or null. */
    public static String materialOf(String item) {
        int i = ITEMS.indexOf(item);
        return i < 0 ? null : Paint.MATERIALS.get(i);
    }

    /** The paint with the part in this material or masonry (its own takes the area off); the same array when nothing changes. */
    public static int[] swapped(int[] paint, Part part, String material) {
        int now = Paint.area(paint, part.key());
        int next = material.equals(part.ownMaterial()) ? Paint.NONE : Paint.material(material);
        if (now == next) {
            return paint;
        }
        return Paint.withArea(paint, part.key(), next);
    }
}

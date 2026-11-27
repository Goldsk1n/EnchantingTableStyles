package com.goldskinmc.enchantingtablestyles.core;

import java.util.List;

/**
 * The parts of blocks a dye colours in survival (owner, Nov 26): right-clicked with a dye, or crafted with one. Each block
 * has one part a dye goes on, so a click anywhere on the block dyes it, as on a sheep or a sign; the enchanting table's book
 * is clicked apart. The dye a part already is gives it back as drawn, so that dye takes the paint off. Pure Java: the server
 * uses it, which has no textures to tell parts apart by.
 */
public final class Dyeable {
    /** A block's dyeable area (docs/regions-format.md) and the dye it is drawn in. */
    public record Part(String block, String area, String ownDye) {
        public int key() {
            return Paint.areaKey(area);
        }
    }

    public static final List<Part> PARTS = List.of(new Part("enchanting_table", "cloth", "red"));
    /** The enchanting table's book cover, dyed by a click on the book. */
    public static final Part BOOK_COVER = new Part("enchanting_table", "cover", "brown");

    private Dyeable() {
    }

    /** The part a dye goes on for a vanilla block id's path, or null. */
    public static Part of(String block) {
        for (Part part : PARTS) {
            if (part.block().equals(block)) {
                return part;
            }
        }
        return null;
    }

    /** The paint with the part in this dye (its own dye takes the area off); the same array when nothing changes. */
    public static int[] dyed(int[] paint, Part part, String dye) {
        int now = Paint.area(paint, part.key());
        int next = dye.equals(part.ownDye()) ? Paint.NONE : Paint.dye(dye);
        if (now == next) {
            return paint;
        }
        return Paint.withArea(paint, part.key(), next);
    }
}

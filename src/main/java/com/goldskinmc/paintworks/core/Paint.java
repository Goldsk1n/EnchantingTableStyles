package com.goldskinmc.paintworks.core;

/**
 * Paint on one face, packed in an int: 0 is bare; otherwise bit 24 is set, bits 25-26 pick the finish (0 stain, 1 paint,
 * 2 light stain, 3 material) and the low 24 bits are the colour as 0xRRGGBB (for a material: its index in {@link #MATERIALS}, a dye or a masonry block numbered from {@link #DYE_BASE} or {@link #MASONRY_BASE}).
 * A block's paint is an int array: six faces, indexed by {@code Direction.get3DDataValue()} (down, up, north, south, west,
 * east), then pairs of (area name's hash, paint) for painted areas of its textures ({@code docs/regions-format.md}).
 * Pure Java: shared by every loader and tested without the game.
 */
public final class Paint {
    public static final int NONE = 0;
    private static final int PRESENT = 1 << 24;
    private static final int FINISH_SHIFT = 25;
    private static final int FINISH_MASK = 3 << FINISH_SHIFT;
    public static final int FACES = 6;

    private Paint() {
    }

    public enum Finish {
        /** Tints the block's own texture (multiply): the grain stays. */
        STAIN,
        /** A coat of our own near-white sprite, tinted: true colour on any block, but flat (the owner turned it down). */
        PAINT,
        /** The block's own texture greyed and lifted, then tinted: the grain stays and light colours show on dark blocks. */
        LIGHT,
        /** An area takes another material's look through vanilla's trim palettes (gold corners for diamond ones). Areas only. */
        MATERIAL
    }

    /** The trim palettes a material swap can take, in the order their index is stored. */
    public static final java.util.List<String> MATERIALS = java.util.List.of("amethyst", "copper", "diamond", "emerald", "gold", "iron",
            "lapis", "netherite", "quartz", "redstone");

    /** The 16 dyes in vanilla's order; an area takes one as a MATERIAL paint numbered {@link #DYE_BASE} on. */
    public static final java.util.List<String> DYES = java.util.List.of("white", "orange", "magenta", "light_blue", "yellow", "lime",
            "pink", "gray", "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");
    public static final int DYE_BASE = 100;

    public static int dye(String name) {
        int i = DYES.indexOf(name);
        if (i < 0) {
            throw new IllegalArgumentException("unknown dye " + name + ", known: " + DYES);
        }
        return of(DYE_BASE + i, Finish.MATERIAL);
    }

    /** True for a dye on an area (a MATERIAL paint in the dye range). */
    public static boolean isDye(int paint) {
        return finish(paint) == Finish.MATERIAL && rgb(paint) >= DYE_BASE && rgb(paint) < DYE_BASE + DYES.size();
    }

    public static String dyeName(int paint) {
        return DYES.get(rgb(paint) - DYE_BASE);
    }

    /**
     * Masonry, by vanilla block id: what a texture-filled area (the enchanting table's base) can be made of, its own
     * texture filling it; a MATERIAL paint numbered {@link #MASONRY_BASE} on (docs/regions-format.md, "Masonry").
     */
    public static final java.util.List<String> MASONRY = java.util.List.of("obsidian", "crying_obsidian", "stone", "cobblestone",
            "mossy_cobblestone", "granite", "polished_granite", "diorite", "polished_diorite", "andesite", "polished_andesite", "calcite",
            "tuff", "polished_tuff", "dripstone_block", "deepslate", "cobbled_deepslate", "polished_deepslate", "sandstone",
            "red_sandstone", "netherrack", "basalt", "smooth_basalt", "blackstone", "polished_blackstone", "end_stone", "quartz_block",
            "purpur_block", "prismarine");
    public static final int MASONRY_BASE = 200;

    /** A trim material (MATERIALS) or a masonry block id (MASONRY) as a MATERIAL paint. */
    public static int material(String name) {
        int i = MATERIALS.indexOf(name);
        if (i >= 0) {
            return of(i, Finish.MATERIAL);
        }
        int m = MASONRY.indexOf(name);
        if (m >= 0) {
            return of(MASONRY_BASE + m, Finish.MATERIAL);
        }
        throw new IllegalArgumentException("unknown material " + name + ", known: " + MATERIALS + " and masonry " + MASONRY);
    }

    /** True for masonry on an area (a MATERIAL paint in the masonry range). */
    public static boolean isMasonry(int paint) {
        return finish(paint) == Finish.MATERIAL && rgb(paint) >= MASONRY_BASE && rgb(paint) < MASONRY_BASE + MASONRY.size();
    }

    /** The material a MATERIAL paint stands for: a trim material's name or a masonry block id. */
    public static String materialName(int paint) {
        int i = rgb(paint);
        if (isMasonry(paint)) {
            return MASONRY.get(i - MASONRY_BASE);
        }
        return i < MATERIALS.size() ? MATERIALS.get(i) : MATERIALS.get(0);
    }

    /** The hash an area's name is stored under (the same on server and client, which never share a table of names). */
    public static int areaKey(String area) {
        return area.hashCode();
    }

    /** The paint on an area of this block, or {@link #NONE}. */
    public static int area(int[] paint, int key) {
        if (paint == null) {
            return NONE;
        }
        for (int i = FACES; i + 1 < paint.length; i += 2) {
            if (paint[i] == key) {
                return paint[i + 1];
            }
        }
        return NONE;
    }

    /** True when any area of the block is painted. */
    public static boolean anyArea(int[] paint) {
        if (paint == null) {
            return false;
        }
        for (int i = FACES + 1; i < paint.length; i += 2) {
            if (present(paint[i])) {
                return true;
            }
        }
        return false;
    }

    /** A copy of the block's paint with an area set (or, with {@link #NONE}, taken off). Takes null or six faces too. */
    public static int[] withArea(int[] paint, int key, int areaPaint) {
        int[] base = paint == null ? new int[FACES] : paint;
        java.util.List<Integer> out = new java.util.ArrayList<>();
        for (int i = 0; i < FACES; i++) {
            out.add(i < base.length ? base[i] : NONE);
        }
        boolean placed = false;
        for (int i = FACES; i + 1 < base.length; i += 2) {
            if (base[i] == key) {
                placed = true;
                if (present(areaPaint)) {
                    out.add(key);
                    out.add(areaPaint);
                }
            } else if (present(base[i + 1])) {
                out.add(base[i]);
                out.add(base[i + 1]);
            }
        }
        if (!placed && present(areaPaint)) {
            out.add(key);
            out.add(areaPaint);
        }
        return out.stream().mapToInt(Integer::intValue).toArray();
    }

    /** A copy with the six faces replaced, areas kept. */
    public static int[] withFaces(int[] paint, int[] faces) {
        int[] out = paint == null || paint.length < FACES ? new int[FACES] : paint.clone();
        System.arraycopy(faces, 0, out, 0, FACES);
        return out;
    }

    public static int of(int rgb, Finish finish) {
        return PRESENT | (finish.ordinal() << FINISH_SHIFT) | (rgb & 0xFFFFFF);
    }

    public static boolean present(int face) {
        return (face & PRESENT) != 0;
    }

    public static int rgb(int face) {
        return face & 0xFFFFFF;
    }

    public static Finish finish(int face) {
        int i = (face & FINISH_MASK) >>> FINISH_SHIFT;
        return i < Finish.values().length ? Finish.values()[i] : Finish.STAIN;
    }

    /** True when no face and no area of the block is painted (or it is null). */
    public static boolean bare(int[] paint) {
        if (paint == null) {
            return true;
        }
        for (int i = 0; i < Math.min(FACES, paint.length); i++) {
            if (present(paint[i])) {
                return false;
            }
        }
        return !anyArea(paint);
    }

    /**
     * Multiplies a vertex colour in a baked quad's ABGR layout (as stored in vertex data: little-endian RGBA bytes) by an
     * 0xRRGGBB colour, keeping alpha.
     */
    public static int multiplyAbgr(int abgr, int rgb) {
        int r = (abgr & 0xFF) * ((rgb >> 16) & 0xFF) / 255;
        int g = ((abgr >> 8) & 0xFF) * ((rgb >> 8) & 0xFF) / 255;
        int b = ((abgr >> 16) & 0xFF) * (rgb & 0xFF) / 255;
        return (abgr & 0xFF000000) | (b << 16) | (g << 8) | r;
    }

    public static int parseHex(String text) {
        String hex = text.startsWith("#") ? text.substring(1) : text;
        if (hex.length() != 6) {
            throw new NumberFormatException("expected #rrggbb, got " + text);
        }
        return Integer.parseInt(hex, 16);
    }
}

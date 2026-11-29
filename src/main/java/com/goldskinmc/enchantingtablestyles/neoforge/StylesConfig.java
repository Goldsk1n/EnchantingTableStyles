package com.goldskinmc.enchantingtablestyles.neoforge;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client config: switches for what a pack may want left as vanilla draws it. */
public final class StylesConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    /** Paint the enchanting table's book (drawn by its block entity renderer, through a mixin). */
    public static final ModConfigSpec.BooleanValue PAINT_BOOK = BUILDER
            .comment("Paint the enchanting table's book cover. Off: the book is drawn as vanilla draws it, whatever its paint.")
            .define("paintBook", true);

    public static final ModConfigSpec SPEC = BUILDER.build();

    // Common config: what players may change, for packs that want a part left vanilla
    private static final ModConfigSpec.Builder COMMON = new ModConfigSpec.Builder();
    static {
        COMMON.comment("Which parts of the enchanting table players may change. A part switched off keeps the look it has",
                "and takes no dye, material or stone, by click or by crafting.").push("parts");
    }
    public static final ModConfigSpec.BooleanValue CLOTH = COMMON.comment("The cloth: a dye.").define("cloth", true);
    public static final ModConfigSpec.BooleanValue COVER = COMMON.comment("The book's cover: a book and a dye, or a dye on the book.")
            .define("cover", true);
    public static final ModConfigSpec.BooleanValue CORNERS = COMMON.comment("The corners: an armor trim material.").define("corners", true);
    public static final ModConfigSpec.BooleanValue BASE = COMMON.comment("The base: crying obsidian, blackstone or deepslate.")
            .define("base", true);
    static {
        COMMON.pop();
    }
    public static final ModConfigSpec COMMON_SPEC = COMMON.build();

    /** A part's switch by its area's name, on before the config has loaded. */
    public static boolean partEnabled(String area) {
        if (!COMMON_SPEC.isLoaded()) {
            return true;
        }
        return switch (area) {
            case "cloth" -> CLOTH.get();
            case "cover", "cover/lining" -> COVER.get();
            case "corners" -> CORNERS.get();
            case "obsidian" -> BASE.get();
            default -> true;
        };
    }

    private StylesConfig() {
    }

    /** The switch, or its default before the config has loaded. */
    public static boolean paintBook() {
        return !SPEC.isLoaded() || PAINT_BOOK.get();
    }
}

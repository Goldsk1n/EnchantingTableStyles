package com.goldskinmc.enchantingtablestyles.forge;

import net.minecraftforge.common.ForgeConfigSpec;

/** Client config: switches for what a pack may want left as vanilla draws it. */
public final class StylesConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    /** Paint the enchanting table's book (drawn by its block entity renderer, through a mixin). */
    public static final ForgeConfigSpec.BooleanValue PAINT_BOOK = BUILDER
            .comment("Paint the enchanting table's book cover. Off: the book is drawn as vanilla draws it, whatever its paint.")
            .define("paintBook", true);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private StylesConfig() {
    }

    /** The switch, or its default before the config has loaded. */
    public static boolean paintBook() {
        return !SPEC.isLoaded() || PAINT_BOOK.get();
    }
}

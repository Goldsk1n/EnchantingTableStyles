package com.goldskinmc.enchantingtablestyles.common;

import net.minecraft.resources.ResourceLocation;

/** Resource locations on every version (1.21 made the constructors factory methods). */
public final class Ids {
    public static final String MOD_ID = "enchantingtablestyles";

    /**
     * The developer's tools (the creative Brush and Scraper, the commands, whole-face paint's overlay and light stain's
     * lifted textures): left out of the release (owner, Nov 27), on in dev runs that set -Denchantingtablestyles.devtools.
     */
    public static final boolean DEV_TOOLS = Boolean.getBoolean("enchantingtablestyles.devtools");

    private Ids() {
    }

    public static ResourceLocation id(String path) {
        return of(MOD_ID, path);
    }

    public static ResourceLocation of(String namespace, String path) {
        //? if >=1.21 {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
        //?} else {
        /*return new ResourceLocation(namespace, path);
        *///?}
    }

    public static ResourceLocation vanilla(String path) {
        return of("minecraft", path);
    }
}

package com.goldskinmc.enchantingtablestyles.common;

import net.minecraft.resources.ResourceLocation;

/** Resource locations and vanilla lookups on every version (1.21 made the constructors factory methods; 26.x renamed the class). */
public final class Ids {
    public static final String MOD_ID = "enchantingtablestyles";

    /**
     * The developer's tools (the creative Brush and Scraper, the commands, whole-face paint's overlay and light stain's
     * lifted textures): left out of the release (owner, Nov 27), on in dev runs that set -Denchantingtablestyles.devtools.
     */
    //? if >=26 {
    /*public static final boolean DEV_TOOLS = false; // 26.x builds leave the tools out
    *///?} else {
    public static final boolean DEV_TOOLS = Boolean.getBoolean("enchantingtablestyles.devtools");
    //?}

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

    /** A vanilla block by name (air if there is none). */
    public static net.minecraft.world.level.block.Block block(String name) {
        //? if >=26 {
        /*return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(vanilla(name));
        *///?} else {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(vanilla(name));
        //?}
    }

    /** A vanilla item by name (air if there is none). */
    public static net.minecraft.world.item.Item item(String name) {
        //? if >=26 {
        /*return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(vanilla(name));
        *///?} else {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(vanilla(name));
        //?}
    }
}

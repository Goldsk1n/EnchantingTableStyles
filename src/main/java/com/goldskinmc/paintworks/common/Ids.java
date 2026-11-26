package com.goldskinmc.paintworks.common;

import net.minecraft.resources.ResourceLocation;

/** Resource locations on every version (1.21 made the constructors factory methods). */
public final class Ids {
    public static final String MOD_ID = "paintworks";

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

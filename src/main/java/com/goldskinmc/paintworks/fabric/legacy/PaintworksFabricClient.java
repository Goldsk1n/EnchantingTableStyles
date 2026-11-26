package com.goldskinmc.paintworks.fabric.legacy;

import net.fabricmc.api.ClientModInitializer;

/** Fabric before 26.x: the client stand-in (nothing to set up until the rendering layer is ported). */
public final class PaintworksFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
    }
}

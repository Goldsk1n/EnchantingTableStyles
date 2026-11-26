package com.goldskinmc.paintworks.fabric.legacy;

import com.goldskinmc.paintworks.core.Paint;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric before 26.x: a stand-in entry point while the port (Fabric's renderer API on the older model classes) is to do.
 * It loads the shared core so the build proves the core compiles and runs on this version.
 */
public final class PaintworksFabric implements ModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("Paintworks");

    @Override
    public void onInitialize() {
        LOGGER.info("Paintworks on Fabric: core loaded ({} trim materials, {} masonry), rendering not ported yet",
                Paint.MATERIALS.size(), Paint.MASONRY.size());
    }
}

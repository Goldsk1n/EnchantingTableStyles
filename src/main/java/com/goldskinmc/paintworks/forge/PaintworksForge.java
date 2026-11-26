package com.goldskinmc.paintworks.forge;

import com.goldskinmc.paintworks.core.Paint;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Forge 1.20.1: a stand-in entry point while the port of the rendering layer is to do. It loads the shared core so the
 * build proves the core compiles and runs on this version (docs/compat-and-reach.md).
 */
@Mod("paintworks")
public final class PaintworksForge {
    private static final Logger LOGGER = LoggerFactory.getLogger("Paintworks");

    public PaintworksForge() {
        LOGGER.info("Paintworks on Forge 1.20.1: core loaded ({} trim materials, {} masonry), rendering not ported yet",
                Paint.MATERIALS.size(), Paint.MASONRY.size());
    }
}

package com.goldskinmc.enchantingtablestyles.fabric.legacy;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Client switches on Fabric (no config system in Fabric API): config/enchantingtablestyles-client.properties, written with the
 * defaults the first time it is read.
 */
public final class StylesConfig {
    private static Boolean paintBook;

    private StylesConfig() {
    }

    /** Paint the enchanting table's book cover. Off: the book is drawn as vanilla draws it. */
    public static boolean paintBook() {
        if (paintBook == null) {
            Path file = FabricLoader.getInstance().getConfigDir().resolve("enchantingtablestyles-client.properties");
            Properties properties = new Properties();
            properties.setProperty("paintBook", "true");
            try {
                if (Files.exists(file)) {
                    try (Reader in = Files.newBufferedReader(file)) {
                        properties.load(in);
                    }
                } else {
                    try (Writer out = Files.newBufferedWriter(file)) {
                        properties.store(out, "EnchantingTableStyles client settings. paintBook: paint the enchanting table's book cover");
                    }
                }
            } catch (IOException e) {
                com.goldskinmc.enchantingtablestyles.common.Log.LOGGER.warn("Enchanting Table Styles: could not read {}: {}", file, e.toString());
            }
            paintBook = Boolean.parseBoolean(properties.getProperty("paintBook", "true"));
        }
        return paintBook;
    }
}

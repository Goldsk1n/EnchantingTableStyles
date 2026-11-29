package com.goldskinmc.enchantingtablestyles.fabric;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Settings on Fabric, every version (no config system in Fabric API), written with the defaults the first time they are read:
 * config/enchantingtablestyles-client.properties (the book) and config/enchantingtablestyles-common.properties (which parts
 * players may change, as NeoForge's and Forge's common config [parts]).
 */
public final class StylesConfig {
    private static Properties client;
    private static Properties common;

    private StylesConfig() {
    }

    /** Paint the enchanting table's book cover. Off: the book is drawn as vanilla draws it. */
    public static boolean paintBook() {
        if (client == null) {
            client = read("enchantingtablestyles-client.properties", "Enchanting Table Styles client settings. paintBook: paint the"
                    + " enchanting table's book cover", "paintBook");
        }
        return Boolean.parseBoolean(client.getProperty("paintBook", "true"));
    }

    /** A part's switch by its area's name. */
    public static boolean partEnabled(String area) {
        if (common == null) {
            common = read("enchantingtablestyles-common.properties", "Enchanting Table Styles: which parts of the enchanting table players"
                    + " may change. A part switched off keeps the look it has and takes no dye, material or stone, by click or by crafting."
                    + " cloth: a dye; cover: a book and a dye, or a dye on the book; corners: an armor trim material; base: crying obsidian,"
                    + " blackstone or deepslate", "cloth", "cover", "corners", "base");
        }
        String key = switch (area) {
            case "cover/lining" -> "cover";
            case "obsidian" -> "base";
            default -> area;
        };
        return Boolean.parseBoolean(common.getProperty(key, "true"));
    }

    private static Properties read(String name, String comment, String... keys) {
        Path file = FabricLoader.getInstance().getConfigDir().resolve(name);
        Properties properties = new Properties();
        for (String key : keys) {
            properties.setProperty(key, "true");
        }
        try {
            if (Files.exists(file)) {
                try (Reader in = Files.newBufferedReader(file)) {
                    properties.load(in);
                }
            } else {
                try (Writer out = Files.newBufferedWriter(file)) {
                    properties.store(out, comment);
                }
            }
        } catch (IOException e) {
            com.goldskinmc.enchantingtablestyles.common.Log.LOGGER.warn("Enchanting Table Styles: could not read {}: {}", file, e.toString());
        }
        return properties;
    }
}

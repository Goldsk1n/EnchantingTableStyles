package com.goldskinmc.paintworks.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/**
 * The crafted looks' recipes match {@link Variants}: each file's result carries exactly the paint the list gives (or a
 * crafted table would not stack with one broken off the wall). Run with -Dpaintworks.writeRecipes=true to write them.
 */
class VariantsTest {
    private static Path recipes() {
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        while (dir != null && !Files.isDirectory(dir.resolve("src/main/resources"))) {
            dir = dir.getParent();
        }
        assertTrue(dir != null, "no src/main/resources above " + System.getProperty("user.dir"));
        return dir.resolve("src/main/resources/data/paintworks/recipe/enchanting_table");
    }

    static String recipe(String stone) {
        String paint = Arrays.stream(Variants.enchantingTable(stone)).mapToObj(Integer::toString).collect(Collectors.joining(", "));
        return """
                {
                  "type": "minecraft:crafting_shaped",
                  "category": "misc",
                  "group": "paintworks_enchanting_table",
                  "pattern": [
                    " S ",
                    "STS",
                    " S "
                  ],
                  "key": {
                    "S": {"item": "minecraft:%s"},
                    "T": {"item": "minecraft:enchanting_table"}
                  },
                  "result": {
                    "id": "minecraft:enchanting_table",
                    "count": 1,
                    "components": {"paintworks:paint": [%s]}
                  }
                }
                """.formatted(stone, paint);
    }

    @Test
    void recipesMatchTheList() throws IOException {
        Path dir = recipes();
        boolean write = Boolean.getBoolean("paintworks.writeRecipes");
        if (write) {
            Files.createDirectories(dir);
        }
        for (String stone : Variants.enchantingTableStones()) {
            Path file = dir.resolve(stone + ".json");
            if (write) {
                Files.writeString(file, recipe(stone), StandardCharsets.UTF_8);
            }
            assertTrue(Files.exists(file), "missing " + file + " (run with -Dpaintworks.writeRecipes=true)");
            assertEquals(recipe(stone), Files.readString(file, StandardCharsets.UTF_8).replace("\r\n", "\n"), file.toString());
        }
        try (var files = Files.list(dir)) {
            assertEquals(Variants.enchantingTableStones().size(), files.count(), "stray recipe files in " + dir);
        }
    }

    @Test
    void namesOnlyCraftedLooks() {
        assertEquals("deepslate", Variants.namedStone(Variants.enchantingTable("deepslate")));
        assertNull(Variants.namedStone(null));
        assertNull(Variants.namedStone(Paint.withArea(null, Paint.areaKey("cloth"), Paint.dye("red"))));
        // Dyed cloth and material corners keep the stone's name; a free colour or a second stone does not
        int[] dyedCloth = Paint.withArea(Variants.enchantingTable("tuff"), Paint.areaKey("cloth"), Paint.dye("blue"));
        assertEquals("tuff", Variants.namedStone(dyedCloth));
        int[] goldCorners = Paint.withArea(dyedCloth, Paint.areaKey("corners"), Paint.material("gold"));
        assertEquals("tuff", Variants.namedStone(goldCorners));
        assertNull(Variants.namedStone(Paint.withArea(dyedCloth, Paint.areaKey("corners"), Paint.of(0xFF0000, Paint.Finish.STAIN))));
        assertNull(Variants.namedStone(Paint.withArea(dyedCloth, Paint.areaKey("corners"), Paint.material("deepslate"))));
        assertTrue(!Variants.enchantingTableStones().contains("obsidian"));
    }
}

package com.goldskinmc.enchantingtablestyles.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

class DyeableTest {
    private static final Dyeable.Part CLOTH = Dyeable.of("enchanting_table");

    @Test
    void dyesThePartAndKeepsTheRest() {
        int[] blue = Dyeable.dyed(Variants.enchantingTable("deepslate"), CLOTH, "blue");
        assertEquals(Paint.dye("blue"), Paint.area(blue, Paint.areaKey("cloth")));
        assertEquals(Paint.material("deepslate"), Paint.area(blue, Paint.areaKey(Variants.BASE_AREA)));
    }

    @Test
    void ownDyeTakesThePaintOff() {
        int[] blue = Dyeable.dyed(null, CLOTH, "blue");
        int[] red = Dyeable.dyed(blue, CLOTH, "red");
        assertEquals(Paint.NONE, Paint.area(red, Paint.areaKey("cloth")));
        assertEquals(true, Paint.bare(red));
    }

    @Test
    void sameColourChangesNothing() {
        int[] blue = Dyeable.dyed(null, CLOTH, "blue");
        assertSame(blue, Dyeable.dyed(blue, CLOTH, "blue"));
        assertNull(Dyeable.dyed(null, CLOTH, "red"));
    }

    @Test
    void onlyKnownBlocks() {
        assertNull(Dyeable.of("stone"));
        assertEquals("cover", Dyeable.BOOK_COVER.area());
    }
}

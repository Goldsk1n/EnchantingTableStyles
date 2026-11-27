package com.goldskinmc.enchantingtablestyles.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import org.junit.jupiter.api.Test;

/** A resource pack's redrawn texture: areas by the nearest of vanilla's grouped colours (as Better Enchanting Table's drape). */
class AreaByColourTest {
    private static final int A = 0xFF000000;
    private static final int RED = A | 0xA22929;
    private static final int DARK_RED = A | 0x6E1F1F;
    private static final int CYAN = A | 0xC3FBF1;
    private static final int OBSIDIAN = A | 0x06030B;

    @Test
    void packPixelsTakeTheNearestGroup() {
        int[] vanilla = {RED, DARK_RED, CYAN, OBSIDIAN};
        int[] groups = {0, 0, 1, -1};
        // The pack moved the cloth (a slightly different red), kept the corner, added its own gold trim, left a hole
        int[] pack = {A | 0xA8302C, RED, CYAN, A | 0xE0B030, 0x00A22929};
        assertArrayEquals(new int[] {0, 0, 1, -1, -1}, AreaByColour.groups(pack, vanilla, groups, false));
    }

    @Test
    void anUnchangedPixelKeepsItsOwnGroup() {
        // The same red outside the mask in vanilla's own place stays out of the area
        int[] vanilla = {RED, RED};
        int[] groups = {0, -1};
        assertArrayEquals(new int[] {0, -1}, AreaByColour.groups(new int[] {RED, RED}, vanilla, groups, true));
    }

    @Test
    void aClothDrawnBlueIsLeftAlone() {
        int[] vanilla = {RED, DARK_RED};
        int[] groups = {0, 0};
        assertArrayEquals(new int[] {-1, -1}, AreaByColour.groups(new int[] {A | 0x3C44AA, A | 0x2A2F7A}, vanilla, groups, false));
    }
}

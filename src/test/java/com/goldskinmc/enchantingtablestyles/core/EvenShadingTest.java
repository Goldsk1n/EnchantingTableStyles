package com.goldskinmc.enchantingtablestyles.core;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Even contrast (owner, Nov 26) against the offline previews he approved: the cloth "P3" and the book "even 3". Wool fits
 * and leather colours are the preview's, read from vanilla's textures.
 */
class EvenShadingTest {
    /** The enchanting table top's cloth tones, darkest first, and its main. */
    private static final int[] CLOTH = {0x6B002F, 0x58162C, 0x7F0728, 0x741D32, 0xA22929};
    private static final int CLOTH_MAIN = 0xA22929;
    private static final int COVER = 0x774E22;
    private static final int LINING = 0xC58439;
    private static final int BROWN = 0x694328;

    private static void near(int expected, int actual) {
        for (int shift = 0; shift <= 16; shift += 8) {
            int e = (expected >> shift) & 0xFF;
            int a = (actual >> shift) & 0xFF;
            assertTrue(Math.abs(e - a) <= 2, String.format("expected #%06X, got #%06X", expected, actual));
        }
    }

    private static void cloth(Shade.Wool wool, int... expected) {
        int[] out = Shade.dyeEven(CLOTH, CLOTH_MAIN, wool);
        for (int i = 0; i < expected.length; i++) {
            near(expected[i], out[i]);
        }
    }

    @Test
    void clothMatchesP3() {
        cloth(new Shade.Wool(0xFEFEFE, 2.127324539576398, 0.0), 0xD1D1D1, 0xCACACA, 0xE0E0E0, 0xDEDEDE, 0xFDFDFD);
        cloth(new Shade.Wool(0xFED93F, 0.16842043023170222, 0.9635480289205413), 0xE3A418, 0xDA9D17, 0xF0B22C, 0xF1AF1D, 0xFED93E);
        cloth(new Shade.Wool(0x169698, -0.5733151940503083, 0.5677345828947344), 0x176875, 0x15616E, 0x187684, 0x177483, 0x169698);
        cloth(new Shade.Wool(0x1C1C20, 0.5203818193732436, -31.666035205384592), 0x020202, 0x020202, 0x090909, 0x070707, 0x1C1C20);
        cloth(new Shade.Wool(0xF4B2C9, 0.019709445414516493, 1.16802546505261), 0xDC7A9E, 0xDA6E97, 0xE58BAC, 0xE689AB, 0xF4B1C9);
    }

    private static void book(int leather, int[] outside, int[] lining) {
        int[] out = Leather.dyeEven(new int[] {0x774E22, 0x875622, 0xA76E2D}, COVER, COVER, leather, BROWN, 1.0, 1.0);
        int[] in = Leather.dyeEven(new int[] {0x774E22, 0xA76E2D, 0xC58439}, COVER, LINING, leather, BROWN, 0.62, 0.85);
        for (int i = 0; i < 3; i++) {
            near(outside[i], out[i]);
            near(lining[i], in[i]);
        }
    }

    @Test
    void bookMatchesEven3() {
        book(0xC9CECD, new int[] {0xCDD2D1, 0xD9DEDD, 0xF6FCFA}, new int[] {0x858A89, 0xABB0AF, 0xC5C9C8});
        book(0xCDAE31, new int[] {0xCFB137, 0xDBBD46, 0xF8DA65}, new int[] {0x927906, 0xBD9F1B, 0xD6B840});
        book(0xC47089, new int[] {0xC6768E, 0xD28199, 0xF09DB5}, new int[] {0x9C5169, 0xC6768E, 0xE08EA6});
        book(0x8E251E, new int[] {0x95271F, 0xA1332A, 0xC04F43}, new int[] {0x8E2019, 0xB9493D, 0xD46254});
        book(0x17171A, new int[] {0x1B1B1E, 0x242427, 0x3A3A3D}, new int[] {0x050507, 0x202023, 0x333336});
    }

    @Test
    void okLabRoundTrips() {
        for (int c : new int[] {0x000000, 0xFFFFFF, 0xA22929, 0x169698, 0xFED93F}) {
            double[] lch = OkLab.lch(c);
            near(c, OkLab.fit(lch[0], lch[1], lch[2]));
        }
    }
}

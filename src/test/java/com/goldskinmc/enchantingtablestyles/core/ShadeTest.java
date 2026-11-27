package com.goldskinmc.enchantingtablestyles.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ShadeTest {
    /** The enchanting table cloth's five tones; the main one last. */
    static final int[] CLOTH = {0x6B002F, 0x58162C, 0x7F0728, 0x741D32, 0xA22929};
    static final int MAIN = 0xA22929;

    private static int channel(int rgb, int shift) {
        return (rgb >> shift) & 0xFF;
    }

    private static void close(int expected, int actual) {
        for (int shift : new int[] {16, 8, 0}) {
            assertTrue(Math.abs(channel(expected, shift) - channel(actual, shift)) <= 1,
                    String.format("%06x vs %06x", expected, actual));
        }
    }

    @Test
    void ownMainColourAtFullStrengthGivesTheArtBack() {
        for (int tone : CLOTH) {
            close(tone, Shade.recolour(tone, MAIN, MAIN, 1.0));
        }
    }

    @Test
    void lightnessStepsAreKept() {
        // Blue cloth: the shadows are darker than the main tone by the same lightness steps as on the red
        int blue = 0x3C44AA;
        double mainL = Shade.hls(Shade.recolour(MAIN, MAIN, blue, Shade.HUE_SHIFT))[1];
        for (int tone : CLOTH) {
            double step = Shade.hls(tone)[1] - Shade.hls(MAIN)[1];
            double got = Shade.hls(Shade.recolour(tone, MAIN, blue, Shade.HUE_SHIFT))[1] - mainL;
            assertEquals(step, got, 0.01);
        }
    }

    @Test
    void whiteStaysGrey() {
        int white = 0xF9FFFE;
        for (int tone : CLOTH) {
            double[] hls = Shade.hls(Shade.recolour(tone, MAIN, white, Shade.HUE_SHIFT));
            assertTrue(hls[2] < 0.2 || hls[1] > 0.95, "near-white keeps little colour");
        }
    }

    @Test
    void woolDyeKeepsTheAreaDepthAndTheWoolMain() {
        // A made-up wool: main 0x3C44AA, darker pixels drifting a little in hue and gaining saturation
        int[] wool = {0x3C44AA, 0x3C44AA, 0x3C44AA, 0x2E3590, 0x2A2F80, 0x4A52BC};
        Shade.Wool fit = Shade.wool(wool);
        close(0x3C44AA, Shade.dye(MAIN, MAIN, fit));
        double mainL = Shade.hls(0x3C44AA)[1];
        double mainH = Shade.hls(0x3C44AA)[0];
        for (int tone : CLOTH) {
            double step = Shade.hls(tone)[1] - Shade.hls(MAIN)[1];
            int got = Shade.dye(tone, MAIN, fit);
            assertEquals(step, Shade.hls(got)[1] - mainL, 0.01);
            double turn = Math.abs(((Shade.hls(got)[0] - mainH + 0.5) % 1.0 + 1.0) % 1.0 - 0.5);
            assertTrue(turn <= Shade.HUE_CAP + 0.01, "hue drift capped");
        }
    }

    @Test
    void headroomKeepsALightDyeWithinWhite() {
        // The book cover: its main tone is its darkest, every other pixel lighter
        int coverMain = 0x774E22;
        int[] cover = {0x774E22, 0x875622, 0xA76E2D, 0xC58439};
        Shade.Wool white = Shade.wool(new int[] {0xFEFEFE, 0xFEFEFE, 0xE4E4E4, 0xF0F0F0});
        double lift = Shade.headroom(cover, coverMain, white);
        assertTrue(lift < -0.1, "white needs headroom");
        int lightest = Shade.dye(0xC58439, coverMain, white, lift);
        assertTrue(Shade.hls(lightest)[1] > 0.97, "lightest lands on white");
        double step = Shade.hls(0xC58439)[1] - Shade.hls(coverMain)[1];
        assertEquals(step, Shade.hls(lightest)[1] - Shade.hls(Shade.dye(coverMain, coverMain, white, lift))[1], 0.01);
        // The cloth has no pixel lighter than its main: never any headroom
        assertEquals(0, Shade.headroom(CLOTH, MAIN, white), 1e-9);
    }

    @Test
    void hlsRoundTrip() {
        for (int rgb : new int[] {0x000000, 0xFFFFFF, 0x3C44AA, 0xFED83D, 0x6B002F}) {
            double[] h = Shade.hls(rgb);
            close(rgb, Shade.rgb(h[0], h[1], h[2]));
        }
    }
}

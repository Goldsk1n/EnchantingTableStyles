package com.goldskinmc.enchantingtablestyles.core;

/**
 * Dyeing an area as leather takes a dye (owner, Nov 26: the enchanting table's book cover; "B" in docs/regions-format.md):
 * each dye takes its hue and saturation from vanilla's leather armour in that dye, and moves the area's own tones as far
 * as it moves the leather from the area's own dye (brown for the book), so that dye gives the area as drawn. Hue and
 * saturation stay flat across tones, as on leather; for dyes darker than the reference the steps between tones shrink in
 * proportion, so black stays black; a group (a lining) can be held under a lightness and calmed. Colours 0xRRGGBB; pure
 * Java, tested without the game.
 */
public final class Leather {
    /** Vanilla's dye colours as leather takes them (DyeColor's texture diffuse colours), in {@link Paint#DYES} order. */
    public static final int[] DIFFUSE = {0xF9FFFE, 0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F, 0xF38BAA, 0x474F52,
            0x9D9D97, 0x169C9C, 0x8932B8, 0x3C44AA, 0x835432, 0x5E7C16, 0xB02E26, 0x1D1D21};

    private Leather() {
    }

    /**
     * The dye whose leather colour is nearest a colour as the eye sees it (OKLab distance): a book dyed by Scholar or
     * Colorful Books, which mix dyes as leather armour does, gives the cover the dye it comes closest to.
     */
    public static String nearestDye(int rgb) {
        double[] c = OkLab.lab(rgb);
        String best = Paint.DYES.get(0);
        double bestDistance = Double.MAX_VALUE;
        for (int i = 0; i < DIFFUSE.length; i++) {
            double[] d = OkLab.lab(DIFFUSE[i]);
            double distance = (c[0] - d[0]) * (c[0] - d[0]) + (c[1] - d[1]) * (c[1] - d[1]) + (c[2] - d[2]) * (c[2] - d[2]);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = Paint.DYES.get(i);
            }
        }
        return best;
    }

    /** Worn leather's colour in a dye: the most common of the grey leather pixels (0xRRGGBB) multiplied by the dye. */
    public static int main(int[] greyLeather, String dye) {
        int c = DIFFUSE[Paint.DYES.indexOf(dye)];
        java.util.Map<Integer, Integer> count = new java.util.HashMap<>();
        for (int p : greyLeather) {
            int r = ((p >> 16) & 0xFF) * ((c >> 16) & 0xFF) / 255;
            int g = ((p >> 8) & 0xFF) * ((c >> 8) & 0xFF) / 255;
            int b = (p & 0xFF) * (c & 0xFF) / 255;
            count.merge((r << 16) | (g << 8) | b, 1, Integer::sum);
        }
        return count.entrySet().stream().max(java.util.Map.Entry.comparingByValue()).orElseThrow().getKey();
    }

    /** The highest lightness a lining's main tone can ask for (a white one), where the ease reaches its ceiling. */
    private static final double EASE_TOP = 1.10;

    /**
     * "Even 3" (owner, Nov 26): the drawn area's structure as the eye sees it (OKLab), on the dyed leather. The colour
     * {@link #dye} gives the area's main tone is the anchor; every pixel's perceived lightness steps from it as the drawn
     * pixel steps from the area's main (a group's lift over the main shrunk for dyes darker than the drawn one), its
     * colour strength is the anchor's times the drawn pixel's ratio to the drawn main (never stronger than the anchor),
     * its hue the anchor's. A group's main above {@code knee} is eased toward {@code ceiling} (the book's lining under
     * its pages, lighter dyes still lighter); knee >= ceiling for none.
     */
    public static int[] dyeEven(int[] tones, int areaMain, int groupMain, int dyed, int reference, double knee, double ceiling) {
        int anchor = dye(new int[] {areaMain}, areaMain, areaMain, dyed, reference, 1.0, 1.0)[0];
        double[] o = OkLab.lch(anchor);
        double[] v0 = OkLab.lch(areaMain);
        double[] vg = OkLab.lch(groupMain);
        double scale = v0[0] > 0 ? Math.min(1.0, o[0] / v0[0]) : 1.0;
        double main = o[0] + (vg[0] - v0[0]) * scale;
        if (knee < ceiling && main > knee) {
            main = knee + (Math.min(main, EASE_TOP) - knee) * (ceiling - knee) / (EASE_TOP - knee);
        }
        int[] out = new int[tones.length];
        for (int i = 0; i < tones.length; i++) {
            double[] v = OkLab.lch(tones[i] & 0xFFFFFF);
            double chroma = v0[1] > 0 ? o[1] * Math.min(v[1] / v0[1], 1.0) : o[1];
            out[i] = OkLab.fit(main + (v[0] - vg[0]), chroma, o[2]);
        }
        return out;
    }

    /**
     * One shade group's pixels dyed. {@code areaMain}: the area's main tone (its leather); {@code groupMain}: this group's
     * (the same for the area's own group); {@code dyed} and {@code reference}: worn leather in the dye and in the area's own
     * dye; {@code maxLightness}: the group's lightest tone is held under it (1 for none); {@code saturation}: a factor on
     * the leather's saturation (1 for none).
     */
    public static int[] dye(int[] tones, int areaMain, int groupMain, int dyed, int reference, double maxLightness, double saturation) {
        double[] dye = Shade.hls(dyed);
        double lb = Shade.hls(reference)[1];
        double scale = lb > 0 ? Math.min(1.0, dye[1] / lb) : 1.0;
        double lo = Shade.hls(areaMain)[1];
        double lg = Shade.hls(groupMain)[1];
        double lt = lo + (dye[1] - lb) + (lg - lo) * scale;
        double top = Double.NEGATIVE_INFINITY;
        for (int t : tones) {
            top = Math.max(top, Shade.hls(t & 0xFFFFFF)[1] - lg);
        }
        if (tones.length > 0) {
            lt -= Math.max(0, lt + top * scale - maxLightness);
        }
        double s = Maths.clamp(dye[2] * saturation, 0, 1);
        int[] out = new int[tones.length];
        for (int i = 0; i < tones.length; i++) {
            double d = Shade.hls(tones[i] & 0xFFFFFF)[1] - lg;
            out[i] = Shade.rgb(dye[0], Maths.clamp(lt + d * scale, 0, 1), s);
        }
        return out;
    }
}

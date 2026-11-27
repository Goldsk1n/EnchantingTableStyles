package com.goldskinmc.enchantingtablestyles.core;

/**
 * Recolouring an area the way its own art is shaded (owner, Nov 26, "D at half strength"): the area's most common colour is
 * its main tone; every other tone keeps its lightness step from the main tone exactly, half its hue shift (vanilla's cloth
 * shadows lean from red toward magenta) and its saturation ratio, applied to the new main colour. A colour with little
 * chroma (white, black, greys) keeps little saturation. Asking for the area's own main colour at full strength gives the
 * area back as drawn. Colours 0xRRGGBB; pure Java, tested without the game.
 */
public final class Shade {
    /** How much of each tone's hue shift from the main tone is kept. */
    public static final double HUE_SHIFT = 0.5;

    private Shade() {
    }

    /** {@code tone} recoloured for an area whose main tone is {@code main}, toward the new main colour {@code target}. */
    public static int recolour(int tone, int main, int target, double hueShift) {
        double[] t = hls(tone);
        double[] m = hls(main);
        double[] c = hls(target);
        int tr = (target >> 16) & 0xFF;
        int tg = (target >> 8) & 0xFF;
        int tb = target & 0xFF;
        double chroma = (Math.max(tr, Math.max(tg, tb)) - Math.min(tr, Math.min(tg, tb))) / 255.0;
        double dh = ((t[0] - m[0] + 0.5) % 1.0 + 1.0) % 1.0 - 0.5;
        double h = ((c[0] + hueShift * dh) % 1.0 + 1.0) % 1.0;
        double l = Maths.clamp(c[1] + (t[1] - m[1]), 0, 1);
        double s = m[2] > 0 ? Maths.clamp(t[2] / m[2] * c[2] * Math.min(1.0, chroma * 2.5), 0, 1) : 0;
        return rgb(h, l, s);
    }

    /** How far a dye's wool hue drift may turn a tone, and the range its saturation ratio may take ("W", Nov 26). */
    public static final double HUE_CAP = 0.02;
    public static final double SAT_MIN = 0.75;
    public static final double SAT_MAX = 1.25;

    /** A dye's shading, read from its wool: main colour, hue slope and saturation-ratio slope against lightness offset. */
    public record Wool(int main, double hueSlope, double satSlope) {
    }

    /** Fits a wool texture's shading: least squares over its pixels (0xRRGGBB), lightness offset from its main colour. */
    public static Wool wool(int[] rgb) {
        java.util.Map<Integer, Integer> count = new java.util.HashMap<>();
        for (int c : rgb) {
            count.merge(c & 0xFFFFFF, 1, Integer::sum);
        }
        int main = count.entrySet().stream().max(java.util.Map.Entry.comparingByValue()).orElseThrow().getKey();
        double[] m = hls(main);
        int n = rgb.length;
        double[] x = new double[n];
        double[] hy = new double[n];
        double[] sy = new double[n];
        for (int i = 0; i < n; i++) {
            double[] p = hls(rgb[i] & 0xFFFFFF);
            x[i] = p[1] - m[1];
            hy[i] = ((p[0] - m[0] + 0.5) % 1.0 + 1.0) % 1.0 - 0.5;
            sy[i] = m[2] > 0 ? p[2] / m[2] : 1;
        }
        return new Wool(main, slope(x, hy), slope(x, sy));
    }

    private static double slope(double[] x, double[] y) {
        double mx = 0;
        double my = 0;
        for (int i = 0; i < x.length; i++) {
            mx += x[i];
            my += y[i];
        }
        mx /= x.length;
        my /= x.length;
        double num = 0;
        double den = 0;
        for (int i = 0; i < x.length; i++) {
            num += (x[i] - mx) * (y[i] - my);
            den += (x[i] - mx) * (x[i] - mx);
        }
        return den < 1e-12 ? 0 : num / den;
    }

    /**
     * W's headroom: how far the dye's lightness is lowered first so the area's lightest pixel stays within white (0, or
     * negative). {@code tones} are the area's pixels (0xRRGGBB) in one texture.
     */
    public static double headroom(int[] tones, int areaMain, Wool wool) {
        double lm = hls(areaMain)[1];
        double top = Double.NEGATIVE_INFINITY;
        for (int t : tones) {
            top = Math.max(top, hls(t & 0xFFFFFF)[1] - lm);
        }
        return tones.length == 0 ? 0 : Math.min(0, 1 - (hls(wool.main())[1] + top));
    }

    /** "W": {@code tone} of an area whose main tone is {@code areaMain}, dyed as {@code wool} shades, at the area's own depth. */
    public static int dye(int tone, int areaMain, Wool wool) {
        return dye(tone, areaMain, wool, 0);
    }

    /** "W" with the dye's lightness lowered by {@code -lift} first ({@link #headroom}). */
    public static int dye(int tone, int areaMain, Wool wool, double lift) {
        double[] t = hls(tone);
        double[] a = hls(areaMain);
        double[] w = hls(wool.main());
        double d = t[1] - a[1];
        double h = ((w[0] + Maths.clamp(wool.hueSlope() * d, -HUE_CAP, HUE_CAP)) % 1.0 + 1.0) % 1.0;
        double l = Maths.clamp(w[1] + lift + d, 0, 1);
        double s = Maths.clamp(w[2] * Maths.clamp(1 + wool.satSlope() * d, SAT_MIN, SAT_MAX), 0, 1);
        return rgb(h, l, s);
    }

    /**
     * "W, even" (owner, Nov 26, "P3"): W's hue and saturation for each tone, its lightness set so that its perceived
     * lightness (OKLab L) steps from the dye's wool exactly as the drawn tone steps from the area's main tone; every dye
     * then shows the drawn area's contrast. The whole area moves down first if its lightest tone would pass white.
     * {@code tones}: the area's pixels in one texture.
     */
    public static int[] dyeEven(int[] tones, int areaMain, Wool wool) {
        double[] a = hls(areaMain);
        double[] w = hls(wool.main());
        double vMain = OkLab.lightness(areaMain);
        double target = OkLab.lightness(wool.main());
        double top = Double.NEGATIVE_INFINITY;
        double[] offsets = new double[tones.length];
        for (int i = 0; i < tones.length; i++) {
            offsets[i] = OkLab.lightness(tones[i] & 0xFFFFFF) - vMain;
            top = Math.max(top, offsets[i]);
        }
        double shift = tones.length == 0 ? 0 : Math.max(0, target + top - 1);
        int[] out = new int[tones.length];
        for (int i = 0; i < tones.length; i++) {
            double d = hls(tones[i] & 0xFFFFFF)[1] - a[1];
            double h = ((w[0] + Maths.clamp(wool.hueSlope() * d, -HUE_CAP, HUE_CAP)) % 1.0 + 1.0) % 1.0;
            double s = Maths.clamp(w[2] * Maths.clamp(1 + wool.satSlope() * d, SAT_MIN, SAT_MAX), 0, 1);
            out[i] = atLightness(h, s, target - shift + offsets[i]);
        }
        return out;
    }

    /** The colour of HLS hue h and saturation s whose perceived lightness (OKLab L) is {@code target}. */
    static int atLightness(double h, double s, double target) {
        double lo = 0;
        double hi = 1;
        for (int i = 0; i < 30; i++) {
            double mid = (lo + hi) / 2;
            if (OkLab.lightness(rgb(h, mid, s)) < target) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return rgb(h, (lo + hi) / 2, s);
    }

    /** Hue, lightness, saturation in 0-1 (as Python's colorsys.rgb_to_hls). */
    static double[] hls(int rgb) {
        double r = ((rgb >> 16) & 0xFF) / 255.0;
        double g = ((rgb >> 8) & 0xFF) / 255.0;
        double b = (rgb & 0xFF) / 255.0;
        double max = Math.max(r, Math.max(g, b));
        double min = Math.min(r, Math.min(g, b));
        double l = (max + min) / 2;
        if (max == min) {
            return new double[] {0, l, 0};
        }
        double d = max - min;
        double s = l <= 0.5 ? d / (max + min) : d / (2 - max - min);
        double rc = (max - r) / d;
        double gc = (max - g) / d;
        double bc = (max - b) / d;
        double h = r == max ? bc - gc : g == max ? 2 + rc - bc : 4 + gc - rc;
        return new double[] {((h / 6) % 1 + 1) % 1, l, s};
    }

    static int rgb(double h, double l, double s) {
        if (s == 0) {
            int v = (int) Math.round(l * 255);
            return (v << 16) | (v << 8) | v;
        }
        double m2 = l <= 0.5 ? l * (1 + s) : l + s - l * s;
        double m1 = 2 * l - m2;
        int r = (int) Math.round(channel(m1, m2, h + 1.0 / 3) * 255);
        int g = (int) Math.round(channel(m1, m2, h) * 255);
        int b = (int) Math.round(channel(m1, m2, h - 1.0 / 3) * 255);
        return (r << 16) | (g << 8) | b;
    }

    private static double channel(double m1, double m2, double hue) {
        hue = (hue % 1 + 1) % 1;
        if (hue < 1.0 / 6) {
            return m1 + (m2 - m1) * hue * 6;
        }
        if (hue < 0.5) {
            return m2;
        }
        if (hue < 2.0 / 3) {
            return m1 + (m2 - m1) * (2.0 / 3 - hue) * 6;
        }
        return m1;
    }
}

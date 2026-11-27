package com.goldskinmc.enchantingtablestyles.core;

/**
 * OKLab (Björn Ottosson's perceptual colour space): its L is lightness as the eye sees it, so the same step in L looks the
 * same on any hue, which HLS lightness does not (owner, Nov 26: dyed cloth looked too sharp in some dyes, too soft in
 * others). Colours 0xRRGGBB; pure Java.
 */
public final class OkLab {
    private OkLab() {
    }

    private static double linear(int channel) {
        double c = channel / 255.0;
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static int gamma(double c) {
        c = Maths.clamp(c, 0, 1);
        double v = c <= 0.0031308 ? c * 12.92 : 1.055 * Math.pow(c, 1 / 2.4) - 0.055;
        return (int) Math.round(Maths.clamp(v * 255, 0, 255));
    }

    /** {L, a, b} of a colour. */
    public static double[] lab(int rgb) {
        double r = linear((rgb >> 16) & 0xFF);
        double g = linear((rgb >> 8) & 0xFF);
        double b = linear(rgb & 0xFF);
        double l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
        double m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
        double s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
        return new double[] {0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s,
                1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s,
                0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s};
    }

    /** {L, chroma, hue in radians}. */
    public static double[] lch(int rgb) {
        double[] lab = lab(rgb);
        return new double[] {lab[0], Math.hypot(lab[1], lab[2]), Math.atan2(lab[2], lab[1])};
    }

    public static double lightness(int rgb) {
        return lab(rgb)[0];
    }

    /** Linear sRGB of an OKLab colour (may fall outside 0-1). */
    private static double[] linearRgb(double L, double a, double b) {
        double l = L + 0.3963377774 * a + 0.2158037573 * b;
        double m = L - 0.1055613458 * a - 0.0638541728 * b;
        double s = L - 0.0894841775 * a - 1.2914855480 * b;
        l = l * l * l;
        m = m * m * m;
        s = s * s * s;
        return new double[] {4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
                -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
                -0.0041960863 * l - 0.7034186147 * m + 1.7076147010 * s};
    }

    /** The colour at lightness L, hue h, with chroma C lowered in 40 steps until it fits sRGB. */
    public static int fit(double L, double C, double h) {
        for (int i = 40; i >= 0; i--) {
            double k = i / 40.0;
            double[] lin = linearRgb(L, C * k * Math.cos(h), C * k * Math.sin(h));
            if (Math.min(lin[0], Math.min(lin[1], lin[2])) >= -1e-4 && Math.max(lin[0], Math.max(lin[1], lin[2])) <= 1 + 1e-4) {
                return (gamma(lin[0]) << 16) | (gamma(lin[1]) << 8) | gamma(lin[2]);
            }
        }
        double[] lin = linearRgb(L, 0, 0);
        return (gamma(lin[0]) << 16) | (gamma(lin[1]) << 8) | gamma(lin[2]);
    }
}

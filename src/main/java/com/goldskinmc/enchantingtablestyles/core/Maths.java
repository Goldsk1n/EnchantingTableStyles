package com.goldskinmc.enchantingtablestyles.core;

/** Small maths shared by the core, kept to Java 17 (Forge 1.20.1 runs on it; {@code Math.clamp} came in Java 21). */
public final class Maths {
    private Maths() {
    }

    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}

package com.goldskinmc.enchantingtablestyles.core;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.LongConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import org.jetbrains.annotations.Nullable;

/**
 * The paint the client knows of, per chunk section. Written on the client thread, read by chunk meshing threads: each
 * section's map is replaced whole on change (copy on write), so readers never see one half-written. A section with no
 * paint costs one hash lookup per block meshed, and no paint anywhere costs one emptiness check.
 */
public final class ClientPaint {
    private static final Map<Long, Long2ObjectMap<int[]>> SECTIONS = new ConcurrentHashMap<>();

    private ClientPaint() {
    }

    @Nullable
    public static int[] get(BlockPos pos) {
        if (SECTIONS.isEmpty()) {
            return null;
        }
        Long2ObjectMap<int[]> section = SECTIONS.get(SectionPos.asLong(pos));
        return section == null ? null : section.get(pos.asLong());
    }

    public static boolean any() {
        return !SECTIONS.isEmpty();
    }

    /** Sets (or, with bare faces, clears) one block's paint; calls {@code dirty} with its section to re-mesh. */
    public static void set(long pos, @Nullable int[] faces, LongConsumer dirty) {
        long key = SectionPos.asLong(BlockPos.of(pos));
        boolean[] changed = new boolean[1];
        SECTIONS.compute(key, (k, old) -> {
            int[] before = old == null ? null : old.get(pos);
            if (Paint.bare(faces) ? before == null : before != null && java.util.Arrays.equals(before, faces)) {
                return old;
            }
            changed[0] = true;
            Long2ObjectOpenHashMap<int[]> copy = old == null ? new Long2ObjectOpenHashMap<>() : new Long2ObjectOpenHashMap<>(old);
            if (Paint.bare(faces)) {
                copy.remove(pos);
            } else {
                copy.put(pos, faces.clone());
            }
            return copy.isEmpty() ? null : copy;
        });
        if (changed[0]) {
            dirty.accept(key);
        }
    }

    /** Forgets every section of chunk (x, z), as when it unloads. */
    public static void dropChunk(int chunkX, int chunkZ) {
        SECTIONS.keySet().removeIf(key -> SectionPos.x(key) == chunkX && SectionPos.z(key) == chunkZ);
    }

    public static void clear() {
        SECTIONS.clear();
    }

    /** Every painted block (position as a long, its six faces), for approach B's overlay and the developer's counts. */
    public static void forEach(BiConsumer<Long, int[]> action) {
        for (Long2ObjectMap<int[]> section : SECTIONS.values()) {
            for (Long2ObjectMap.Entry<int[]> e : section.long2ObjectEntrySet()) {
                action.accept(e.getLongKey(), e.getValue());
            }
        }
    }

    public static int faceCount() {
        int[] count = new int[1];
        forEach((pos, faces) -> {
            for (int i = 0; i < faces.length; i++) {
                // Six faces, then (area key, paint) pairs: count faces and painted areas, never the keys
                if ((i < Paint.FACES || (i - Paint.FACES) % 2 == 1) && Paint.present(faces[i])) {
                    count[0]++;
                }
            }
        });
        return count[0];
    }
}

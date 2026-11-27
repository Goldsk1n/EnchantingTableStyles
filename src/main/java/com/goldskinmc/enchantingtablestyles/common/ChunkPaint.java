package com.goldskinmc.enchantingtablestyles.common;

import com.goldskinmc.enchantingtablestyles.core.Paint;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

/** One chunk's paint on the server: block position (as a long) to six faces. Saved with the chunk (a data attachment on NeoForge and Fabric, a capability on Forge 1.20.1). */
public final class ChunkPaint {
    record Entry(long pos, int[] faces) {
        static final Codec<Entry> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.LONG.fieldOf("pos").forGetter(Entry::pos),
                Codec.INT_STREAM.xmap(IntStream::toArray, Arrays::stream).fieldOf("faces").forGetter(Entry::faces)
        ).apply(i, Entry::new));
    }

    public static final Codec<ChunkPaint> CODEC = Entry.CODEC.listOf().xmap(entries -> {
        ChunkPaint paint = new ChunkPaint();
        for (Entry e : entries) {
            if (e.faces.length >= Paint.FACES && !Paint.bare(e.faces)) {
                paint.blocks.put(e.pos, e.faces);
            }
        }
        return paint;
    }, paint -> {
        List<Entry> entries = new ArrayList<>(paint.blocks.size());
        paint.blocks.long2ObjectEntrySet().forEach(e -> entries.add(new Entry(e.getLongKey(), e.getValue())));
        return entries;
    });

    final Long2ObjectOpenHashMap<int[]> blocks = new Long2ObjectOpenHashMap<>();

    public Long2ObjectMap<int[]> blocks() {
        return blocks;
    }
}

package com.goldskinmc.paintworks.fabric.legacy;

import com.goldskinmc.paintworks.core.Paint;
import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** An item's paint: six faces and any painted areas (core.Paint), faces all alike on a plain item. A list, so that components compare by value. */
public record ItemPaint(List<Integer> faces) {
    public static final Codec<ItemPaint> CODEC = Codec.INT.listOf(Paint.FACES, 64).xmap(ItemPaint::new, ItemPaint::faces);
    public static final StreamCodec<ByteBuf, ItemPaint> STREAM_CODEC = ByteBufCodecs.INT.apply(ByteBufCodecs.list(64))
            .map(ItemPaint::new, ItemPaint::faces);

    public static ItemPaint of(int[] faces) {
        return new ItemPaint(java.util.Arrays.stream(faces).boxed().toList());
    }

    public static ItemPaint all(int face) {
        return of(new int[] {face, face, face, face, face, face});
    }

    public int[] array() {
        return faces.stream().mapToInt(Integer::intValue).toArray();
    }
}

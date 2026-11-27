package com.goldskinmc.enchantingtablestyles.common;

import com.goldskinmc.enchantingtablestyles.core.Paint;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * An item's paint: six faces and any painted areas (core.Paint), faces all alike on a plain item. A list, so that item
 * components compare by value. On 1.21 it is an item component (registered by the loader into {@link #TYPE}); on 1.20.1,
 * an int array in the stack's tag. The Brush's own paint likewise ({@link #BRUSH_TYPE}, or the tag).
 */
public record ItemPaint(List<Integer> faces) {
    //? if >=1.21 {
    public static final com.mojang.serialization.Codec<ItemPaint> CODEC = com.mojang.serialization.Codec.INT.listOf(Paint.FACES, 64)
            .xmap(ItemPaint::new, ItemPaint::faces);
    public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, ItemPaint> STREAM_CODEC =
            net.minecraft.network.codec.ByteBufCodecs.INT.apply(net.minecraft.network.codec.ByteBufCodecs.list(64))
                    .map(ItemPaint::new, ItemPaint::faces);
    /** The item components, set by the loader as it registers them. */
    public static net.minecraft.core.component.DataComponentType<ItemPaint> TYPE;
    public static net.minecraft.core.component.DataComponentType<Integer> BRUSH_TYPE;
    //?} else {
    /*private static final String PAINT = "enchantingtablestyles:paint";
    private static final String BRUSH = "enchantingtablestyles:brush";
    *///?}

    public static ItemPaint of(int[] faces) {
        return new ItemPaint(java.util.Arrays.stream(faces).boxed().toList());
    }

    public static ItemPaint all(int face) {
        return of(new int[] {face, face, face, face, face, face});
    }

    public int[] array() {
        return faces.stream().mapToInt(Integer::intValue).toArray();
    }

    @Nullable
    public static ItemPaint get(ItemStack stack) {
        //? if >=1.21 {
        return stack.get(TYPE);
        //?} else {
        /*net.minecraft.nbt.CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(PAINT)) {
            return null;
        }
        int[] faces = tag.getIntArray(PAINT);
        return faces.length >= Paint.FACES ? of(faces) : null;
        *///?}
    }

    public static void set(ItemStack stack, ItemPaint paint) {
        //? if >=1.21 {
        stack.set(TYPE, paint);
        //?} else {
        /*stack.getOrCreateTag().putIntArray(PAINT, paint.array());
        *///?}
    }

    public static boolean has(ItemStack stack) {
        //? if >=1.21 {
        return stack.has(TYPE);
        //?} else {
        /*return stack.getTag() != null && stack.getTag().contains(PAINT);
        *///?}
    }

    public static void remove(ItemStack stack) {
        //? if >=1.21 {
        stack.remove(TYPE);
        //?} else {
        /*stack.removeTagKey(PAINT);
        *///?}
    }

    public static int brush(ItemStack stack, int fallback) {
        //? if >=1.21 {
        return stack.getOrDefault(BRUSH_TYPE, fallback);
        //?} else {
        /*net.minecraft.nbt.CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(BRUSH) ? tag.getInt(BRUSH) : fallback;
        *///?}
    }

    public static void setBrush(ItemStack stack, int paint) {
        //? if >=1.21 {
        stack.set(BRUSH_TYPE, paint);
        //?} else {
        /*stack.getOrCreateTag().putInt(BRUSH, paint);
        *///?}
    }
}

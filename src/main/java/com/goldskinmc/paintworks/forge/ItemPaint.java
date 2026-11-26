package com.goldskinmc.paintworks.forge;

import com.goldskinmc.paintworks.core.Paint;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * An item's paint: six faces and any painted areas (core.Paint), faces all alike on a plain item. Forge 1.20.1 has no
 * item components: it is an int array in the stack's tag ({@code paintworks:paint}), as is the Brush's paint
 * ({@code paintworks:brush}).
 */
public record ItemPaint(List<Integer> faces) {
    private static final String PAINT = "paintworks:paint";
    private static final String BRUSH = "paintworks:brush";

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
        CompoundTag tag = stack.getTag();
        if (tag == null || !tag.contains(PAINT)) {
            return null;
        }
        int[] faces = tag.getIntArray(PAINT);
        return faces.length >= Paint.FACES ? of(faces) : null;
    }

    public static void set(ItemStack stack, ItemPaint paint) {
        stack.getOrCreateTag().putIntArray(PAINT, paint.array());
    }

    public static boolean has(ItemStack stack) {
        return stack.getTag() != null && stack.getTag().contains(PAINT);
    }

    public static void remove(ItemStack stack) {
        stack.removeTagKey(PAINT);
    }

    public static int brush(ItemStack stack, int fallback) {
        CompoundTag tag = stack.getTag();
        return tag != null && tag.contains(BRUSH) ? tag.getInt(BRUSH) : fallback;
    }

    public static void setBrush(ItemStack stack, int paint) {
        stack.getOrCreateTag().putInt(BRUSH, paint);
    }
}

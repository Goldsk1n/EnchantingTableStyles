package com.goldskinmc.enchantingtablestyles.common.client;

import com.goldskinmc.enchantingtablestyles.common.PaintNetwork;
import com.goldskinmc.enchantingtablestyles.core.ClientPaint;
//? if <26
import com.goldskinmc.enchantingtablestyles.core.RenderSettings;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.SectionPos;
import org.jetbrains.annotations.Nullable;

/**
 * Paint from the server on the client, called by each loader's payload handler on the client thread; and the paint of a
 * block the player just placed, guessed on the client as vanilla guesses the block, so a styled table is never drawn plain
 * for the frames before the server's paint arrives (seen on 26.3, Nov 28).
 */
public final class ClientPaintSync {
    /** Places whose paint is a guess not yet answered by the server (client thread only). */
    private static final LongOpenHashSet PREDICTED = new LongOpenHashSet();

    private ClientPaintSync() {
    }

    /** Stores the paint and re-meshes the sections it touches. */
    public static void apply(List<PaintNetwork.Entry> entries) {
        for (PaintNetwork.Entry entry : entries) {
            PREDICTED.remove(entry.pos());
            set(entry.pos(), entry.faces());
        }
    }

    /** The player placed a block from a painted item here: show its paint now; the server's answer follows. */
    public static void predict(long pos, int[] faces) {
        PREDICTED.add(pos);
        set(pos, faces);
    }

    /** Whether this place's paint is still a guess. */
    public static boolean predicted(long pos) {
        return PREDICTED.contains(pos);
    }

    /** The block at a guessed place became another (the server refused the placement): the guess goes with it. */
    public static void forget(long pos) {
        if (PREDICTED.remove(pos)) {
            set(pos, null);
        }
    }

    private static void set(long pos, @Nullable int[] faces) {
        Minecraft mc = Minecraft.getInstance();
        //? if >=26 {
        /*ClientPaint.set(pos, faces, key -> mc.levelExtractor.setSectionDirty(SectionPos.x(key), SectionPos.y(key), SectionPos.z(key)));
        *///?} else {
        ClientPaint.set(pos, faces, key -> {
            if (RenderSettings.approach == RenderSettings.Approach.A) {
                mc.levelRenderer.setSectionDirty(SectionPos.x(key), SectionPos.y(key), SectionPos.z(key));
            }
        });
        //?}
    }
}

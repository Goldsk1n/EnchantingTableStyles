package com.goldskinmc.enchantingtablestyles.common;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

/**
 * What the shared code needs from the loader it runs on: where a chunk's paint is kept, how a payload reaches a player (the client's
 * half is common.client.ClientPlatform). Each loader's entry point sets one ({@link #set}) before anything else runs.
 */
public interface Platform {
    /** The chunk's paint, or null when it has none. */
    @Nullable
    ChunkPaint chunkPaint(LevelChunk chunk);

    /** The chunk's paint, made if missing (the chunk is marked unsaved by the caller). */
    ChunkPaint chunkPaintOrCreate(LevelChunk chunk);

    /** Drops an empty chunk's paint (loaders that keep it on every chunk may ignore this). */
    void removeChunkPaint(LevelChunk chunk);

    void sendToPlayer(ServerPlayer player, PaintNetwork.PaintPayload payload);

    /**
     * Whether players may change this part of a block (its area's name: cloth, cover, corners, obsidian for the base), by
     * the pack's config; a part switched off keeps what it has and takes no dye, material or stone.
     */
    default boolean partEnabled(String area) {
        return true;
    }

    static Platform get() {
        return Holder.instance;
    }

    static void set(Platform platform) {
        Holder.instance = platform;
    }

    final class Holder {
        private static Platform instance;

        private Holder() {
        }
    }
}

package com.goldskinmc.enchantingtablestyles.common;

import com.goldskinmc.enchantingtablestyles.core.Paint;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

/**
 * Paint on the server: reading and writing a chunk's paint (kept where the {@link Platform} keeps it), telling the players
 * who see it, and paint on dropped blocks. The loaders call in from their events: {@link #chunkSent}, {@link #itemAppeared}
 * or {@link #dropPaint}, {@link #tickEnd}, {@link #toolGoesFirst}.
 */
public final class PaintServer {
    /**
     * Paint taken off blocks this tick because they changed, and the block each was: a player's break removes the block
     * before its drops are made, so the drops look here.
     */
    private static final Long2ObjectOpenHashMap<int[]> REMOVED_THIS_TICK = new Long2ObjectOpenHashMap<>();
    private static final Long2ObjectOpenHashMap<Block> REMOVED_BLOCKS = new Long2ObjectOpenHashMap<>();
    /** Bytes of paint payloads sent, for the measurements. */
    public static long bytesSent;
    public static long payloadsSent;

    private PaintServer() {
    }

    @Nullable
    public static int[] get(Level level, BlockPos pos) {
        ChunkPaint paint = Platform.get().chunkPaint(level.getChunkAt(pos));
        return paint == null ? null : paint.blocks.get(pos.asLong());
    }

    /** Sets one block's paint (bare faces clear it) and tells everyone who sees the chunk. */
    public static void set(ServerLevel level, BlockPos pos, @Nullable int[] faces) {
        setQuietly(level, pos, faces);
        //? if >=26 {
        /*send(level, ChunkPos.containing(pos), List.of(new PaintNetwork.Entry(pos.asLong(), faces == null ? new int[Paint.FACES] : faces)));
        *///?} else {
        send(level, new ChunkPos(pos), List.of(new PaintNetwork.Entry(pos.asLong(), faces == null ? new int[Paint.FACES] : faces)));
        //?}
    }

    /** Sets paint without telling anyone; returns true when it changed. For bulk changes that are sent together. */
    public static boolean setQuietly(ServerLevel level, BlockPos pos, @Nullable int[] faces) {
        LevelChunk chunk = level.getChunkAt(pos);
        boolean bare = Paint.bare(faces);
        ChunkPaint paint = Platform.get().chunkPaint(chunk);
        if (bare && paint == null) {
            return false;
        }
        if (paint == null) {
            paint = Platform.get().chunkPaintOrCreate(chunk);
        }
        int[] before = bare ? paint.blocks.remove(pos.asLong()) : paint.blocks.put(pos.asLong(), faces.clone());
        if (paint.blocks.isEmpty()) {
            Platform.get().removeChunkPaint(chunk);
        }
        //? if >=26 {
        /*chunk.markUnsaved();
        *///?} else {
        chunk.setUnsaved(true);
        //?}
        return bare ? before != null : !java.util.Arrays.equals(before, faces);
    }

    /** Sends paint to every player who has the chunk. */
    public static void send(ServerLevel level, ChunkPos chunk, List<PaintNetwork.Entry> entries) {
        if (entries.isEmpty()) {
            return;
        }
        PaintNetwork.PaintPayload payload = new PaintNetwork.PaintPayload(entries);
        for (ServerPlayer player : level.getChunkSource().chunkMap.getPlayers(chunk, false)) {
            sendTo(player, payload);
        }
    }

    private static void sendTo(ServerPlayer player, PaintNetwork.PaintPayload payload) {
        Platform.get().sendToPlayer(player, payload);
        bytesSent += payload.sizeInBytes();
        payloadsSent++;
    }

    /** A chunk was just sent to a player: its paint follows. */
    public static void chunkSent(ServerPlayer player, LevelChunk chunk) {
        ChunkPaint paint = Platform.get().chunkPaint(chunk);
        if (paint == null || paint.blocks.isEmpty()) {
            return;
        }
        List<PaintNetwork.Entry> entries = new ArrayList<>(paint.blocks.size());
        paint.blocks.long2ObjectEntrySet().forEach(e -> entries.add(new PaintNetwork.Entry(e.getLongKey(), e.getValue())));
        sendTo(player, new PaintNetwork.PaintPayload(entries));
    }

    /** From LevelChunkMixin: a block turned into another block on the server, so its paint goes. */
    public static void blockChanged(LevelChunk chunk, BlockPos pos, Block was) {
        ChunkPaint paint = Platform.get().chunkPaint(chunk);
        if (paint == null || !(chunk.getLevel() instanceof ServerLevel level)) {
            return;
        }
        int[] faces = paint.blocks.get(pos.asLong());
        if (faces == null) {
            return;
        }
        REMOVED_THIS_TICK.put(pos.asLong(), faces);
        REMOVED_BLOCKS.put(pos.asLong(), was);
        set(level, pos, null);
    }

    /** From BlockItemMixin: a block placed from an item carrying paint takes it on. */
    public static void placedFrom(ServerLevel level, BlockPos pos, ItemStack stack) {
        ItemPaint paint = ItemPaint.get(stack);
        if (paint != null) {
            set(level, pos, paint.array());
        }
    }

    /**
     * With a Brush or Scraper in hand the tool goes first: blocks that open a screen on right-click (the enchanting table)
     * would otherwise never let it act.
     */
    public static boolean toolGoesFirst(ItemStack stack) {
        //? if >=26 {
        /*return false; // 26.x builds leave the tools out
        *///?} else {
        return stack.getItem() instanceof BrushItem || stack.getItem() instanceof ScraperItem;
        //?}
    }

    /** Loaders with a block drops event: the paint a broken block's drops take, or null. */
    @Nullable
    public static int[] dropPaint(Level level, BlockPos pos) {
        int[] faces = REMOVED_THIS_TICK.get(pos.asLong());
        return faces != null ? faces : get(level, pos);
    }

    /** A drop that is the broken block's own item takes its paint. */
    public static void paintDrop(ItemStack stack, Block block, int[] faces) {
        // Its own item: also a table placed before Easy Magic, which drops the vanilla item now placing Easy Magic's block
        if (stack.getItem() instanceof BlockItem blockItem && (blockItem.getBlock() == block || blockItem == block.asItem())) {
            ItemPaint.set(stack, ItemPaint.of(faces));
        }
    }

    /**
     * Loaders without a block drops event: a dropped item that appears inside a painted block, or where paint went this
     * tick, and is that block's item, takes the paint. Both orders happen: Level.destroyBlock drops before it removes the
     * block, a player's break removes it first.
     */
    public static void itemAppeared(ItemEntity drop, ServerLevel level) {
        if (drop.tickCount > 0) {
            return;
        }
        BlockPos at = BlockPos.containing(drop.position());
        int[] faces = REMOVED_THIS_TICK.get(at.asLong());
        Block block = REMOVED_BLOCKS.get(at.asLong());
        if (faces == null) {
            faces = get(level, at);
            block = level.getBlockState(at).getBlock();
        }
        if (faces != null) {
            paintDrop(drop.getItem(), block, faces);
        }
    }

    public static void tickEnd() {
        REMOVED_THIS_TICK.clear();
        REMOVED_BLOCKS.clear();
    }
}

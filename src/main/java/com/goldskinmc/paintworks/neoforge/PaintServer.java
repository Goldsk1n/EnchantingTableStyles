package com.goldskinmc.paintworks.neoforge;

import com.goldskinmc.paintworks.neoforge.Paintworks;
import com.goldskinmc.paintworks.core.Paint;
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
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.ChunkWatchEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Paint on the server: reading and writing a chunk's paint, telling the players who see it, and paint on dropped blocks. */
@EventBusSubscriber(modid = Paintworks.MOD_ID)
public final class PaintServer {
    /**
     * Paint taken off blocks this tick because they changed: a broken block is gone before its drops are made, so the drops
     * look here.
     */
    private static final Long2ObjectOpenHashMap<int[]> REMOVED_THIS_TICK = new Long2ObjectOpenHashMap<>();
    /** Bytes of paint payloads sent, for the measurements. */
    public static long bytesSent;
    public static long payloadsSent;

    private PaintServer() {
    }

    @Nullable
    public static int[] get(Level level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        if (!chunk.hasData(Paintworks.CHUNK_PAINT)) {
            return null;
        }
        return chunk.getData(Paintworks.CHUNK_PAINT).blocks.get(pos.asLong());
    }

    /** Sets one block's paint (bare faces clear it) and tells everyone who sees the chunk. */
    public static void set(ServerLevel level, BlockPos pos, @Nullable int[] faces) {
        setQuietly(level, pos, faces);
        send(level, new ChunkPos(pos), List.of(new PaintNetwork.Entry(pos.asLong(), faces == null ? new int[Paint.FACES] : faces)));
    }

    /** Sets paint without telling anyone; returns true when it changed. For bulk changes that are sent together. */
    public static boolean setQuietly(ServerLevel level, BlockPos pos, @Nullable int[] faces) {
        LevelChunk chunk = level.getChunkAt(pos);
        boolean bare = Paint.bare(faces);
        if (bare && !chunk.hasData(Paintworks.CHUNK_PAINT)) {
            return false;
        }
        ChunkPaint paint = chunk.getData(Paintworks.CHUNK_PAINT);
        int[] before = bare ? paint.blocks.remove(pos.asLong()) : paint.blocks.put(pos.asLong(), faces.clone());
        if (paint.blocks.isEmpty()) {
            chunk.removeData(Paintworks.CHUNK_PAINT);
        }
        chunk.setUnsaved(true);
        return bare ? before != null : !java.util.Arrays.equals(before, faces);
    }

    public static void send(ServerLevel level, ChunkPos chunk, List<PaintNetwork.Entry> entries) {
        if (entries.isEmpty()) {
            return;
        }
        PaintNetwork.PaintPayload payload = new PaintNetwork.PaintPayload(entries);
        count(payload, level.players().size());
        PacketDistributor.sendToPlayersTrackingChunk(level, chunk, payload);
    }

    private static void count(PaintNetwork.PaintPayload payload, int players) {
        bytesSent += (long) payload.sizeInBytes() * players;
        payloadsSent += players;
    }

    /** From LevelChunkMixin: a block turned into another block on the server, so its paint goes. */
    public static void blockChanged(LevelChunk chunk, BlockPos pos) {
        if (!chunk.hasData(Paintworks.CHUNK_PAINT) || !(chunk.getLevel() instanceof ServerLevel level)) {
            return;
        }
        int[] faces = chunk.getData(Paintworks.CHUNK_PAINT).blocks.get(pos.asLong());
        if (faces == null) {
            return;
        }
        REMOVED_THIS_TICK.put(pos.asLong(), faces);
        set(level, pos, null);
    }

    /** From BlockItemMixin: a block placed from an item carrying paint takes it on. */
    public static void placedFrom(ServerLevel level, BlockPos pos, ItemStack stack) {
        ItemPaint paint = stack.get(Paintworks.ITEM_PAINT.get());
        if (paint != null) {
            set(level, pos, paint.array());
        }
    }

    /**
     * With a Brush or Scraper in hand the tool goes first: blocks that open a screen on right-click (the enchanting table)
     * would otherwise never let it act.
     */
    @SubscribeEvent
    public static void onRightClickBlock(net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        if (event.getItemStack().getItem() instanceof BrushItem || event.getItemStack().getItem() instanceof ScraperItem) {
            event.setUseBlock(net.neoforged.neoforge.common.util.TriState.FALSE);
        }
    }

    /** A painted block's own item keeps its paint. */
    @SubscribeEvent
    public static void onDrops(BlockDropsEvent event) {
        long key = event.getPos().asLong();
        int[] faces = REMOVED_THIS_TICK.get(key);
        if (faces == null) {
            faces = get(event.getLevel(), event.getPos());
        }
        if (faces == null) {
            return;
        }
        for (ItemEntity drop : event.getDrops()) {
            ItemStack stack = drop.getItem();
            if (stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() == event.getState().getBlock()) {
                stack.set(Paintworks.ITEM_PAINT.get(), ItemPaint.of(faces));
            }
        }
    }

    @SubscribeEvent
    public static void onTickEnd(ServerTickEvent.Post event) {
        REMOVED_THIS_TICK.clear();
    }

    /** A chunk was just sent to a player: send its paint after it. */
    @SubscribeEvent
    public static void onChunkSent(ChunkWatchEvent.Sent event) {
        LevelChunk chunk = event.getChunk();
        if (!chunk.hasData(Paintworks.CHUNK_PAINT)) {
            return;
        }
        List<PaintNetwork.Entry> entries = new ArrayList<>();
        chunk.getData(Paintworks.CHUNK_PAINT).blocks.long2ObjectEntrySet()
                .forEach(e -> entries.add(new PaintNetwork.Entry(e.getLongKey(), e.getValue())));
        ServerPlayer player = event.getPlayer();
        PaintNetwork.PaintPayload payload = new PaintNetwork.PaintPayload(entries);
        count(payload, 1);
        PacketDistributor.sendToPlayer(player, payload);
    }
}

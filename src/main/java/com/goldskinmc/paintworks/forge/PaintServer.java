package com.goldskinmc.paintworks.forge;

import com.goldskinmc.paintworks.forge.Paintworks;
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
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.level.ChunkWatchEvent;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/** Paint on the server: reading and writing a chunk's paint, telling the players who see it, and paint on dropped blocks. */
@EventBusSubscriber(modid = Paintworks.MOD_ID)
public final class PaintServer {
    /**
     * Paint taken off blocks this tick because they changed: a broken block is gone before its drops are made, so the drops
     * look here.
     */
    private static final Long2ObjectOpenHashMap<int[]> REMOVED_THIS_TICK = new Long2ObjectOpenHashMap<>();
    /** The block each of those was, for matching its dropped item. */
    private static final Long2ObjectOpenHashMap<Block> REMOVED_BLOCKS = new Long2ObjectOpenHashMap<>();

    /** Bytes of paint payloads sent, for the measurements. */
    public static long bytesSent;
    public static long payloadsSent;

    private PaintServer() {
    }

    @Nullable
    public static int[] get(Level level, BlockPos pos) {
        ChunkPaint paint = ChunkPaint.of(level.getChunkAt(pos));
        return paint == null ? null : paint.blocks.get(pos.asLong());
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
        ChunkPaint paint = ChunkPaint.of(chunk);
        if (paint == null || bare && paint.blocks.isEmpty()) {
            return false;
        }
        int[] before = bare ? paint.blocks.remove(pos.asLong()) : paint.blocks.put(pos.asLong(), faces.clone());
        chunk.setUnsaved(true);
        return bare ? before != null : !java.util.Arrays.equals(before, faces);
    }

    public static void send(ServerLevel level, ChunkPos chunk, List<PaintNetwork.Entry> entries) {
        if (entries.isEmpty()) {
            return;
        }
        PaintNetwork.PaintPayload payload = new PaintNetwork.PaintPayload(entries);
        count(payload, level.players().size());
        PaintNetwork.sendTracking(level.getChunk(chunk.x, chunk.z), payload);
    }

    private static void count(PaintNetwork.PaintPayload payload, int players) {
        bytesSent += (long) payload.sizeInBytes() * players;
        payloadsSent += players;
    }

    /** From LevelChunkMixin: a block turned into another block on the server, so its paint goes. */
    public static void blockChanged(LevelChunk chunk, BlockPos pos, Block was) {
        ChunkPaint paint = ChunkPaint.of(chunk);
        if (paint == null || paint.blocks.isEmpty() || !(chunk.getLevel() instanceof ServerLevel level)) {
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
    @SubscribeEvent
    public static void onRightClickBlock(net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock event) {
        if (event.getItemStack().getItem() instanceof BrushItem || event.getItemStack().getItem() instanceof ScraperItem) {
            event.setUseBlock(net.minecraftforge.eventbus.api.Event.Result.DENY);
        }
    }

    /**
     * A painted block's own item keeps its paint. Forge 1.20.1 has no block drops event: a dropped item that appears inside a
     * painted block, or one whose paint went this tick, and is that block's item, takes the paint. Both orders happen:
     * Level.destroyBlock drops before it removes the block, a player's break removes it first.
     */
    @SubscribeEvent
    public static void onEntityJoin(net.minecraftforge.event.entity.EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof ItemEntity drop) || event.getLevel().isClientSide()) {
            return;
        }
        BlockPos at = BlockPos.containing(drop.position());
        int[] faces = REMOVED_THIS_TICK.get(at.asLong());
        Block block = REMOVED_BLOCKS.get(at.asLong());
        if (faces == null) {
            faces = get(event.getLevel(), at);
            block = event.getLevel().getBlockState(at).getBlock();
        }
        ItemStack stack = drop.getItem();
        if (faces != null && stack.getItem() instanceof BlockItem blockItem && blockItem.getBlock() == block) {
            ItemPaint.set(stack, ItemPaint.of(faces));
        }
    }

    @SubscribeEvent
    public static void onTickEnd(net.minecraftforge.event.TickEvent.ServerTickEvent event) {
        if (event.phase == net.minecraftforge.event.TickEvent.Phase.END) {
            REMOVED_THIS_TICK.clear();
            REMOVED_BLOCKS.clear();
        }
    }

    /** A chunk was just sent to a player: send its paint after it. */
    @SubscribeEvent
    public static void onChunkSent(ChunkWatchEvent.Watch event) {
        LevelChunk chunk = event.getChunk();
        ChunkPaint paint = ChunkPaint.of(chunk);
        if (paint == null || paint.blocks.isEmpty()) {
            return;
        }
        List<PaintNetwork.Entry> entries = new ArrayList<>();
        paint.blocks.long2ObjectEntrySet()
                .forEach(e -> entries.add(new PaintNetwork.Entry(e.getLongKey(), e.getValue())));
        ServerPlayer player = event.getPlayer();
        PaintNetwork.PaintPayload payload = new PaintNetwork.PaintPayload(entries);
        count(payload, 1);
        PaintNetwork.sendTo(player, payload);
    }
}

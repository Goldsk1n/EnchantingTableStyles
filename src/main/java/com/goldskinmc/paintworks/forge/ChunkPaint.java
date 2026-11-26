package com.goldskinmc.paintworks.forge;

import com.goldskinmc.paintworks.core.Paint;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import org.jetbrains.annotations.Nullable;

/**
 * One chunk's paint on the server: block position (as a long) to six faces and areas. Forge 1.20.1 keeps it in a chunk
 * capability (every chunk has one, empty unless painted), saved with the chunk as a list of {pos, faces}.
 */
public final class ChunkPaint {
    public static final Capability<ChunkPaint> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {
    });

    final Long2ObjectOpenHashMap<int[]> blocks = new Long2ObjectOpenHashMap<>();

    public Long2ObjectMap<int[]> blocks() {
        return blocks;
    }

    /** The chunk's paint (empty when unpainted), or null if the chunk has no capability (not a level chunk of ours). */
    @Nullable
    public static ChunkPaint of(LevelChunk chunk) {
        return chunk.getCapability(CAPABILITY).resolve().orElse(null);
    }

    static void registerCapability(RegisterCapabilitiesEvent event) {
        event.register(ChunkPaint.class);
    }

    static void attach(AttachCapabilitiesEvent<LevelChunk> event) {
        event.addCapability(Paintworks.id("paint"), new Provider());
    }

    private static final class Provider implements ICapabilitySerializable<ListTag> {
        private final ChunkPaint paint = new ChunkPaint();
        private final LazyOptional<ChunkPaint> optional = LazyOptional.of(() -> paint);

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
            return CAPABILITY.orEmpty(cap, optional);
        }

        @Override
        public ListTag serializeNBT() {
            ListTag list = new ListTag();
            paint.blocks.long2ObjectEntrySet().forEach(e -> {
                CompoundTag entry = new CompoundTag();
                entry.putLong("pos", e.getLongKey());
                entry.putIntArray("faces", e.getValue());
                list.add(entry);
            });
            return list;
        }

        @Override
        public void deserializeNBT(ListTag list) {
            paint.blocks.clear();
            for (int i = 0; i < list.size(); i++) {
                CompoundTag entry = list.getCompound(i);
                int[] faces = entry.getIntArray("faces");
                if (faces.length >= Paint.FACES && !Paint.bare(faces)) {
                    paint.blocks.put(entry.getLong("pos"), faces);
                }
            }
        }
    }
}

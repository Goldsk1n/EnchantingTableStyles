package com.goldskinmc.enchantingtablestyles.forge;

import com.goldskinmc.enchantingtablestyles.common.ChunkPaint;
import com.goldskinmc.enchantingtablestyles.common.Ids;
import com.goldskinmc.enchantingtablestyles.core.Paint;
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
 * Forge 1.20.1 keeps a chunk's paint (common.ChunkPaint) in a chunk capability: every chunk has one, empty unless painted,
 * saved with the chunk as a list of {pos, faces}.
 */
public final class PaintCapability {
    public static final Capability<ChunkPaint> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {
    });

    private PaintCapability() {
    }

    /** The chunk's paint (empty when unpainted), or null if the chunk has no capability. */
    @Nullable
    public static ChunkPaint of(LevelChunk chunk) {
        return chunk.getCapability(CAPABILITY).resolve().orElse(null);
    }

    static void register(RegisterCapabilitiesEvent event) {
        event.register(ChunkPaint.class);
    }

    static void attach(AttachCapabilitiesEvent<LevelChunk> event) {
        event.addCapability(Ids.id("paint"), new Provider());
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
            paint.blocks().long2ObjectEntrySet().forEach(e -> {
                CompoundTag entry = new CompoundTag();
                entry.putLong("pos", e.getLongKey());
                entry.putIntArray("faces", e.getValue());
                list.add(entry);
            });
            return list;
        }

        @Override
        public void deserializeNBT(ListTag list) {
            paint.blocks().clear();
            for (int i = 0; i < list.size(); i++) {
                CompoundTag entry = list.getCompound(i);
                int[] faces = entry.getIntArray("faces");
                if (faces.length >= Paint.FACES && !Paint.bare(faces)) {
                    paint.blocks().put(entry.getLong("pos"), faces);
                }
            }
        }
    }
}

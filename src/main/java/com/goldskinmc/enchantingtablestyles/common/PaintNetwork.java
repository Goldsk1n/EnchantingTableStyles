package com.goldskinmc.enchantingtablestyles.common;

import com.goldskinmc.enchantingtablestyles.core.Paint;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Paint on the wire, the same bytes on every loader. Server to client: paint on blocks, whole chunks when they are sent and
 * single blocks when they change. Client to server: a Brush click. On 1.21 the payloads are vanilla custom payloads (each
 * loader registers {@code TYPE} with {@code CODEC}); on 1.20.1 Forge's channel calls {@code write} and {@code read}.
 */
public final class PaintNetwork {
    private PaintNetwork() {
    }

    /** One block's paint; all-bare faces clear it. */
    public record Entry(long pos, int[] faces) {
    }

    public record PaintPayload(List<Entry> entries)
            //? if >=1.21 {
            implements net.minecraft.network.protocol.common.custom.CustomPacketPayload
            //?}
    {
        //? if >=1.21 {
        public static final Type<PaintPayload> TYPE = new Type<>(Ids.id("paint"));
        public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, PaintPayload> CODEC =
                net.minecraft.network.codec.StreamCodec.of((buf, payload) -> payload.write(new FriendlyByteBuf(buf)),
                        buf -> read(new FriendlyByteBuf(buf)));

        @Override
        public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
            return TYPE;
        }
        //?}

        public void write(FriendlyByteBuf out) {
            out.writeVarInt(entries.size());
            for (Entry e : entries) {
                out.writeLong(e.pos);
                // A mask of the painted faces, then their paint
                int mask = 0;
                for (int i = 0; i < Paint.FACES; i++) {
                    if (Paint.present(e.faces[i])) {
                        mask |= 1 << i;
                    }
                }
                out.writeByte(mask);
                for (int i = 0; i < Paint.FACES; i++) {
                    if ((mask & (1 << i)) != 0) {
                        out.writeInt(e.faces[i]);
                    }
                }
                // Painted areas: (name's hash, paint) pairs
                int pairs = Math.max(0, (e.faces.length - Paint.FACES) / 2);
                out.writeVarInt(pairs);
                for (int i = Paint.FACES; i < Paint.FACES + 2 * pairs; i++) {
                    out.writeInt(e.faces[i]);
                }
            }
        }

        public static PaintPayload read(FriendlyByteBuf in) {
            int count = in.readVarInt();
            List<Entry> entries = new ArrayList<>(count);
            for (int n = 0; n < count; n++) {
                long pos = in.readLong();
                int mask = in.readByte();
                int[] six = new int[Paint.FACES];
                for (int i = 0; i < Paint.FACES; i++) {
                    if ((mask & (1 << i)) != 0) {
                        six[i] = in.readInt();
                    }
                }
                int pairs = in.readVarInt();
                int[] faces = java.util.Arrays.copyOf(six, Paint.FACES + 2 * pairs);
                for (int i = Paint.FACES; i < faces.length; i++) {
                    faces[i] = in.readInt();
                }
                entries.add(new Entry(pos, faces));
            }
            return new PaintPayload(entries);
        }

        /** Bytes on the wire, without the packet's own header. */
        public int sizeInBytes() {
            int size = 5;
            for (Entry e : entries) {
                size += 10 + 4 * Math.max(0, e.faces.length - Paint.FACES);
                for (int i = 0; i < Math.min(Paint.FACES, e.faces.length); i++) {
                    if (Paint.present(e.faces[i])) {
                        size += 4;
                    }
                }
            }
            return size;
        }
    }

    /**
     * Client to server: a Brush click, worked out on the client, which knows the textures: the block, the face, whether the
     * player sneaks, and the painted area under the click (its name's hash; 0 for none). The server checks the player and
     * takes the paint from the Brush in their hand ({@link BrushItem#applyClick}).
     */
    public record ClickPayload(BlockPos pos, int face, boolean sneaking, int area)
            //? if >=1.21 {
            implements net.minecraft.network.protocol.common.custom.CustomPacketPayload
            //?}
    {
        //? if >=1.21 {
        public static final Type<ClickPayload> TYPE = new Type<>(Ids.id("click"));
        public static final net.minecraft.network.codec.StreamCodec<io.netty.buffer.ByteBuf, ClickPayload> CODEC =
                net.minecraft.network.codec.StreamCodec.of((buf, payload) -> payload.write(new FriendlyByteBuf(buf)),
                        buf -> read(new FriendlyByteBuf(buf)));

        @Override
        public Type<? extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> type() {
            return TYPE;
        }
        //?}

        public void write(FriendlyByteBuf out) {
            out.writeBlockPos(pos);
            out.writeVarInt(face);
            out.writeBoolean(sneaking);
            out.writeInt(area);
        }

        public static ClickPayload read(FriendlyByteBuf in) {
            return new ClickPayload(in.readBlockPos(), in.readVarInt(), in.readBoolean(), in.readInt());
        }
    }
}

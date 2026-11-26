package com.goldskinmc.paintworks.neoforge;

import com.goldskinmc.paintworks.neoforge.Paintworks;
import com.goldskinmc.paintworks.core.Paint;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to client: paint on blocks, whole chunks when they are sent and single blocks when they change. */
public final class PaintNetwork {
    private PaintNetwork() {
    }

    /** One block's paint; all-bare faces clear it. */
    public record Entry(long pos, int[] faces) {
    }

    public record PaintPayload(List<Entry> entries) implements CustomPacketPayload {
        public static final Type<PaintPayload> TYPE = new Type<>(Paintworks.id("paint"));
        public static final StreamCodec<ByteBuf, PaintPayload> CODEC = StreamCodec.of(PaintPayload::write, PaintPayload::read);

        private static void write(ByteBuf buf, PaintPayload payload) {
            FriendlyByteBuf out = new FriendlyByteBuf(buf);
            out.writeVarInt(payload.entries.size());
            for (Entry e : payload.entries) {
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

        private static PaintPayload read(ByteBuf buf) {
            FriendlyByteBuf in = new FriendlyByteBuf(buf);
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

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /**
     * Client to server: a Brush click, worked out on the client, which knows the textures: the block, the face, whether the
     * player sneaks, and the painted area under the click (its name's hash; 0 for none). The server checks the player and
     * takes the paint from the Brush in their hand.
     */
    public record ClickPayload(net.minecraft.core.BlockPos pos, int face, boolean sneaking, int area) implements CustomPacketPayload {
        public static final Type<ClickPayload> TYPE = new Type<>(Paintworks.id("click"));
        public static final StreamCodec<ByteBuf, ClickPayload> CODEC = StreamCodec.composite(
                net.minecraft.core.BlockPos.STREAM_CODEC, ClickPayload::pos,
                net.minecraft.network.codec.ByteBufCodecs.VAR_INT, ClickPayload::face,
                net.minecraft.network.codec.ByteBufCodecs.BOOL, ClickPayload::sneaking,
                net.minecraft.network.codec.ByteBufCodecs.INT, ClickPayload::area,
                ClickPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(PaintPayload.TYPE, PaintPayload.CODEC, PaintNetwork::onClient)
                .playToServer(ClickPayload.TYPE, ClickPayload.CODEC, (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof net.minecraft.server.level.ServerPlayer player) {
                        BrushItem.applyClick(player, payload);
                    }
                }));
    }

    private static void onClient(PaintPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ClientHooks.apply(payload.entries()));
    }

    /** Kept apart so the server never loads client classes. */
    private static final class ClientHooks {
        static void apply(List<Entry> entries) {
            com.goldskinmc.paintworks.neoforge.client.ClientEvents.apply(entries);
        }
    }
}

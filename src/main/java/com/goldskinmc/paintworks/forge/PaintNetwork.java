package com.goldskinmc.paintworks.forge;

import com.goldskinmc.paintworks.core.Paint;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/**
 * Paint on the wire, Forge 1.20.1 (a SimpleChannel; the same bytes as the NeoForge payloads). Server to client: paint on
 * blocks, whole chunks when they are sent and single blocks when they change. Client to server: a Brush click.
 */
public final class PaintNetwork {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(Paintworks.id("main"), () -> VERSION,
            VERSION::equals, VERSION::equals);

    private PaintNetwork() {
    }

    /** One block's paint; all-bare faces clear it. */
    public record Entry(long pos, int[] faces) {
    }

    public record PaintPayload(List<Entry> entries) {
        void write(FriendlyByteBuf out) {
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

        static PaintPayload read(FriendlyByteBuf in) {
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
     * player sneaks, and the painted area under the click (its name's hash; 0 for none).
     */
    public record ClickPayload(BlockPos pos, int face, boolean sneaking, int area) {
        void write(FriendlyByteBuf out) {
            out.writeBlockPos(pos);
            out.writeVarInt(face);
            out.writeBoolean(sneaking);
            out.writeInt(area);
        }

        static ClickPayload read(FriendlyByteBuf in) {
            return new ClickPayload(in.readBlockPos(), in.readVarInt(), in.readBoolean(), in.readInt());
        }
    }

    static void register() {
        CHANNEL.messageBuilder(PaintPayload.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PaintPayload::write).decoder(PaintPayload::read).consumerMainThread(PaintNetwork::onClient).add();
        CHANNEL.messageBuilder(ClickPayload.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ClickPayload::write).decoder(ClickPayload::read).consumerMainThread(PaintNetwork::onServer).add();
    }

    static void sendTracking(LevelChunk chunk, PaintPayload payload) {
        CHANNEL.send(PacketDistributor.TRACKING_CHUNK.with(() -> chunk), payload);
    }

    static void sendTo(ServerPlayer player, PaintPayload payload) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), payload);
    }

    public static void sendToServer(ClickPayload payload) {
        CHANNEL.sendToServer(payload);
    }

    private static void onServer(ClickPayload payload, Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null) {
            BrushItem.applyClick(player, payload);
        }
    }

    private static void onClient(PaintPayload payload, Supplier<NetworkEvent.Context> context) {
        ClientHooks.apply(payload.entries());
    }

    /** Kept apart so the server never loads client classes. */
    private static final class ClientHooks {
        static void apply(List<Entry> entries) {
            com.goldskinmc.paintworks.forge.client.ClientEvents.apply(entries);
        }
    }
}

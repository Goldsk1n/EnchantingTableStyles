package com.goldskinmc.enchantingtablestyles.fabric.modern;

import com.goldskinmc.enchantingtablestyles.core.Paint;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Server to client: paint on blocks (all-bare faces clear a block). The same wire format as the NeoForge spike's. */
public record PaintPayload(List<Entry> entries) implements CustomPacketPayload {
    public record Entry(long pos, int[] faces) {
    }

    public static final Type<PaintPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(EnchantingTableStylesFabric.MOD_ID, "paint"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PaintPayload> CODEC = StreamCodec.of(PaintPayload::write, PaintPayload::read);

    private static void write(RegistryFriendlyByteBuf out, PaintPayload payload) {
        out.writeVarInt(payload.entries.size());
        for (Entry e : payload.entries) {
            out.writeLong(e.pos);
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
        }
    }

    private static PaintPayload read(RegistryFriendlyByteBuf in) {
        int count = in.readVarInt();
        List<Entry> entries = new ArrayList<>(count);
        for (int n = 0; n < count; n++) {
            long pos = in.readLong();
            int mask = in.readByte();
            int[] faces = new int[Paint.FACES];
            for (int i = 0; i < Paint.FACES; i++) {
                if ((mask & (1 << i)) != 0) {
                    faces[i] = in.readInt();
                }
            }
            entries.add(new Entry(pos, faces));
        }
        return new PaintPayload(entries);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

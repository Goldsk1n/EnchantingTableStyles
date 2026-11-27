package com.goldskinmc.enchantingtablestyles.forge;

import com.goldskinmc.enchantingtablestyles.common.BrushItem;
import com.goldskinmc.enchantingtablestyles.common.Ids;
import com.goldskinmc.enchantingtablestyles.common.PaintNetwork;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

/** Forge 1.20.1: the shared payloads (common.PaintNetwork) on a SimpleChannel, the same bytes as on the other loaders. */
public final class ForgeNetwork {
    private static final String VERSION = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(Ids.id("main"), () -> VERSION,
            VERSION::equals, VERSION::equals);

    private ForgeNetwork() {
    }

    static void register() {
        CHANNEL.messageBuilder(PaintNetwork.PaintPayload.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(PaintNetwork.PaintPayload::write).decoder(PaintNetwork.PaintPayload::read).consumerMainThread(ForgeNetwork::onClient).add();
        CHANNEL.messageBuilder(PaintNetwork.ClickPayload.class, 1, NetworkDirection.PLAY_TO_SERVER)
                .encoder(PaintNetwork.ClickPayload::write).decoder(PaintNetwork.ClickPayload::read).consumerMainThread(ForgeNetwork::onServer).add();
    }

    static void sendTo(ServerPlayer player, PaintNetwork.PaintPayload payload) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), payload);
    }

    public static void sendToServer(PaintNetwork.ClickPayload payload) {
        CHANNEL.sendToServer(payload);
    }

    private static void onServer(PaintNetwork.ClickPayload payload, Supplier<NetworkEvent.Context> context) {
        ServerPlayer player = context.get().getSender();
        if (player != null) {
            BrushItem.applyClick(player, payload);
        }
    }

    private static void onClient(PaintNetwork.PaintPayload payload, Supplier<NetworkEvent.Context> context) {
        ClientHooks.apply(payload);
    }

    /** Kept apart so the server never loads client classes. */
    private static final class ClientHooks {
        static void apply(PaintNetwork.PaintPayload payload) {
            com.goldskinmc.enchantingtablestyles.common.client.ClientPaintSync.apply(payload.entries());
        }
    }
}

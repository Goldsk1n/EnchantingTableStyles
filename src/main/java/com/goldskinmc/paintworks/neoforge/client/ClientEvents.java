package com.goldskinmc.paintworks.neoforge.client;

import com.goldskinmc.paintworks.neoforge.Paintworks;
import com.goldskinmc.paintworks.core.ClientPaint;
import com.goldskinmc.paintworks.core.RenderSettings;
import com.goldskinmc.paintworks.neoforge.PaintNetwork;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.commands.Commands;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;

/** Client wiring: the model wrappers, paint from the server, chunks unloading, and {@code /paintworks_client approach a|b}. */
@Mod(value = Paintworks.MOD_ID, dist = Dist.CLIENT)
public final class ClientEvents {
    /** Models wrapped at the last bake, for the log. */
    public static int wrappedBlocks;
    public static int wrappedItems;

    public ClientEvents(IEventBus modBus) {
        modBus.addListener(EventPriority.LOWEST, ModelEvent.ModifyBakingResult.class, ClientEvents::wrapModels);
        modBus.addListener(ModelEvent.BakingCompleted.class, e -> {
            RenderSettings.forgetSprites();
            Areas.forget();
            Paintworks.LOGGER.info("Paintworks: {} lifted copies made for the light stain in {} ms of loading", LiftedSprites.made.get(),
                    LiftedSprites.nanos.get() / 1_000_000);
        });
        modBus.addListener(LiftedSprites::register);
        modBus.addListener(RegionSprites::register);
        NeoForge.EVENT_BUS.addListener(OverlayPaint::onRenderLevel);
        NeoForge.EVENT_BUS.addListener(ChunkEvent.Unload.class, e -> {
            if (e.getLevel().isClientSide()) {
                ClientPaint.dropChunk(e.getChunk().getPos().x, e.getChunk().getPos().z);
            }
        });
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> ClientPaint.clear());
        NeoForge.EVENT_BUS.addListener(RegisterClientCommandsEvent.class, e -> e.getDispatcher().register(Commands.literal("paintworks_client")
                .then(Commands.literal("approach").then(Commands.argument("which", StringArgumentType.word()).executes(c -> {
                    setApproach(RenderSettings.Approach.valueOf(StringArgumentType.getString(c, "which").toUpperCase()));
                    c.getSource().sendSuccess(() -> Component.literal("Approach " + RenderSettings.approach), false);
                    return 1;
                })))));
    }

    public static void setApproach(RenderSettings.Approach approach) {
        RenderSettings.approach = approach;
        Minecraft.getInstance().levelRenderer.allChanged();
    }

    /**
     * Wraps every block state model and every item model. Last, so that other mods' wrappers sit inside ours. With
     * ModernFix's dynamic resources this map holds only the models baked so far and the event comes again for later ones.
     */
    private static void wrapModels(ModelEvent.ModifyBakingResult event) {
        if (Boolean.getBoolean("paintworks.noWrap")) {
            Paintworks.LOGGER.info("Paintworks: model wrapping off (-Dpaintworks.noWrap), a control run");
            return;
        }
        Map<ModelResourceLocation, BakedModel> models = event.getModels();
        int blocks = 0;
        int items = 0;
        for (Map.Entry<ModelResourceLocation, BakedModel> entry : models.entrySet()) {
            BakedModel model = entry.getValue();
            String variant = entry.getKey().variant();
            if (model == null || model instanceof PaintedBlockModel || model instanceof PaintedItemModel
                    || ModelResourceLocation.STANDALONE_VARIANT.equals(variant)) {
                continue;
            }
            if (ModelResourceLocation.INVENTORY_VARIANT.equals(variant)) {
                entry.setValue(new PaintedItemModel(model));
                items++;
            } else {
                entry.setValue(new PaintedBlockModel(model));
                blocks++;
            }
        }
        wrappedBlocks += blocks;
        wrappedItems += items;
        Paintworks.LOGGER.info("Paintworks wrapped {} block models and {} item models ({} in the map)", blocks, items, models.size());
    }

    /** Paint from the server: store it and re-mesh the sections it touches. */
    public static void apply(List<PaintNetwork.Entry> entries) {
        Minecraft mc = Minecraft.getInstance();
        for (PaintNetwork.Entry entry : entries) {
            ClientPaint.set(entry.pos(), entry.faces(), key -> {
                if (RenderSettings.approach == RenderSettings.Approach.A) {
                    mc.levelRenderer.setSectionDirty(SectionPos.x(key), SectionPos.y(key), SectionPos.z(key));
                }
            });
        }
    }
}

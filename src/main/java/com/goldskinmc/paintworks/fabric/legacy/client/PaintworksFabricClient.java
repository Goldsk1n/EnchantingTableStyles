package com.goldskinmc.paintworks.fabric.legacy.client;

import com.goldskinmc.paintworks.core.ClientPaint;
import com.goldskinmc.paintworks.core.RenderSettings;
import com.goldskinmc.paintworks.fabric.legacy.PaintNetwork;
import com.goldskinmc.paintworks.fabric.legacy.PaintworksFabric;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.SectionPos;

/** Fabric 1.21.1 client: the model wrappers, the atlas source types, paint from the server, chunks unloading. */
public final class PaintworksFabricClient implements ClientModInitializer {
    /** Models wrapped at the last bake, for the log and the developer's checks. */
    public static int wrappedBlocks;
    public static int wrappedItems;

    @Override
    public void onInitializeClient() {
        LiftedSprites.register();
        RegionSprites.register();
        ModelLoadingPlugin.register(context -> {
            // Called at every model load: area sprites and lifted copies are looked up again in the new atlas
            Areas.forget();
            RenderSettings.forgetSprites();
            wrappedBlocks = 0;
            wrappedItems = 0;
            context.modifyModelAfterBake().register((model, ctx) -> wrap(model, ctx.topLevelId()));
        });
        ClientPlayNetworking.registerGlobalReceiver(PaintNetwork.PaintPayload.TYPE, (payload, context) -> apply(payload.entries()));
        ClientChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> ClientPaint.dropChunk(chunk.getPos().x, chunk.getPos().z));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientPaint.clear());
    }

    /** Wraps every block state model and every item model; models baked for other uses pass through. */
    private static BakedModel wrap(BakedModel model, ModelResourceLocation id) {
        if (model == null || id == null || Boolean.getBoolean("paintworks.noWrap") || model instanceof PaintedBlockModel
                || model instanceof PaintedItemModel) {
            return model;
        }
        if (ModelResourceLocation.INVENTORY_VARIANT.equals(id.variant())) {
            wrappedItems++;
            return new PaintedItemModel(model);
        }
        wrappedBlocks++;
        return new PaintedBlockModel(model);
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

    static void logBake() {
        PaintworksFabric.LOGGER.info("Paintworks wrapped {} block models and {} item models", wrappedBlocks, wrappedItems);
    }
}

package com.goldskinmc.paintworks.fabric.legacy.client;

import com.goldskinmc.paintworks.common.Log;
import com.goldskinmc.paintworks.common.PaintNetwork;
import com.goldskinmc.paintworks.common.client.Areas;
import com.goldskinmc.paintworks.common.client.ClientPaintSync;
import com.goldskinmc.paintworks.common.client.ClientPlatform;
import com.goldskinmc.paintworks.common.client.LiftedSprites;
import com.goldskinmc.paintworks.common.client.RegionSprites;
import com.goldskinmc.paintworks.core.ClientPaint;
import com.goldskinmc.paintworks.core.RenderSettings;
import com.goldskinmc.paintworks.fabric.legacy.PaintworksConfig;
import com.goldskinmc.paintworks.fabric.legacy.mixin.SpriteSourcesInvoker;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

/** Fabric 1.21.1 client: the model wrappers, the atlas source types, paint from the server, chunks unloading. */
public final class PaintworksFabricClient implements ClientModInitializer, ClientPlatform {
    /** Models wrapped at the last bake, for the log and the developer's checks. */
    public static int wrappedBlocks;
    public static int wrappedItems;

    @Override
    public void onInitializeClient() {
        ClientPlatform.set(this);
        // Vanilla's own registration puts every type in the minecraft namespace: the type map, opened (mixin.SpriteSourcesInvoker)
        SpriteSourceType lifted = new SpriteSourceType(LiftedSprites.CODEC);
        SpriteSourcesInvoker.paintworks$types().put(LiftedSprites.ID, lifted);
        LiftedSprites.setType(lifted);
        SpriteSourceType regions = new SpriteSourceType(RegionSprites.CODEC);
        SpriteSourcesInvoker.paintworks$types().put(RegionSprites.ID, regions);
        RegionSprites.setType(regions);
        ModelLoadingPlugin.register(context -> {
            // Called at every model load: area sprites and lifted copies are looked up again in the new atlas
            Areas.forget();
            RenderSettings.forgetSprites();
            wrappedBlocks = 0;
            wrappedItems = 0;
            context.modifyModelAfterBake().register((model, ctx) -> wrap(model, ctx.topLevelId()));
        });
        ClientPlayNetworking.registerGlobalReceiver(PaintNetwork.PaintPayload.TYPE, (payload, context) -> ClientPaintSync.apply(payload.entries()));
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

    static void logBake() {
        Log.LOGGER.info("Paintworks wrapped {} block models and {} item models", wrappedBlocks, wrappedItems);
    }

    @Override
    public void sendToServer(PaintNetwork.ClickPayload payload) {
        ClientPlayNetworking.send(payload);
    }

    @Override
    public boolean paintBook() {
        return PaintworksConfig.paintBook();
    }

    /** Fabric: vanilla's quads (a model drawn through Fabric's renderer only may give none). */
    @Override
    public List<BakedQuad> worldQuads(BakedModel model, BlockState state, Direction side, RandomSource random, BlockAndTintGetter level,
            BlockPos pos) {
        return model.getQuads(state, side, random);
    }
}

package com.goldskinmc.enchantingtablestyles.fabric.legacy.client;

import com.goldskinmc.enchantingtablestyles.common.Log;
import com.goldskinmc.enchantingtablestyles.common.PaintNetwork;
import com.goldskinmc.enchantingtablestyles.common.client.Areas;
import com.goldskinmc.enchantingtablestyles.common.client.ClientPaintSync;
import com.goldskinmc.enchantingtablestyles.common.client.ClientPlatform;
import com.goldskinmc.enchantingtablestyles.common.client.LiftedSprites;
import com.goldskinmc.enchantingtablestyles.common.client.RegionSprites;
import com.goldskinmc.enchantingtablestyles.core.ClientPaint;
import com.goldskinmc.enchantingtablestyles.core.RenderSettings;
import com.goldskinmc.enchantingtablestyles.fabric.legacy.StylesConfig;
import com.goldskinmc.enchantingtablestyles.fabric.legacy.mixin.SpriteSourcesInvoker;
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
public final class EnchantingTableStylesFabricClient implements ClientModInitializer, ClientPlatform {
    /** Models wrapped at the last bake, for the log and the developer's checks. */
    public static int wrappedBlocks;
    public static int wrappedItems;

    @Override
    public void onInitializeClient() {
        ClientPlatform.set(this);
        // Vanilla's own registration puts every type in the minecraft namespace: the type map, opened (mixin.SpriteSourcesInvoker)
        SpriteSourceType lifted = new SpriteSourceType(LiftedSprites.CODEC);
        SpriteSourcesInvoker.ets$types().put(LiftedSprites.ID, lifted);
        LiftedSprites.setType(lifted);
        SpriteSourceType regions = new SpriteSourceType(RegionSprites.CODEC);
        SpriteSourcesInvoker.ets$types().put(RegionSprites.ID, regions);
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
        // How its look changes, on a block that has parts (the recipe book does not show the part recipe)
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            lines.addAll(com.goldskinmc.enchantingtablestyles.common.DyeParts.styleLines(stack));
            net.minecraft.network.chat.Component hint = com.goldskinmc.enchantingtablestyles.common.DyeParts.hint(stack);
            if (hint != null) {
                lines.add(hint);
            }
        });
    }

    /** Wraps every block state model and every item model; models baked for other uses pass through. */
    private static BakedModel wrap(BakedModel model, ModelResourceLocation id) {
        if (model == null || id == null || Boolean.getBoolean("enchantingtablestyles.noWrap") || model instanceof PaintedBlockModel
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
        Log.LOGGER.info("EnchantingTableStyles wrapped {} block models and {} item models", wrappedBlocks, wrappedItems);
    }

    @Override
    public void sendToServer(PaintNetwork.ClickPayload payload) {
        ClientPlayNetworking.send(payload);
    }

    @Override
    public boolean paintBook() {
        return StylesConfig.paintBook();
    }

    /** Fabric: vanilla's quads (a model drawn through Fabric's renderer only may give none). */
    @Override
    public List<BakedQuad> worldQuads(BakedModel model, BlockState state, Direction side, RandomSource random, BlockAndTintGetter level,
            BlockPos pos) {
        return model.getQuads(state, side, random);
    }
}

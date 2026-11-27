package com.goldskinmc.enchantingtablestyles.fabric.modern;

import com.goldskinmc.enchantingtablestyles.common.DyeParts;
import com.goldskinmc.enchantingtablestyles.common.Log;
import com.goldskinmc.enchantingtablestyles.common.PaintNetwork;
import com.goldskinmc.enchantingtablestyles.common.client.Areas;
import com.goldskinmc.enchantingtablestyles.common.client.ClientPaintSync;
import com.goldskinmc.enchantingtablestyles.common.client.ClientPlatform;
import com.goldskinmc.enchantingtablestyles.common.client.RegionSprites;
import com.goldskinmc.enchantingtablestyles.core.ClientPaint;
import com.goldskinmc.enchantingtablestyles.fabric.StylesConfig;
import com.goldskinmc.enchantingtablestyles.fabric.modern.mixin.SpriteSourcesAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;

/**
 * Fabric 26.x client: the atlas source type, every block model wrapped after baking (area overlays on painted blocks), paint
 * from the server, chunks unloading, the tooltip. Item icons get their overlays through mixin.ItemModelMixin and the book
 * through the shared EnchantTableRendererMixin.
 */
public final class EnchantingTableStylesFabricClient implements ClientModInitializer, ClientPlatform {
    /** Block models wrapped at the last bake, for the log and the developer's checks. */
    public static int wrappedBlocks;

    @Override
    public void onInitializeClient() {
        ClientPlatform.set(this);
        // Vanilla's own registration puts every type in the minecraft namespace: the id map, opened (mixin.SpriteSourcesAccessor)
        SpriteSourcesAccessor.ets$idMapper().put(RegionSprites.ID, RegionSprites.CODEC);
        ModelLoadingPlugin.register(context -> {
            // Called at every model load: area sprites are looked up again in the new atlas
            Areas.forget();
            wrappedBlocks = 0;
            context.modifyBlockModelAfterBake().register((model, ctx) -> {
                if (model instanceof PaintedBlockStateModel) {
                    return model;
                }
                wrappedBlocks++;
                return new PaintedBlockStateModel(model);
            });
        });
        ClientPlayNetworking.registerGlobalReceiver(PaintNetwork.PaintPayload.TYPE,
                (payload, context) -> context.client().execute(() -> ClientPaintSync.apply(payload.entries())));
        ClientChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> ClientPaint.dropChunk(chunk.getPos().x(), chunk.getPos().z()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientPaint.clear());
        // How its look changes, on a block that has parts (the recipe book does not show the part recipe)
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            lines.addAll(DyeParts.styleLines(stack));
            Component hint = DyeParts.hint(stack);
            if (hint != null) {
                lines.add(hint);
            }
        });
        Log.LOGGER.info("Enchanting Table Styles on Fabric 26.x: client ready");
    }

    /** No Brush on 26.x: nothing sends a click. */
    @Override
    public void sendToServer(PaintNetwork.ClickPayload payload) {
    }

    @Override
    public boolean paintBook() {
        return StylesConfig.paintBook();
    }
}

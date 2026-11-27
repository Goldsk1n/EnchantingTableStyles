package com.goldskinmc.enchantingtablestyles.fabric.modern;


import com.goldskinmc.enchantingtablestyles.core.ClientPaint;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.core.SectionPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Client wiring on Fabric 26.3: every block model wrapped after baking, paint from the server, chunks unloading. */
public final class EnchantingTableStylesFabricClient implements ClientModInitializer {
    static final Logger LOGGER = LoggerFactory.getLogger("Enchanting Table Styles");
    static int wrapped;

    @Override
    public void onInitializeClient() {
        ModelLoadingPlugin.register(context -> context.modifyBlockModelAfterBake().register((model, ctx) -> {
            wrapped++;
            return model instanceof PaintedBlockStateModel ? model : new PaintedBlockStateModel(model);
        }));
        ClientPlayNetworking.registerGlobalReceiver(PaintPayload.TYPE, (payload, context) -> context.client().execute(() -> {
            Minecraft mc = Minecraft.getInstance();
            for (PaintPayload.Entry e : payload.entries()) {
                ClientPaint.set(e.pos(), e.faces(), key -> mc.levelExtractor.setSectionDirty(SectionPos.x(key), SectionPos.y(key), SectionPos.z(key)));
            }
            LOGGER.info("Enchanting Table Styles: {} blocks of paint received; {} painted faces known; {} block models wrapped", payload.entries().size(),
                    ClientPaint.faceCount(), wrapped);
        }));
        ClientChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> ClientPaint.dropChunk(chunk.getPos().x(), chunk.getPos().z()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientPaint.clear());
        // Developer checks, only on the classpath in dev runs that ask for them
        if (System.getProperty("enchantingtablestyles.devchecks") != null) {
            try {
                Class.forName("com.goldskinmc.enchantingtablestyles.devchecks.FabricDevChecks").getMethod("start").invoke(null);
            } catch (ReflectiveOperationException e) {
                LOGGER.warn("Enchanting Table Styles: no developer checks on the classpath", e);
            }
        }
    }
}

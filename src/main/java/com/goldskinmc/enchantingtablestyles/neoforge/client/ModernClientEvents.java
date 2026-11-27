package com.goldskinmc.enchantingtablestyles.neoforge.client;

import com.goldskinmc.enchantingtablestyles.common.DyeParts;
import com.goldskinmc.enchantingtablestyles.common.Ids;
import com.goldskinmc.enchantingtablestyles.common.Log;
import com.goldskinmc.enchantingtablestyles.common.PaintNetwork;
import com.goldskinmc.enchantingtablestyles.common.client.Areas;
import com.goldskinmc.enchantingtablestyles.common.client.ClientPlatform;
import com.goldskinmc.enchantingtablestyles.common.client.RegionSprites;
import com.goldskinmc.enchantingtablestyles.core.ClientPaint;
import com.goldskinmc.enchantingtablestyles.neoforge.StylesConfig;
import java.util.Map;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterSpriteSourcesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;

/**
 * NeoForge 26.x client wiring (client.ClientEvents is 1.21's): the atlas source type, every block state model wrapped after
 * baking (PaintedBlockStateModel adds the area overlays of painted blocks), chunks unloading, the tooltip. Item icons get
 * their overlays through the shared 26.x ItemModelMixin, the book through the shared renderer mixin.
 */
@Mod(value = Ids.MOD_ID, dist = Dist.CLIENT)
public final class ModernClientEvents implements ClientPlatform {
    /** Block models wrapped at the last bake, for the log and the developer's checks. */
    public static int wrappedBlocks;

    public ModernClientEvents(IEventBus modBus) {
        ClientPlatform.set(this);
        modBus.addListener(EventPriority.LOWEST, ModelEvent.ModifyBakingResult.class, e -> wrap(e.getBakingResult().blockStateModels()));
        modBus.addListener(ModelEvent.BakingCompleted.class, e -> Areas.forget());
        modBus.addListener(RegisterSpriteSourcesEvent.class, e -> e.register(RegionSprites.ID, RegionSprites.CODEC));
        NeoForge.EVENT_BUS.addListener(ChunkEvent.Unload.class, e -> {
            if (e.getLevel().isClientSide()) {
                ClientPaint.dropChunk(e.getChunk().getPos().x(), e.getChunk().getPos().z());
            }
        });
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> ClientPaint.clear());
        // How its look changes, on a block that has parts (the recipe book does not show the part recipe)
        NeoForge.EVENT_BUS.addListener(ItemTooltipEvent.class, e -> {
            e.getToolTip().addAll(DyeParts.styleLines(e.getItemStack()));
            Component hint = DyeParts.hint(e.getItemStack());
            if (hint != null) {
                e.getToolTip().add(hint);
            }
        });
    }

    /** Every block state's model wrapped (last, so other mods' wrappers sit inside ours). */
    private static void wrap(Map<BlockState, BlockStateModel> models) {
        int[] count = new int[1];
        models.replaceAll((state, model) -> {
            if (model instanceof PaintedBlockStateModel) {
                return model;
            }
            count[0]++;
            return new PaintedBlockStateModel(model);
        });
        wrappedBlocks = count[0];
        Log.LOGGER.info("EnchantingTableStyles wrapped {} block models", wrappedBlocks);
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

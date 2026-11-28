package com.goldskinmc.enchantingtablestyles.forge.client;

import com.goldskinmc.enchantingtablestyles.common.Log;
import com.goldskinmc.enchantingtablestyles.common.PaintNetwork;
import com.goldskinmc.enchantingtablestyles.common.client.Areas;
import com.goldskinmc.enchantingtablestyles.common.client.ClientPlatform;
import com.goldskinmc.enchantingtablestyles.common.client.LiftedSprites;
import com.goldskinmc.enchantingtablestyles.common.client.RegionSprites;
import com.goldskinmc.enchantingtablestyles.forge.ForgeNetwork;
import com.goldskinmc.enchantingtablestyles.forge.StylesConfig;
import com.goldskinmc.enchantingtablestyles.forge.mixin.SpriteSourcesInvoker;
import com.goldskinmc.enchantingtablestyles.core.ClientPaint;
import com.goldskinmc.enchantingtablestyles.core.RenderSettings;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.commands.Commands;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.ChunkEvent;

/** Client wiring: the model wrappers, paint from the server, chunks unloading, and {@code /enchantingtablestyles_client approach a|b}. */
public final class ClientEvents implements ClientPlatform {
    /** Models wrapped at the last bake, for the log. */
    public static int wrappedBlocks;
    public static int wrappedItems;

    private ClientEvents() {
    }

    /** Forge 1.20.1: called from the mod's constructor on the client (no client-only @Mod classes there). */
    public static void init(IEventBus modBus) {
        ClientPlatform.set(new ClientEvents());
        modBus.addListener(EventPriority.LOWEST, ClientEvents::wrapModels);
        modBus.addListener((ModelEvent.BakingCompleted e) -> {
            RenderSettings.forgetSprites();
            Areas.forget();
            Log.LOGGER.info("Enchanting Table Styles: {} lifted copies made for the light stain in {} ms of loading", LiftedSprites.made.get(),
                    LiftedSprites.nanos.get() / 1_000_000);
        });
        // No event registers atlas source types on Forge 1.20.1: vanilla's own method, opened (mixin.SpriteSourcesInvoker)
        LiftedSprites.setType(SpriteSourcesInvoker.ets$register(LiftedSprites.ID.toString(), LiftedSprites.CODEC.codec()));
        RegionSprites.setType(SpriteSourcesInvoker.ets$register(RegionSprites.ID.toString(), RegionSprites.CODEC.codec()));
        MinecraftForge.EVENT_BUS.addListener((ChunkEvent.Unload e) -> {
            if (e.getLevel().isClientSide()) {
                ClientPaint.dropChunk(e.getChunk().getPos().x, e.getChunk().getPos().z);
            }
        });
        MinecraftForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> ClientPaint.clear());
        // How its look changes, on a block that has parts (the recipe book does not show the part recipe)
        // Which parts are changed and to what (the item's icon cannot show the book); nothing on an unchanged table
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.ItemTooltipEvent e) ->
                e.getToolTip().addAll(com.goldskinmc.enchantingtablestyles.common.DyeParts.styleLines(e.getItemStack())));
        if (com.goldskinmc.enchantingtablestyles.common.Ids.DEV_TOOLS) {
            MinecraftForge.EVENT_BUS.addListener((RegisterClientCommandsEvent e) -> e.getDispatcher().register(Commands.literal("enchantingtablestyles_client")
                    .then(Commands.literal("approach").then(Commands.argument("which", StringArgumentType.word()).executes(c -> {
                        setApproach(RenderSettings.Approach.valueOf(StringArgumentType.getString(c, "which").toUpperCase()));
                        c.getSource().sendSuccess(() -> Component.literal("Approach " + RenderSettings.approach), false);
                        return 1;
                    })))));
        }
    }

    public static void setApproach(RenderSettings.Approach approach) {
        RenderSettings.approach = approach;
        Minecraft.getInstance().levelRenderer.allChanged();
    }

    /**
     * Wraps the models of blocks with parts and their items (DyeParts.wrapsModel). Last, so that other mods' wrappers sit inside ours. With
     * ModernFix's dynamic resources this map holds only the models baked so far and the event comes again for later ones.
     */
    private static void wrapModels(ModelEvent.ModifyBakingResult event) {
        if (Boolean.getBoolean("enchantingtablestyles.noWrap")) {
            Log.LOGGER.info("Enchanting Table Styles: model wrapping off (-Denchantingtablestyles.noWrap), a control run");
            return;
        }
        // 1.20.1: block state and item models are keyed by ModelResourceLocation, standalone models by plain locations
        Map<net.minecraft.resources.ResourceLocation, BakedModel> models = event.getModels();
        int blocks = 0;
        int items = 0;
        for (Map.Entry<net.minecraft.resources.ResourceLocation, BakedModel> entry : models.entrySet()) {
            BakedModel model = entry.getValue();
            if (!(entry.getKey() instanceof ModelResourceLocation location) || model == null || model instanceof PaintedBlockModel
                    || model instanceof PaintedItemModel) {
                continue;
            }
            boolean item = "inventory".equals(location.getVariant());
            if (!com.goldskinmc.enchantingtablestyles.common.DyeParts.wrapsModel(
                    new net.minecraft.resources.ResourceLocation(location.getNamespace(), location.getPath()), item)) {
                continue;
            }
            if (item) {
                entry.setValue(new PaintedItemModel(model));
                items++;
            } else {
                entry.setValue(new PaintedBlockModel(model));
                blocks++;
            }
        }
        wrappedBlocks += blocks;
        wrappedItems += items;
        Log.LOGGER.info("EnchantingTableStyles wrapped {} block models and {} item models ({} in the map)", blocks, items, models.size());
    }

    @Override
    public void sendToServer(PaintNetwork.ClickPayload payload) {
        ForgeNetwork.sendToServer(payload);
    }

    @Override
    public boolean paintBook() {
        return StylesConfig.paintBook();
    }

    @Override
    public List<BakedQuad> worldQuads(BakedModel model, BlockState state, Direction side, RandomSource random, BlockAndTintGetter level,
            BlockPos pos) {
        ModelData data = model.getModelData(level, pos, state, ModelData.EMPTY);
        long seed = state.getSeed(pos);
        List<BakedQuad> quads = new java.util.ArrayList<>();
        for (RenderType layer : model.getRenderTypes(state, random, data)) {
            random.setSeed(seed);
            quads.addAll(model.getQuads(state, side, random, data, layer));
        }
        return quads;
    }
}

package com.goldskinmc.enchantingtablestyles.neoforge.client;

import com.goldskinmc.enchantingtablestyles.common.Ids;
import com.goldskinmc.enchantingtablestyles.common.Log;
import com.goldskinmc.enchantingtablestyles.common.PaintNetwork;
import com.goldskinmc.enchantingtablestyles.common.client.Areas;
import com.goldskinmc.enchantingtablestyles.common.client.ClientPlatform;
import com.goldskinmc.enchantingtablestyles.common.client.LiftedSprites;
import com.goldskinmc.enchantingtablestyles.common.client.RegionSprites;
import com.goldskinmc.enchantingtablestyles.neoforge.StylesConfig;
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
import net.neoforged.neoforge.client.event.RegisterSpriteSourceTypesEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.network.PacketDistributor;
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

/** Client wiring: the model wrappers, paint from the server, chunks unloading, and {@code /enchantingtablestyles_client approach a|b}. */
@Mod(value = Ids.MOD_ID, dist = Dist.CLIENT)
public final class ClientEvents implements ClientPlatform {
    /** Models wrapped at the last bake, for the log. */
    public static int wrappedBlocks;
    public static int wrappedItems;

    public ClientEvents(IEventBus modBus) {
        ClientPlatform.set(this);
        modBus.addListener(EventPriority.LOWEST, ModelEvent.ModifyBakingResult.class, ClientEvents::wrapModels);
        modBus.addListener(ModelEvent.BakingCompleted.class, e -> {
            RenderSettings.forgetSprites();
            Areas.forget();
            Log.LOGGER.info("Enchanting Table Styles: {} lifted copies made for the light stain in {} ms of loading", LiftedSprites.made.get(),
                    LiftedSprites.nanos.get() / 1_000_000);
        });
        modBus.addListener(RegisterSpriteSourceTypesEvent.class, e -> {
            LiftedSprites.setType(e.register(LiftedSprites.ID, LiftedSprites.CODEC));
            RegionSprites.setType(e.register(RegionSprites.ID, RegionSprites.CODEC));
        });
        if (Ids.DEV_TOOLS) {
            NeoForge.EVENT_BUS.addListener(OverlayPaint::onRenderLevel);
        }
        NeoForge.EVENT_BUS.addListener(ChunkEvent.Unload.class, e -> {
            if (e.getLevel().isClientSide()) {
                ClientPaint.dropChunk(e.getChunk().getPos().x, e.getChunk().getPos().z);
            }
        });
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> ClientPaint.clear());
        // Which parts are changed and to what (the item's icon cannot show the book); nothing on an unchanged table
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.player.ItemTooltipEvent.class,
                e -> e.getToolTip().addAll(com.goldskinmc.enchantingtablestyles.common.DyeParts.styleLines(e.getItemStack())));
        NeoForge.EVENT_BUS.addListener(RegisterClientCommandsEvent.class, e -> {
            if (Ids.DEV_TOOLS) {
                registerClientCommands(e);
            }
        });
    }

    private static void registerClientCommands(RegisterClientCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("enchantingtablestyles_client")
                .then(Commands.literal("approach").then(Commands.argument("which", StringArgumentType.word()).executes(c -> {
                    setApproach(RenderSettings.Approach.valueOf(StringArgumentType.getString(c, "which").toUpperCase()));
                    c.getSource().sendSuccess(() -> Component.literal("Approach " + RenderSettings.approach), false);
                    return 1;
                }))));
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
            boolean item = ModelResourceLocation.INVENTORY_VARIANT.equals(variant);
            if (!com.goldskinmc.enchantingtablestyles.common.DyeParts.wrapsModel(entry.getKey().id(), item)) {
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
        PacketDistributor.sendToServer(payload);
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

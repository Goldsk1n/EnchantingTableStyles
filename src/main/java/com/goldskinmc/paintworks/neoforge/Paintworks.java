package com.goldskinmc.paintworks.neoforge;

import com.goldskinmc.paintworks.neoforge.BrushItem;
import com.goldskinmc.paintworks.neoforge.ChunkPaint;
import com.goldskinmc.paintworks.neoforge.ItemPaint;
import com.goldskinmc.paintworks.neoforge.PaintNetwork;
import com.goldskinmc.paintworks.neoforge.ScraperItem;
import com.mojang.logging.LogUtils;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.slf4j.Logger;

/** Spike: paint any face of any block, and any item. See docs/paint-anything-spike-plan.md in the workspace. */
@Mod(Paintworks.MOD_ID)
public final class Paintworks {
    public static final String MOD_ID = "paintworks";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, MOD_ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MOD_ID);

    /** Paint carried by an item: a painted block's six faces, or one colour on a plain item. */
    public static final Supplier<DataComponentType<ItemPaint>> ITEM_PAINT = COMPONENTS.register("paint",
            () -> DataComponentType.<ItemPaint>builder().persistent(ItemPaint.CODEC).networkSynchronized(ItemPaint.STREAM_CODEC).build());
    /** The Brush's colour and finish, packed as one face (core.Paint). */
    public static final Supplier<DataComponentType<Integer>> BRUSH_PAINT = COMPONENTS.register("brush",
            () -> DataComponentType.<Integer>builder().persistent(com.mojang.serialization.Codec.INT)
                    .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.INT).build());
    public static final Supplier<AttachmentType<ChunkPaint>> CHUNK_PAINT = ATTACHMENTS.register("paint",
            () -> AttachmentType.builder(ChunkPaint::new).serialize(ChunkPaint.CODEC).build());

    public static final DeferredItem<BrushItem> BRUSH = ITEMS.register("paint_brush",
            () -> new BrushItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<ScraperItem> SCRAPER = ITEMS.register("scraper",
            () -> new ScraperItem(new Item.Properties().stacksTo(1)));

    public Paintworks(IEventBus modBus, net.neoforged.fml.ModContainer container) {
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.CLIENT, com.goldskinmc.paintworks.neoforge.PaintworksConfig.SPEC);
        ITEMS.register(modBus);
        COMPONENTS.register(modBus);
        ATTACHMENTS.register(modBus);
        modBus.addListener(PaintNetwork::register);
        modBus.addListener(BuildCreativeModeTabContentsEvent.class, event -> {
            if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                event.accept(BRUSH.get());
                event.accept(SCRAPER.get());
            }
        });
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}

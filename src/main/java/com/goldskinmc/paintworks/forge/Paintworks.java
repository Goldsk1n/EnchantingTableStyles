package com.goldskinmc.paintworks.forge;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

/**
 * Forge 1.20.1: the same mod as the NeoForge layer, on Forge's APIs (a chunk capability for storage, NBT on items, a
 * SimpleChannel). Kept as its own package (docs/build.md): Forge stays on 1.20.1, so this layer is not shared with
 * NeoForge's.
 */
@Mod(Paintworks.MOD_ID)
public final class Paintworks {
    public static final String MOD_ID = "paintworks";
    public static final Logger LOGGER = LogUtils.getLogger();

    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);

    public static final RegistryObject<BrushItem> BRUSH = ITEMS.register("paint_brush",
            () -> new BrushItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final RegistryObject<ScraperItem> SCRAPER = ITEMS.register("scraper",
            () -> new ScraperItem(new Item.Properties().stacksTo(1)));

    public Paintworks() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, PaintworksConfig.SPEC);
        ITEMS.register(modBus);
        PaintNetwork.register();
        modBus.addListener(ChunkPaint::registerCapability);
        MinecraftForge.EVENT_BUS.addGenericListener(LevelChunk.class, ChunkPaint::attach);
        net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                () -> () -> com.goldskinmc.paintworks.forge.client.ClientEvents.init(modBus));
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                event.accept(BRUSH.get());
                event.accept(SCRAPER.get());
            }
        });
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}

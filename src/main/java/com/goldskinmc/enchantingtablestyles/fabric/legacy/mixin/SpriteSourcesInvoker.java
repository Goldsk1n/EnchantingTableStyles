package com.goldskinmc.enchantingtablestyles.fabric.legacy.mixin;

import com.google.common.collect.BiMap;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.client.renderer.texture.atlas.SpriteSources;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Fabric API has no event to register atlas source types, and vanilla's own registration method puts every type in the
 * minecraft namespace: the type map itself, opened, so ours go in as enchantingtablestyles:lifted and enchantingtablestyles:regions.
 */
@Mixin(SpriteSources.class)
public interface SpriteSourcesInvoker {
    @Accessor("TYPES")
    static BiMap<ResourceLocation, SpriteSourceType> ets$types() {
        throw new AssertionError();
    }
}

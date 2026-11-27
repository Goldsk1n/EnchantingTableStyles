package com.goldskinmc.enchantingtablestyles.fabric.modern.mixin;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSources;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Fabric API has no event to register atlas source types, and vanilla's own registration puts every type in the minecraft
 * namespace: its id map, opened, so ours goes in as enchantingtablestyles:regions.
 */
@Mixin(SpriteSources.class)
public interface SpriteSourcesAccessor {
    @Accessor("ID_MAPPER")
    static ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends SpriteSource>> ets$idMapper() {
        throw new AssertionError();
    }
}

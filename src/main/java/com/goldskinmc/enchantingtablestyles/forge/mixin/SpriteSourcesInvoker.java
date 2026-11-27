package com.goldskinmc.enchantingtablestyles.forge.mixin;

import com.mojang.serialization.Codec;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
import net.minecraft.client.renderer.texture.atlas.SpriteSourceType;
import net.minecraft.client.renderer.texture.atlas.SpriteSources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Forge 1.20.1 has no event to register atlas source types (NeoForge's RegisterSpriteSourceTypesEvent): vanilla's own
 * private registration method, opened. The name may carry a namespace ("enchantingtablestyles:regions").
 */
@Mixin(SpriteSources.class)
public interface SpriteSourcesInvoker {
    @Invoker("register")
    static SpriteSourceType ets$register(String name, Codec<? extends SpriteSource> codec) {
        throw new AssertionError();
    }
}

package com.goldskinmc.enchantingtablestyles.common.client;

import net.minecraft.client.resources.model.BakedModel;

/** A loader's painted block model wrapper: the Brush reads the bare model under it. */
public interface WrappedModel {
    BakedModel original();
}

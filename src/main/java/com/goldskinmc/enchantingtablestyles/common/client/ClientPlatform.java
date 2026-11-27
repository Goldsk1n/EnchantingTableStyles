package com.goldskinmc.enchantingtablestyles.common.client;

import com.goldskinmc.enchantingtablestyles.common.PaintNetwork;
//? if <26 {
import java.util.List;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
//?}

/** The client's half of {@link com.goldskinmc.enchantingtablestyles.common.Platform}, set by each loader's client entry point. */
public interface ClientPlatform {
    /** A Brush click to the server. */
    void sendToServer(PaintNetwork.ClickPayload payload);

    /** Client setting: paint the enchanting table's book cover. */
    boolean paintBook();

    //? if <26 {
    /**
     * A block model's quads on one side as the world draws them (NeoForge and Forge: every render type, with the model's data
     * at that place; Fabric: vanilla's quads). For the Brush's pick, which 26.x builds leave out.
     */
    List<BakedQuad> worldQuads(BakedModel model, BlockState state, @Nullable Direction side, RandomSource random, BlockAndTintGetter level,
            BlockPos pos);
    //?}

    static ClientPlatform get() {
        return Holder.instance;
    }

    static void set(ClientPlatform platform) {
        Holder.instance = platform;
    }

    final class Holder {
        private static ClientPlatform instance;

        private Holder() {
        }
    }
}

package com.goldskinmc.enchantingtablestyles.common.client;

import com.goldskinmc.enchantingtablestyles.common.PaintNetwork;
import com.goldskinmc.enchantingtablestyles.core.ClientPaint;
//? if <26
import com.goldskinmc.enchantingtablestyles.core.RenderSettings;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.SectionPos;

/** Paint from the server on the client, called by each loader's payload handler on the client thread. */
public final class ClientPaintSync {
    private ClientPaintSync() {
    }

    /** Stores the paint and re-meshes the sections it touches. */
    public static void apply(List<PaintNetwork.Entry> entries) {
        Minecraft mc = Minecraft.getInstance();
        for (PaintNetwork.Entry entry : entries) {
            //? if >=26 {
            /*ClientPaint.set(entry.pos(), entry.faces(), key -> mc.levelExtractor.setSectionDirty(SectionPos.x(key), SectionPos.y(key), SectionPos.z(key)));
            *///?} else {
            ClientPaint.set(entry.pos(), entry.faces(), key -> {
                if (RenderSettings.approach == RenderSettings.Approach.A) {
                    mc.levelRenderer.setSectionDirty(SectionPos.x(key), SectionPos.y(key), SectionPos.z(key));
                }
            });
            //?}
        }
    }
}

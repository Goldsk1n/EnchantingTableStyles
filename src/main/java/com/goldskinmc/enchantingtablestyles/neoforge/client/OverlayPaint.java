package com.goldskinmc.enchantingtablestyles.neoforge.client;

import com.goldskinmc.enchantingtablestyles.core.ClientPaint;
import com.goldskinmc.enchantingtablestyles.core.Paint;
import com.goldskinmc.enchantingtablestyles.core.PaintedQuads;
import com.goldskinmc.enchantingtablestyles.core.RenderSettings;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Matrix4f;

/**
 * Approach B: paint drawn as extra geometry over the faces, after the solid and cutout terrain, from our own buffers. The
 * smallest version: rebuilt every frame from the painted blocks within reach (no per-section cache), lit flat by the light
 * in front of the face (no smooth lighting), pulled forward with the polygon offset Minecraft uses for block cracks. Paint is
 * a lit coat on the block sheet; stain multiplies what is already drawn by its colour.
 */
public final class OverlayPaint {
    private static final double REACH = 96;

    private static final RenderType COAT = RenderType.create("enchantingtablestyles_coat", DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS, 1 << 16,
            false, false, RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_CUTOUT_SHADER)
                    .setTextureState(RenderStateShard.BLOCK_SHEET_MIPPED)
                    .setLightmapState(RenderStateShard.LIGHTMAP)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setLayeringState(RenderStateShard.POLYGON_OFFSET_LAYERING)
                    .createCompositeState(false));

    private static final RenderType STAIN = RenderType.create("enchantingtablestyles_stain", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS,
            1 << 16, false, false, RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.POSITION_COLOR_SHADER)
                    .setTransparencyState(new RenderStateShard.TransparencyStateShard("enchantingtablestyles_multiply", () -> {
                        RenderSystem.enableBlend();
                        RenderSystem.blendFunc(GlStateManager.SourceFactor.DST_COLOR, GlStateManager.DestFactor.ZERO);
                    }, () -> {
                        RenderSystem.disableBlend();
                        RenderSystem.defaultBlendFunc();
                    }))
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setLayeringState(RenderStateShard.POLYGON_OFFSET_LAYERING)
                    .createCompositeState(false));

    /** Faces drawn last frame and time spent, for the measurements. */
    public static int lastFaces;
    public static long nanos;

    private OverlayPaint() {
    }

    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS || RenderSettings.approach != RenderSettings.Approach.B
                || !ClientPaint.any()) {
            return;
        }
        long start = System.nanoTime();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack poseStack = new PoseStack();
        // During the terrain stages the view is handed to the terrain shader directly, not set on RenderSystem's model-view
        // stack: set it there for our draws, or they land outside the view
        org.joml.Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.set(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        try {
            draw(COAT, out -> each(camera, true, poseStack, out));
            draw(STAIN, out -> each(camera, false, poseStack, out));
        } finally {
            modelView.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
        nanos += System.nanoTime() - start;
    }

    private static void each(Vec3 camera, boolean coat, PoseStack poseStack, VertexConsumer out) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) {
            return;
        }
        RandomSource random = RandomSource.create();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int[] drawn = new int[1];
        ClientPaint.forEach((key, faces) -> {
            BlockPos pos = BlockPos.of(key);
            if (pos.distToCenterSqr(camera) > REACH * REACH) {
                return;
            }
            BlockState state = level.getBlockState(pos);
            BakedModel model = mc.getBlockRenderer().getBlockModel(state);
            ModelData data = model.getModelData(level, pos, state, ModelData.EMPTY);
            poseStack.pushPose();
            poseStack.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
            PoseStack.Pose pose = poseStack.last();
            for (Direction side : new Direction[] {null, Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST}) {
                if (side != null && !Block.shouldRenderFace(state, level, pos, side, cursor.setWithOffset(pos, side))) {
                    continue;
                }
                random.setSeed(state.getSeed(pos));
                for (RenderType layer : model.getRenderTypes(state, random, data)) {
                    random.setSeed(state.getSeed(pos));
                    for (BakedQuad quad : model.getQuads(state, side, random, data, layer)) {
                        int face = faces[quad.getDirection().get3DDataValue()];
                        if (!Paint.present(face) || (Paint.finish(face) == Paint.Finish.PAINT) != coat) {
                            continue;
                        }
                        drawn[0]++;
                        if (coat) {
                            drawCoat(level, pos, cursor, quad, face, pose, out);
                        } else {
                            drawStain(quad, face, pose.pose(), out);
                        }
                    }
                }
            }
            poseStack.popPose();
        });
        if (coat) {
            lastFaces = drawn[0];
        } else {
            lastFaces += drawn[0];
        }
    }

    private static void drawCoat(ClientLevel level, BlockPos pos, BlockPos.MutableBlockPos cursor, BakedQuad quad, int face, PoseStack.Pose pose,
            VertexConsumer out) {
        BakedQuad painted = PaintedQuads.paint(quad, face, RenderSettings.coat());
        Direction dir = quad.getDirection();
        cursor.setWithOffset(pos, dir);
        BlockPos lightFrom = level.getBlockState(cursor).isSolidRender(level, cursor) ? pos : cursor;
        int light = LevelRenderer.getLightColor(level, lightFrom);
        float shade = quad.isShade() ? level.getShade(dir, true) : 1;
        out.putBulkData(pose, painted, new float[] {shade, shade, shade, shade}, 1, 1, 1, 1, new int[] {light, light, light, light},
                OverlayTexture.NO_OVERLAY, true);
    }

    private static void drawStain(BakedQuad quad, int face, Matrix4f pose, VertexConsumer out) {
        int[] v = quad.getVertices();
        int rgb = Paint.rgb(face);
        for (int i = 0; i < 4; i++) {
            out.addVertex(pose, Float.intBitsToFloat(v[i * 8]), Float.intBitsToFloat(v[i * 8 + 1]), Float.intBitsToFloat(v[i * 8 + 2]))
                    .setColor((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, 255);
        }
    }

    private static void draw(RenderType type, Consumer<VertexConsumer> fill) {
        BufferBuilder builder = Tesselator.getInstance().begin(type.mode(), type.format());
        fill.accept(builder);
        MeshData mesh = builder.build();
        if (mesh != null) {
            type.draw(mesh);
        }
    }
}

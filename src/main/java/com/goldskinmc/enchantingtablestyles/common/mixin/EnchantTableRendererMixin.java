package com.goldskinmc.enchantingtablestyles.common.mixin;

import com.goldskinmc.enchantingtablestyles.common.client.BookPaint;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.blockentity.EnchantTableRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
//? if >=26 {
/*import net.minecraft.client.model.Model;
import net.minecraft.client.model.object.book.BookModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.EnchantTableRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
*///?} else {
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.renderer.MultiBufferSource;
//?}

/** The enchanting table's book: vanilla's draw, then the painted cover over it (BookPaint). */
@Mixin(EnchantTableRenderer.class)
abstract class EnchantTableRendererMixin {
    //? if >=26.3 {
    /*// 26.x submits the book as a model with its render state; the paint is submitted after it, with the same pose and state
    @Redirect(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/EnchantTableRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;IIILnet/minecraft/client/resources/model/sprite/SpriteId;Lnet/minecraft/client/resources/model/sprite/SpriteGetter;I)V"))
    private void ets$paintBook(SubmitNodeCollector collector, Model<Object> model, Object state, PoseStack pose, int light, int overlay, int tint,
            SpriteId sprite, SpriteGetter sprites, int outline, EnchantTableRenderState table, PoseStack pose2, SubmitNodeCollector collector2,
            CameraRenderState camera) {
        collector.submitModel(model, state, pose, light, overlay, tint, sprite, sprites, outline);
        if ((Object) model instanceof BookModel book && state instanceof BookModel.State bookState) {
            BookPaint.overlay(table.blockPos, book, bookState, pose, collector, light, overlay);
        }
    }
    *///?} else if >=26 {
    /*// 26.2: the same call, with a crumbling overlay at its end
    @Redirect(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/EnchantTableRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SubmitNodeCollector;submitModel(Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lcom/mojang/blaze3d/vertex/PoseStack;IIILnet/minecraft/client/resources/model/sprite/SpriteId;Lnet/minecraft/client/resources/model/sprite/SpriteGetter;ILnet/minecraft/client/renderer/feature/ModelFeatureRenderer$CrumblingOverlay;)V"))
    private void ets$paintBook(SubmitNodeCollector collector, Model<Object> model, Object state, PoseStack pose, int light, int overlay, int tint,
            SpriteId sprite, SpriteGetter sprites, int outline, net.minecraft.client.renderer.feature.ModelFeatureRenderer.CrumblingOverlay crumbling,
            EnchantTableRenderState table, PoseStack pose2, SubmitNodeCollector collector2, CameraRenderState camera) {
        collector.submitModel(model, state, pose, light, overlay, tint, sprite, sprites, outline, crumbling);
        if ((Object) model instanceof BookModel book && state instanceof BookModel.State bookState) {
            BookPaint.overlay(table.blockPos, book, bookState, pose, collector, light, overlay);
        }
    }
    *///?} else if >=1.21 {
    @Redirect(method = "render(Lnet/minecraft/world/level/block/entity/EnchantingTableBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/BookModel;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
    private void ets$paintBook(BookModel model, PoseStack pose, VertexConsumer buffer, int light, int overlay, int colour,
            net.minecraft.world.level.block.entity.EnchantingTableBlockEntity table, float partialTick, PoseStack pose2,
            MultiBufferSource buffers, int light2, int overlay2) {
        model.render(pose, buffer, light, overlay, colour);
        BookPaint.overlay(table.getBlockPos(), model, pose, buffers, light, overlay);
    }
    //?} else {
    /*@Redirect(method = "render(Lnet/minecraft/world/level/block/entity/EnchantmentTableBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/BookModel;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V"))
    private void ets$paintBook(BookModel model, PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green,
            float blue, float alpha, net.minecraft.world.level.block.entity.EnchantmentTableBlockEntity table, float partialTick, PoseStack pose2,
            MultiBufferSource buffers, int light2, int overlay2) {
        model.render(pose, buffer, light, overlay, red, green, blue, alpha);
        BookPaint.overlay(table.getBlockPos(), model, pose, buffers, light, overlay);
    }
    *///?}
}

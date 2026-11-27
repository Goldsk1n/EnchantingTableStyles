package com.goldskinmc.enchantingtablestyles.common.mixin;

import com.goldskinmc.enchantingtablestyles.common.client.BookPaint;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.BookModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.EnchantTableRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The enchanting table's book: vanilla's draw, then the painted cover over it (BookPaint). */
@Mixin(EnchantTableRenderer.class)
abstract class EnchantTableRendererMixin {
    //? if >=1.21 {
    @Redirect(method = "render(Lnet/minecraft/world/level/block/entity/EnchantingTableBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/BookModel;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"))
    private void ets$paintBook(BookModel model, PoseStack pose, VertexConsumer buffer, int light, int overlay, int colour,
            net.minecraft.world.level.block.entity.EnchantingTableBlockEntity table, float partialTick, PoseStack pose2,
            MultiBufferSource buffers, int light2, int overlay2) {
        model.render(pose, buffer, light, overlay, colour);
    //?} else {
    /*@Redirect(method = "render(Lnet/minecraft/world/level/block/entity/EnchantmentTableBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/BookModel;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IIFFFF)V"))
    private void ets$paintBook(BookModel model, PoseStack pose, VertexConsumer buffer, int light, int overlay, float red, float green,
            float blue, float alpha, net.minecraft.world.level.block.entity.EnchantmentTableBlockEntity table, float partialTick, PoseStack pose2,
            MultiBufferSource buffers, int light2, int overlay2) {
        model.render(pose, buffer, light, overlay, red, green, blue, alpha);
    *///?}
        BookPaint.overlay(table.getBlockPos(), model, pose, buffers, light, overlay);
    }
}

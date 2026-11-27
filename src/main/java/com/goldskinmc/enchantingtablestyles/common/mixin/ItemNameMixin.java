package com.goldskinmc.enchantingtablestyles.common.mixin;

import com.goldskinmc.enchantingtablestyles.common.VariantNames;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A crafted look is named after its stone ("Deepslate Enchanting Table"), worked out from the paint it carries, so a table
 * broken off the wall is named and stacks as the crafted one does. A name given in an anvil still wins (vanilla reads it first).
 */
@Mixin(Item.class)
abstract class ItemNameMixin {
    @Inject(method = "getName(Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/network/chat/Component;", at = @At("HEAD"), cancellable = true)
    private void ets$variantName(ItemStack stack, CallbackInfoReturnable<Component> cir) {
        Component name = VariantNames.of(stack);
        if (name != null) {
            cir.setReturnValue(name);
        }
    }
}

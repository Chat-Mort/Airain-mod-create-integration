package fr.chatmort.airain.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import fr.chatmort.airain.enchant.Reflets;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** 1.80 : le nom affiché au-dessus de la barre d'objets prend le style du reflet de l'objet. */
@Mixin(Gui.class)
public abstract class RefletNomMixin {
	@Shadow
	private ItemStack lastToolHighlight;

	@ModifyExpressionValue(method = "renderSelectedItemName(Lnet/minecraft/client/gui/GuiGraphics;I)V", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/item/ItemStack;getHighlightTip(Lnet/minecraft/network/chat/Component;)Lnet/minecraft/network/chat/Component;"))
	private Component airain$nom(Component c) { return Reflets.nomReflet(lastToolHighlight, c); }
}

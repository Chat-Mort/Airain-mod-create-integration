package fr.chatmort.airain.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import fr.chatmort.airain.enchant.RefletsClient;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.world.item.ItemStack;

/** 1.79 : retient les élytres portées le temps de leur rendu, pour la couleur de leur reflet. */
@Mixin(ElytraLayer.class)
public abstract class RefletElytresMixin {
	private static final String RENDU = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V";

	@ModifyExpressionValue(method = RENDU, at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack airain$elytres(ItemStack s) { return RefletsClient.porter(s); }

	@Inject(method = RENDU, at = @At("RETURN"))
	private void airain$fin(CallbackInfo ci) { RefletsClient.deposer(); }
}

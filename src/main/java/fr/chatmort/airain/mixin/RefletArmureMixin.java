package fr.chatmort.airain.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import fr.chatmort.airain.enchant.RefletsClient;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.item.ItemStack;

/** 1.79 : retient la pièce d'armure portée le temps de son rendu, pour la couleur de son reflet. */
@Mixin(HumanoidArmorLayer.class)
public abstract class RefletArmureMixin {
	@ModifyExpressionValue(method = "renderArmorPiece*", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/entity/LivingEntity;getItemBySlot(Lnet/minecraft/world/entity/EquipmentSlot;)Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack airain$piece(ItemStack s) { return RefletsClient.porter(s); }

	@Inject(method = "renderArmorPiece*", at = @At("RETURN"))
	private void airain$fin(CallbackInfo ci) { RefletsClient.deposer(); }
}

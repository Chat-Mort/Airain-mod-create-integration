package fr.chatmort.airain.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import fr.chatmort.airain.effets.GestesClient;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** 2.0 : pendant un geste, l'arme s'incline dans la main (vue des autres joueurs). */
@Mixin(ItemInHandLayer.class)
public abstract class GesteObjetMixin {
	@Inject(method = "renderArmWithItem", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/model/ArmedModel;translateToHand(Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V",
		shift = At.Shift.AFTER))
	private void airain$tenue(LivingEntity e, ItemStack s, ItemDisplayContext ctx, HumanoidArm bras, PoseStack ps, MultiBufferSource b, int lum, CallbackInfo ci) {
		GestesClient.tenue(e, s, bras, ps);
	}
}

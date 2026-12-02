package fr.chatmort.airain.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.mojang.blaze3d.vertex.PoseStack;

import fr.chatmort.airain.enchant.RefletsClient;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** 1.79 : retient l'objet dessiné (inventaire, main, sol, cadre) le temps de son rendu, pour la couleur de son reflet. */
@Mixin(ItemRenderer.class)
public abstract class RefletObjetMixin {
	private static final String RENDU = "render(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IILnet/minecraft/client/resources/model/BakedModel;)V";

	@Inject(method = RENDU, at = @At("HEAD"))
	private void airain$avant(ItemStack s, ItemDisplayContext c, boolean g, PoseStack p, MultiBufferSource b, int l, int o, BakedModel m, CallbackInfo ci) {
		RefletsClient.pousser(s);
	}

	@Inject(method = RENDU, at = @At("RETURN"))
	private void airain$apres(ItemStack s, ItemDisplayContext c, boolean g, PoseStack p, MultiBufferSource b, int l, int o, BakedModel m, CallbackInfo ci) {
		RefletsClient.retirer();
	}
}

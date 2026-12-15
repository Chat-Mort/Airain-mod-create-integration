package fr.chatmort.airain.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.chatmort.airain.effets.GestesClient;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;

/** 2.0 : pose du corps pendant les capacités d'armes (après la pose du jeu, avant la copie des manches et du pantalon). */
@Mixin(HumanoidModel.class)
public abstract class GesteModeleMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
	private void airain$geste(LivingEntity e, float marche, float vitesse, float age, float tete, float regard, CallbackInfo ci) {
		GestesClient.appliquer((HumanoidModel<?>) (Object) this, e, age);
	}
}

package fr.chatmort.airain.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import fr.chatmort.airain.effets.scene.SceneClient;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;

/** 2.0 : pendant l'éveil et la libération du Chœur des Égarés, c'est la scène qui dessine la bête : le jeu ne la montre pas une seconde fois. */
@Mixin(EntityRenderDispatcher.class)
public abstract class CorpsSceneMixin {
	@Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
	private void airain$scene(Entity e, Frustum f, double x, double y, double z, CallbackInfoReturnable<Boolean> r) { if (SceneClient.cachee(e)) r.setReturnValue(false); }
}

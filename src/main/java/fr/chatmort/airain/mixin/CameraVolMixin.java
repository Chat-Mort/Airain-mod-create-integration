package fr.chatmort.airain.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import fr.chatmort.airain.effets.scene.SceneClient;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;

/** 2.0 : pendant le Tourbillon de l'Écho, le regard s'élève avec le corps du joueur. */
@Mixin(Camera.class)
public abstract class CameraVolMixin {
	@Shadow public abstract Vec3 getPosition();
	@Shadow protected abstract void setPosition(double x, double y, double z);
	@Shadow protected abstract void setRotation(float lacet, float tangage);
	@Shadow private boolean detached;

	@Inject(method = "setup", at = @At("TAIL"))
	private void airain$vol(BlockGetter l, Entity e, boolean detachee, boolean miroir, float pt, CallbackInfo ci) {
		float h = e == null ? 0 : SceneClient.vol(e, pt);
		if (h > 0) { Vec3 p = getPosition(); setPosition(p.x, p.y + h, p.z); }
		// la caméra de cinéma : elle quitte les yeux du joueur, et on le voit
		SceneClient.Plan f = SceneClient.plan(pt);
		if (f != null) { setPosition(f.x(), f.y(), f.z()); setRotation(f.lacet(), f.tangage()); detached = detached || f.loin(); }
	}
}

package fr.chatmort.airain.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import fr.chatmort.airain.enchant.RefletsClient;
import net.minecraft.client.renderer.RenderType;

/** 1.79 : les reflets du jeu prennent la couleur du cristal de l'objet en cours de rendu. */
@Mixin(RenderType.class)
public abstract class RefletTypeMixin {
	private static void airain$remplacer(int sorte, CallbackInfoReturnable<RenderType> cir) {
		RenderType t = RefletsClient.remplacer(sorte);
		if (t != null) cir.setReturnValue(t);
	}

	@Inject(method = "glint", at = @At("HEAD"), cancellable = true)
	private static void airain$glint(CallbackInfoReturnable<RenderType> cir) { airain$remplacer(RefletsClient.GLINT, cir); }

	@Inject(method = "glintTranslucent", at = @At("HEAD"), cancellable = true)
	private static void airain$glintTranslucide(CallbackInfoReturnable<RenderType> cir) { airain$remplacer(RefletsClient.GLINT_TRANSLUCENT, cir); }

	@Inject(method = "entityGlint", at = @At("HEAD"), cancellable = true)
	private static void airain$glintEntite(CallbackInfoReturnable<RenderType> cir) { airain$remplacer(RefletsClient.ENTITY_GLINT, cir); }

	@Inject(method = "entityGlintDirect", at = @At("HEAD"), cancellable = true)
	private static void airain$glintEntiteDirect(CallbackInfoReturnable<RenderType> cir) { airain$remplacer(RefletsClient.ENTITY_GLINT_DIRECT, cir); }

	@Inject(method = "armorEntityGlint", at = @At("HEAD"), cancellable = true)
	private static void airain$glintArmure(CallbackInfoReturnable<RenderType> cir) { airain$remplacer(RefletsClient.ARMOR, cir); }
}

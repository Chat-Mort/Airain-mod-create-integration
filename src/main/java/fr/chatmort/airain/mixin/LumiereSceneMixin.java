package fr.chatmort.airain.mixin;

import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;

import fr.chatmort.airain.effets.scene.SceneClient;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.neoforged.neoforge.client.extensions.IDimensionSpecialEffectsExtension;

/** 2.0 : pendant le choix final, l'aube de l'Empire ou la nuit de l'Écho éclaire vraiment le décor (tous les blocs, chez chaque joueur). */
@Mixin(DimensionSpecialEffects.class)
public abstract class LumiereSceneMixin implements IDimensionSpecialEffectsExtension {
	@Override
	public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken, float blockLightRedFlicker, float skyLight, int pixelX, int pixelY, Vector3f colors) {
		SceneClient.eclairer(skyDarken, colors);
	}
}

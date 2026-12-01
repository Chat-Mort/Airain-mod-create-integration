package fr.chatmort.airain.fonderie;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/** Côté client seulement : ouvre l'écran de la plaque (réglages de la tête du groupe). */
public final class PlaqueClient {
	private PlaqueClient() {}
	public static void ouvrir(BlockPos tete, int nb) {
		var mc = Minecraft.getInstance();
		if (mc.level != null && mc.level.getBlockEntity(tete) instanceof Plaque.BE be) mc.setScreen(new PlaqueScreen(tete, nb, be.reglages()));
	}
}

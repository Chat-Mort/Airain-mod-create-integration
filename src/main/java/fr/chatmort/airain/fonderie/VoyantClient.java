package fr.chatmort.airain.fonderie;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/** Côté client seulement : ouvre l'écran du voyant d'alerte. */
public final class VoyantClient {
	private VoyantClient() {}
	public static void ouvrir(BlockPos pos) {
		var mc = Minecraft.getInstance();
		if (mc.level != null && mc.level.getBlockEntity(pos) instanceof Voyant.BE be) mc.setScreen(new VoyantScreen(pos, be.reglages()));
	}
}

package fr.chatmort.airain.enchant;

/** 1.81 : partie client des hauts faits (touche Maj pour le détail de la bulle d'aide). */
public final class HautsFaitsClient {
	private HautsFaitsClient() {}

	public static boolean maj() { return net.minecraft.client.gui.screens.Screen.hasShiftDown(); }
}

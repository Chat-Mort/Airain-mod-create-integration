package fr.chatmort.airain.pack;

import net.neoforged.bus.api.IEventBus;

/** Tout ce que faisait KubeJS dans le pack, désormais dans le mod (1.92). */
public final class Pack {
	private Pack() {}

	public static void charger(IEventBus bus) {
		ObjetsPack.charger(bus);
		bus.addListener(DonneesPack::packs);
		Verrous.charger();
		Echo.charger();
		Laboratoire.charger();
		Ambiance.charger();
		Patrouilles.charger();
		Assaut.charger();
		Recettes.charger();
		Diagnostic.charger();
	}
}

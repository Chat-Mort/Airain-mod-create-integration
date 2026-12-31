package fr.chatmort.airain.effets;

import net.minecraft.world.level.Level;

/**
 * 1.99.10 : l'heure du monde pour les animations. Un « float » n'a plus assez de chiffres sur un vieux monde : passé une centaine
 * d'heures de jeu, « heure + fraction de tick » avance par demi-ticks et tout saccade (étendards, trophées, voyants, cristal…).
 * On garde donc l'heure modulo une heure réelle (72 000 ticks) : la fraction reste exacte. 72 000 tombe juste sur les cycles
 * des clignotements (12 et 40 ticks) et sur les tours complets des piédestaux (240, 300 et 450 ticks).
 */
public final class Temps {
	private Temps() {}

	public static final long CYCLE = 72000;

	/** L'heure du monde en ticks (de 0 à 72 000), fraction de tick comprise. */
	public static float fluide(Level l, float pt) { return Math.floorMod(l.getGameTime(), CYCLE) + pt; }
}

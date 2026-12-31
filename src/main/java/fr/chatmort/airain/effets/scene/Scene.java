package fr.chatmort.airain.effets.scene;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;

/**
 * 2.0 : une grande scène d'arme. Tout y est calculé à partir du temps écoulé, sans rien mémoriser, à partir des aperçus validés par Liam.
 * Repère des cinq pouvoirs : comme dans l'aperçu, celui qui frappe regarde vers -z ; 1 = un bloc.
 */
public interface Scene {
	/** Durée totale, en secondes. */
	float duree();
	/** Jusqu'à cet instant la scène suit celui qui frappe (ou sa cible) ; ensuite elle reste là où le coup a porté. */
	float fige();
	/** Jusqu'à cet instant on suit les ennemis touchés ; ensuite on garde leur dernière place. */
	float suit();
	default float secousse(float t) { return 0; }
	/** Assombrissement du monde, de 0 à 1. */
	default float voile(float t) { return 0; }
	void dessiner(Etat e, Toile w);

	int JUGEMENT = 0, FRACAS = 1, GLAS = 2, TOURBILLON = 3, ONDE = 4, IAI = 5, IAI_ECHO = 6, TOURBILLON_ECHO = 7;
	Scene[] TOUTES = {new Scene() {
		@Override public float duree() { return SceneJugement.DUREE; }
		@Override public float fige() { return SceneJugement.TOMBE; }
		@Override public float suit() { return SceneJugement.V2 + .09f; }
		@Override public float secousse(float t) { return SceneJugement.secousse(t); }
		@Override public void dessiner(Etat e, Toile w) { SceneJugement.dessiner(e, w); }
	}, new SceneFracas(), new SceneGlas(), new SceneTourbillon(), new SceneOnde(), new SceneIai(), new SceneIaiEcho(), new SceneTourbillonEcho()};
}

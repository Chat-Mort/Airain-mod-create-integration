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
	/** Le même instant quand il dépend du coup (la distance que parcourt l'obus). */
	default float suit(Etat e) { return suit(); }
	default float secousse(float t) { return 0; }
	/** pres, loin : ce qu'on ressent selon qu'on est près du départ du coup ou de sa cible (0 à 1). */
	default float secousse(Etat e, float t, float pres, float loin) { return secousse(t) * pres; }
	/** Assombrissement du monde, de 0 à 1. */
	default float voile(float t) { return 0; }
	/** La même chose quand elle dépend de ce qui s'est passé (la grande scène ou la courte). */
	default float voile(Etat e, float t) { return voile(t); }
	/** De combien le champ de vision s'ouvre (+) ou se resserre (-) pour ceux qui sont tout près. */
	default float champ(float t) { return 0; }
	/** 2.0 (choix final) : le ciel et la lumière du monde pendant la scène, ou null si elle n'y touche pas. */
	default Ciel ciel(float t) { return null; }
	/** La même chose quand elle dépend de ce qui s'est passé (la grande scène ou la courte). */
	default Ciel ciel(Etat e, float t) { return ciel(t); }
	/** L'instant de la scène après r secondes réelles : k étire ou resserre son début (délais réglables des sceptres, 1 = comme l'aperçu). */
	default float temps(float r, float k) { return r; }
	void dessiner(Etat e, Toile w);

	/** voile : opacité du ciel repeint ; haut, bas : ses couleurs ; etoiles, aurore : leur éclat ; nuit : assombrit le jour ; lueur : lumière ajoutée au décor. */
	record Ciel(float voile, float[] haut, float[] bas, float etoiles, float aurore, float nuit, float[] lueur) {}

	int JUGEMENT = 0, FRACAS = 1, GLAS = 2, TOURBILLON = 3, ONDE = 4, IAI = 5, IAI_ECHO = 6, TOURBILLON_ECHO = 7, RALLUMER = 8, LIBERER = 9, SIEGE = 10, COMPTE = 11, FOREUSES = 12, VICTOIRE = 13, REVEIL = 14, CANON = 15, TESLA = 16, CAPITAINE = 17, ECHO = 18,
		/** Les décrets du trône, le rappel (là où l'on meurt, puis au trône) et les chants du solium. */
		GUERRE = 19, RAPPEL = 20, RETOUR = 21, FORGE = 22, PROSPERITE = 23, AMES = 24, CROISSANCE = 25, RESONANCE = 26,
		/** Les sceptres : rappel des gardiens, ordre de charge, onde sonique, sort amplifié, et l'écoute (tant que le sceptre arcanique est en main). */
		RAPPEL_SCEPTRE = 27, CHARGE = 28, ONDE_SCEPTRE = 29, SORT = 30, ECOUTE = 31,
		/** Le Chœur des Égarés : l'éveil, la fausse note à mi-vie, la libération, et ce qui le hante tant qu'il est là. */
		EVEIL = 32, FAUSSE_NOTE = 33, LIBERATION = 34, HANTE = 35,
		/** Le sacre : la capitale impériale, la capitale arcanique, et la consécration d'un piédestal. */
		CAPITALE = 36, CAPITALE_ECHO = 37, CONSECRATION = 38,
		POSTE = 39, RELAIS = 40,
		/** Le vol des deux couronnes : les ailes (tant que le joueur vole), puis ce qui reste au sol quand il part et quand il se pose. */
		VOL = 41, VOL_ECHO = 42, ENVOL = 43, ATTERRISSAGE = 44, ENVOL_ECHO = 45, ATTERRISSAGE_ECHO = 46,
		/** Les petites retouches : livraison de l'Écho, sonar, table d'enchantement, coulée du haut-fourneau. */
		LIVRAISON = 47, SONAR = 48, PRESSE = 49, COULEE = 50,
		/** La balise consacrée, puis les quatre améliorations de capitale : côté Empire, côté Écho. */
		BALISE = 51, AGRANDIR = 52, INFIRMERIE = 53, METEO = 54, FORGE_GARNISON = 55, AGRANDIR_ECHO = 56, INFIRMERIE_ECHO = 57, METEO_ECHO = 58, FORGE_ECHO = 59, CIEL = 60,
		/** Les derniers moments : premier battement du Cœur, patrouille larguée ou à pied, gravure d'un trophée, porte scellée, réparation ordinaire d'un gardien. */
		BATTEMENT = 61, LARGAGE = 62, PATROUILLE = 63, GRAVURE = 64, PORTE = 65, REPARATION = 66, NOMBRE = 67;
	Scene[] TOUTES = {new Scene() {
		@Override public float duree() { return SceneJugement.DUREE; }
		@Override public float fige() { return SceneJugement.TOMBE; }
		@Override public float suit() { return SceneJugement.V2 + .09f; }
		@Override public float secousse(float t) { return SceneJugement.secousse(t); }
		@Override public void dessiner(Etat e, Toile w) { SceneJugement.dessiner(e, w); }
	}, new SceneFracas(), new SceneGlas(), new SceneTourbillon(), new SceneOnde(), new SceneIai(), new SceneIaiEcho(), new SceneTourbillonEcho(), new SceneRallumer(), new SceneLiberer(),
		new SceneSiege.Mur(), new SceneSiege.Compte(), new SceneSiege.Foreuses(), new SceneSiege.Victoire(),
		new SceneGardien.Reveil(), new SceneGardien.Canon(), new SceneGardien.Tesla(), new SceneSacre.Capitaine(), new SceneSacre.Echo(),
		new SceneTrone.Guerre(), new SceneTrone.Rappel(), new SceneTrone.Retour(), new SceneTrone.Forge(), new SceneTrone.Prosperite(), new SceneChant.Ames(), new SceneChant.Croissance(), new SceneChant.Resonance(),
		new SceneSceptre.Rappel(), new SceneSceptre.Charge(), new SceneSceptreEcho.Onde(), new SceneSceptreEcho.Sort(), new SceneSceptreEcho.Ecoute(),
		new SceneChoeur.Eveil(), new SceneChoeur.Fausse(), new SceneChoeur.Libere(), new SceneChoeur.Hante(),
		new SceneCapitale(), new SceneCapitaleEcho(), new SceneConsecration(),
		new SceneAvantPoste(), new SceneRelais(),
		new SceneVol(), new SceneVolEcho(), new SceneEnvol(false, false), new SceneEnvol(false, true), new SceneEnvol(true, false), new SceneEnvol(true, true),
		new SceneLivraison(), new SceneSonar(), new ScenePresse(), new SceneCoulee(),
		new SceneBalise(), new SceneChantiers.Agrandir(), new SceneChantiers.Infirmerie(), new SceneChantiers.Meteo(), new SceneChantiers.Forge(), new SceneReves.Agrandir(), new SceneReves.Infirmerie(), new SceneReves.Meteo(), new SceneReves.Forge(), new SceneCiel(),
		new SceneBattement(), new SceneLargage(), new ScenePatrouille(), new SceneGravure(), new ScenePorte(), new SceneReparation()};
}

package fr.chatmort.airain;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.minecraft.resources.ResourceLocation;

/** Modèles animés, chargés à part des modèles de blocs. */
public class AirainPartials {
	public static final PartialModel MEULE = bloc("maintenance_bench/grindstone");
	public static final PartialModel HUILE = bloc("maintenance_bench/oil");
	public static final PartialModel CRISTAL = bloc("disenchanter/crystal");
	// Machines d'Écho : les pales de la turbine et l'engrenage du sourcelink, qui tournent
	public static final PartialModel ROTOR_TURBINE = bloc("echo_turbine/rotor");
	public static final PartialModel ROTOR_SOURCELINK = bloc("mechanical_sourcelink/rotor");

	// pièces d'atelier : aiguille du manomètre, réflecteur du gyrophare, flèche et planchette des bornes
	public static final PartialModel AIGUILLE = bloc("airain_gauge/needle");
	public static final PartialModel REFLECTEUR = bloc("airain_beacon_light/reflector");
	public static final PartialModel FLECHE = bloc("airain_signpost/arrow");
	public static final PartialModel PLANCHETTE = bloc("airain_signpost/board");

	// monte-charge : portail de la cabine pendant le trajet
	public static final PartialModel PORTAIL_CABINE = bloc("airain_lift_cabin/gate");

	// mécanique impériale : volant et lampes de l'allégeur, piston et voyant du surcompresseur
	public static final PartialModel[] VOLANT = teintes("airain_load_reliever/", "flywheel");
	public static final PartialModel LAMPES_ALLEGEUR = bloc("airain_load_reliever/lamps");
	public static final PartialModel[] PISTON = teintes("airain_supercharger/", "piston");
	public static final PartialModel VOYANT_SURCOMP = bloc("airain_supercharger/lamp");

	// téléphérique et laminoir (1.58) : poulie de la gare, nacelle (plateforme, bras, chariot), rouleaux du laminoir
	public static final PartialModel POULIE = bloc("airain_cable_station/wheel");
	public static final PartialModel PLATEFORME = bloc("airain_gondola/platform");
	// 1.68 : le portillon à part, caché quand la nacelle attend en gare
	public static final PartialModel PORTILLON = bloc("airain_gondola/platform_gate");
	public static final PartialModel BRAS = bloc("airain_gondola/arm");
	public static final PartialModel CHARIOT = bloc("airain_gondola/carriage");
	public static final PartialModel ROULEAU_BAS = bloc("airain_rolling_mill/roller_low");
	public static final PartialModel ROULEAU_HAUT = bloc("airain_rolling_mill/roller_high");

	// 1.74 : salle de contrôle (manette et voyant du pupitre, aiguille du récepteur analogique)
	public static final PartialModel MANETTE_PUPITRE = bloc("control_desk/handle");
	public static final PartialModel VOYANT_PUPITRE = bloc("control_desk/lamp");
	public static final PartialModel AIGUILLE_RECEPTEUR = bloc("analog_receiver/needle_floor");   // 1.74.3 : dalle au sol
	public static final PartialModel AIGUILLE_RECEPTEUR_MUR = bloc("analog_receiver/needle_wall");   // plaque murale
	// 1.76 : aiguilles de l'horloge de gare, globes du voyant (teintés par l'entité)
	public static final PartialModel HEURE_GARE = bloc("station_clock/hour");
	public static final PartialModel MINUTE_GARE = bloc("station_clock/minute");
	public static final PartialModel GLOBE_MUR = bloc("indicator_light/glass_wall");
	public static final PartialModel GLOBE_SOL = bloc("indicator_light/glass_floor");
	// 1.77 : aiguille du compteur de cadence
	public static final PartialModel AIGUILLE_COMPTEUR = bloc("cadence_meter/needle");

	/** Une pièce animée par teinte de patine (neuf, terni, vieilli, rouge impérial). */
	/** Repère posé sur le sol des pièces-mécanismes (charnière ou rails ; ancien carter) : [pont-levis ? 0 : 1][haute ? 1 : 0][teinte]. */
	public static final PartialModel[][][] CARTER = {
		{teintes("airain_catwalk_mechanism/", "drawbridge_bottom"), teintes("airain_catwalk_mechanism/", "drawbridge_top")},
		{teintes("airain_catwalk_mechanism/", "telescopic_bottom"), teintes("airain_catwalk_mechanism/", "telescopic_top")}};

	private static PartialModel[] teintes(String dossier, String nom) {
		String[] p = {"", "exposed_", "weathered_", "oxidized_"};
		PartialModel[] t = new PartialModel[4];
		for (int i = 0; i < 4; i++) t[i] = bloc(dossier + p[i] + nom);
		return t;
	}
	/** Teinte (0 à 3) d'un bloc d'airain, d'après son nom (vaut aussi pour les versions cirées). */
	public static int teinte(net.minecraft.world.level.block.state.BlockState s) {
		String n = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
		return n.contains("oxidized_") ? 3 : n.contains("weathered_") ? 2 : n.contains("exposed_") ? 1 : 0;
	}

	private static PartialModel bloc(String chemin) {
		return PartialModel.of(ResourceLocation.fromNamespaceAndPath(AirainMod.ID, "block/" + chemin));
	}

	/** Force le chargement de la classe avant la cuisson des modèles. */
	public static void init() {
	}
}

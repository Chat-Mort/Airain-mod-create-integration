package fr.chatmort.airain.plans;

/** Les machines des plans impériaux. L'identifiant nomme le cœur (id_core), le plan (imperial_plan_id) et le schéma. */
public enum Machine {
	LAVOIR("washery", "n°3"), FORGE("casting_hall", "n°1"), PRESSE("mint", "n°1"), RAFFINERIE("refinery", "n°2"), TRIAGE("marshalling_yard", "n°7");

	public final String id;
	/** Le numéro de série d'origine, gravé à l'homologation. */
	public final String serie;

	Machine(String id, String serie) { this.id = id; this.serie = serie; }

	public String coeur() { return id + "_core"; }
	public String plan() { return "imperial_plan_" + id; }
	public String schema() { return "airain_plan_" + id + ".nbt"; }
}

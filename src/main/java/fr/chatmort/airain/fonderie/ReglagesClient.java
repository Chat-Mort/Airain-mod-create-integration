package fr.chatmort.airain.fonderie;

import net.neoforged.neoforge.common.ModConfigSpec;

/** 1.73.1 : réglages côté client (fichier config/airain-client.toml). */
public final class ReglagesClient {
	private ReglagesClient() {}
	private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();
	public static final ModConfigSpec.BooleanValue LUMIERE_VITRAUX = B
		.comment("Coloured sunlight cast on the floor by large stained glass windows")
		.define("stainedGlassLight", true);
	public static final ModConfigSpec SPEC = B.build();
}

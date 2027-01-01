package fr.chatmort.airain.fondation;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

/** Seule porte vers le code client (chargée uniquement côté client). */
public final class EcranClient {
	private EcranClient() {}

	public static void geste(fr.chatmort.airain.effets.Geste.Paquet m) { fr.chatmort.airain.effets.GestesClient.demarrer(m); }

	/** Une grande scène d'arme (Jugement). */
	public static void scene(fr.chatmort.airain.effets.scene.ScenePaquet m) { fr.chatmort.airain.effets.scene.SceneClient.recevoir(m); }

	/** 2.0 : ce joueur vit la scène en film. */
	public static void film(fr.chatmort.airain.effets.scene.Cinema.Paquet m) { fr.chatmort.airain.effets.scene.SceneClient.filmer(m); }

	/** 2.0 : un joueur couronné décolle ou se pose. */
	public static void vol(fr.chatmort.airain.effets.scene.VolPaquet m) { fr.chatmort.airain.effets.scene.VolClient.recevoir(m); }

	/** Une balise en alerte tient sa muraille debout. */
	public static void siege(BlockPos p, int rayon, int depuis, float angle, float avant) { fr.chatmort.airain.effets.scene.SceneClient.siege(p, rayon, depuis, angle, avant); }

	public static void codex(fr.chatmort.airain.codex.OuvrirCodex m) {
		Minecraft.getInstance().setScreen(new fr.chatmort.airain.codex.CodexScreen(m));
	}

	/** Un manuel d'armes. */
	public static void manuel(fr.chatmort.airain.manuel.OuvrirManuel m) { Minecraft.getInstance().setScreen(new fr.chatmort.airain.manuel.ManuelScreen(m)); }

	/** Un thème de l'histoire : coupe la musique en cours, joue sans position. */
	public static void theme(fr.chatmort.airain.chronique.Theme m) {
		var mc = Minecraft.getInstance();
		mc.getMusicManager().stopPlaying();
		mc.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forMusic(
			net.minecraft.sounds.SoundEvent.createVariableRangeEvent(net.minecraft.resources.ResourceLocation.parse(m.son()))));
	}

	public static void chroniques(fr.chatmort.airain.chronique.OuvrirChroniques m) {
		Minecraft.getInstance().setScreen(new fr.chatmort.airain.chronique.ChroniquesScreen(m.donnees()));
	}

	public static void reliure(fr.chatmort.airain.reliure.Paquets.Ouvrir m) {
		fr.chatmort.airain.reliure.LectureClient.ouvrir(m);
	}

	public static void tableau(fr.chatmort.airain.tableau.PaquetsTableau.Ouvrir m) {
		Minecraft.getInstance().setScreen(new fr.chatmort.airain.tableau.TableauScreen(m));
	}

	public static void atlas(fr.chatmort.airain.atlas.OuvrirAtlas m) {
		Minecraft.getInstance().setScreen(new fr.chatmort.airain.atlas.AtlasScreen(m.donnees()));
	}

	public static void borne(fr.chatmort.airain.borne.PaquetsBorne.Ouvrir m) {
		Minecraft.getInstance().setScreen(new fr.chatmort.airain.borne.BorneScreen(m));
	}

	public static void registre(OuvrirRegistre m) {
		Minecraft.getInstance().setScreen(new RegistreScreen(m));
	}

	public static void ouvrir(BlockPos pos, String nom, String devise, Apparence a) {
		Minecraft.getInstance().setScreen(new ConfigFondationScreen(pos, nom, devise, a));
	}
}

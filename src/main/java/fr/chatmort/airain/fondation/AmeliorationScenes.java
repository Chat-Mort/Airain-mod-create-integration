package fr.chatmort.airain.fondation;

import static fr.chatmort.airain.fondation.SacreScenes.cap;
import static fr.chatmort.airain.fondation.SacreScenes.envoyer;
import static fr.chatmort.airain.fondation.SacreScenes.son;

import fr.chatmort.airain.choix.ChoixFinal;
import fr.chatmort.airain.effets.Geste;
import fr.chatmort.airain.effets.Spectacle;
import fr.chatmort.airain.effets.scene.Scene;
import fr.chatmort.airain.effets.scene.SceneBalise;
import fr.chatmort.airain.effets.scene.SceneChantiers;
import fr.chatmort.airain.effets.scene.SceneCiel;
import fr.chatmort.airain.effets.scene.SceneReves;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** 2.0 : côté serveur, la balise consacrée, les huit améliorations de capitale et le changement de temps. L'effet est acquis dès le clic ; la scène en est la cérémonie. */
public final class AmeliorationScenes {
	private AmeliorationScenes() {}
	private static final Geste[] GESTES = {Geste.BALISE_SACREE, Geste.AGRANDIR, Geste.INFIRMERIE, Geste.METEO, Geste.FORGE_GARNISON, Geste.AGRANDIR_ECHO, Geste.INFIRMERIE_ECHO, Geste.METEO_ECHO, Geste.FORGE_ECHO};

	private static void lancer(ServerLevel sl, int genre, BlockPos b, Player p, double recul, float force) {
		Vec3 c = Vec3.atBottomCenterOf(b); float cap = cap(p, c); double y = p.onGround() && Math.abs(p.getY() - c.y) < 4 ? p.getY() : c.y; Vec3 o = new Vec3(c.x, y, c.z).subtract(Vec3.directionFromRotation(0, cap).scale(recul));
		envoyer(sl, genre, p, o, 384, cap, force, (float) (b.getY() - y)); ChoixFinal.abriter(sl, o, genre); if (p instanceof ServerPlayer q) GESTES[genre - Scene.BALISE].envoyer(q);
	}

	/** Une amélioration de plus sur l'étendard ; renvoie l'instant où l'annoncer, en secondes. */
	static float jouer(ServerLevel sl, BlockPos b, FondationBlockEntity f, Player p, Ameliorations.Type t) {
		boolean echo = f.arcanique(); int genre = (echo ? Scene.AGRANDIR_ECHO : Scene.AGRANDIR) + switch (t) { case AGRANDISSEMENT -> 0; case INFIRMERIE -> 1; case METEO -> 2; case FORGE -> 3; };
		lancer(sl, genre, b, p, 4.5, f.rayonMax()); Vec3 s = Vec3.atBottomCenterOf(b).add(0, 1, 0);
		son(sl, s, .3f, SoundEvents.BOOK_PAGE_TURN, 1.5f, .7f); son(sl, s, 1, echo ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.ANVIL_USE, 1.5f, .7f); son(sl, s, 1, SoundEvents.BEACON_POWER_SELECT, 2, echo ? 1.2f : .8f);
		switch (genre) { case Scene.AGRANDIR -> verins(sl, s); case Scene.INFIRMERIE -> coeur(sl, s); case Scene.METEO -> regulateur(sl, s); case Scene.FORGE_GARNISON -> enclume(sl, s); case Scene.AGRANDIR_ECHO -> fleur(sl, s); case Scene.INFIRMERIE_ECHO -> meduse(sl, s); case Scene.METEO_ECHO -> mains(sl, s); default -> aiguille(sl, s); }
		float d = Scene.TOUTES[genre].duree(); son(sl, s, d - 1.3f, SoundEvents.PLAYER_LEVELUP, 1, .7f); return d - .8f;
	}
	private static float note(int n) { return (float) Math.pow(2, n / 12f); }
	private static void plusieurs(ServerLevel l, Vec3 s, float t, float volume, float ton, SoundEvent... e) { for (SoundEvent x : e) son(l, s, t, x, volume, ton); }

	// ------------------------------------------------------------ l'Empire
	private static void verins(ServerLevel l, Vec3 s) {
		for (int i = 0; i < 6; i++) son(l, s, SceneChantiers.Agrandir.TV + i * .1f, SoundEvents.NETHERITE_BLOCK_PLACE, 4, .5f + i * .05f); son(l, s, SceneChantiers.Agrandir.TJ, SoundEvents.PISTON_EXTEND, 4, .5f); for (int i = 0; i < 5; i++) son(l, s, 2.55f + i * .1f, SoundEvents.CHAIN_PLACE, 3, .5f + i * .06f);
		int i = 0; for (float t : SceneChantiers.Agrandir.TP) { son(l, s, t - .1f, SoundEvents.GRINDSTONE_USE, 3, .5f); plusieurs(l, s, t + .14f, 4, .5f + i * .06f, SoundEvents.ANVIL_LAND, SoundEvents.IRON_DOOR_CLOSE); son(l, s, t + .14f, SoundEvents.GENERIC_EXPLODE.value(), 2.5f, .5f); son(l, s, t + .14f, SoundEvents.NOTE_BLOCK_BELL.value(), 4, note(-12 + i * 5)); i++; }
		for (int k = 0; k < 6; k++) son(l, s, SceneChantiers.Agrandir.TN + .1f + k * .09f, SoundEvents.DEEPSLATE_BRICKS_PLACE, 4, .5f + k * .07f); son(l, s, SceneChantiers.Agrandir.TN + .4f, SoundEvents.GENERIC_EXPLODE.value(), 3, .6f); son(l, s, SceneChantiers.Agrandir.TG + .7f, SoundEvents.IRON_GOLEM_REPAIR, 4, .5f); son(l, s, SceneChantiers.Agrandir.TG + 1, SoundEvents.RAID_HORN.value(), 20, 1); plusieurs(l, s, SceneChantiers.Agrandir.TO, 4, .7f, SoundEvents.BELL_BLOCK, SoundEvents.TRIDENT_THUNDER.value());
	}
	private static void coeur(ServerLevel l, Vec3 s) {
		for (int i = 0; i < 12; i++) son(l, s, SceneChantiers.Infirmerie.TA + .15f + i * .12f, i % 2 == 0 ? SoundEvents.COPPER_PLACE : SoundEvents.ANVIL_PLACE, 1.6f, .6f + i * .07f); son(l, s, 2.3f, SoundEvents.PISTON_EXTEND, 4, .6f);
		int i = 0; for (float t : SceneChantiers.Infirmerie.BT) { son(l, s, t - .16f, SoundEvents.WARDEN_HEARTBEAT, 5, .7f); son(l, s, t, SoundEvents.WARDEN_HEARTBEAT, 5, .9f); son(l, s, t, SoundEvents.PISTON_CONTRACT, 2, .6f); son(l, s, t + .1f, SoundEvents.BOTTLE_FILL, 3, .6f + i * .08f); son(l, s, t + .48f, SoundEvents.NOTE_BLOCK_BELL.value(), 3, note(new int[] {-12, -8, -5, 0, 4, 7}[i])); son(l, s, t + .48f, SoundEvents.IRON_GOLEM_REPAIR, 2, .7f + i * .05f); i++; }
		son(l, s, SceneChantiers.Infirmerie.TB - .2f, SoundEvents.WARDEN_HEARTBEAT, 6, .6f); plusieurs(l, s, SceneChantiers.Infirmerie.TB, 4, .6f, SoundEvents.WARDEN_HEARTBEAT, SoundEvents.BELL_BLOCK, SoundEvents.GENERIC_EXPLODE.value()); son(l, s, SceneChantiers.Infirmerie.TB + .45f, SoundEvents.TOTEM_USE, 1, 1.1f); son(l, s, 8.1f, SoundEvents.PISTON_CONTRACT, 3, .5f);
	}
	private static void regulateur(ServerLevel l, Vec3 s) {
		for (int i = 0; i < 5; i++) { son(l, s, SceneChantiers.Meteo.TT + i * .17f, SoundEvents.PISTON_EXTEND, 3, .5f + i * .08f); son(l, s, SceneChantiers.Meteo.TT + .2f + i * .17f, SoundEvents.ANVIL_LAND, 1.4f, .5f + i * .1f); } for (int i = 0; i < 6; i++) son(l, s, SceneChantiers.Meteo.TC + .05f * i, SoundEvents.CROSSBOW_SHOOT, 3, .6f + i * .05f); son(l, s, SceneChantiers.Meteo.TC + .3f, SoundEvents.CHAIN_PLACE, 4, .5f);
		son(l, s, SceneChantiers.Meteo.O1, SoundEvents.GRINDSTONE_USE, 4, .5f); son(l, s, SceneChantiers.Meteo.O1 + .2f, SoundEvents.BEACON_ACTIVATE, 4, 1.3f); son(l, s, SceneChantiers.Meteo.TP + .1f, SoundEvents.IRON_DOOR_CLOSE, 4, .5f); son(l, s, SceneChantiers.Meteo.TP + .5f, SoundEvents.WEATHER_RAIN, 4, .9f); son(l, s, 6.6f, SoundEvents.WEATHER_RAIN, 4, .8f);
		for (float t : SceneChantiers.Meteo.EC) { son(l, s, t, SoundEvents.LIGHTNING_BOLT_THUNDER, 4, .8f); son(l, s, t, SoundEvents.LIGHTNING_BOLT_IMPACT, 4, .7f); } plusieurs(l, s, SceneChantiers.Meteo.TF, 4, .8f, SoundEvents.BELL_BLOCK, SoundEvents.BEACON_ACTIVATE, SoundEvents.TRIDENT_THUNDER.value());
	}
	private static void enclume(ServerLevel l, Vec3 s) {
		son(l, s, 1.15f, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 2, .7f); son(l, s, 1.6f, SoundEvents.PISTON_EXTEND, 4, .5f); son(l, s, 2, SoundEvents.NETHERITE_BLOCK_PLACE, 4, .5f); son(l, s, 2.4f, SoundEvents.CHAIN_PLACE, 4, .5f); int i = 0;
		for (float t : SceneChantiers.Forge.TC) { son(l, s, t - .55f, SoundEvents.PISTON_CONTRACT, 3, .5f); plusieurs(l, s, t, 5, .5f + i * .07f, SoundEvents.ANVIL_LAND, SoundEvents.ANVIL_USE); son(l, s, t, SoundEvents.GENERIC_EXPLODE.value(), 4, .5f + i * .05f); son(l, s, t, SoundEvents.BELL_BLOCK, 3, note(-12 + i * 4)); son(l, s, t + .2f, SoundEvents.LAVA_POP, 3, .7f); i++; }
		son(l, s, SceneChantiers.Forge.TR1, SoundEvents.FIRE_EXTINGUISH, 4, .5f); for (float t : SceneChantiers.Forge.TH) { son(l, s, t + .28f, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 2, .8f); son(l, s, t + .28f, SoundEvents.ANVIL_PLACE, 1, 1.2f); } son(l, s, SceneChantiers.Forge.TE, SoundEvents.TRIDENT_RETURN, 3, .8f); son(l, s, SceneChantiers.Forge.TE, SoundEvents.NOTE_BLOCK_BELL.value(), 4, 1);
	}

	// ------------------------------------------------------------ l'Écho
	private static void fleur(ServerLevel l, Vec3 s) {
		for (int i = 0; i < 5; i++) son(l, s, SceneReves.Agrandir.TV + i * .14f, SoundEvents.AMETHYST_BLOCK_CHIME, 4, .5f + i * .1f); son(l, s, SceneReves.Agrandir.TB, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 4, .5f); son(l, s, 2.6f, SoundEvents.BIG_DRIPLEAF_TILT_UP, 4, .5f); son(l, s, 3.3f, SoundEvents.BEACON_AMBIENT, 4, .6f);
		son(l, s, SceneReves.Agrandir.TG, SoundEvents.POINTED_DRIPSTONE_DRIP_WATER_INTO_CAULDRON, 6, .5f); plusieurs(l, s, SceneReves.Agrandir.TG, 4, .6f, SoundEvents.BELL_RESONATE, SoundEvents.AMETHYST_BLOCK_RESONATE); for (float t : SceneReves.Agrandir.TO) { son(l, s, t, SoundEvents.ENDER_DRAGON_FLAP, 4, .5f); son(l, s, t + .1f, SoundEvents.CHORUS_FLOWER_GROW, 4, .5f); son(l, s, t + 1.4f, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 4, .6f); son(l, s, t + 1.4f, SoundEvents.GENERIC_EXPLODE.value(), 2, .5f); }
		for (int i = 0; i < 8; i++) son(l, s, SceneReves.Agrandir.TQ + i * .08f, SoundEvents.NOTE_BLOCK_CHIME.value(), 4, note(new int[] {-12, -9, -5, -2, 0, 3, 7, 10}[i])); son(l, s, SceneReves.Agrandir.TW + .5f, SoundEvents.SOUL_ESCAPE.value(), 5, .5f); plusieurs(l, s, SceneReves.Agrandir.TF, 4, .8f, SoundEvents.BELL_BLOCK, SoundEvents.CONDUIT_ACTIVATE);
	}
	private static void meduse(ServerLevel l, Vec3 s) {
		son(l, s, 1.4f, SoundEvents.AMBIENT_UNDERWATER_ENTER, 4, .5f); son(l, s, 1.8f, SoundEvents.WARDEN_HEARTBEAT, 3, .5f); plusieurs(l, s, SceneReves.Infirmerie.TS, 4, .5f, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundEvents.CONDUIT_ACTIVATE); son(l, s, 3.2f, SoundEvents.BEACON_AMBIENT, 4, .7f); int i = 0;
		for (float t : SceneReves.Infirmerie.BT) { son(l, s, t, SoundEvents.AMETHYST_BLOCK_CHIME, 4, .6f + i * .1f); son(l, s, t + .2f, SoundEvents.BOTTLE_EMPTY, 2, .6f); son(l, s, t + .3f, SoundEvents.NOTE_BLOCK_CHIME.value(), 3, note(new int[] {-12, -9, -5, 0, 3, 7}[i++])); }
		son(l, s, 6.8f, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 4, .8f); son(l, s, SceneReves.Infirmerie.TM, SoundEvents.ENCHANTMENT_TABLE_USE, 3, .8f); plusieurs(l, s, SceneReves.Infirmerie.TP, 4, .8f, SoundEvents.BELL_BLOCK, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundEvents.TRIDENT_THUNDER.value()); for (int k = 0; k < 6; k++) son(l, s, SceneReves.Infirmerie.TP + .35f + k * .14f, SoundEvents.AMETHYST_BLOCK_CHIME, 3, 1 + k * .12f);
	}
	private static void mains(ServerLevel l, Vec3 s) {
		son(l, s, SceneReves.Meteo.TM, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 4, .5f); son(l, s, SceneReves.Meteo.TM + .2f, SoundEvents.WARDEN_EMERGE, 2, .7f); plusieurs(l, s, SceneReves.Meteo.TB + .1f, 4, .7f, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP); son(l, s, SceneReves.Meteo.TB + .3f, SoundEvents.NOTE_BLOCK_CHIME.value(), 4, .5f);
		son(l, s, SceneReves.Meteo.TA, SoundEvents.ELYTRA_FLYING, .5f, 1.2f); for (int i = 0; i < 6; i++) son(l, s, SceneReves.Meteo.TA + .2f + i * .12f, SoundEvents.AMETHYST_BLOCK_CHIME, 4, .8f + i * .15f); for (int i = 0; i < 5; i++) son(l, s, SceneReves.Meteo.TP + i * .05f, SoundEvents.NOTE_BLOCK_HARP.value(), 4, note(-5 + i * 3)); son(l, s, SceneReves.Meteo.TP + .4f, SoundEvents.WEATHER_RAIN, 4, 1.4f); son(l, s, SceneReves.Meteo.TO, SoundEvents.WARDEN_SONIC_CHARGE, 3, .8f);
		for (float t : SceneReves.Meteo.EC) { son(l, s, t, SoundEvents.LIGHTNING_BOLT_THUNDER, 4, 1.2f); son(l, s, t, SoundEvents.AMETHYST_CLUSTER_BREAK, 4, .5f); } plusieurs(l, s, SceneReves.Meteo.TL, 4, .8f, SoundEvents.BELL_RESONATE, SoundEvents.BEACON_ACTIVATE); son(l, s, SceneReves.Meteo.TL + .9f, SoundEvents.BELL_BLOCK, 4, .6f);
	}
	private static void aiguille(ServerLevel l, Vec3 s) {
		son(l, s, 1.2f, SoundEvents.AMETHYST_CLUSTER_BREAK, 3, .6f); for (int i = 0; i < 8; i++) son(l, s, SceneReves.Forge.TL + .3f + i * .06f, SoundEvents.NOTE_BLOCK_HARP.value(), 3, note(-12 + i * 3)); son(l, s, SceneReves.Forge.TN, SoundEvents.TRIDENT_THROW.value(), 4, 1.3f);
		for (int i = 0; i < 17; i++) { float t = 3.15f + i * .185f; son(l, s, t, SoundEvents.NOTE_BLOCK_HARP.value(), 4, note(new int[] {-12, -5, 0, -9, -2, 3, -5, 0, 7}[i % 9])); son(l, s, t, SoundEvents.WOOL_PLACE, 2, 1.3f); }
		plusieurs(l, s, SceneReves.Forge.TS, 4, .8f, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundEvents.BELL_BLOCK, SoundEvents.CROSSBOW_LOADING_END.value()); for (float t : SceneReves.Forge.TH) son(l, s, t + .25f, SoundEvents.AMETHYST_BLOCK_CHIME, 4, .9f); son(l, s, SceneReves.Forge.TE, SoundEvents.TRIDENT_RETURN, 3, 1.3f); son(l, s, SceneReves.Forge.TE, SoundEvents.NOTE_BLOCK_BELL.value(), 4, 1);
	}

	// ------------------------------------------------------------ la balise, le temps qu'il fait
	/** coeur : le bas de la tour, déjà consacrée. */
	public static void balise(ServerLevel l, BlockPos coeur, Player p, ItemStack pile) {
		if (!p.getAbilities().instabuild) pile.shrink(1); lancer(l, Scene.BALISE, coeur, p, SceneBalise.ZT, 1); Vec3 b = Vec3.atBottomCenterOf(coeur), s = b.add(0, 5, 0);
		son(l, b, .3f, SoundEvents.TRIDENT_THROW.value(), 1.5f, .8f); son(l, b, SceneBalise.TP, SoundEvents.SMITHING_TABLE_USE, 3, .7f); for (int i = 0; i < 6; i++) son(l, s, SceneBalise.TP + .1f + i * .13f, SoundEvents.NOTE_BLOCK_BELL.value(), 2.5f, note(-12 + i * 4)); plusieurs(l, s, SceneBalise.TA, 4, .8f, SoundEvents.BEACON_ACTIVATE, SoundEvents.BELL_BLOCK);
		int i = 0; for (float t : SceneBalise.TW) { son(l, s, t, SoundEvents.ENDER_DRAGON_FLAP, 4, .7f + i * .1f); son(l, s, t + .15f, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 4, .6f + i * .1f); son(l, s, t + .35f, SoundEvents.GLASS_PLACE, 4, .7f + i++ * .15f); }
		son(l, s, SceneBalise.TR1, SoundEvents.ENCHANTMENT_TABLE_USE, 3, .7f); son(l, s, SceneBalise.TO, SoundEvents.LIGHTNING_BOLT_THUNDER, 4, .5f); son(l, s, SceneBalise.TO + .3f, SoundEvents.RAID_HORN.value(), 12, .8f); for (float t : SceneBalise.TL) { son(l, s, t, SoundEvents.LIGHTNING_BOLT_IMPACT, 5, .7f); son(l, s, t, SoundEvents.TRIDENT_THUNDER.value(), 4, 1.1f); son(l, s, t, SoundEvents.GENERIC_EXPLODE.value(), 2, .8f); }
		plusieurs(l, s, SceneBalise.TD, 5, .6f, SoundEvents.BELL_BLOCK, SoundEvents.GENERIC_EXPLODE.value(), SoundEvents.TOTEM_USE); son(l, s, SceneBalise.TF, SoundEvents.ENDER_DRAGON_FLAP, 3, .6f); son(l, s, SceneBalise.TF + .55f, SoundEvents.ANVIL_PLACE, 3, .7f); son(l, s, SceneBalise.TF + .55f, SoundEvents.PLAYER_LEVELUP, 1.5f, .8f);
		Spectacle.plusTard(l, 185, () -> p.displayClientMessage(Component.translatable("airain.sacre.balise"), true));
	}
	/** La station météo au quotidien : deux secondes, sans bloquer personne. etat : 0 beau, 1 pluie, 2 orage. */
	static void ciel(ServerLevel l, BlockPos b, Player p, boolean echo, int etat) {
		Vec3 c = Vec3.atBottomCenterOf(b), s = c.add(0, 3, 0); envoyer(l, Scene.CIEL, p, c, 128, 0, echo ? 1 : 0, etat); son(l, s, 0, echo ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.GRINDSTONE_USE, 1, .7f);
		son(l, s, SceneCiel.TC, SoundEvents.BEACON_ACTIVATE, 1, etat == 0 ? 1.4f : .7f); son(l, s, SceneCiel.TC, echo ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.ANVIL_PLACE, 1, .7f); if (etat == 2) son(l, s, SceneCiel.TC, SoundEvents.LIGHTNING_BOLT_IMPACT, 1.5f, .8f);
	}
}

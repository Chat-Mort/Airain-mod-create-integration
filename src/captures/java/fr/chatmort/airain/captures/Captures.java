package fr.chatmort.airain.captures;

import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

import com.mojang.blaze3d.platform.NativeImage;

import fr.chatmort.airain.effets.scene.SceneClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/** Outil de vérification, jamais livré dans le jar : lance un vrai monde, déclenche le Jugement et photographie l'écran à des instants choisis. */
@EventBusSubscriber(modid = "airain", value = Dist.CLIENT)
public final class Captures {
	/** nom, heure, vue (0 = ami, 1 = soi), pouvoir (numéro de Scene), arme tenue */
	private record Plan(String nom, int heure, int vue, int pouvoir, String arme) {}
	/** Mode film (FILM=true) : l'Iai de l'Empire et celui de l'Écho, image par image, pour un montage côte à côte. */
	private static final boolean FILM = "true".equals(System.getenv("FILM"));
	/** vue 2 : la caméra de cinéma du jeu, telle que la voit celui qui déclenche la scène. */
	private static final List<Plan> TOUS = List.of(new Plan("film_fin", 18000, 2, 8, ""), new Plan("film_capitale", 18000, 2, 36, ""), new Plan("film_iai", 18000, 2, 5, "imperial_katana"), new Plan("film_poste", 18000, 2, 39, ""),
		new Plan("film_compte", 18000, 2, 11, "imperial_katana"), new Plan("film_guerre", 18000, 2, 19, "imperial_katana"), new Plan("film_reveil", 6000, 2, 14, "imperial_katana"), new Plan("film_fracas", 6000, 2, 1, "imperial_greatsword"),
		new Plan("reveil_ami", 18000, 0, 14, "imperial_katana"),
		new Plan("canon_ami", 18000, 0, 15, "imperial_katana"),
		new Plan("tesla_ami", 18000, 0, 16, "imperial_katana"),
		new Plan("capitaine_ami", 18000, 0, 17, "imperial_katana"),
		new Plan("echo_ami", 18000, 0, 18, "imperial_katana"),
		new Plan("reveil_toi", 6000, 1, 14, "imperial_katana"),
		new Plan("canon_toi", 6000, 1, 15, "imperial_katana"),
		new Plan("tesla_toi", 6000, 1, 16, "imperial_katana"),
		new Plan("reveil_mur", 6000, 0, 14, "imperial_katana"),
		new Plan("canon_court", 6000, 0, 15, "imperial_katana"),
		new Plan("capitaine_toi", 6000, 1, 17, "imperial_katana"),
		new Plan("echo_toi", 6000, 1, 18, "imperial_katana"),
		new Plan("guerre_ami", 18000, 0, 19, "imperial_katana"),
		new Plan("rappel_ami", 18000, 0, 20, "imperial_katana"),
		new Plan("forge_ami", 18000, 0, 22, "imperial_katana"),
		new Plan("prosperite_ami", 18000, 0, 23, "imperial_katana"),
		new Plan("ames_ami", 18000, 0, 24, "imperial_katana"),
		new Plan("croissance_ami", 18000, 0, 25, "imperial_katana"),
		new Plan("resonance_ami", 18000, 0, 26, "imperial_katana"),
		new Plan("rappel_toi", 18000, 1, 20, "imperial_katana"),
		new Plan("croissance_toi", 6000, 1, 25, "imperial_katana"),
		new Plan("guerre_toi", 18000, 1, 19, "imperial_katana"),
		new Plan("forge_toi", 6000, 1, 22, "imperial_katana"),
		new Plan("prosperite_toi", 18000, 1, 23, "imperial_katana"),
		new Plan("ames_toi", 18000, 1, 24, "imperial_katana"),
		new Plan("guerre_salle", 6000, 0, 19, "imperial_katana"),
		new Plan("resonance_toi", 18000, 1, 26, "imperial_katana"),
		new Plan("prosperite_jour", 6000, 0, 23, "imperial_katana"),
		new Plan("appel_ami", 18000, 0, 27, "imperial_scepter"),
		new Plan("charge_ami", 18000, 0, 28, "imperial_scepter"),
		new Plan("onde_ami", 18000, 0, 29, "arcane_scepter"),
		new Plan("sort_ami", 6000, 0, 30, "arcane_scepter"),
		new Plan("charge_toi", 18000, 1, 28, "imperial_scepter"),
		new Plan("onde_toi", 6000, 1, 29, "arcane_scepter"),
		new Plan("sort_toi", 18000, 1, 30, "arcane_scepter"),
		new Plan("appel_toi", 18000, 1, 27, "imperial_scepter"),
		new Plan("ecoute_toi", 6000, 1, 31, "arcane_scepter"),
		new Plan("ecoute_ami", 18000, 0, 31, "arcane_scepter"),
		new Plan("appel_regle", 18000, 0, 27, "imperial_scepter"),
		new Plan("charge_regle", 18000, 0, 28, "imperial_scepter"),
		new Plan("onde_regle", 18000, 0, 29, "arcane_scepter"),
		new Plan("eveil_ami", 18000, 0, 32, ""), new Plan("fausse_ami", 18000, 0, 33, ""), new Plan("libere_ami", 18000, 0, 34, ""), new Plan("eveil_toi", 6000, 1, 32, ""),
		new Plan("libere_toi", 18000, 1, 34, ""), new Plan("fausse_toi", 18000, 1, 33, ""),
		new Plan("empire_ami", 18000, 0, 36, ""), new Plan("cite_ami", 18000, 0, 37, ""), new Plan("consacre_ami", 6000, 0, 38, ""), new Plan("empire_toi", 6000, 1, 36, ""), new Plan("cite_toi", 6000, 1, 37, ""), new Plan("consacre_toi", 18000, 1, 38, ""),
		new Plan("poste_ami", 18000, 0, 39, ""), new Plan("relais_ami", 18000, 0, 40, ""), new Plan("poste_toi", 18000, 1, 39, ""), new Plan("relais_toi", 18000, 1, 40, ""),
		new Plan("vol_airain_ami", 18000, 0, 41, ""), new Plan("vol_airain_toi", 6000, 1, 41, ""), new Plan("vol_lune_ami", 18000, 0, 42, ""), new Plan("vol_lune_toi", 18000, 1, 42, ""),
		new Plan("vol_airain_court_ami", 6000, 0, 41, ""), new Plan("vol_airain_court_toi", 18000, 1, 41, ""), new Plan("vol_lune_court_ami", 6000, 0, 42, ""), new Plan("vol_lune_court_toi", 6000, 1, 42, ""),
		new Plan("livraison_ami", 18000, 0, 47, ""), new Plan("sonar_ami", 18000, 0, 48, ""), new Plan("table_ami", 18000, 0, 49, "imperial_katana"), new Plan("coulee_ami", 18000, 0, 50, ""),
		new Plan("livraison_toi", 6000, 1, 47, ""), new Plan("sonar_toi", 6000, 1, 48, ""), new Plan("table_toi", 18000, 1, 49, "imperial_katana"), new Plan("coulee_toi", 6000, 1, 50, ""),
		new Plan("table_court_ami", 18000, 0, 49, "imperial_katana"), new Plan("coulee_court_ami", 6000, 0, 50, ""),
		new Plan("film_balise", 18000, 2, 51, ""), new Plan("film_verins", 18000, 2, 52, ""), new Plan("film_coeur", 18000, 2, 53, ""), new Plan("film_regulateur", 18000, 2, 54, ""), new Plan("film_enclume", 18000, 2, 55, ""),
		new Plan("film_fleur", 18000, 2, 56, ""), new Plan("film_meduse", 18000, 2, 57, ""), new Plan("film_mains", 18000, 2, 58, ""), new Plan("film_aiguille", 18000, 2, 59, ""), new Plan("ciel_empire", 18000, 0, 60, ""), new Plan("ciel_echo", 18000, 0, 60, ""), new Plan("vitrine", 6000, 0, 60, ""),
		new Plan("film_battement", 18000, 2, 61, ""), new Plan("largage_soi", 18000, 1, 62, ""), new Plan("patrouille_soi", 18000, 1, 63, ""), new Plan("film_gravure", 6000, 2, 64, ""), new Plan("largage_ami", 6000, 0, 62, ""), new Plan("gravure_haute", 18000, 2, 64, ""), new Plan("gravure_court", 6000, 0, 64, ""), new Plan("porte_soi", 6000, 1, 65, ""), new Plan("porte_ciel", 18000, 0, 65, ""), new Plan("reparation", 6000, 0, 66, ""), new Plan("vue_coeurs", 6000, 0, 67, ""), new Plan("vue_ecrans", 6000, 0, 68, ""));
	/** Le mouvement de caméra de l'aperçu : instant, distance, hauteur visée, inclinaison, angle, base, recul. */
	private static final float[][] FILM8 = {{0,7.5f,1.5f,.12f,.75f,.6f,1.5f},{1.5f,8,1.7f,.1f,.7f,.6f,1},{2.9f,24,3.2f,.36f,.45f,1,0},{4.3f,27,5.5f,.24f,.3f,1,0},{6.3f,24,8.6f,.02f,.05f,1.4f,0},{7.05f,23,9.2f,0,0,1.5f,0},{8.2f,48,10,.22f,.12f,1,0},{8.7f,46,10,.2f,.2f,1,0},{9.5f,11,3.2f,.16f,.55f,.8f,0},{10.6f,7.2f,2.4f,.1f,.72f,.9f,2.6f},{11.7f,7.4f,2.6f,.02f,.5f,1,2.6f},{12.4f,10.5f,4.2f,.05f,.6f,.9f,0},{13.2f,9.5f,2,.16f,.75f,.7f,.5f},{14.4f,10,1.5f,.1f,.85f,.6f,.5f}},
		FILM9 = {{0,7,2.2f,.08f,.8f,.8f,.7f},{1.3f,7.5f,2.6f,.08f,.7f,.8f,.7f},{3.2f,40,17,.02f,.4f,1.5f,0},{4.7f,50,28,-.02f,.2f,2,0},{5.25f,34,16,.02f,.35f,1.6f,0},{5.9f,10.5f,3,.16f,.6f,.8f,0},{7,6.6f,3,.03f,.42f,1.6f,0},{7.55f,6,3.05f,0,.38f,1.8f,0},{8.3f,22,8,.02f,.5f,1.2f,0},{9.3f,7.4f,2,.06f,1.15f,.9f,1.2f},{10.9f,5.8f,1.9f,.03f,1.3f,1.1f,1.1f},{12.4f,48,25,-.02f,.5f,2,0},{13.6f,52,28,-.02f,.4f,2,0},{14.9f,4.6f,2,.06f,1.95f,.9f,2.3f},{16.2f,10,4,-.03f,2.15f,1,2}};
	private static float s(float a, float b, float x) { return fr.chatmort.airain.effets.scene.SceneJugement.S(a, b, x); }
	/** Place la caméra comme dans l'aperçu (fin 8 ou 9), l'origine de la scène étant en (0, Y, 4) et le joueur du côté -z. */
	private static void viser(Plan p, float t) {
		var mc = Minecraft.getInstance();
		if (p.vue == 1) {
			float rx = p.pouvoir == 8 ? -.32f * (1 - s(.5f, 1.3f, t)) - .18f * s(1.7f, 2.4f, t) * (1 - s(4.2f, 4.9f, t)) + .95f * s(4.3f, 5.6f, t) * (1 - s(9.2f, 10, t)) + .3f * s(10, 10.6f, t) * (1 - s(11, 11.4f, t))
				: .28f * (1 - s(.3f, .6f, t)) + .95f * s(1.6f, 3.2f, t) * (1 - s(4.9f, 5.4f, t)) + .38f * s(4.9f, 5.4f, t) * (1 - s(7.7f, 8.2f, t)) + .8f * s(7.7f, 8.3f, t) * (1 - s(8.7f, 9.3f, t)) + 1.12f * s(11, 12.2f, t) * (1 - s(14, 14.8f, t)) + .35f * s(14, 14.8f, t);
			mc.player.setXRot(-rx * Mth.RAD_TO_DEG); mc.player.xRotO = mc.player.getXRot(); mc.player.setYRot(0); mc.player.yRotO = 0; return;
		}
		if (!(mc.getCameraEntity() instanceof ArmorStand a)) return;
		float[][] l = p.pouvoir == 8 ? FILM8 : FILM9; int i = 0; while (i < l.length - 1 && t >= l[i + 1][0]) i++;
		float[] b = l[i], c = l[Math.min(i + 1, l.length - 1)]; float k = b == c ? 0 : s(b[0], c[0], t); float[] v = new float[7]; for (int j = 1; j < 7; j++) v[j] = Mth.lerp(k, b[j], c[j]);
		double x = Math.sin(v[4]) * Math.cos(v[3]) * v[1], y = Math.max(.5, v[5] + Math.sin(v[3]) * v[1]), z = v[6] + Math.cos(v[4]) * Math.cos(v[3]) * v[1];
		double wx = -x, wz = 4.5 - z, dx = -wx, dz = 4.5 - v[6] - wz, dy = v[2] - y;
		float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90, pitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG);
		a.setPos(wx, Y + y - a.getEyeHeight(), wz); a.setYRot(yaw); a.yRotO = yaw; a.setYHeadRot(yaw); a.yHeadRotO = yaw; a.setYBodyRot(yaw); a.setXRot(pitch); a.xRotO = pitch; a.setOldPosAndRot();
	}
	/** Quatre machines se partagent les plans. */
	private static final int LOT = Integer.parseInt(System.getenv().getOrDefault("LOT", "-1"));
	private static final int[] CHOISIS = java.util.stream.IntStream.of(12, 11, 10, 2, 6).map(i -> TOUS.size() - i).toArray();
	private static final List<Plan> PLANS = java.util.stream.IntStream.range(0, CHOISIS.length).filter(i -> LOT < 0 || i % 4 == LOT).mapToObj(i -> TOUS.get(CHOISIS[i])).toList();
	/** Instants photographiés, par pouvoir. */
	private static final float[] VOL_I = {.2f, .5f, .85f, 1.15f, 1.5f, 2.05f, 2.45f, 3f, 3.7f, 4.5f, 4.75f, 5.2f, 5.7f, 6.3f, 7.3f, 7.9f, 8.4f, 9f, 10.2f, 10.5f, 10.8f, 11.2f, 11.8f, 12.6f};
	// ---- le vol : de vraies touches, une caméra qui suit le joueur
	private static boolean vole(Plan p) { return p.pouvoir == 41 || p.pouvoir == 42; }
	private static int volDe = -1; private static boolean auSol; private static double[] camera;
	private static final float[][] SUIT = {{0, -3, 1.7f, -5}, {1.4f, 2.6f, 1.2f, -6}, {2.4f, 4, -.5f, -7}, {3.6f, -6, .2f, -7}, {4.4f, -5, 2, -8}, {5, -2.4f, 2.4f, -7.5f}, {6, 4, 2, -7}, {7.2f, -4, 1.5f, -7}, {7.6f, 5, 1.4f, 7}, {9.4f, 5.6f, 1.6f, 6}, {12.6f, 3.4f, 1.2f, 5.6f}};
	private static void piloter(Plan p) {
		var mc = Minecraft.getInstance(); var j = mc.player; if (volDe < 0) return; float t = (j.tickCount - volDe) / 20f; var o = mc.options;
		if (t < .06f) { j.getAbilities().flying = true; j.onUpdateAbilities(); auSol = false; System.out.println("[captures] vol : autorisé " + j.getAbilities().mayfly); }
		boolean fonce = t > 4.3f && t < 7.5f; o.keyJump.setDown(t < 1.3f); o.keyUp.setDown(fonce || t > 3 && t < 4.3f); o.keySprint.setDown(fonce); o.keyShift.setDown(t > 9 && !j.onGround());
		float cap = 40 * s(5.2f, 6.6f, t); j.setYRot(cap); j.setXRot(p.vue == 1 ? t < 9 ? 2 : 25 : 0);
		if (fonce && j.tickCount % 10 == 0) System.out.printf("[captures] vol %.2f : %.2f blocs par seconde, hauteur %.1f, réglage %.3f%n", t, Math.hypot(j.getX() - j.xo, j.getZ() - j.zo) * 20, j.getY() - Y, j.getAbilities().getFlyingSpeed());
		if (t > 9 && j.onGround() && !auSol) { auSol = true; System.out.printf("[captures] posé à %.2f, vole encore %s%n", t, j.getAbilities().flying); }
		if (p.vue == 0) {                                        // vu d'ailleurs, le jeu ignore les touches : on pousse le joueur à la même allure
			var d = net.minecraft.world.phys.Vec3.directionFromRotation(0, cap).scale(fonce ? Math.min(2.1, .5 + (t - 4.3) * 2.2) : t > 3 && t < 4.3 ? .45 : t >= 7.5 && t < 8.2 ? Math.max(0, 2.1 - (t - 7.5) * 4.5) : 0);
			j.setDeltaMovement(d.x, t < 1.3f ? .375 : t > 9 && !j.onGround() ? -.375 : 0, d.z); j.setSprinting(fonce); mc.getConnection().send(new net.minecraft.network.protocol.game.ServerboundMovePlayerPacket.PosRot(j.getX(), j.getY(), j.getZ(), j.getYRot(), j.getXRot(), j.onGround())); }
		if (p.vue == 1 || !(mc.getCameraEntity() instanceof ArmorStand a)) return;
		int i = 0; while (i < SUIT.length - 1 && t >= SUIT[i + 1][0]) i++; float[] b = SUIT[i], c = SUIT[Math.min(i + 1, SUIT.length - 1)]; float k = b == c ? 0 : s(b[0], c[0], t); double g = Mth.lerp(k, b[1], c[1]), h = Mth.lerp(k, b[2], c[2]), v = Mth.lerp(k, b[3], c[3]);
		var av = net.minecraft.world.phys.Vec3.directionFromRotation(0, cap); var ga = net.minecraft.world.phys.Vec3.directionFromRotation(0, cap - 90); double x = j.getX() + av.x * v + ga.x * g, y = Math.max(Y + .5, j.getY() + h), z = j.getZ() + av.z * v + ga.z * g, dx = j.getX() - x, dy = j.getY() + 1.3 - y, dz = j.getZ() - z;
		float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90, pitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG); a.setPos(x, y - a.getEyeHeight(), z); a.setYRot(yaw); a.setXRot(pitch); a.setYHeadRot(yaw); a.setOldPosAndRot(); a.yHeadRotO = yaw;
		if (camera != null && t > .1f) { a.xo = a.xOld = camera[0]; a.yo = a.yOld = camera[1]; a.zo = a.zOld = camera[2]; } camera = new double[] {a.getX(), a.getY(), a.getZ()};
	}
	private static final float[][] INSTANTS = {{},
		{.2f, .5f, .8f, 1f, 1.1f, 1.16f, 1.25f, 1.45f, 1.65f, 1.9f, 2.3f, 3f}, {.3f, .6f, .9f, 1.05f, 1.14f, 1.4f, 1.75f, 2f, 2.7f, 2.85f, 3.4f, 4.2f},
		{.2f, .5f, .8f, 1.05f, 1.3f, 1.5f, 1.63f, 1.75f, 1.9f, 2.15f, 2.4f, 2.8f}, {.2f, .5f, .8f, .95f, 1.04f, 1.12f, 1.25f, 1.45f, 1.8f, 2.3f, 2.8f, 3.4f},
		{.3f, .7f, .92f, 1f, 1.1f, 1.4f, 1.7f, 2f, 2.08f, 2.2f, 2.5f, 3.2f}, {.5f, .85f, 1.05f, 1.35f, 1.7f, 2.1f, 2.25f, 2.65f, 2.95f, 3.05f, 3.18f, 3.7f}, {.3f, .6f, .95f, 1.4f, 1.72f, 1.85f, 2.05f, 2.35f, 2.66f, 2.8f, 3.05f, 3.5f},
		{.02f, .3f, .55f, 1.1f, 2.6f, 3.7f, 5.2f, 6.6f, 7.15f, 7.6f, 8.6f, 10.2f, 10.95f, 11.7f, 12.9f, 14.2f, 16.6f, 17.2f}, {.02f, .4f, .8f, 2.6f, 3.6f, 4.7f, 5.7f, 7.3f, 7.75f, 8.8f, 10.2f, 10.95f, 11.9f, 13.3f, 14.3f, 15.2f, 18.9f, 19.5f}, {},
		{.6f, 1.2f, 1.8f, 2.6f, 3.15f, 4.4f, 5.2f, 6.1f, 7.1f, 7.7f, 8.05f, 8.2f, 8.5f, 9f, 10f}, {.9f, 1.4f, 1.7f, 2.1f, 2.5f, 2.75f, 3f, 3.4f, 3.8f, 4.2f, 4.8f, 5.4f, 6f, 7f, 8.5f}, {.6f, 1.5f, 2.2f, 2.8f, 3f, 3.4f, 4f, 4.4f, 5f, 6f, 6.8f, 7.6f, 8.2f, 9f, 10f},
		{0.45f, 0.9f, 1.2f, 1.8f, 2.4f, 3.0f, 3.55f, 3.9f, 4.3f, 4.75f, 5.6f, 6.3f, 7.0f, 7.27f, 7.45f, 7.9f, 8.9f},
		{0.2f, 0.5f, 0.75f, 0.92f, 0.97f, 1.05f, 1.2f, 1.4f, 1.62f, 1.68f, 1.8f, 2.0f, 2.4f, 2.8f, 3.4f, 4.5f},
		{0.2f, 0.5f, 0.8f, 0.97f, 1.05f, 1.18f, 1.3f, 1.45f, 1.6f, 1.8f, 2.1f, 2.8f, 3.6f, 4.3f, 4.7f, 5.2f},
		{0.5f, 1.0f, 1.5f, 2.0f, 2.6f, 3.0f, 3.6f, 4.1f, 4.7f, 5.08f, 5.5f, 5.9f, 6.3f, 6.8f, 7.1f, 7.7f, 8.4f, 9.2f},
		{0.4f, 1.0f, 1.6f, 2.2f, 2.9f, 3.1f, 3.55f, 4.0f, 4.6f, 5.4f, 6.0f, 6.5f, 7.0f, 7.4f, 7.8f, 8.25f, 8.7f, 9.6f},
		{0.4f, 1f, 1.5f, 2.3f, 2.72f, 3f, 3.6f, 4.3f, 4.8f, 5.6f, 6.17f, 6.5f, 7.5f, 8.9f},
		{0.3f, 0.85f, 1.2f, 1.7f, 2.15f, 2.55f, 2.7f, 2.95f, 3.45f, 3.8f, 4.1f, 4.2f, 4.7f, 5.2f, 6.4f, 7.6f},
		{},
		{1.5f, 2.72f, 3.05f, 3.5f, 3.9f, 4.3f, 4.42f, 4.8f, 5.17f, 5.82f, 6.2f, 6.62f, 7.2f, 8f, 9.3f},
		{1.5f, 2.6f, 2.75f, 3.1f, 3.5f, 4.2f, 5f, 5.7f, 6.02f, 6.3f, 6.9f, 7.7f, 8.1f, 8.6f, 9.5f},
		{0.6f, 1.4f, 2.1f, 2.83f, 3.2f, 3.9f, 4.6f, 5.4f, 6.4f, 7.4f, 8.05f, 8.6f, 9.4f},
		{1.4f, 2.4f, 2.83f, 3.3f, 3.75f, 4.2f, 4.8f, 5.4f, 5.85f, 6.4f, 7f, 7.6f, 8.6f, 9.8f},
		{1.4f, 2.83f, 3.1f, 3.6f, 4.1f, 4.6f, 5.1f, 5.8f, 6.5f, 6.7f, 7.3f, 7.75f, 8.2f, 9f},
		{.5f, .9f, 1.35f, 1.75f, 2.2f, 2.7f, 3f, 3.2f, 3.5f, 3.9f, 4.6f, 5.15f, 5.4f, 6.2f, 7f, 7.6f, 8.2f},
		{.6f, 1f, 1.4f, 1.8f, 2.15f, 2.45f, 2.6f, 2.85f, 3.2f, 3.6f, 3.97f, 4.15f, 4.4f, 4.8f, 5.4f, 6.5f, 8f, 15f},
		{.2f, .4f, .7f, .95f, 1.03f, 1.1f, 1.2f, 1.35f, 1.5f, 1.75f, 2.1f, 2.5f, 2.9f, 3.4f, 4f},
		{1.45f, 1.6f, 1.8f, 1.95f, 2.1f, 2.3f, 2.5f, 2.72f, 2.8f, 2.95f, 3.2f, 3.6f, 4.05f, 4.6f, 5.2f},
		{3.6f, 4.5f, 5.5f},
		{.4f, .7f, 1.3f, 2.2f, 3.2f, 4.4f, 5.4f, 6.6f, 7.4f, 8.1f, 8.6f, 8.85f, 9.1f, 9.8f, 10.3f, 10.9f, 11.5f, 13.3f},
		{.5f, 1.2f, 1.9f, 2.6f, 2.95f, 3.2f, 3.5f, 3.9f, 4.25f, 4.5f, 5.1f, 5.4f, 6f, 6.8f, 7.6f},
		{.3f, 1.1f, 2f, 2.3f, 2.5f, 3.2f, 4.5f, 5.9f, 7.2f, 8.4f, 9.2f, 10.2f, 11.2f, 12.1f, 12.9f, 13.9f, 15.7f, 16.8f}, {},
		{.6f, 1.25f, 1.9f, 2.4f, 3.3f, 4.5f, 5.3f, 6.2f, 7.3f, 8.5f, 9.5f, 9.95f, 11f, 11.6f, 12.4f, 13.1f, 13.8f, 15f},
		{.7f, 1.3f, 2.6f, 3.3f, 4.2f, 5.4f, 6.9f, 7.7f, 8.1f, 8.5f, 9f, 9.6f, 10.9f, 11.9f, 12.8f, 14.1f, 14.8f, 15.6f},
		{.3f, .9f, 1.6f, 1.8f, 2.4f, 3f, 3.6f, 4.2f, 4.5f, 5.2f, 6f, 6.7f, 7f, 7.3f, 7.6f, 8.4f, 9.2f},
		{.5f, 1.3f, 2.1f, 2.9f, 3.7f, 4.5f, 5f, 6f, 6.8f, 7.15f, 7.9f, 9f, 10.2f, 11.8f, 12.7f, 13.6f, 14.1f, 15.1f},
		{.5f, 1.1f, 2.3f, 3f, 4.3f, 5.3f, 6.1f, 7.4f, 8.9f, 9.75f, 10.4f, 11f, 11.9f, 12.9f, 13.6f, 14.6f, 15.5f, 16.5f},
		VOL_I, VOL_I, {}, {}, {}, {},
		{.6f, 1.2f, 1.9f, 2.3f, 2.7f, 3.1f, 3.5f, 3.75f, 4.1f, 4.6f, 4.95f, 5.1f, 5.3f, 6f, 6.8f, 8f},
		{.3f, .7f, 1.2f, 1.45f, 1.6f, 1.8f, 2.1f, 2.4f, 2.8f, 3.3f, 3.9f, 4.6f, 5.5f, 6.5f, 7.4f, 7.8f},
		{.5f, .9f, 1.5f, 2.1f, 2.7f, 3.13f, 3.25f, 3.6f, 3.97f, 4.3f, 4.8f, 4.97f, 5.2f, 5.7f, 6.3f, 6.9f, 7.2f, 8f},
		{.5f, 1.3f, 1.9f, 2.15f, 2.4f, 2.9f, 3.6f, 4.5f, 5.2f, 5.8f, 6.3f, 7f, 7.8f, 8.5f, 8.9f, 9.2f, 9.6f, 10.2f},
		{.6f, 1.5f, 2f, 2.5f, 3f, 3.7f, 4.5f, 5.2f, 5.6f, 6f, 6.5f, 6.95f, 7.2f, 7.7f, 8f, 8.6f, 9.2f, 9.8f}, {.7f, 1.05f, 1.7f, 2.3f, 2.8f, 3.3f, 3.7f, 4.5f, 5.2f, 5.7f, 6.3f, 6.8f, 7.4f, 8f, 8.4f, 8.8f, 9.3f, 10.2f},
		{.7f, 1.6f, 2.1f, 2.6f, 3.2f, 3.5f, 3.95f, 4.4f, 5f, 5.6f, 6.3f, 7f, 7.4f, 7.9f, 8.3f, 8.6f, 9f, 9.7f}, {.7f, 1.6f, 2.2f, 2.8f, 3.2f, 3.7f, 4.5f, 5.2f, 5.7f, 6.4f, 6.9f, 7.2f, 7.65f, 8.05f, 8.6f, 9f, 9.6f, 10.9f},
		{.7f, 1.3f, 1.8f, 2.4f, 3f, 3.4f, 3.5f, 4f, 4.45f, 4.9f, 5.4f, 6f, 6.5f, 7.1f, 7.6f, 8.1f, 8.6f, 9.1f}, {.7f, 1.6f, 2.1f, 2.6f, 3.2f, 3.9f, 4.3f, 4.55f, 5f, 5.5f, 6f, 6.6f, 7.1f, 7.6f, 8.1f, 8.5f, 9f, 10.1f},
		{.7f, 1.7f, 2.3f, 2.65f, 3f, 3.5f, 4.1f, 4.7f, 5.3f, 5.9f, 6.5f, 7f, 7.5f, 7.9f, 8.15f, 8.6f, 9f, 9.9f}, {.7f, 1.7f, 2.3f, 2.9f, 3.3f, 3.9f, 4.4f, 5f, 5.6f, 6.1f, 6.7f, 7.2f, 7.5f, 7.95f, 8.5f, 9.1f, 9.7f, 10.8f},
		{.7f, 1.4f, 1.9f, 2.5f, 3f, 3.5f, 4f, 4.5f, 5f, 5.6f, 6.2f, 6.5f, 6.9f, 7.3f, 7.7f, 8.1f, 8.6f, 9.1f}, {.2f, .5f, .8f, 1f, 1.3f, 1.7f, 2.1f},
		{.6f, 1.1f, 1.9f, 2.5f, 2.85f, 3f, 3.2f, 3.5f, 4.1f, 4.65f, 5.6f, 6.45f, 7.4f, 8.1f, 9f, 9.6f, 10.2f, 10.9f}, {1f, 2f, 2.6f, 3.2f, 3.5f, 3.7f, 4.05f, 4.5f, 5.1f, 5.4f, 6f, 6.5f, 7.4f, 8.8f}, {.5f, 1.2f, 1.55f, 1.9f, 2.6f, 3.2f, 4f, 5.2f},
		{.4f, .8f, 1.05f, 1.4f, 1.7f, 2.3f, 2.75f, 3.1f, 3.5f, 3.8f, 4.1f, 4.22f, 4.35f, 4.7f, 5.2f}, {.2f, .5f, .65f, .8f, .95f, 1.08f, 1.15f, 1.35f, 1.7f, 2.3f}, {.3f, .55f, .9f, 1.2f, 1.6f, 2.1f, 2.5f, 3f, 3.5f}, {1f, 1.6f, 2.5f, 3.3f, 4.5f, 5.3f, 7f, 8.5f, 10f}, {1.5f, 3.5f, 5.5f, 7.5f, 9.5f}};
	private static final float[] COURT = {.1f, .3f, .45f, .56f, .64f, .75f, .9f, 1.1f, 1.3f, 1.45f};
	/** Caméras de l'aperçu du Chœur (genres 32 à 34) ; le joueur est en (0.1, Y, 4.6) et regarde vers +z. */
	private static final float[][][] CHOEUR = {{{0f,-4.2f,1.7f,-1.6f,-0.6f,1.5f,1.4f,50f},{0.6f,-5f,1.5f,-2.2f,-0.4f,1.6f,2.2f,56f},{1.7f,-6.5f,2f,-5f,0f,3f,7f,62f},{3f,-8f,3f,-8f,0f,3.8f,8.5f,66f},{4.4f,-9.5f,8.4f,-5f,0f,3.6f,9.4f,66f},{5.6f,-10f,6.4f,-6f,0f,3.8f,9f,66f},{7.2f,-6.5f,3.4f,-3.8f,0f,4f,9f,62f},{8.6f,-3.8f,2.5f,-1.2f,0f,4.2f,9.6f,58f},{8.85f,-5.6f,1.7f,-4.4f,0f,3.6f,9f,68f},{10.3f,-6.4f,1.9f,-1.2f,-0.3f,2.9f,8f,66f},{10.85f,-7.4f,2.2f,-1f,-0.4f,2.6f,5f,68f},{12.2f,-7.6f,2.2f,-2f,-0.3f,2.6f,5.4f,66f},{13.6f,-7f,2.2f,-3.4f,-0.2f,2.7f,6f,62f}},
		{{0f,-6f,2.2f,-1f,0f,2.3f,7.4f,58f},{1f,-6.4f,2.4f,-2.6f,0f,3.4f,8f,62f},{2.6f,-6.8f,2.2f,-3.4f,0f,4.2f,8.4f,64f},{3.6f,-9.5f,5.4f,-3.6f,0f,2.8f,7f,66f},{4.4f,-6.4f,2.2f,-2.4f,0f,3.4f,8f,62f},{5.1f,-7.6f,1.9f,-2f,0f,2.8f,5.6f,68f},{7f,-6f,2.2f,-2.6f,0f,2.4f,6f,60f}},
		{{0f,-5.6f,2f,-1.5f,0f,2.4f,7f,58f},{1.8f,-4.4f,2f,2f,0f,2.6f,8.6f,54f},{2.65f,-7f,2.2f,0f,0f,3f,9f,64f},{4f,-10f,4.4f,-5f,0f,3.6f,9f,66f},{6.4f,-7.5f,3.4f,-5.2f,0f,3.9f,9f,64f},{9.1f,-6.5f,1.4f,-8.5f,0f,4.6f,9f,70f},{10.6f,-5.4f,1.1f,-7f,0f,8f,9f,74f},{11.8f,-2.6f,2.3f,-3.6f,0.5f,1.6f,1.2f,56f},{12.6f,-1.9f,2.5f,-3.2f,0.8f,1.5f,1.2f,56f},{14.8f,-1.2f,2.4f,-3.6f,0.9f,1.6f,1.4f,56f},{15.7f,-4.6f,1.3f,-5.4f,0f,5f,8f,68f},{17f,-4.8f,1.5f,-6f,0f,4f,8f,64f}},
		{}, // le sacre (genres 36 à 38)
		{{0f,-3f,1.9f,-2f,0f,1.1f,2.9f,52f},{1.3f,-3.3f,1.7f,-0.6f,0f,0.95f,4f,48f},{1.9f,-9f,4f,-9f,0f,6f,4.5f,60f},{2.35f,-20f,8f,-30f,0f,13f,5f,62f},{3.6f,-27f,25f,-33f,0f,7f,5f,62f},{4.65f,-16f,38f,-26f,0f,0f,5f,60f},{5.1f,-4f,4.4f,-13f,-5f,4f,12f,66f},{6.1f,1.2f,3.2f,-12f,2f,6f,14f,68f},{7.4f,-20f,20f,-30f,0f,5f,7f,64f},{8.2f,-44f,22f,-32f,-2f,3f,6f,58f},{8.75f,-30f,26f,-40f,0f,5f,10f,60f},{9.3f,-1f,19f,-22f,0f,9f,20f,60f},{9.9f,-0.6f,17f,-18f,0f,9.5f,24f,60f},{10.3f,0.9f,2.6f,-10f,0f,6f,6f,66f},{11.1f,1f,3f,-10f,0f,11f,5f,70f},{12.2f,-6f,20f,-13f,0f,15f,5f,66f},{12.8f,-9f,22f,-20f,0f,13.5f,5f,66f},{13.25f,-36f,34f,-46f,0f,4f,5f,62f},{14.3f,-30f,27f,-38f,0f,1f,5f,62f},{15.1f,-7f,4f,-7f,0f,1.2f,4f,58f},{16f,-5f,2.6f,-4.5f,0f,1.2f,3.6f,54f}},
		{{0f,-3f,1.9f,-2f,0f,1.1f,2.9f,52f},{1.3f,-3.6f,2.2f,-1.6f,0f,1.6f,4f,54f},{2.1f,-9f,5.5f,-10f,0f,0f,6f,62f},{3.1f,-15f,9f,-22f,0f,-6f,9f,66f},{4.3f,-20f,7f,-29f,0f,-5f,8f,66f},{5.2f,-15f,19f,-27f,0f,7f,14f,66f},{6.8f,-17f,25f,-33f,0f,4f,8f,68f},{7.6f,-20f,21f,-42f,0f,6f,8f,68f},{8.4f,-22f,18f,-46f,0f,12f,6f,68f},{9.4f,-26f,20f,-40f,0f,5f,8f,64f},{10f,-2f,20f,-25f,0f,9f,18f,62f},{10.9f,-0.4f,17f,-20f,0f,9.5f,24f,62f},{11.8f,-0.6f,13f,-15f,0f,13f,5f,68f},{12.6f,-1f,17f,-15f,0f,16.5f,5f,68f},{13.2f,-1.4f,22f,-21f,0f,13.5f,5f,68f},{13.9f,-32f,32f,-44f,0f,4f,5f,62f},{14.8f,-26f,22f,-34f,0f,4f,5f,62f},{15.5f,-7f,4f,-7f,0f,1.2f,4f,58f},{16.4f,-5f,2.6f,-4.5f,0f,1.2f,3.6f,54f}},
		{{0f,-4.2f,2f,-2.6f,0f,1.5f,3f,54f},{1.5f,-4.4f,1.6f,-1.8f,0f,2.5f,4f,58f},{2.4f,-6.6f,1.8f,-3.4f,0f,3.9f,5.5f,64f},{4.2f,-5f,2.6f,-6.4f,0f,4f,6f,64f},{5.2f,-3.4f,2.2f,-8.6f,0f,3.3f,4f,66f},{6.3f,2.6f,2.4f,-7.6f,0f,3.5f,5f,64f},{7.2f,1.8f,2f,-2.6f,0f,1.9f,4f,58f},{8.2f,2f,1.9f,-1.8f,0f,1.6f,4f,54f},{9.6f,1.6f,1.8f,-1.2f,0f,1.6f,4f,52f}},
		// l'avant-poste et le relais (39 et 40), dans le repère du joueur
		{{0,-3,1.9f,-2.2f,0.1f,1.9f,1.2f,54},{1.7f,-2.5f,1.5f,-1.4f,0,1.2f,2.6f,54},{2.5f,-1.7f,1.5f,0.6f,0,0.5f,9,60},{3.4f,-1.2f,1.3f,4.2f,0,1.5f,18,66},{3.55f,-1.5f,2.5f,-4.2f,0,8,24,72},{5.05f,-0.9f,2.1f,-5.4f,0,19,24,70},{5.15f,-13,34,8,0,30.5f,24,58},{6.5f,-9,36,10,0,32,24,58},{7.1f,-14,35,4,0,31,24,64},{7.9f,-44,44,-26,0,12,25,64},{9.6f,-52,40,18,0,9,24,64},{10.7f,-34,36,-32,0,10,22,62},{11.3f,-1.7f,2.5f,-3.8f,0,3.5f,12,64},{12.5f,-2.2f,1.5f,4.9f,0.2f,1.5f,8.2f,60},{13.7f,-2,1.6f,4.3f,0.1f,1.8f,8.2f,58},{14,-46,42,-34,0,6,24,66},{15.2f,-34,26,-22,0,7,23,60},{16.2f,-27,20,-15,0,6,23,58}},
		{{0,-2.6f,1.7f,-1.8f,0,1.3f,0.8f,52},{1.7f,-2.4f,1.5f,-2.8f,0,2.2f,3,58},{2.9f,-4,2.4f,-7.5f,0,8,16,66},{4.5f,-8,3,-13,0,12.5f,20,68},{5.5f,-5,3.4f,-11.5f,2,9.4f,12,68},{8,-9,6,-11,1.5f,10.6f,14,68},{9.6f,-14,9,-11,0,12.5f,18,66},{10.5f,-16,11,-6,0,16,20,62},{11.9f,-9,5,-10,-7,18,22,66},{13,-6,2.3f,-8.5f,-2,8.6f,3,70},{13.7f,-6,2.6f,-10,8,9,6,68},{14.7f,-5,3,-13,3,15,24,72},{15.4f,-4,3.4f,-13,-7,11,24,68},{16.1f,-3,3.2f,-10,-2,7,20,66},{17.4f,-2.4f,2.2f,-5,0,6,13,62}}};
	/** Avant-poste et relais : la vraie structure est posée à l'écart, et le joueur devant, à la distance de l'aperçu. */
	private static volatile net.minecraft.world.phys.Vec3 lieu; private static volatile float versOu;
	private static void batir(Plan p) {
		lieu = null; var srv = Minecraft.getInstance().getSingleplayerServer(); srv.execute(() -> { try {
			ServerPlayer sp = srv.getPlayerList().getPlayers().get(0); ServerLevel sl = sp.serverLevel(); boolean poste = p.pouvoir == 39; var ou = new net.minecraft.world.level.ChunkPos(poste ? 40 : 80, 40); sp.teleportTo(ou.getMiddleBlockX(), 0, ou.getMiddleBlockZ());
			var reg = sl.registryAccess().registryOrThrow(Registries.STRUCTURE); var st = reg.get(net.minecraft.resources.ResourceLocation.parse(poste ? "kubejs:avant_poste_tempere" : "kubejs:relais_brise")); var gen = sl.getChunkSource().getGenerator();
			var d = st.generate(sl.registryAccess(), gen, gen.getBiomeSource(), sl.getChunkSource().randomState(), sl.getStructureManager(), 7, ou, 0, sl, b -> true); var bb = d.getBoundingBox(); System.out.println("[captures] structure " + d.isValid() + " " + bb);
			net.minecraft.world.level.ChunkPos.rangeClosed(new net.minecraft.world.level.ChunkPos(bb.minX() >> 4, bb.minZ() >> 4), new net.minecraft.world.level.ChunkPos(bb.maxX() >> 4, bb.maxZ() >> 4)).forEach(c -> { var ch = sl.getChunk(c.x, c.z); d.placeInChunk(sl, sl.structureManager(), gen, sl.getRandom(), new net.minecraft.world.level.levelgen.structure.BoundingBox(c.getMinBlockX(), sl.getMinBuildHeight(), c.getMinBlockZ(), c.getMaxBlockX(), sl.getMaxBuildHeight(), c.getMaxBlockZ()), c); ch.addReferenceForStructure(st, ou.toLong()); });
			sl.getChunk(ou.x, ou.z).setStartForStructure(st, d);
			// des quatre côtés, le plus dégagé
			var c = d.getPieces().get(0).getBoundingBox().getCenter(); double best = -1; for (int q = 0; q < 4; q++) { var av = net.minecraft.world.phys.Vec3.directionFromRotation(0, q * 90); var o = new net.minecraft.world.phys.Vec3(c.getX() + .5, Y, c.getZ() + .5).subtract(av.scale(poste ? 24 : 20)); double n = 0; for (double z = -6; z < 14; z += .5) for (int y = 0; y < 4; y++) for (int x = -2; x < 3; x++) { var b = net.minecraft.core.BlockPos.containing(o.x + av.x * z + av.z * x, Y + y, o.z + av.z * z - av.x * x); if (sl.getBlockState(b).getCollisionShape(sl, b).isEmpty()) n += x == 0 ? 3 : 1; }
				if (n > best) { best = n; double y = Y - 2; while (y < Y + 6 && !(sl.getBlockState(net.minecraft.core.BlockPos.containing(o.x, y, o.z)).getCollisionShape(sl, net.minecraft.core.BlockPos.containing(o.x, y, o.z)).isEmpty() && sl.getBlockState(net.minecraft.core.BlockPos.containing(o.x, y + 1, o.z)).getCollisionShape(sl, net.minecraft.core.BlockPos.containing(o.x, y + 1, o.z)).isEmpty())) y++; lieu = new net.minecraft.world.phys.Vec3(o.x, y, o.z); versOu = q * 90; } }
			System.out.println("[captures] joueur en " + lieu + ", vers " + versOu + ", dégagé " + best);
			cmd("gamemode survival @a", "clear @a", "effect clear @a", "effect give @a minecraft:resistance 600 4 true", "gamerule airainPhareBrule " + (p.vue == 1), "airain fin aucun", "airain fin " + (poste ? "empire" : "echo"), "tp @a %s %s %s %s 0".formatted(lieu.x, lieu.y, lieu.z, versOu), poste ? "item replace entity @a weapon.mainhand with airain:imperial_charter" : "item replace entity @a weapon.mainhand with kubejs:diapason_echo", poste ? "item replace entity @a armor.head with airain:airain_crown" : "give @a kubejs:fragment_resonance 8");
			if (poste) for (int i = -1; i < 2; i += 2) { var q = placer(i * 6, 12); cmd("summon zombie %s %s %s {NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:[\"cible\"]}".formatted(q.x, q.y + 1, q.z)); }
		} catch (Exception e) { e.printStackTrace(); } });
	}
	/** Du repère de la scène (x à gauche, z devant) à celui du monde. */
	private static net.minecraft.world.phys.Vec3 placer(double x, double z) { var a = net.minecraft.world.phys.Vec3.directionFromRotation(0, versOu); var g = net.minecraft.world.phys.Vec3.directionFromRotation(0, versOu - 90); return lieu.add(a.scale(z)).add(g.scale(x)); }
	private static void constat() {
		var srv = Minecraft.getInstance().getSingleplayerServer(); srv.execute(() -> { var sl = srv.overworld(); var z = new net.minecraft.world.phys.AABB(lieu, lieu).inflate(70); int[] n = new int[4]; net.minecraft.core.BlockPos.betweenClosedStream(z.contract(0, 60, 0)).forEach(b -> { var e = sl.getBlockState(b); if (e.getBlock() instanceof net.minecraft.world.level.block.CopperBulbBlock) n[e.getValue(net.minecraft.world.level.block.CopperBulbBlock.LIT) ? 0 : 1]++; });
			System.out.println("[captures] constat : lampes allumées " + n[0] + ", éteintes " + n[1] + ", zombies " + sl.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, z, x -> x.getTags().contains("cible") && x.isAlive()).size() + ", gardiens " + sl.getEntitiesOfClass(fr.chatmort.airain.gardien.GardienEntity.class, z, x -> true).stream().map(x -> x.position() + " abri " + x.isNoAi()).toList()); });
	}
	/** Les petites retouches (genres 47 à 50) : caméras de l'aperçu, autour de l'origine de chaque scène ; puis la place du joueur et où il regarde. */
	private static final float[][][] PETITS = {{{0f,5.2f,2.2f,-5.8f,0f,1.1f,0f,52f},{1f,6.8f,2.6f,-6.8f,0f,0.8f,0f,58f},{2.2f,4.4f,1.3f,-8.8f,0f,1.1f,0f,66f},{3.6f,4.2f,1.1f,-6.4f,0f,2.4f,0f,64f},{4.2f,3.6f,1.4f,-5.7f,0f,2.5f,0f,56f},{5.1f,2.6f,1.2f,-4.8f,0f,0.9f,0f,52f},{6.6f,1.6f,1.7f,-5.1f,0f,0.7f,0f,50f},{8.6f,2.4f,1.9f,-5.2f,0f,0.7f,0f,50f}},
		{{0f,3.4f,1.6f,-3.6f,0f,0.7f,0.3f,50f},{1.4f,2.5f,2.3f,-4.2f,0f,0.5f,1f,54f},{1.9f,3.6f,5.5f,-8f,0f,0.6f,4.5f,66f},{2.9f,2.4f,8.2f,-9f,0f,0.4f,6f,64f},{3.9f,2.2f,5.4f,-5.4f,0f,0.2f,2f,58f},{5f,1.6f,4.2f,-3.6f,0f,0.1f,0.7f,54f},{6.8f,-1.8f,3.8f,-3.6f,0f,0.2f,0.7f,54f},{8.4f,-2.6f,2.4f,-3.6f,0f,0.8f,0.5f,52f}},
		{{0f,4.4f,2.6f,-5.2f,0f,1.1f,0f,52f},{1.2f,3.8f,3.2f,-5.5f,0f,1.7f,0f,58f},{2.9f,-1.2f,3.1f,-5.2f,0f,1.7f,0f,60f},{3.2f,-1.5f,2f,-3.8f,0f,1.4f,0f,54f},{4f,-2f,1.9f,-3.3f,0f,1.4f,0f,54f},{4.5f,-2.3f,1.7f,-3.8f,0f,1.8f,0f,62f},{5f,-2.4f,1.6f,-4.2f,0f,1.9f,0f,66f},{6.1f,-2.8f,2.1f,-4.5f,0f,1.7f,-1f,58f},{7.2f,-2f,1.8f,-0.2f,0f,1.3f,-2.6f,50f},{9.4f,-2.5f,1.9f,0.5f,0f,1.6f,-2.6f,56f}},
		{{0f,5.4f,2.6f,-7.5f,0f,1.5f,-0.5f,58f},{0.7f,3.9f,1.3f,-4.1f,0f,0.8f,-1.1f,58f},{2f,3f,1f,-2.9f,0f,0.7f,-0.6f,54f},{2.25f,5f,1.8f,-6.5f,0f,1.3f,-1.1f,64f},{3.2f,4.4f,4.6f,-7.1f,0f,0.9f,-1.7f,62f},{4.8f,2.4f,5f,-6.9f,0f,0.3f,-2.8f,56f},{6f,3.6f,1.9f,-7.5f,0f,0.9f,-2.9f,56f},{7.4f,4f,1.7f,-7.7f,0f,2f,-2.5f,60f},{8.4f,4.4f,1.7f,-6.1f,0f,1.6f,-1.7f,56f},{9.2f,3.2f,1.5f,-4.1f,0f,0.8f,-0.5f,52f},{10.6f,5f,2.4f,-6.5f,0f,1.5f,-0.5f,56f}}};
	private static final double[][] ICI = {{.5, 4.5, .5, .3, 0, 7}, {.5, .5, .5, .5, 0, 20}, {.5, 3.5, .5, .9, 0, 6}, {.5, 4, -2.8, -1, -51.8, 8}};
	private static boolean petit(Plan p) { return p.pouvoir >= 47 && p.pouvoir < 51; }
	/** La vitrine des blocs et des armures : œil (x, hauteur, z) puis point visé, une vue toutes les 2,5 secondes. */
	private static final double[][] VITRINE = {{21.2, 1.8, 1, 21.2, 1, 5}, {23.5, 1.9, 2.4, 21, 1, 5}, {31.2, 1.8, 1, 31.2, 1, 5}, {33.5, 1.9, 2.4, 31, 1, 5}, {42.5, 2.4, .2, 42.5, .9, 5}, {51, 2.4, 1.4, 51, .8, 5}, {59, 3, -1, 59, 1, 5}, {65.5, 3, 0, 65.5, 1, 5}, {79.5, 3, -3.5, 79.5, 2, 6}, {88.5, 3, -3.5, 88.5, 2, 6}, {100, 1.5, 2, 100, 1.5, 6}};
	private static final float[] VITRINE_T = new float[VITRINE.length];
	static { for (int i = 0; i < VITRINE_T.length; i++) VITRINE_T[i] = 2 + 2.5f * i; }
	private static void batirVitrine() {
		cmd("gamemode creative @a", "clear @a", "weather clear", "tp @a 60 -60 -12 0 0", "fill 15 -60 -5 110 -52 9 air");
		for (int i = 0; i < 2; i++) { String n = i == 0 ? "sacred" : "runic"; for (int j = 0; j < 2; j++) cmd("summon armor_stand %s -60 5.5 {NoGravity:1b,ShowArms:1b,NoBasePlate:1b,Rotation:[%sf,0f],ArmorItems:[{id:\"airain:%s_boots\",count:1},{id:\"airain:%s_leggings\",count:1},{id:\"airain:%s_chestplate\",count:1},{id:\"airain:%s\",count:1}]}".formatted(20 + i * 10 + j * 2.4, j == 0 ? 180 : 20, n, n, n, i == 0 ? "sacred_crown" : "runic_helmet")); }
		cmd("setblock 41 -60 5 airain:imperial_throne[facing=north]", "setblock 44 -60 5 airain:solium[facing=north]", "setblock 50 -60 5 airain:imperial_delivery_crate", "setblock 52 -60 5 airain:arcane_delivery_crate",
			"setblock 57 -60 5 airain:emperor_machine[facing=north,etat=1]", "setblock 61 -60 5 airain:emperor_machine[facing=north,etat=0]", "setblock 65 -60 5 airain:difference_engine[facing=north]", "setblock 68 -60 5 airain:resonant_archive[facing=north]");
		for (int c = 0; c < 2; c++) { String m = c == 0 ? "white_marble" : "black_marble", o = c == 0 ? "75" : "84"; int x = Integer.parseInt(o); String[] b = {m, m + "_bricks", "polished_" + m, "chiseled_" + m}; for (int i = 0; i < 4; i++) cmd("fill %d -60 6 %d -57 6 airain:%s".formatted(x + i * 2, x + i * 2 + 1, b[i])); cmd("fill %d -60 6 %d -57 6 airain:%s_pillar".formatted(x + 8, x + 8, m)); }
		cmd("fill 95 -60 7 105 -57 7 minecraft:spruce_planks"); String[] n = {"imperial_plan_washery", "imperial_plan_casting_hall", "imperial_plan_mint", "imperial_plan_refinery", "imperial_plan_marshalling_yard", "expansion_plans", "garrison_forge_plans", "infirmary_plans", "weather_station_plans"};
		for (int i = 0; i < 9; i++) cmd("summon item_frame %d -59 6 {Facing:2b,Invisible:1b,Item:{id:\"airain:%s\",count:1}}".formatted(96 + i, n[i]));
	}
	private static void batirPetit(Plan p) {
		lieu = null; var q = ICI[p.pouvoir - 47]; cmd("gamemode creative @a", "clear @a", "effect clear @a", "effect give @a minecraft:resistance 600 4 true", "airain fin aucun", "airain fin " + (p.pouvoir < 49 ? "echo" : "empire"), "fill 11 -60 8 12 -58 12 air", "fill -30 -61 -30 30 -61 30 minecraft:grass_block", "setblock 0 -60 4 air", "tp @a %s -60 %s %s %s".formatted(q[2], q[3], q[4], q[5]));
		if (p.pouvoir == 48) { cmd("fill 4 -60 8 9 -57 8 minecraft:stone_bricks", "fill -9 -60 5 -7 -58 5 minecraft:oak_planks"); double[] z = {3, 6, -5, 8, 6, 11, -3, -7, 10, 2, -8, 7}; for (int i = 0; i < z.length; i += 2) cmd("summon husk %s -60 %s {NoAI:1b,Silent:1b,Rotation:[160f,0f]}".formatted(z[i] + .5, z[i + 1] + .5)); cmd("summon cow -3 -60 5 {NoAI:1b,Silent:1b,Rotation:[70f,0f]}", "summon sheep 3 -60 -5 {NoAI:1b,Silent:1b}", "summon villager -9 -60 -2 {NoAI:1b,Silent:1b}"); }
		if (p.pouvoir == 49) { String b = "{Items:[" + java.util.stream.IntStream.range(0, 6).mapToObj(i -> "{Slot:%db,id:\"minecraft:enchanted_book\",count:1,components:{\"minecraft:stored_enchantments\":{levels:{\"minecraft:sharpness\":5,\"minecraft:unbreaking\":3}}}}".formatted(i)).collect(java.util.stream.Collectors.joining(",")) + "]}", e = ""; for (int i = 0; i < 6; i++) e += ",slot_" + i + "_occupied=true";
			cmd("setblock 0 -60 3 airain:imperial_enchanting_table"); for (int y = 0; y < 2; y++) { for (int x = -2; x < 3; x++) cmd("setblock %d %d 6 minecraft:chiseled_bookshelf[facing=north%s]%s".formatted(x, -60 + y, e, b)); for (int x = -3; x < 4; x += 6) for (int k = 3; k < 6; k++) cmd("setblock %d %d %d minecraft:chiseled_bookshelf[facing=%s%s]%s".formatted(x, -60 + y, k, x < 0 ? "east" : "west", e, b)); }
			cmd("item replace entity @a weapon.mainhand with airain:" + p.arme); }
		var srv = Minecraft.getInstance().getSingleplayerServer(); srv.execute(() -> { try { var sl = srv.overworld(); var sp = srv.getPlayerList().getPlayers().get(0);
			if (p.pouvoir == 47) { var b = new net.minecraft.core.BlockPos(0, Y, 6); var bl = fr.chatmort.airain.AirainMod.BORNE_ARCANIQUE.get(); var e = bl.defaultBlockState().setValue(fr.chatmort.airain.borne.BorneBlock.FACING, net.minecraft.core.Direction.NORTH); sl.setBlock(b, e, 3); bl.setPlacedBy(sl, b, e, sp, net.minecraft.world.item.ItemStack.EMPTY); System.out.println("[captures] archive : " + sl.getBlockState(b) + ", zone " + fr.chatmort.airain.borne.BorneBlock.zone(b, net.minecraft.core.Direction.NORTH)); }
			if (p.pouvoir == 50) { var t = new net.minecraft.core.BlockPos(0, Y, 4); var n = net.minecraft.core.Direction.NORTH; for (var c : fr.chatmort.airain.fonderie.HautFourneauBlockEntity.PLAN) { var b = fr.chatmort.airain.fonderie.HautFourneauBlockEntity.local(t, n, c.lx(), c.ly(), c.lz()); var g = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getTag(net.minecraft.tags.TagKey.create(Registries.BLOCK, net.minecraft.resources.ResourceLocation.parse("airain:airain_grates"))).get().get(0).value();
				sl.setBlock(b, switch (c.quoi()) { case TROU -> fr.chatmort.airain.fonderie.Fourneau.TROU.get().defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, n); case TUYERE -> fr.chatmort.airain.fonderie.Fourneau.TUYERE.get().defaultBlockState(); case GRILLE -> g.defaultBlockState(); case VIDE -> net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(); case GUEULARD -> fr.chatmort.airain.fonderie.Fourneau.GUEULARD.get().defaultBlockState(); default -> fr.chatmort.airain.fonderie.Fourneau.BRIQUES.get().defaultBlockState(); }, 3); } }
		} catch (Exception e) { e.printStackTrace(); } });
	}
	/** Le vrai compte à rebours de l'archive, la vraie écoute accroupie, le vrai écran de la table qu'on referme, la vraie fin de fusion. */
	private static void jouerPetit(Plan p, ServerPlayer sp, ServerLevel sl) throws Exception {
		if (p.pouvoir == 47) { var be = (fr.chatmort.airain.borne.BorneBlockEntity) sl.getBlockEntity(new net.minecraft.core.BlockPos(0, Y, 6)); be.lancer(List.of(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND, 3))); Field f = be.getClass().getDeclaredField("restant"); f.setAccessible(true); f.setInt(be, 104); }
		if (p.pouvoir == 48) { Field f = fr.chatmort.airain.gardien.Fin.class.getDeclaredField("RECHARGE"); f.setAccessible(true); ((java.util.Map<?, ?>) f.get(null)).clear(); }
		if (p.pouvoir == 48) Minecraft.getInstance().execute(() -> { var i = new net.minecraft.client.player.Input(); i.shiftKeyDown = true; Minecraft.getInstance().player.input = i; });
		if (p.pouvoir == 49) { var m = new fr.chatmort.airain.enchant.TableEmpireMenu(99, sp.getInventory(), net.minecraft.world.inventory.ContainerLevelAccess.create(sl, new net.minecraft.core.BlockPos(0, Y, 3))); m.table.setItem(0, sp.getMainHandItem().copy()); sp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY); m.broadcastChanges();
			System.out.println("[captures] répertoire " + m.lignes(sl).size() + ", enchanté " + m.clickMenuButton(sp, 1) + " " + m.clickMenuButton(sp, 17) + " " + m.lignes(sl) + " " + m.table.getItem(0).getEnchantments()); if (m.table.getItem(0).getEnchantments().isEmpty()) { m.table.setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.NETHERITE_SWORD)); System.out.println("[captures] épée : " + m.clickMenuButton(sp, 1) + " " + m.clickMenuButton(sp, 17)); } if (!p.nom.contains("court")) { Field f = m.getClass().getDeclaredField("hors"); f.setAccessible(true); f.setBoolean(m, true); } m.removed(sp); System.out.println("[captures] en main " + sp.getMainHandItem() + " " + sp.getMainHandItem().getEnchantments()); }
		if (p.pouvoir == 50) { var be = sl.getBlockEntity(new net.minecraft.core.BlockPos(0, Y, 4)); if (p.nom.contains("court")) { Field f = be.getClass().getDeclaredField("coulee"); f.setAccessible(true); f.setLong(be, sl.getGameTime() - 100); } Field a = be.getClass().getDeclaredField("ALLIAGE"); a.setAccessible(true); Method m = be.getClass().getDeclaredMethod("produire", a.getType()); m.setAccessible(true); m.invoke(be, a.get(null)); }
	}
	// ---- les derniers moments (genres 61 à 66), puis les Cœurs, les particules et les écrans (67 et 68)
	private static void batirDernier(Plan p) {
		lieu = null; cmd("gamemode " + (p.pouvoir == 67 || p.pouvoir == 64 ? "creative" : "survival") + " @a", "clear @a", "effect clear @a", "effect give @a minecraft:resistance 600 4 true", "airain fin aucun", "fill 11 -60 8 12 -58 12 air", "fill -30 -61 -30 30 -61 30 minecraft:grass_block", "setblock 0 -60 4 air", "tp @a 0.5 -60 0.5 0 0");
		if (p.pouvoir == 62) cmd("fill 7 -60 2 10 -57 4 minecraft:stone_bricks");
		if (p.pouvoir == 64) { boolean h = p.nom.contains("haute"); cmd("setblock 0 -60 4 airain:trophy_pedestal[half=lower,facing=north]", "setblock 0 -59 4 airain:trophy_pedestal[half=upper,facing=north]", "tp @a 0.5 -60 1.6 0 15", "item replace entity @a weapon.mainhand with minecraft:sunflower 16");
			Minecraft.getInstance().getSingleplayerServer().execute(() -> { var sl = Minecraft.getInstance().getSingleplayerServer().overworld(); var b = new net.minecraft.core.BlockPos(0, Y, 4); try { if (h) System.out.println("[captures] colonne haute " + fr.chatmort.airain.trophee.SocleBlock.changerHauteur(sl, b, true)); var s = (fr.chatmort.airain.trophee.SocleBlockEntity) sl.getBlockEntity(b); int[] v = s.apparence().valeurs(); System.out.println("[captures] apparence " + java.util.Arrays.toString(v)); v[v.length - 1] = 1; if (h) v[5] = 1;
				s.configurer(fr.chatmort.airain.trophee.SocleApparence.depuis(v), h ? "Le Veilleur" : "Wither de Liam"); s.exposer(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WITHER_SKELETON_SKULL)); } catch (Exception e) { e.printStackTrace(); } }); }
		if (p.pouvoir == 65) { boolean c = p.nom.contains("ciel"); String m = c ? "minecraft:light_blue_glazed_terracotta" : "minecraft:waxed_copper_block"; cmd("fill -3 -60 4 3 -56 4 minecraft:stone_bricks", "setblock 0 -60 4 minecraft:iron_door[half=lower,facing=south]", "setblock 0 -59 4 minecraft:iron_door[half=upper,facing=south]", "setblock 0 -58 4 " + m, "item replace entity @a weapon.mainhand with kubejs:schema_" + (c ? "ciel" : "cuivre"), "tp @a 0.5 -60 1.4 0 4"); }
		if (p.pouvoir == 66) cmd("tag @a add airain_gardien_repare", "summon airain:guardian 0.5 -60 4.5 {NoAI:1b,PersistenceRequired:1b,Tags:[\"heros\"],Rotation:[180f,0f]}", "tp @a 0.5 -60 1.4 0 0");
		if (p.pouvoir == 67) { String[] c = {"coeur_d_airain", "coeur_eteint", "coeur_brise"}; cmd("fill -4 -60 7 4 -57 7 minecraft:spruce_planks"); for (int i = 0; i < 3; i++) cmd("summon item_frame %d -59 6 {Facing:2b,Invisible:1b,Item:{id:\"kubejs:%s\",count:1}}".formatted(2 - i * 2, c[i]), "summon item %s -60 4 {Item:{id:\"kubejs:%s\",count:1},Age:-32768,PickupDelay:32767}".formatted(2.5 - i * 2, c[i]), "item replace entity @a hotbar.%d with kubejs:%s".formatted(i, c[i])); cmd("tp @a 0.5 -60 -1.5 0 8"); Minecraft.getInstance().getSingleplayerServer().execute(() -> { var j = Minecraft.getInstance().getSingleplayerServer().getPlayerList().getPlayers().get(0); var d = j.getPersistentData().getCompound("PlayerPersisted"); d.putBoolean("airain_coeur_battu", true); j.getPersistentData().put("PlayerPersisted", d); }); }
		if (p.pouvoir == 68) cmd("setblock 0 -60 4 airain:foundation_stone[half=lower,facing=north]", "setblock 0 -59 4 airain:foundation_stone[half=upper,facing=north]", "setblock 3 -60 4 airain:trophy_pedestal[half=lower,facing=north]", "setblock 3 -59 4 airain:trophy_pedestal[half=upper,facing=north]");
	}
	@SuppressWarnings("unchecked")
	private static void jouerDernier(Plan p, ServerPlayer sp, ServerLevel sl) {
		try { var main = net.minecraft.world.InteractionHand.MAIN_HAND; var ou = new net.minecraft.core.BlockPos(0, Y, 4); var coup = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(ou), net.minecraft.core.Direction.NORTH, ou, false);
			if (p.pouvoir == 61) cmd("give @a kubejs:coeur_d_airain");                       // le vrai déclencheur : l'avoir sur soi
			if (p.pouvoir == 62 || p.pouvoir == 63) { Class<?> c = Class.forName("fr.chatmort.airain.pack.Patrouilles"); Field f = c.getDeclaredField("BASE"); f.setAccessible(true); var l = (List<String>) f.get(null); l.clear(); l.addAll(List.of("minecraft:spider", "minecraft:husk", "minecraft:spider")); f = c.getDeclaredField("PAT"); f.setAccessible(true); f.set(null, null); Method m = c.getDeclaredMethod("lancer", ServerPlayer.class, boolean.class); m.setAccessible(true); System.out.println("[captures] patrouille " + m.invoke(null, sp, p.pouvoir == 62)); }
			if (p.pouvoir == 64) { var s = (fr.chatmort.airain.trophee.SocleBlockEntity) sl.getBlockEntity(ou); if (p.nom.contains("court")) { Field f = fr.chatmort.airain.effets.DerniersMoments.class.getDeclaredField("GRAVE"); f.setAccessible(true); ((java.util.Map<Object, Boolean>) f.get(null)).put(sp.connection, true); } Method m = null; for (Method x : fr.chatmort.airain.trophee.Trophees.class.getDeclaredMethods()) if (x.getName().equals("payerGravure")) m = x; m.setAccessible(true); m.invoke(null, sl, s, sp, sp.getMainHandItem()); System.out.println("[captures] gravé " + s.trophee() + " « " + s.plaque() + " » " + s.apparence().avecPlaque()); }
			if (p.pouvoir == 65) { sp.addTag("airain_x"); var e = new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(sp, main, ou, coup); net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(e); System.out.println("[captures] porte : pris en charge " + e.isCanceled()); net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(sp, main, ou, coup)); fr.chatmort.airain.effets.Spectacle.plusTard(sl, 40, () -> System.out.println("[captures] porte : reste " + sl.getBlockState(ou))); }
			if (p.pouvoir == 66) { var g = sl.getEntitiesOfClass(fr.chatmort.airain.gardien.GardienEntity.class, new net.minecraft.world.phys.AABB(-5, Y - 1, -2, 6, Y + 5, 10)).get(0); Method m = Class.forName("fr.chatmort.airain.gardien.GardienScenes").getDeclaredMethod("reparation", g.getClass(), ServerLevel.class, net.minecraft.world.entity.player.Player.class); m.setAccessible(true); System.out.println("[captures] réparation : libre après " + m.invoke(null, g, sl, sp)); }
			if (p.pouvoir == 68) { var f = (fr.chatmort.airain.fondation.FondationBlockEntity) sl.getBlockEntity(ou); f.sacrer(true); System.out.println("[captures] capitale : arcanique " + f.arcanique() + ", rayon " + f.rayon()); }
		} catch (Exception e) { e.printStackTrace(); }
	}
	private static int ecran = -1;
	/** Une caméra fixe par scène : œil (x, hauteur, z), point visé, champ. */
	private static void viserDernier(Plan p, float t, net.minecraft.world.entity.Entity e) {
		var mc = Minecraft.getInstance();
		if (p.pouvoir == 68) { int k = Math.min(4, (int) (t / 2)); if (attente <= 0 && k != ecran) { ecran = k; System.out.println("[captures] interface HD " + fr.chatmort.airain.gui.InterfaceHD.actif()); var a = new net.minecraft.core.BlockPos(0, Y, 4); var b = new net.minecraft.core.BlockPos(3, Y, 4);
				if (k < 3) { var s = new fr.chatmort.airain.fondation.ConfigFondationScreen(a, "Nocturne", "Ce qui dort entend", fr.chatmort.airain.fondation.Apparence.depuis(new int[30])); if (k > 0) page(s, k); mc.setScreen(s); }
				else { var s = new fr.chatmort.airain.trophee.SocleScreen(b, fr.chatmort.airain.trophee.SocleApparence.depuis(new int[9]), "Le premier"); if (k == 4) page(s, 1); mc.setScreen(s); } } return; }
		if (p.pouvoir == 67 && t > 4) { var r = mc.level.random; if (t < 6) { mc.options.hideGui = false; mc.options.fov().set(70); mc.setCameraEntity(mc.player); mc.player.getInventory().selected = t < 5 ? 0 : 2; return; } if (!(mc.getCameraEntity() instanceof ArmorStand)) { var a = new ArmorStand(mc.level, 0, Y, 0); mc.setCameraEntity(a); e = a; mc.options.hideGui = true; }
			var q = new net.minecraft.core.particles.SimpleParticleType[] {fr.chatmort.airain.effets.Effets.SUIE.get(), fr.chatmort.airain.effets.Effets.COPEAU.get(), fr.chatmort.airain.effets.Effets.FLAMMECHE.get(), fr.chatmort.airain.effets.Effets.RUNE.get(), fr.chatmort.airain.effets.Effets.PHALENE.get(), fr.chatmort.airain.effets.Effets.ECLAT_LUNE.get()};
			if (mc.level.getGameTime() % 2 == 0) for (int i = 0; i < 6; i++) mc.level.addParticle(q[i], 3.4 - i * 1.16 + (r.nextDouble() - .5) * .5, Y + .6 + r.nextDouble() * .3, 5.4 + r.nextDouble() * .4, 0, .03, 0); }
		double[][] v = {{}, {-7, 2.6, -6, .5, 5, 9, 74}, {}, {1.9, 1.7, 2.1, .5, 1, 4.3, 50}, {-2.3, 2, -1.6, .5, 1.1, 4.4, 62}, {3, 1.8, 1.2, .5, 1.2, 4.4, 58}, {.5, 1.5, 1.2, .5, 1.2, 6, 62}}; double[] o = v[p.pouvoir - 61]; if (o.length == 0) return;
		double X = o[3] - o[0], H = o[4] - o[1], Z = o[5] - o[2]; float q = (float) (Mth.atan2(Z, X) * Mth.RAD_TO_DEG) - 90, h = (float) -(Mth.atan2(H, Math.sqrt(X * X + Z * Z)) * Mth.RAD_TO_DEG); mc.options.fov().set((int) o[6]); e.setPos(o[0], Y + o[1] - e.getEyeHeight(), o[2]); e.setYRot(q); e.setXRot(h); e.setYHeadRot(q); e.setOldPosAndRot(); if (e instanceof LivingEntity l) l.yHeadRotO = q;
	}
	private static void page(Object s, int k) { try { Field f = s.getClass().getDeclaredField("page"); f.setAccessible(true); f.setInt(s, k); } catch (Exception e) { throw new RuntimeException(e); } }
	private static void viserChoeur(Plan p, float t) {
		var mc = Minecraft.getInstance(); if (p.vue == 1) { mc.options.fov().set(70); return; } var e = mc.getCameraEntity(); if (p.pouvoir > 60) { viserDernier(p, t, e); return; } if (!(e instanceof ArmorStand)) return;
		if (p.nom.equals("vitrine")) { double[] o = VITRINE[Math.min(VITRINE.length - 1, (int) (t / 2.5f))]; double X = o[3] - o[0], Yy = o[4] - o[1], Z = o[5] - o[2]; float q = (float) (Mth.atan2(Z, X) * Mth.RAD_TO_DEG) - 90, h = (float) -(Mth.atan2(Yy, Math.sqrt(X * X + Z * Z)) * Mth.RAD_TO_DEG); mc.options.fov().set(50); e.setPos(o[0], Y + o[1] - e.getEyeHeight(), o[2]); e.setYRot(q); e.yRotO = q; e.setXRot(h); e.xRotO = h; e.setYHeadRot(q); ((LivingEntity) e).yHeadRotO = q; e.setOldPosAndRot(); return; }
		if (p.pouvoir >= 51) { e.setPos(-8.5, Y + 1, -7); double X = .5 + 8.5, Z = 4.5 + 7; float q = (float) (Mth.atan2(Z, X) * Mth.RAD_TO_DEG) - 90; e.setYRot(q); e.yRotO = q; e.setXRot(-18); e.xRotO = -18; e.setYHeadRot(q); ((LivingEntity) e).yHeadRotO = q; e.setOldPosAndRot(); return; }
		float[][] f = petit(p) ? PETITS[p.pouvoir - 47] : CHOEUR[p.pouvoir - 32]; int i = 0; while (i < f.length - 1 && t >= f[i + 1][0]) i++; float[] a = f[i], b = f[Math.min(i + 1, f.length - 1)]; float k = a == b ? 0 : s(a[0], b[0], t); double[] v = new double[8]; for (int j = 1; j < 8; j++) v[j] = Mth.lerp(k, a[j], b[j]);
		double dx = v[4] - v[1], dy = v[5] - v[2], dz = v[6] - v[3]; float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90, pitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG); mc.options.fov().set((int) v[7]);
		if (petit(p)) e.setPos(v[1] + ICI[p.pouvoir - 47][0], Y + v[2] - e.getEyeHeight(), v[3] + ICI[p.pouvoir - 47][1]);
		else if (p.pouvoir >= 39) { if (lieu == null) return; yaw += versOu; var q = placer(v[1], v[3]); e.setPos(q.x, q.y + v[2] - e.getEyeHeight(), q.z); }
		else e.setPos(v[1] + (p.pouvoir >= 36 ? .5 : .1), Y + v[2] - e.getEyeHeight(), v[3] + (p.pouvoir >= 38 ? .5 : p.pouvoir >= 36 ? 0 : 4.6)); e.setYRot(yaw); e.yRotO = yaw; e.setXRot(pitch); e.xRotO = pitch; e.setYHeadRot(yaw); ((LivingEntity) e).yHeadRotO = yaw; e.setOldPosAndRot();
	}
	/** La Chimère ne meurt qu'après ses trois changements de phase : on l'y place directement. */
	@SuppressWarnings("unchecked")
	private static void phase(net.minecraft.world.entity.Mob m, int n) {
		for (Field f : m.getClass().getDeclaredFields()) try { f.setAccessible(true); Object v = f.get(m); boolean donnee = v instanceof net.minecraft.network.syncher.EntityDataAccessor<?>; Object q = donnee ? m.getEntityData().get((net.minecraft.network.syncher.EntityDataAccessor<Object>) v) : v; System.out.println("[captures]   " + f.getName() + " = " + (v == null ? null : q));
			if (!donnee) continue; var a = (net.minecraft.network.syncher.EntityDataAccessor<Object>) v; if (q instanceof Integer && f.getName().equals("PHASE")) m.getEntityData().set(a, n); if (q instanceof Boolean && n == 3 && f.getName().matches(".*(WING|HORN|SPIKE).*")) m.getEntityData().set(a, true); } catch (Exception e) { System.out.println("[captures]   " + f.getName() + " : " + e); }
	}
	/** Le vrai clic du diapason ; puis de vrais coups sur la vraie bête. */
	private static void jouerChoeur(Plan p, ServerPlayer sp, ServerLevel sl) {
		if (p.nom.equals("vitrine")) return; if (p.pouvoir > 60) { jouerDernier(p, sp, sl); return; }
		if (p.pouvoir >= 51) { var ou = new net.minecraft.core.BlockPos(0, Y, p.pouvoir == 51 ? 5 : 4); boolean echo = p.pouvoir > 55 && p.pouvoir < 60 || p.nom.contains("echo"); var k = sp.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND);
			if (p.pouvoir != 51) ((fr.chatmort.airain.fondation.FondationBlockEntity) sl.getBlockEntity(ou)).sacrer(echo); if (p.pouvoir != 51) ((fr.chatmort.airain.fondation.FondationBlockEntity) sl.getBlockEntity(ou)).couleurs();
			if (p.pouvoir == 60) { fr.chatmort.airain.fondation.Ameliorations.meteo(sl, ou, (fr.chatmort.airain.fondation.FondationBlockEntity) sl.getBlockEntity(ou), sp); return; }
			if (p.pouvoir == 51) { for (String n : new String[] {"imperial_katana", "runic_sword", "sacred_greatsword", "arcane_twinblade"}) { var o = new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("airain:" + n))); var reg = sl.registryAccess().registryOrThrow(Registries.ENCHANTMENT); System.out.println("[captures] enchantable " + n + " : " + reg.holders().filter(h -> o.supportsEnchantment(h)).map(h -> h.key().location().getPath()).toList()); } }
			System.out.println("[captures] chantier : " + k + " " + sp.gameMode.useItemOn(sp, sl, k, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(ou), net.minecraft.core.Direction.NORTH, ou, false)) + ", reste " + sp.getMainHandItem()); return; }
		if (p.pouvoir >= 39) { if (p.pouvoir == 40) sp.setShiftKeyDown(true); System.out.println("[captures] suite : " + sp.getMainHandItem() + " " + sp.gameMode.useItem(sp, sl, sp.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND) + ", reste " + sp.getMainHandItem() + ", sac " + sp.getInventory().items.stream().filter(x -> !x.isEmpty()).toList()); return; }
		if (p.pouvoir >= 36) { var ou = new net.minecraft.core.BlockPos(0, Y, 4); var main = net.minecraft.world.InteractionHand.MAIN_HAND; var coup = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(ou), net.minecraft.core.Direction.NORTH, ou, false);
			if (p.pouvoir == 38) { var crane = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WITHER_SKELETON_SKULL); ((fr.chatmort.airain.trophee.SocleBlockEntity) sl.getBlockEntity(ou)).exposer(crane); }
			System.out.println("[captures] sacre : " + sp.getMainHandItem() + " " + sp.gameMode.useItemOn(sp, sl, sp.getMainHandItem(), main, coup) + ", reste " + sp.getMainHandItem()); return; }
		if (p.pouvoir == 32) { var ou = new net.minecraft.core.BlockPos(-2, Y, 6); System.out.println("[captures] diapason : " + sp.getMainHandItem() + " " + sp.gameMode.useItemOn(sp, sl, sp.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(ou), net.minecraft.core.Direction.UP, ou, false))); return; }
		var m = sl.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, sp.getBoundingBox().inflate(30), x -> x.getTags().contains("airain_choeur")).get(0); phase(m, p.pouvoir == 33 ? 1 : 3); m.setHealth(p.pouvoir == 33 ? m.getMaxHealth() / 2 + 2 : 1); m.invulnerableTime = 0;
		System.out.println("[captures] coup : " + m.hurt(sl.damageSources().playerAttack(sp), p.pouvoir == 33 ? 20 : 500) + ", vie " + m.getHealth() + "/" + m.getMaxHealth() + ", taille " + m.getBbWidth() + "x" + m.getBbHeight());
	}
	/** Caméras de l'aperçu de l'assaut : instant, place, point visé (la tour est en 0, 0). */
	private static final float[][] COMPTE = {{0,4.4f,2.4f,6.4f,0,2.6f,.8f},{.6f,6,2.2f,8,0,3.6f,0},{1.4f,24,9,36,0,8,-6},{2.2f,20,5,30,0,11.5f,0},{4.7f,-9,3,27,0,12.5f,0},{5.3f,-26,3.2f,18,8,8,-22},{7.2f,-22,3,24,4,10,-12},{7.8f,-10,2.6f,27,0,13,0},{8.4f,-13,4,33,0,11,0},{10,-30,15,52,0,7,0}},
		VICTOIRE = {{0,8,2.4f,19,-1,3,8},{1.7f,11,2,21,0,5.6f,0},{2.8f,8.5f,1.6f,18.5f,0,5.6f,0},{2.95f,12,3.5f,26,0,6,0},{3.8f,34,20,58,0,5,0},{4.6f,32,13,55,0,17,0},{5.5f,13,2.2f,28,0,14,0},{8,8,2,25,-.4f,12,0},{8.8f,3.4f,1.9f,14.4f,-1.1f,2.2f,9},{10.2f,9,4,24,0,5,0}};
	/** Où regarder pendant l'assaut : la caméra de l'aperçu, ou les yeux du joueur ; pour les foreuses, on se place devant la géante. */
	private static void viserSiege(Plan p, float t) {
		var mc = Minecraft.getInstance(); double[] v = new double[6];
		if (p.pouvoir == 12) {
			int[] d = donnees(); if (d == null || d.length == 0) return;
			float[] g = null; for (int x : d) { float[] q = fr.chatmort.airain.effets.scene.SceneSiege.lire(x); if (g == null || q[4] > 0) g = q; }
			double l = Math.hypot(g[0], g[2]), ux = g[0] / l, uz = g[2] / l, re = p.vue == 1 ? 13 : 15 + 10 * s(6, 8, t), co = p.vue == 1 ? 0 : 7;
			v = new double[] {g[0] - ux * re - uz * co, g[1] + (p.vue == 1 ? 1.62 : 2.6 + 6 * s(6, 8, t)), g[2] - uz * re + ux * co, g[0], g[1] + 3, g[2]};
		} else if (p.vue == 1) v = new double[] {-1.2, 1.62, 15, 0, p.pouvoir == 11 ? 6 + 9 * s(.8f, 1.6f, t) : 5 + 10 * s(4, 5, t), 0};
		else { float[][] f = p.pouvoir == 11 ? COMPTE : VICTOIRE; int i = 0; while (i < f.length - 1 && t >= f[i + 1][0]) i++; float[] a = f[i], b = f[Math.min(i + 1, f.length - 1)]; float k = a == b ? 0 : s(a[0], b[0], t); for (int j = 0; j < 6; j++) v[j] = Mth.lerp(k, a[j + 1], b[j + 1]); }
		net.minecraft.world.entity.Entity e = p.vue == 1 ? mc.player : mc.getCameraEntity(); if (e == null) return;
		double wx = v[0] + .5, wz = v[2] + 4.5, dx = v[3] - v[0], dy = v[4] - v[1], dz = v[5] - v[2];
		float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90, pitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG);
		e.setPos(wx, p.vue == 1 ? Y + Math.max(0, v[1] - 1.62) : Y + v[1] - e.getEyeHeight(), wz); e.setYRot(yaw); e.yRotO = yaw; e.setXRot(pitch); e.xRotO = pitch; e.setYHeadRot(yaw); if (e instanceof LivingEntity q) { q.yHeadRotO = yaw; q.setYBodyRot(yaw); } e.setOldPosAndRot();
	}
	/** Caméras de l'aperçu des gardiens : instant, place, point visé ; le gardien est en (0.5, Y, 4.5). */
	private static final float[][][] GARDIENS = {{{0f,2.6f,1.5f,4.6f,0f,1f,.4f,52f},{.75f,2.1f,1.6f,3.6f,0f,1f,.2f,52f},{1.35f,-4.2f,2.2f,-3.4f,0f,1.1f,-.8f,56f},{3.3f,-4.6f,1.7f,-2.2f,0f,1.1f,-.7f,54f},{3.6f,-3.4f,.9f,4.2f,0f,1.3f,0f,58f},{5.4f,-2.6f,.9f,4.4f,0f,1.7f,0f,52f},{6.2f,-1.2f,1.7f,4f,0f,2.1f,0f,44f},{7f,4.6f,1.2f,5f,.2f,1.5f,.4f,60f},{9.4f,5.2f,2.2f,6.6f,0f,1.4f,.8f,54f}},
		{{0f,3.6f,3f,3.6f,.3f,1.7f,-5f},{.85f,2.7f,2.6f,1.9f,.4f,2f,-6f},{1.0f,2.6f,2.5f,2.1f,.4f,2f,-5f},{1.3f,3f,2.3f,-5.5f,0f,1.8f,-11f},{1.62f,4.6f,1.7f,-11.2f,0f,1.3f,-18.4f},{2.7f,6f,3f,-11.4f,0f,1.2f,-18.8f},{2.71f,4.2f,2f,-3.4f,.3f,1.6f,0f},{5f,3.2f,2.2f,-3.9f,.2f,1.7f,0f}},
		{{0f,-1.6f,1.5f,6f,0f,1.8f,0f,56f},{.85f,-1f,1f,5.2f,0f,2.4f,0f,60f},{1.12f,2.5f,3.2f,10.5f,0f,3f,-.6f,66f},{2f,7.5f,6.4f,10.5f,0f,1.2f,-1f,62f},{3.6f,-3f,2.6f,10.5f,-1f,1.3f,0f,56f},{5.6f,-5.4f,2.8f,9.2f,0f,1.5f,0f,54f}},
		{{0f,-2.6f,2f,6f,.3f,1.7f,1.6f,52f},{1.1f,-2.4f,1.8f,6.2f,0f,3.6f,.6f,60f},{2.3f,-1.4f,1.3f,6.4f,0f,2.4f,0f,62f},{3f,2.6f,1.7f,4.4f,-.2f,1.6f,0f,54f},{4f,-2.6f,1.7f,4.4f,.2f,1.6f,0f,54f},{4.7f,-1.2f,1.2f,5.2f,0f,2.6f,0f,64f},{5.45f,-1.5f,1.6f,5.2f,0f,1.9f,0f,56f},{6.05f,-2.9f,2.6f,-5.4f,0f,2.2f,0f,62f},{6.9f,-2.9f,1.7f,-4.4f,0f,1.7f,0f,58f},{7.6f,-1.6f,.8f,6.2f,0f,2.1f,0f,60f},{11f,1.8f,1.6f,8.6f,0f,2f,0f,58f}},
		{{0f,2.8f,2.1f,7.2f,0f,1.5f,1.6f,54f},{1.4f,3.2f,1.4f,6.2f,0f,1.6f,0f,58f},{2.8f,4.6f,1.2f,6.6f,0f,2.6f,0f,64f},{4.5f,3.4f,1.2f,6.4f,0f,2.4f,0f,62f},{5.2f,3.6f,1.8f,5.4f,0f,2.9f,0f,62f},{6.8f,1.9f,2.4f,4.6f,0f,2.7f,0f,56f},{7.9f,.8f,2.3f,4.4f,0f,2.6f,0f,54f},{8.4f,2.2f,2.2f,8.4f,0f,1.6f,0f,64f},{11.4f,4.4f,3.2f,9.6f,0f,1.3f,-.6f,58f}}};
	private static void viserGardien(Plan p, float t) {
		var mc = Minecraft.getInstance(); double x, y, z; float yaw, pitch;
		if (p.vue == 1) {
			float[] v = switch (p.pouvoir) {
				case 14 -> new float[] {0, 2.9f, -.32f + .1f * s(.8f, 1.2f, t) + .32f * s(4.1f, 5.6f, t) - .2f * s(7.1f, 7.4f, t) * (1 - s(7.9f, 8.6f, t)), 0};
				case 15 -> new float[] {2.6f, .3f, .05f - .08f * s(.95f, 1.6f, t), .62f * (1 - s(.5f, 1.1f, t)) + .13f + .35f * s(2.9f, 3.6f, t)};
				case 16 -> new float[] {3.4f, 3.6f, .12f + .42f * s(.85f, 1.05f, t) * (1 - s(1.15f, 1.4f, t)) - .1f * s(1.3f, 1.7f, t), .75f + .35f * s(1.2f, 1.4f, t) * (1 - s(1.5f, 2.1f, t)) - .55f * s(1.45f, 1.75f, t) * (1 - s(3, 4, t))};
				case 17 -> new float[] {1, 4.2f, -.05f + .68f * s(.6f, 1.1f, t) * (1 - s(1.9f, 2.4f, t)) + .5f * s(4.4f, 4.75f, t) * (1 - s(4.95f, 5.15f, t)) + .35f * s(5.6f, 6, t) * (1 - s(6.4f, 7, t)) + .14f * s(7.2f, 7.6f, t), .22f};
				default -> new float[] {-.9f, 4.4f, -.02f + .2f * s(1.8f, 2.8f, t) * (1 - s(7.95f, 8.3f, t)) + .16f * s(5, 5.4f, t) * (1 - s(5.8f, 6.3f, t)), -.2f}; };
			x = v[0]; y = 1.62; z = v[1]; pitch = -v[2] * Mth.RAD_TO_DEG; yaw = 180 - v[3] * Mth.RAD_TO_DEG;
		} else { float[][] f = GARDIENS[p.pouvoir - 14]; int i = 0; while (i < f.length - 1 && t >= f[i + 1][0]) i++; float[] a = f[i], b = f[Math.min(i + 1, f.length - 1)]; float k = a == b ? 0 : s(a[0], b[0], t); double[] v = new double[7]; for (int j = 1; j < 7; j++) v[j] = Mth.lerp(k, a[j], b[j]);
			x = v[1]; y = v[2]; z = v[3]; double dx = v[4] - x, dy = v[5] - y, dz = v[6] - z; yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90; pitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG); }
		var e = p.vue == 1 ? mc.player : mc.getCameraEntity(); if (e == null) return;
		e.setPos(x + .5, Y + y - e.getEyeHeight(), z + 4.5); e.setYRot(yaw); e.yRotO = yaw; e.setXRot(pitch); e.xRotO = pitch; e.setYHeadRot(yaw); if (e instanceof LivingEntity q) q.yHeadRotO = yaw; e.setOldPosAndRot();
	}
	/** Déclenche la vraie scène : clic de clé pour le réveil, le code du serveur pour le reste. */
	private static void jouerGardien(Plan p, ServerPlayer sp, ServerLevel sl) throws Exception {
		var l = sl.getEntitiesOfClass(fr.chatmort.airain.gardien.GardienEntity.class, new net.minecraft.world.phys.AABB(-12, Y - 2, -8, 13, Y + 6, 17)); var g = l.stream().filter(x -> x.getTags().contains("heros")).findFirst().get(); l.remove(g);
		if (p.pouvoir == 14) { System.out.println("[captures] clé : " + sp.interactOn(g, net.minecraft.world.InteractionHand.MAIN_HAND)); return; }
		Class<?> c = Class.forName("fr.chatmort.airain.gardien.GardienScenes"), e = g.getClass(); Method m = null; for (Method x : c.getDeclaredMethods()) if (x.getName().equals(new String[] {"canon", "tesla", "capitaine", "echo"}[p.pouvoir - 15])) m = x; m.setAccessible(true);
		var cibles = sl.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new net.minecraft.world.phys.AABB(-12, Y - 2, -30, 13, Y + 6, 17), x -> x.getTags().contains("cible"));
		for (String n : new String[] {"rechargeCanon", "rechargeTesla"}) { Field f = e.getDeclaredField(n); f.setAccessible(true); f.setInt(g, 9999); }
		if (p.pouvoir < 17) { var mod = fr.chatmort.airain.gardien.Module.valueOf(p.pouvoir == 15 ? "CANON" : "TESLA"); Method q = e.getDeclaredMethod("poserModule", fr.chatmort.airain.gardien.Module.Emplacement.class, int.class); q.setAccessible(true); q.invoke(g, mod.emplacement, mod.ordinal() * 2 + 1); }   // monté au dernier moment, sinon il tire tout seul avant la photo
		if (p.pouvoir == 15) { cmd("gamerule airainTirsCourts " + p.nom.contains("court")); g.setTarget(cibles.get(0)); m.invoke(null, g, sl, cibles.get(0), 7f); }
		else if (p.pouvoir == 16) m.invoke(null, g, sl, cibles, 2, 1f);
		else { Method q = e.getDeclaredMethod("promouvoir", int.class); q.setAccessible(true); q.invoke(g, p.pouvoir - 16); Field f = e.getDeclaredField("sacre"); f.setAccessible(true); f.setInt(g, (int) m.invoke(null, g, sl, sp, l)); }
	}
	/** Caméras de l'aperçu du trône et du solium (genres 19 à 26) : instant, place, point visé ; le siège est en (0.5, Y, 4.5) et regarde vers +z. */
	private static final float[][][] TRONES = {{{0f,3.4f,1.5f,7.2f,0f,1.5f,0f},{0.9f,4.4f,1.1f,9.4f,0f,2.9f,0f},{2.4f,3.2f,1.2f,10.8f,0f,3.7f,1f},{2.9f,4.4f,1.8f,12.6f,0f,3.1f,0f},{4.3f,8.5f,4.2f,13.2f,0f,1.8f,0f},{5f,-5.8f,1.2f,8.8f,-1.2f,2.2f,0f},{5.9f,-2.2f,1f,11.6f,0f,3.7f,0f},{9.6f,2.8f,2.4f,14.6f,0f,3.1f,0f}},
		{{0f,4.6f,1.7f,5.2f,0f,1.2f,0f},{0.7f,3.6f,1.5f,4.4f,0f,1.3f,0f},{1f,3.2f,1.3f,8.4f,0f,2.8f,0f},{2.5f,-3f,1.3f,8.8f,0f,2.7f,0f},{2.75f,-3.4f,1f,9.4f,0f,3.2f,0f},{3.3f,-3.8f,1.2f,9.8f,0f,4.5f,0f}},
		{{3.3f,4.4f,1.2f,10.6f,0f,5.2f,1f},{4f,3.6f,1.1f,9.2f,0f,3.4f,1.4f},{4.35f,2.6f,1f,7.2f,0f,1.3f,1.8f},{5.6f,1.6f,1.1f,6.4f,0f,1.5f,1.6f},{8.6f,-4f,2.4f,9.6f,0f,1.6f,0.6f}},
		{{0f,-3.4f,1.5f,7.2f,0f,1.5f,0f},{0.9f,-4.4f,1.1f,9.6f,0f,2.9f,0f},{2.4f,-3.4f,1.2f,11.2f,0f,3.7f,1f},{3f,-6.2f,1.7f,10.8f,0f,2.6f,2.6f},{4.2f,-5.2f,1.6f,10.6f,0f,3f,3.4f},{5.2f,-4.4f,1.5f,9.6f,0f,2.4f,4f},{6.5f,-2.6f,1.6f,11.4f,0f,2.8f,3.6f},{7.4f,1f,2.6f,14.6f,0f,2f,1f},{10.4f,4.4f,3.4f,13.8f,0f,1.7f,0f}},
		{{0f,3.4f,1.5f,7.2f,0f,1.5f,0f},{0.9f,4.4f,1.1f,9.6f,0f,2.9f,0f},{2.4f,3.4f,1.2f,11.2f,0f,3.7f,1f},{3.2f,5f,1.4f,11.8f,0f,3.2f,3f},{4.2f,4.4f,1.7f,11f,0f,1.7f,3.6f},{5.8f,2.6f,2.8f,11f,0f,1.2f,4f},{6.3f,4.8f,2.2f,14.6f,0f,3f,2.4f},{7.8f,5.6f,3.6f,13.4f,0f,1.5f,1f},{10.4f,-3.4f,3.4f,13.4f,0f,1.5f,0.6f}},
		{{0f,3.2f,1.5f,6.6f,0f,1.5f,0f},{1.2f,4.8f,1.5f,9.4f,0f,2.4f,0f},{2.6f,3.8f,1.3f,12.6f,0f,4f,-0.6f},{3.3f,8.2f,2.6f,12.4f,0f,2.8f,2f},{5.4f,8.8f,3.2f,8.4f,0f,2.4f,2.6f},{7.6f,6.4f,2.6f,9f,0f,2.2f,1.4f},{8.2f,4.4f,2f,11.4f,0f,2.8f,0f},{10.4f,2.4f,2.8f,13f,0f,2.7f,0f}},
		{{0f,-3.2f,1.5f,6.6f,0f,1.5f,0f},{1.2f,-4.8f,1.5f,9.4f,0f,2.4f,0f},{2.6f,-3.8f,1.3f,12.6f,0f,4f,-0.6f},{3.6f,-5.6f,1.6f,10.6f,0f,2f,-1.4f},{4.7f,-6.6f,1.5f,12f,0f,3f,-1f},{5.8f,-4f,1.2f,15f,0f,5f,-1f},{7f,0f,1.4f,17.6f,0f,6f,-1f},{11f,6.4f,3.4f,17f,0f,5.2f,-1f}},
		{{0f,3.2f,1.5f,6.6f,0f,1.5f,0f},{1.2f,4.8f,1.5f,9.4f,0f,2.4f,0f},{2.6f,3.8f,1.3f,12.6f,0f,4f,-0.6f},{3.5f,8.4f,1.6f,13.8f,0f,2.6f,3.6f},{4.9f,4.6f,1.5f,15f,0f,3f,3.4f},{6.5f,-3f,1.8f,13.6f,0f,3.4f,3.8f},{7.6f,-5f,2f,13.4f,0f,3.4f,3.6f},{10.4f,-6.6f,4f,15f,0f,2.4f,2.4f}}};
	/** Caméras de l'aperçu des sceptres (genres 27 à 30) : instant, place, point visé, champ, 1 = changement de plan ; le joueur est en (0.5, Y, 4.5) et regarde vers +z. */
	private static final float[][][] SCEPTRES = {{{0f,2.6f,1.5f,5.2f,0f,1.4f,0f,54f},{0.9f,3.4f,0.9f,8.2f,0f,2.9f,-1f,60f},{1.9f,-3.4f,1.1f,10.4f,0f,3.8f,-1f,62f},{2.35f,-3.2f,2.5f,-1.5f,3f,1.7f,12f,66f},{2.98f,-3.9f,3f,-1.2f,1f,0.7f,8f,66f},{3.05f,8.6f,1.5f,9.6f,0f,1.5f,2.6f,58f,1f},{4.4f,4.2f,1.3f,12.4f,0f,1.7f,2.4f,58f},{5.1f,0f,2.1f,14.6f,0f,2.4f,1f,58f},{6.3f,-3.4f,2.4f,14.2f,0f,2.4f,1f,58f},{8.6f,-6.4f,3.2f,14.6f,0f,2f,1f,58f}},
		{{0f,3f,1.4f,6.6f,0f,1.6f,0f,54f},{1f,5.2f,1.1f,8.6f,0f,3f,-1.5f,60f},{1.15f,-0.5f,1.9f,5.2f,-2.5f,1.5f,0.4f,48f,1f},{2f,-1.2f,1.6f,4.6f,-2.6f,1.4f,0.5f,46f},{2.2f,1.6f,1.5f,8.4f,0f,3f,-2f,56f,1f},{2.5f,0.9f,1f,10.6f,0f,2.4f,-1f,58f},{2.88f,0.5f,0.8f,11.4f,0f,2.1f,-1f,60f},{2.9f,9.6f,2.6f,-1.6f,0f,1.1f,6f,62f,1f},{3.3f,9.4f,2.2f,1.6f,0f,1.2f,7f,64f},{3.9f,13f,1.8f,9.4f,0f,1.9f,13f,58f},{4.7f,12.4f,2.6f,20.5f,0f,3.2f,14f,62f},{5.5f,5.8f,2f,20.4f,0f,1.8f,12.6f,54f},{9f,-4.4f,2.6f,20.6f,0f,1.6f,12f,52f}},
		{{0f,3.4f,1.5f,3.8f,0f,1.5f,0.8f,54f},{0.4f,4.4f,1.2f,3.6f,0f,1.7f,1.6f,60f},{0.95f,5.8f,1.3f,1.6f,0f,1.7f,4f,64f},{1.1f,7.4f,1.7f,2.8f,0f,1.6f,7f,66f},{1.45f,8.4f,2.4f,7.4f,0f,2f,11f,66f},{2.1f,11f,2.8f,5.6f,0f,2.7f,11f,66f},{2.75f,6f,1.8f,3.6f,0f,1.5f,2.2f,58f},{4.4f,4f,1.7f,4f,0f,1.4f,0.6f,54f}},
		{{0f,2.6f,1.7f,2.9f,0.2f,1.4f,0f,50f},{1.35f,3.2f,1.4f,3.1f,0f,1.4f,0.4f,54f},{1.75f,4.4f,1.7f,-0.6f,0f,1.4f,3f,60f},{2.3f,4.9f,1.8f,1.2f,0f,1.4f,6f,60f},{2.75f,5.4f,1.9f,4f,0f,1.5f,9f,60f},{4.05f,5f,2.3f,3.9f,0f,1.6f,9f,58f},{4.75f,4.8f,1.9f,4.6f,0f,1.4f,2.2f,58f},{5.6f,3.8f,1.8f,3.6f,0f,1.4f,1f,56f}}};
	private static void viserSceptre(Plan p, float t) {
		var mc = Minecraft.getInstance(); if (p.vue == 1) { float h = p.pouvoir == 27 ? -.03f + .34f * s(.6f, 1.1f, t) * (1 - s(2, 2.4f, t)) : 0; mc.player.setXRot(-h * Mth.RAD_TO_DEG); mc.player.xRotO = mc.player.getXRot(); mc.options.fov().set(70); return; }
		var e = mc.getCameraEntity(); if (!(e instanceof ArmorStand)) return; float[][] f = SCEPTRES[Math.min(3, p.pouvoir - 27)]; if (p.pouvoir == 31) t = 1; int i = 0; while (i < f.length - 1 && t >= f[i + 1][0]) i++; float[] a = f[i], b = f[Math.min(i + 1, f.length - 1)]; float k = a == b || b.length > 8 ? 0 : s(a[0], b[0], t); double[] v = new double[8]; for (int j = 1; j < 8; j++) v[j] = Mth.lerp(k, a[j], b[j]);
		double x = v[1], y = v[2], z = v[3], dx = v[4] - x, dy = v[5] - y, dz = v[6] - z; float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90, pitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG); mc.options.fov().set((int) v[7]);
		e.setPos(x + .5, Y + y - e.getEyeHeight(), z + 4.5); e.setYRot(yaw); e.yRotO = yaw; e.setXRot(pitch); e.xRotO = pitch; e.setYHeadRot(yaw); ((LivingEntity) e).yHeadRotO = yaw; e.setOldPosAndRot();
	}
	/** Le vrai clic droit avec le sceptre (accroupi pour la charge) ; pour le sort, un vrai sort d'Ars Nouveau. */
	private static void jouerSceptre(Plan p, ServerPlayer sp, ServerLevel sl) {
		if (p.pouvoir == 31) return; var main = net.minecraft.world.InteractionHand.MAIN_HAND; var pile = sp.getMainHandItem(); sp.getCooldowns().removeCooldown(pile.getItem());
		for (var g : sl.getEntitiesOfClass(fr.chatmort.airain.gardien.GardienEntity.class, sp.getBoundingBox().inflate(80))) g.setNoAi(false);
		if (p.pouvoir == 30) { var sort = new com.hollingsworth.arsnouveau.api.spell.Spell(com.hollingsworth.arsnouveau.common.spell.method.MethodProjectile.INSTANCE, com.hollingsworth.arsnouveau.common.spell.effect.EffectLight.INSTANCE);
			System.out.println("[captures] sort : " + new com.hollingsworth.arsnouveau.api.spell.SpellResolver(com.hollingsworth.arsnouveau.api.spell.SpellContext.fromEntity(sort, sp, pile)).onCast(pile, sl)); return; }
		sp.setShiftKeyDown(p.pouvoir == 28); System.out.println("[captures] sceptre : " + pile.use(sl, sp, main).getResult() + ", recharge " + sp.getCooldowns().isOnCooldown(pile.getItem())); sp.setShiftKeyDown(false);
	}
	private static final int MORT = 60;
	private static void viserTrone(Plan p, float t) {
		if (p.vue == 1) return;                                                 // la scène mène elle-même la vue
		var e = Minecraft.getInstance().getCameraEntity(); if (!(e instanceof ArmorStand)) return;
		boolean la = p.pouvoir == 20 && scene(21) == null; float[][] f = TRONES[(p.pouvoir == 20 && !la ? 21 : p.pouvoir) - 19]; int i = 0; while (i < f.length - 1 && t >= f[i + 1][0]) i++; float[] a = f[i], b = f[Math.min(i + 1, f.length - 1)]; float k = a == b ? 0 : s(a[0], b[0], t); double[] v = new double[7]; for (int j = 1; j < 7; j++) v[j] = Mth.lerp(k, a[j], b[j]);
		double r = p.nom.contains("salle") ? .58 : 1, x = v[1] * r, y = v[2] * (r < 1 ? .9 : 1), z = v[3] * r, dx = v[4] * r - x, dy = v[5] * r - y, dz = v[6] * r - z; float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90, pitch = (float) -(Mth.atan2(dy, Math.sqrt(dx * dx + dz * dz)) * Mth.RAD_TO_DEG);
		e.setPos(x + .5 + (la ? MORT : 0), Y + y - e.getEyeHeight(), z + 4.5); e.setYRot(yaw); e.yRotO = yaw; e.setXRot(pitch); e.xRotO = pitch; e.setYHeadRot(yaw); ((LivingEntity) e).yHeadRotO = yaw; e.setOldPosAndRot();
	}
	private static final String[] EFFETS = {"guerre", "", "", "forge", "prosperite", "ames", "croissance", "resonance"};
	/** Le vrai siège, le vrai joueur assis dessus, la vraie commande ; pour le rappel, un vrai coup mortel. */
	private static void jouerTrone(Plan p, ServerPlayer sp, ServerLevel sl) throws Exception {
		var pos = new net.minecraft.core.BlockPos(0, Y, 4); Class<?> c = Class.forName("fr.chatmort.airain.pouvoir.Pouvoir"); Object pv = fr.chatmort.airain.pouvoir.Pouvoir.de(sl.getServer());
		Method po = null; for (Method m : c.getDeclaredMethods()) if (m.getName().equals("poser")) po = m; po.setAccessible(true); po.invoke(pv, sl, pos, p.pouvoir < 24);
		Field ef = c.getDeclaredField("effet"), de = c.getDeclaredField("debut"); ef.setAccessible(true); de.setAccessible(true); ef.set(pv, p.pouvoir == 20 ? "guerre" : ""); de.setLong(pv, sl.getServer().overworld().getGameTime());
		if (p.pouvoir == 20) { sp.getPersistentData().remove("airain_sauve"); sp.setGameMode(GameType.SURVIVAL); sp.setHealth(6); var h = sl.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, sp.getBoundingBox().inflate(6), x -> x.getTags().contains("cible")).get(0); sp.invulnerableTime = 0; System.out.println("[captures] coup mortel : " + sp.hurt(sl.damageSources().mobAttack(h), 1000) + ", vie " + sp.getHealth()); return; }
		var r = sl.getBlockState(pos).useWithoutItem(sl, sp, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false));
		Method m = Class.forName("fr.chatmort.airain.pouvoir.Siege").getDeclaredMethod("choisir", ServerPlayer.class, String.class); m.setAccessible(true); System.out.println("[captures] assis : " + r + ", choisi : " + m.invoke(null, sp, EFFETS[p.pouvoir - 19]));
	}
	private static int module(String n) { var m = fr.chatmort.airain.gardien.Module.valueOf(n); return (m.ordinal() * 2 + 1) << (m.emplacement.ordinal() * 8); }
	private static Object scene(int genre) {
		try { Field f = SceneClient.class.getDeclaredField("SCENES"); f.setAccessible(true); Object r = null;
			for (Object o : (List<?>) f.get(null)) { Field g = o.getClass().getDeclaredField("genre"); g.setAccessible(true); if (g.getInt(o) == genre) r = o; } return r;
		} catch (Exception e) { throw new RuntimeException(e); }
	}
	private static int[] donnees() { try { Object s = scene(12); if (s == null) return null; Field f = s.getClass().getDeclaredField("e"); f.setAccessible(true); return ((fr.chatmort.airain.effets.scene.SceneJugement.Etat) f.get(s)).donnees; } catch (Exception e) { throw new RuntimeException(e); } }
	private static float[] T = {};
	private static final int Y = -60;
	private static boolean lance;
	private static int accueil, accueilVus;
	private static int plan = -1, attente = 100, prise, images;
	private static long debut;

	private static void cmd(String... c) {
		var s = Minecraft.getInstance().getSingleplayerServer();
		s.execute(() -> { for (String x : c) s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), x); });
	}

	private static float instant() {
		if (plan >= 0 && plan < PLANS.size() && (PLANS.get(plan).nom.equals("vitrine") || PLANS.get(plan).pouvoir > 66)) return attente > 0 ? -1 : (System.nanoTime() - debut) / 1e9f;
		try {
			if (plan >= 0 && plan < PLANS.size() && vole(PLANS.get(plan))) { var j = Minecraft.getInstance().player; return volDe < 0 ? -1 : (j.tickCount - volDe + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)) / 20f; }
			Field f = SceneClient.class.getDeclaredField("SCENES"); f.setAccessible(true);
			List<?> l = (List<?>) f.get(null);
			if (l.isEmpty()) return -1;
			Object s = plan >= 0 && plan < PLANS.size() && PLANS.get(plan).pouvoir > 10 ? (PLANS.get(plan).pouvoir == 20 && scene(21) != null ? scene(21) : scene(PLANS.get(plan).pouvoir)) : l.get(l.size() - 1); if (s == null) return -1;
			Method m = s.getClass().getDeclaredMethod("t", float.class); m.setAccessible(true);
			return (float) m.invoke(s, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
		} catch (Exception e) { throw new RuntimeException(e); }
	}

	@SubscribeEvent
	static void tick(ClientTickEvent.Post ev) {
		var mc = Minecraft.getInstance();
		if (!lance) {
			if (!(mc.screen instanceof TitleScreen)) return;
			if (++accueil < 260) return;                  // l'écran d'accueil se photographie d'abord
			lance = true;
			System.out.println("[captures] création du monde");
			mc.createWorldOpenFlows().createFreshLevel("captures", new LevelSettings("captures", GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
				new WorldOptions(1, false, false), r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
			return;
		}
		if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) return;
		if (mc.screen != null && !(plan >= 0 && plan < PLANS.size() && PLANS.get(plan).pouvoir == 68)) mc.setScreen(null);
		mc.getToasts().clear(); mc.gui.getChat().clearMessages(false);
		if (plan >= 0 && plan < PLANS.size() && PLANS.get(plan).pouvoir > 7 && PLANS.get(plan).vue != 2) { if (vole(PLANS.get(plan))) piloter(PLANS.get(plan)); else if (PLANS.get(plan).pouvoir >= 32) viserChoeur(PLANS.get(plan), Math.max(0, instant())); else if (PLANS.get(plan).pouvoir >= 27) viserSceptre(PLANS.get(plan), Math.max(0, instant())); else if (PLANS.get(plan).pouvoir >= 19) viserTrone(PLANS.get(plan), Math.max(0, instant())); else if (PLANS.get(plan).pouvoir >= 14) viserGardien(PLANS.get(plan), Math.max(0, instant())); else if (PLANS.get(plan).pouvoir > 10) viserSiege(PLANS.get(plan), Math.max(0, instant())); else viser(PLANS.get(plan), Math.max(0, instant())); }
		if (attente == 25 && lieu != null && plan >= 0 && plan < PLANS.size() && PLANS.get(plan).pouvoir >= 39) cmd("tp @a %s %s %s %s 0".formatted(lieu.x, lieu.y, lieu.z, versOu));   // tout est chargé : on le remet bien à sa place
		if (--attente > 0) return;
		if (attente == 0) {
			if (plan >= 0) {
				Plan p = PLANS.get(plan);
				var srv = mc.getSingleplayerServer();
				cmd("tick rate " + (FILM ? 2 : p.pouvoir > 10 ? 6 : p.pouvoir > 7 ? 7 : 4)); T = p.nom.equals("gravure_court") ? new float[] {.15f, .32f, .5f, .7f, .84f, .95f, 1.2f, 1.6f, 1.9f} : petit(p) && p.nom.contains("court") ? COURT : p.nom.equals("vitrine") ? VITRINE_T : INSTANTS[p.pouvoir];
				if (FILM) { T = new float[110]; for (int i = 0; i < T.length; i++) T[i] = i / 24f + .02f; }
				srv.execute(() -> {
					try {
						ServerPlayer sp = srv.getPlayerList().getPlayers().get(0);
						ServerLevel sl = sp.serverLevel();
						Class<?> armes = Class.forName("fr.chatmort.airain.armure.Armes");
						var arme = sp.getMainHandItem().getItem();
						if (vole(p)) { mc.execute(() -> volDe = mc.player.tickCount); return; }
						if (petit(p)) jouerPetit(p, sp, sl); else if (p.pouvoir >= 32) jouerChoeur(p, sp, sl); else if (p.pouvoir >= 27) jouerSceptre(p, sp, sl); else if (p.pouvoir >= 19) jouerTrone(p, sp, sl); else if (p.pouvoir >= 14) jouerGardien(p, sp, sl);
						else if (p.pouvoir > 10) {
							Class<?> c = Class.forName("fr.chatmort.airain.pack.Assaut"); var b = new net.minecraft.core.BlockPos(0, Y, 4); String cle = "captures" + plan;
							Method d = c.getDeclaredMethod("demarrer", ServerLevel.class, net.minecraft.core.BlockPos.class, String.class, int.class); d.setAccessible(true); Object s = d.invoke(null, sl, b, cle, p.nom.contains("large") ? 128 : 48);
							fr.chatmort.airain.effets.Geste.BALISE.envoyer(sp);
							if (p.pouvoir == 12) { Field v = s.getClass().getDeclaredField("vague"), a = s.getClass().getDeclaredField("attente"); v.setAccessible(true); a.setAccessible(true); v.setInt(s, 4); a.setInt(s, 5); }
							if (p.pouvoir == 13) { Field h = s.getClass().getDeclaredField("chutes"); h.setAccessible(true); @SuppressWarnings("unchecked") var l = (List<net.minecraft.core.BlockPos>) h.get(s); for (int i = 0; i < 18; i++) l.add(b.offset((int) (Math.sin(i * 2.4) * (12 + i)), 0, (int) (Math.cos(i * 2.4) * (12 + i))));
								Method v = c.getDeclaredMethod("victoire", s.getClass()); v.setAccessible(true); fr.chatmort.airain.effets.Spectacle.plusTard(sl, 70, () -> { try { v.invoke(null, s); } catch (Exception e) { e.printStackTrace(); } }); }
						} else if (p.pouvoir == 8) {                                       // le vrai geste : l'étoile sur la machine
							var ou = new net.minecraft.core.BlockPos(0, Y, 4);
							System.out.println("[captures] étoile : " + sp.gameMode.useItemOn(sp, sl, sp.getMainHandItem(), net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(ou), net.minecraft.core.Direction.NORTH, ou, false)));
						} else if (p.pouvoir == 9) {
							Class<?> c = Class.forName("fr.chatmort.airain.choix.ChoixFinal"); Method m = c.getDeclaredMethod("choisir", ServerPlayer.class, String.class, int.class); m.setAccessible(true); System.out.println("[captures] choix : " + m.invoke(null, sp, "echo", 296));
							m = c.getDeclaredMethod("liberer", ServerLevel.class, net.minecraft.core.BlockPos.class, ServerPlayer.class); m.setAccessible(true); m.invoke(null, sl, new net.minecraft.core.BlockPos(0, Y, 4), sp);
						} else if (p.pouvoir == 4) {
							LivingEntity cible = sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(12), e -> e.getTags().contains("cible")).get(0);
							Method m = armes.getDeclaredMethod("onde", ServerLevel.class, ServerPlayer.class, LivingEntity.class, int.class); m.setAccessible(true);
							for (int i = 0; i < 4; i++) m.invoke(null, sl, sp, cible, 2);
						} else for (Method m : armes.getDeclaredMethods()) if (m.getName().equals(new String[] {"", "fracas", "fracas", "tourbillon", "", "iai", "iai", "tourbillon"}[p.pouvoir])) {
							m.setAccessible(true);
							sp.getCooldowns().removeCooldown(arme);
							if (m.getParameterCount() == 2) m.invoke(null, sp, arme); else m.invoke(null, sp, arme, 2);
						}
					} catch (Exception e) { e.printStackTrace(); }
				});
				prise = 0; images = 0; debut = System.nanoTime();
				System.out.println("[captures] plan " + p.nom);
			}
			return;
		}
		// plan terminé (ou monde tout juste ouvert) : on prépare le suivant
		if (plan >= 0 && prise < T.length && attente > -900) return;
		if (plan >= 0 && plan < PLANS.size() && PLANS.get(plan).pouvoir > 7) { var sp = mc.getSingleplayerServer().getPlayerList().getPlayers().get(0); System.out.println("[captures] tête : " + sp.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD) + ", sac : " + sp.getInventory().items.stream().filter(x -> !x.isEmpty()).map(x -> x.getCount() + " " + x.getHoverName().getString()).toList() + ", étiquettes : " + sp.getTags() + ", machine : " + sp.serverLevel().getBlockState(new net.minecraft.core.BlockPos(0, Y, 4))); }
		if (plan >= 0 && PLANS.get(Math.min(plan, PLANS.size() - 1)).pouvoir >= 39 && PLANS.get(Math.min(plan, PLANS.size() - 1)).pouvoir < 51 && lieu != null) constat();
		if (plan >= 0) System.out.printf("[captures] %d images, %.1f par seconde%n", images, images / ((System.nanoTime() - debut) / 1e9));
		if (plan >= PLANS.size() || ++plan >= PLANS.size()) { System.out.println("[captures] fini"); mc.stop(); return; }
		Plan p = PLANS.get(plan);
		cmd("tick rate 20", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "gamerule sendCommandFeedback false", "gamerule announceAdvancements false", "weather clear", "time set " + p.heure,
			"tag @e remove airain_choeur", "kill @e[type=!player]", "fill -14 -60 -14 14 -50 20 air", p.pouvoir == 5 || p.pouvoir == 6 ? "time query day" : "fill 11 -60 8 12 -58 12 minecraft:stone_bricks",
			p.pouvoir == 8 ? "tp @a 0.5 -60 1.6 0 0" : p.pouvoir == 9 ? "tp @a 0.5 -60 2 0 0" : "tp @a 0 -60 0 0 0", "item replace entity @a weapon.mainhand with " + (p.pouvoir == 8 ? "minecraft:nether_star" : p.pouvoir == 9 ? "minecraft:amethyst_shard" : "airain:" + p.arme));
		if (p.pouvoir > 7) {
			try { Field c = SceneClient.class.getDeclaredField("SCENES"); c.setAccessible(true); ((List<?>) c.get(null)).clear(); } catch (Exception e) { throw new RuntimeException(e); }
			for (int y = -60; y < -20; y += 10) for (int x = -45; x < 45; x += 30) for (int z = -45; z < 45; z += 30) cmd("fill %d %d %d %d %d %d air".formatted(x, y, z, x + 29, y + 9, z + 29));
			if (p.nom.contains("salle")) cmd("fill -20 -60 -18 20 -48 -18 minecraft:deepslate_tiles", "fill -20 -60 26 20 -48 26 minecraft:deepslate_tiles", "fill -20 -60 -18 -20 -48 26 minecraft:deepslate_tiles", "fill 20 -60 -18 20 -48 26 minecraft:deepslate_tiles");
			if (p.nom.contains("bati")) cmd("fill -9 -60 -8 -6 -44 14 minecraft:bricks", "fill 5 -60 -9 9 -50 0 minecraft:oak_planks", "fill 4 -60 7 9 -40 12 minecraft:stone_bricks", "fill -4 -52 0 4 -52 9 minecraft:spruce_planks", "summon zombie 3 -60 6 {NoAI:1b}");
			if (p.nom.contains("jour")) cmd("fill 6 -60 6 12 -60 14 minecraft:grass_block", "fill 9 -59 8 12 -59 14 minecraft:grass_block", "fill -14 -61 2 -9 -61 12 air");
		}
		volDe = -1; camera = null; for (var q : new net.minecraft.client.KeyMapping[] {mc.options.keyUp, mc.options.keyJump, mc.options.keySprint, mc.options.keyShift}) q.setDown(false);
		mc.player.input = new net.minecraft.client.player.KeyboardInput(mc.options);
		if (vole(p)) { lieu = null; if (p.vue == 1) mc.options.fov().set(70); cmd("gamemode survival @a", "clear @a", "effect clear @a", "effect give @a minecraft:resistance 600 4 true", "airain fin aucun", "airain fin " + (p.pouvoir == 41 ? "empire" : "echo"), "fill 11 -60 8 12 -58 12 air", "setblock 0 -60 4 air", "setblock 0 -61 4 minecraft:grass_block", "tp @a 0.5 -60 0.5 0 0");
			String q = p.pouvoir == 41 ? "imperial" : "arcane"; for (String[] z : new String[][] {{"head", "helmet"}, {"chest", "chestplate"}, {"legs", "leggings"}, {"feet", "boots"}}) cmd("item replace entity @a armor.%s with airain:%s_%s".formatted(z[0], q, z[1])); }
		else if (petit(p)) batirPetit(p);
		else if (p.pouvoir > 60) batirDernier(p);
		else if (p.nom.equals("vitrine")) { lieu = null; batirVitrine(); }
		else if (p.pouvoir >= 51) { lieu = null; String q = p.pouvoir == 59 ? "runic" : "sacred"; boolean forge = p.pouvoir == 55 || p.pouvoir == 59;
			cmd("gamemode survival @a", "clear @a", "effect clear @a", "effect give @a minecraft:resistance 600 4 true", "airain fin " + (p.pouvoir == 55 ? "empire" : p.pouvoir == 59 ? "echo" : "aucun"), "weather clear", "fill 11 -60 8 12 -58 12 air", "setblock -2 -60 6 air", "setblock -2 -61 6 minecraft:grass_block", "setblock 0 -60 4 air", "setblock 0 -61 4 minecraft:grass_block", "fill -30 -61 -30 30 -61 30 minecraft:grass_block", "tp @a 0.5 -60 0.5 0 0", "gamemode creative @a");
			if (p.pouvoir == 51) cmd("setblock 0 -60 5 airain:defense_beacon", "item replace entity @a weapon.mainhand with airain:sacred_netherite_plate"); else cmd("setblock 0 -60 4 airain:foundation_stone[half=lower,facing=north]", "setblock 0 -59 4 airain:foundation_stone[half=upper,facing=north]");
			if (p.pouvoir > 51 && p.pouvoir < 60) cmd("item replace entity @a weapon.mainhand with airain:" + new String[] {"expansion", "infirmary", "weather_station", "garrison_forge"}[(p.pouvoir - 52) % 4] + "_plans");
			if (forge) { cmd("item replace entity @a hotbar.3 with airain:" + (p.pouvoir == 59 ? "runic_katana" : "sacred_sword")); for (String[] z : new String[][] {{"head", "helmet"}, {"chest", "chestplate"}, {"legs", "leggings"}, {"feet", "boots"}}) cmd("item replace entity @a armor.%s with airain:%s_%s".formatted(z[0], q, z[1])); } }
		else if (p.pouvoir >= 39) batir(p);
		else if (p.pouvoir >= 36) {
			cmd("gamemode survival @a", "clear @a", "effect clear @a", "effect give @a minecraft:resistance 600 4 true", "airain fin aucun", "airain fin " + (p.pouvoir == 37 ? "echo" : "empire"), "weather clear", "fill 11 -60 8 12 -58 12 air", "setblock -2 -60 6 air", "setblock -2 -61 6 minecraft:grass_block", "setblock 0 -60 4 air", "setblock 0 -61 4 minecraft:grass_block", "fill -30 -61 -30 30 -61 30 minecraft:grass_block",
				p.pouvoir == 38 ? "setblock 0 -60 4 airain:trophy_pedestal[half=lower,facing=north]" : "setblock 0 -60 4 airain:foundation_stone[half=lower,facing=north]", p.pouvoir == 38 ? "setblock 0 -59 4 airain:trophy_pedestal[half=upper,facing=north]" : "setblock 0 -59 4 airain:foundation_stone[half=upper,facing=north]",
				"tp @a 0.5 -60 %s 0 0".formatted(p.pouvoir == 38 ? 0.5 : 0), "item replace entity @a weapon.mainhand with airain:" + (p.pouvoir == 36 ? "imperial_plate" : p.pouvoir == 37 ? "primordial_echo_block" : "sacred_netherite_plate"));
		} else if (p.pouvoir >= 32) {
			mc.getSingleplayerServer().execute(() -> mc.getSingleplayerServer().overworld().getAllEntities().forEach(x -> { if (x instanceof net.minecraft.world.entity.Mob) x.discard(); }));
			cmd("gamemode survival @a", "clear @a", "effect clear @a", "weather clear", "fill 11 -60 8 12 -58 12 air", "setblock 0 -60 4 air", "setblock 0 -61 4 minecraft:grass_block", "setblock -2 -61 6 " + (p.pouvoir == 32 ? "minecraft:reinforced_deepslate" : "minecraft:grass_block"), "setblock -2 -60 6 " + (p.pouvoir == 32 ? "minecraft:lodestone" : "air"),
				"tp @a 0.1 -60 4.6 %d 0".formatted(p.pouvoir == 32 ? 40 : 0), p.pouvoir == 32 ? "item replace entity @a weapon.mainhand with kubejs:diapason_echo" : "item replace entity @a weapon.mainhand with minecraft:diamond_sword");
			if (p.pouvoir > 32) cmd("summon ars_nouveau:wilden_boss 0.1 -60 %s {NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:[\"airain_choeur\"],CustomName:'{\"translate\":\"airain.boss.choeur\"}',Rotation:[180f,0f],attributes:[{id:\"minecraft:generic.max_health\",base:600},{id:\"minecraft:generic.scale\",base:1.4}],Health:600f}".formatted(p.pouvoir == 33 ? 14.6 : 11.6));
		} else if (p.pouvoir >= 27) {
			boolean regle = p.nom.contains("regle"); cmd("gamerule airainRappelDelai " + (regle ? 20 : 61), "gamerule airainOndeDelai " + (regle ? 5 : 20), "gamerule airainRuee " + !regle);   // les réglages laissés à Liam
			cmd("gamemode creative @a", "effect clear @a", "airain fin aucun", "airain fin " + (p.pouvoir < 29 ? "empire" : "echo"), "weather clear", "fill 11 -60 8 12 -58 12 air", "setblock 0 -60 4 air", "setblock 0 -61 4 minecraft:grass_block", "tp @a 0.5 -60 4.5 0 0", "item replace entity @a weapon.mainhand with airain:" + p.arme);
			double[] g = p.pouvoir == 28 ? new double[] {-2.4, .6, 2.4, .6, -4.9, -.6, 4.9, -.6} : new double[0]; if (p.pouvoir == 27) { g = new double[8]; double[] a = {-.62, .5, -1.15, 1.2}; for (int i = 0; i < 4; i++) { g[i * 2] = Math.sin(a[i]) * (40 + i * 5); g[i * 2 + 1] = Math.cos(a[i]) * (40 + i * 5); } }
			for (int i = 0; i < g.length; i += 2) cmd("summon airain:guardian %s -60 %s {NoAI:1b,PersistenceRequired:1b}".formatted(g[i] + .5, g[i + 1] + 4.5));
			double[] z = p.pouvoir == 28 ? new double[] {-2.2, 14.6, 2.6, 14.7, -4.6, 13.4, 5, 13.5, .2, 15.6, -.6, 14} : p.pouvoir == 29 ? new double[] {.35, 6.2, -.55, 8.6, .45, 11.4, -.2, 14.2} : p.pouvoir == 30 ? new double[] {0, 9.5, -1.7, 10.3, 1.6, 10.5} : new double[0];
			for (int i = 0; i < z.length; i += 2) cmd("summon husk %s -60 %s {Silent:1b,Rotation:[180f,0f],%s}".formatted(z[i] + .5, z[i + 1] + 4.5, p.pouvoir == 28 ? "attributes:[{id:\"minecraft:generic.movement_speed\",base:0}]" : "NoAI:1b"));
		} else if (p.pouvoir >= 19) {
			boolean mort = p.pouvoir == 20; cmd("gamemode creative @a", "ride @a dismount", "weather clear", "item replace entity @a weapon.mainhand with air", "fill 11 -60 8 12 -58 12 air", "fill -30 -61 -30 30 -61 30 minecraft:grass_block", "fill 45 -61 -20 75 -61 30 minecraft:grass_block", "setblock 0 -60 4 air",
				"setblock 0 -60 4 airain:%s[facing=south]".formatted(p.pouvoir < 24 ? "imperial_throne" : "solium"), mort ? "tp @a %s -60 4.5 0 0".formatted(MORT + .5) : "tp @a 0.5 -60 6.5 0 0");
			if (mort) cmd("summon husk %s -60 5.9 {NoAI:1b,Silent:1b,Tags:[\"cible\"],Rotation:[180f,0f]}".formatted(MORT + .9), "summon husk %s -60 5.7 {NoAI:1b,Silent:1b,Rotation:[110f,0f]}".formatted(MORT + 3.9), "summon husk %s -60 6.2 {NoAI:1b,Silent:1b,Rotation:[-120f,0f]}".formatted(MORT - 2.7), "effect give @a minecraft:poison 60");
			double[] g = mort ? new double[] {-3.6, .4, 3.6, .4} : p.pouvoir == 19 ? new double[] {-4.1, 1.6, 4.1, 1.6, -6.6, -.6, 6.6, -.6} : new double[0]; double q = p.nom.contains("salle") ? .7 : 1;
			for (int i = 0; i < g.length; i += 2) cmd("summon airain:guardian %s -60 %s {NoAI:1b,Rotation:[%sf,0f]}".formatted(g[i] * q + .5, g[i + 1] * q + 4.5, g[i] < 0 ? -14 : 14));
			if (p.nom.contains("salle")) cmd("fill -7 -60 2 7 -53 13 minecraft:deepslate_tiles hollow", "fill -6 -61 3 6 -61 12 minecraft:polished_andesite", "fill -6 -60 3 6 -60 12 air replace minecraft:deepslate_tiles", "setblock 0 -60 4 airain:imperial_throne[facing=south]");
			if (p.nom.contains("jour")) cmd("fill 4 -60 6 9 -60 12 minecraft:grass_block", "fill -9 -61 8 -4 -61 14 minecraft:stone");
		} else if (p.pouvoir >= 14) {
			String m = "Modules:" + (p.pouvoir == 15 ? "%MOD%" : "0"); boolean canon = p.pouvoir == 15; double[] j = {0, 2.9, 2.6, .3, 3.4, 3.6, 1, 4.2, -.9, 4.4}; int n = (p.pouvoir - 14) * 2;
			cmd("weather clear", "setblock 0 -60 4 air", "fill 11 -60 8 12 -58 12 air", "fill -30 -61 -30 30 -61 30 minecraft:grass_block", "item replace entity @a weapon.mainhand with create:wrench", "tp @a %s -60 %s 180 0".formatted(j[n] + .5, j[n + 1] + 4.5),
				"summon airain:guardian 0.5 -60 4.5 {Tags:[\"heros\"],Panne:%s,%s,Rotation:[%sf,0f]}".formatted(p.pouvoir == 14 ? "1b" : "0b", m.replace("%MOD%", canon ? "%CANON%" : "%TESLA%").replace("%CANON%", String.valueOf(module("CANON"))).replace("%TESLA%", String.valueOf(module("TESLA"))), canon ? 180 : 0));
			if (p.nom.contains("mur")) cmd("fill -6 -60 2 6 -54 2 minecraft:stone_bricks", "fill -6 -60 0 6 -54 1 air");
			double[] z = canon ? new double[] {0, -19, -2.8, -20.5, 2.9, -20.9} : p.pouvoir == 16 ? new double[] {-5.2, 3.6, -6.2, -2.6, -.6, -6.6, 5.4, -3.8, 6, 2.6} : new double[0];
			for (int i = 0; i < z.length; i += 2) cmd("summon husk %s -60 %s {NoAI:1b,Tags:[\"cible\"],Silent:1b}".formatted(z[i] + .5, z[i + 1] + 4.5));
			if (p.pouvoir > 16) for (int i = -1; i < 2; i += 2) cmd("summon airain:guardian %s -60 %s {NoAI:1b,Rotation:[%sf,0f],Health:%sf}".formatted(i * (p.pouvoir == 17 ? 4.6 : 5) + .5, p.pouvoir == 17 ? 2.9 : 3.3, i * 20, p.pouvoir == 17 ? 100 : 30));
		} else if (p.pouvoir > 10) cmd("weather clear", "setblock 0 -60 4 air", "setblock 0 -60 4 airain:defense_beacon", "tp @a -0.7 -60 19.5 180 0", "fill 38 -60 -20 64 -57 6 minecraft:grass_block", "fill 46 -56 -14 64 -54 0 minecraft:grass_block", "fill -40 -60 40 -34 -52 46 minecraft:oak_leaves", "fill -40 -61 -46 -20 -61 -30 minecraft:sand");
		else if (p.pouvoir > 7) cmd("airain fin aucun", "clear @a", "fill 11 -60 8 12 -58 12 air", "fill -20 -48 -18 20 -48 26 " + (p.nom.contains("salle") ? "minecraft:deepslate_tiles" : "air"), "setblock 0 -61 4 " + (p.pouvoir == 9 ? "minecraft:reinforced_deepslate" : "minecraft:grass_block"),
			"setblock 0 -60 4 " + (p.pouvoir == 9 ? "minecraft:lodestone" : "airain:emperor_machine[facing=north,etat=1]"), p.pouvoir == 8 ? "item replace entity @a weapon.mainhand with minecraft:nether_star" : "item replace entity @a weapon.mainhand with minecraft:amethyst_shard");
		// les ennemis sont là où chaque pouvoir frappe
		double[][] ou = {{}, {0, 4, 2.6, 5, -3, 2.5, -1, 7}, {0, 5.6, 3, 7.5, -3.5, 5, 1, 9.5}, {2.5, 2.5, -3, 1, -1, -3.4, 5, 5}, {0, 4.6, .6, 7, -.4, 9.5, 4, 6}, {.4, 3.6, -.5, 6, .3, 8.6, 5, 8}, {.4, 3.6, -.5, 6, .3, 8.6, 5, 8}, {0, 5.8, -5.4, 3, 5.8, 1.4, 2, -4}, {}, {}, {}, {}, {}, {}};
		double[] o = p.pouvoir >= 14 ? new double[0] : ou[p.pouvoir];
		for (int i = 0; i < o.length; i += 2) cmd("summon husk %s -60 %s {%sTags:[\"%s\"],Rotation:[180f,0f]}".formatted(o[i], o[i + 1], p.pouvoir == 1 ? "Silent:1b,attributes:[{id:\"minecraft:generic.movement_speed\",base:0}]," : "NoAI:1b,", i == 0 ? "cible" : "autre"));
		mc.options.hideGui = p.vue == 0; if (p.vue == 2) mc.options.fov().set(70);
		if (p.vue >= 1) mc.setCameraEntity(mc.player);
		else {
			double[][] oeil = {{}, {10, 1.5, -5, 3.2}, {13, 1.2, -5, 5}, {9, 2.5, -8, 0}, {10, 1.2, 1, 4.6}, {-14, 2.6, 5, 3}, {-18, 5, 8, 6}, {10, 7, -13, 0}, {0, 2, 0, 0}, {0, 2, 0, 0}, {0, 2, 0, 0}, {0, 2, 0, 0}, {0, 2, 0, 0}, {0, 2, 0, 0}};   // x, hauteur, z, puis le z visé
			double[] c = p.pouvoir >= 14 ? new double[] {0, 2, 0, 0} : oeil[p.pouvoir];
			ArmorStand a = new ArmorStand(mc.level, c[0], Y + c[1], c[2]);
			double dx = -a.getX(), dz = c[3] - a.getZ();
			float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90, pitch = p.pouvoir == 2 ? -18 : p.pouvoir == 3 ? 5 : p.pouvoir == 7 ? 13 : p.pouvoir == 6 ? 0 : -8;
			a.setYRot(yaw); a.yRotO = yaw; a.setYHeadRot(yaw); a.yHeadRotO = yaw; a.setYBodyRot(yaw); a.setXRot(pitch); a.xRotO = pitch;
			a.setOldPosAndRot();
			mc.setCameraEntity(a);
		}
		attente = vole(p) || petit(p) ? 100 : p.pouvoir > 60 ? 120 : p.pouvoir >= 39 ? 300 : 60;
	}

	@SubscribeEvent
	static void image(RenderFrameEvent.Post ev) {
		if (!lance && accueil >= 100 + 50 * accueilVus && accueilVus < 3) { accueilVus++; File d = new File("captures"); d.mkdirs();
			try (NativeImage im = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())) { im.writeToFile(new File(d, "accueil%s_%03d_%.2f.png".formatted(Math.max(0, LOT), accueilVus, accueil / 20f))); } catch (Exception e) { e.printStackTrace(); } }
		if (plan < 0 || plan >= PLANS.size() || attente > 0 || prise >= T.length) return;
		float t = instant();
		images++;
		if (t < T[prise]) return;
		var mc = Minecraft.getInstance();
		File d = new File("captures"); d.mkdirs();
		try (NativeImage im = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
			im.writeToFile(new File(d, "%s_%03d_%.2f.png".formatted(PLANS.get(plan).nom, prise, t)));
		} catch (Exception e) { e.printStackTrace(); }
		while (prise < T.length && T[prise] <= t) prise++;
	}
}

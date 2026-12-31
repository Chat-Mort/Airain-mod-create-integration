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
	private static final List<Plan> TOUS = FILM ? List.of(new Plan("filmempire_ami", 12700, 0, 5, "imperial_katana"), new Plan("filmecho_ami", 12700, 0, 6, "arcane_katana"),
		new Plan("filmempire_toi", 12700, 1, 5, "imperial_katana"), new Plan("filmecho_toi", 12700, 1, 6, "arcane_katana")) : List.of(
		new Plan("iaiecho_ami", 18000, 0, 6, "arcane_katana"),
		new Plan("tourecho_ami", 18000, 0, 7, "arcane_twinblade"),
		new Plan("iai_ami", 18000, 0, 5, "imperial_katana"),
		new Plan("glas_ami", 18000, 0, 2, "arcane_greatsword"),
		new Plan("iaiecho_toi", 18000, 1, 6, "arcane_katana"),
		new Plan("tourecho_toi", 18000, 1, 7, "arcane_twinblade"),
		new Plan("iai_toi", 18000, 1, 5, "imperial_katana"),
		new Plan("onde_ami", 18000, 0, 4, "arcane_sword"),
		new Plan("fracas_ami", 18000, 0, 1, "imperial_greatsword"),
		new Plan("roue_ami", 18000, 0, 3, "imperial_twinblade"),
		new Plan("glas_toi", 18000, 1, 2, "arcane_greatsword"),
		new Plan("onde_toi", 18000, 1, 4, "arcane_sword"),
		new Plan("iaiecho_jour", 6000, 0, 6, "arcane_katana"),
		new Plan("tourecho_jour", 6000, 0, 7, "arcane_twinblade"),
		new Plan("iai_jour", 6000, 0, 5, "imperial_katana"),
		new Plan("glas_jour", 6000, 0, 2, "arcane_greatsword"));
	/** Quatre machines se partagent les plans. */
	private static final int LOT = Integer.parseInt(System.getenv().getOrDefault("LOT", "-1"));
	private static final List<Plan> PLANS = java.util.stream.IntStream.range(0, TOUS.size()).filter(i -> LOT < 0 || i % 4 == LOT).mapToObj(TOUS::get).toList();
	/** Instants photographiés, par pouvoir. */
	private static final float[][] INSTANTS = {{},
		{.2f, .5f, .8f, 1f, 1.1f, 1.16f, 1.25f, 1.45f, 1.65f, 1.9f, 2.3f, 3f}, {.3f, .6f, .9f, 1.05f, 1.14f, 1.4f, 1.75f, 2f, 2.7f, 2.85f, 3.4f, 4.2f},
		{.2f, .5f, .8f, 1.05f, 1.3f, 1.5f, 1.63f, 1.75f, 1.9f, 2.15f, 2.4f, 2.8f}, {.2f, .5f, .8f, .95f, 1.04f, 1.12f, 1.25f, 1.45f, 1.8f, 2.3f, 2.8f, 3.4f},
		{.3f, .7f, .92f, 1f, 1.1f, 1.4f, 1.7f, 2f, 2.08f, 2.2f, 2.5f, 3.2f}, {.5f, .85f, 1.05f, 1.35f, 1.7f, 2.1f, 2.25f, 2.65f, 2.95f, 3.05f, 3.18f, 3.7f}, {.3f, .6f, .95f, 1.4f, 1.72f, 1.85f, 2.05f, 2.35f, 2.66f, 2.8f, 3.05f, 3.5f}};
	private static float[] T = {};
	private static final int Y = -60;
	private static boolean lance;
	private static int plan = -1, attente = 100, prise, images;
	private static long debut;

	private static void cmd(String... c) {
		var s = Minecraft.getInstance().getSingleplayerServer();
		s.execute(() -> { for (String x : c) s.getCommands().performPrefixedCommand(s.createCommandSourceStack(), x); });
	}

	private static float instant() {
		try {
			Field f = SceneClient.class.getDeclaredField("SCENES"); f.setAccessible(true);
			List<?> l = (List<?>) f.get(null);
			if (l.isEmpty()) return -1;
			Object s = l.get(l.size() - 1);
			Method m = s.getClass().getDeclaredMethod("t", float.class); m.setAccessible(true);
			return (float) m.invoke(s, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
		} catch (Exception e) { throw new RuntimeException(e); }
	}

	@SubscribeEvent
	static void tick(ClientTickEvent.Post ev) {
		var mc = Minecraft.getInstance();
		if (!lance) {
			if (!(mc.screen instanceof TitleScreen)) return;
			lance = true;
			System.out.println("[captures] création du monde");
			mc.createWorldOpenFlows().createFreshLevel("captures", new LevelSettings("captures", GameType.CREATIVE, false, Difficulty.NORMAL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
				new WorldOptions(1, false, false), r -> r.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
			return;
		}
		if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) return;
		if (mc.screen != null) mc.setScreen(null);
		mc.getToasts().clear(); mc.gui.getChat().clearMessages(false);
		if (--attente > 0) return;
		if (attente == 0) {
			if (plan >= 0) {
				Plan p = PLANS.get(plan);
				var srv = mc.getSingleplayerServer();
				cmd("tick rate " + (FILM ? 2 : 4)); T = INSTANTS[p.pouvoir];
				if (FILM) { T = new float[110]; for (int i = 0; i < T.length; i++) T[i] = i / 24f + .02f; }
				srv.execute(() -> {
					try {
						ServerPlayer sp = srv.getPlayerList().getPlayers().get(0);
						ServerLevel sl = sp.serverLevel();
						Class<?> armes = Class.forName("fr.chatmort.airain.armure.Armes");
						var arme = sp.getMainHandItem().getItem();
						if (p.pouvoir == 4) {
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
		if (plan >= 0 && prise < T.length && attente > -400) return;
		if (plan >= 0) System.out.printf("[captures] %d images, %.1f par seconde%n", images, images / ((System.nanoTime() - debut) / 1e9));
		if (++plan >= PLANS.size()) { System.out.println("[captures] fini"); mc.stop(); return; }
		Plan p = PLANS.get(plan);
		cmd("tick rate 20", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "gamerule sendCommandFeedback false", "gamerule announceAdvancements false", "weather clear", "time set " + p.heure,
			"kill @e[type=!player]", "fill -14 -60 -14 14 -50 20 air", p.pouvoir == 5 || p.pouvoir == 6 ? "time query day" : "fill 11 -60 8 12 -58 12 minecraft:stone_bricks",
			"tp @a 0 -60 0 0 0", "item replace entity @a weapon.mainhand with airain:" + p.arme);
		// les ennemis sont là où chaque pouvoir frappe
		double[][] ou = {{}, {0, 4, 2.6, 5, -3, 2.5, -1, 7}, {0, 5.6, 3, 7.5, -3.5, 5, 1, 9.5}, {2.5, 2.5, -3, 1, -1, -3.4, 5, 5}, {0, 4.6, .6, 7, -.4, 9.5, 4, 6}, {.4, 3.6, -.5, 6, .3, 8.6, 5, 8}, {.4, 3.6, -.5, 6, .3, 8.6, 5, 8}, {0, 5.8, -5.4, 3, 5.8, 1.4, 2, -4}};
		double[] o = ou[p.pouvoir];
		for (int i = 0; i < o.length; i += 2) cmd("summon husk %s -60 %s {%sTags:[\"%s\"],Rotation:[180f,0f]}".formatted(o[i], o[i + 1], p.pouvoir == 1 ? "Silent:1b,attributes:[{id:\"minecraft:generic.movement_speed\",base:0}]," : "NoAI:1b,", i == 0 ? "cible" : "autre"));
		mc.options.hideGui = p.vue != 1;
		if (p.vue == 1) mc.setCameraEntity(mc.player);
		else {
			double[][] oeil = {{}, {10, 1.5, -5, 3.2}, {13, 1.2, -5, 5}, {9, 2.5, -8, 0}, {10, 1.2, 1, 4.6}, {-14, 2.6, 5, 3}, {-18, 5, 8, 6}, {10, 7, -13, 0}};   // x, hauteur, z, puis le z visé
			double[] c = oeil[p.pouvoir];
			ArmorStand a = new ArmorStand(mc.level, c[0], Y + c[1], c[2]);
			double dx = -a.getX(), dz = c[3] - a.getZ();
			float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90, pitch = p.pouvoir == 2 ? -18 : p.pouvoir == 3 ? 5 : p.pouvoir == 7 ? 13 : p.pouvoir == 6 ? 0 : -8;
			a.setYRot(yaw); a.yRotO = yaw; a.setYHeadRot(yaw); a.yHeadRotO = yaw; a.setYBodyRot(yaw); a.setXRot(pitch); a.xRotO = pitch;
			a.setOldPosAndRot();
			mc.setCameraEntity(a);
		}
		attente = 60;
	}

	@SubscribeEvent
	static void image(RenderFrameEvent.Post ev) {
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

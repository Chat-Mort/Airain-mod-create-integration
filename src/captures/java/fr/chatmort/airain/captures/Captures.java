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
	private static final float[] T = {.1f, .35f, .6f, .8f, .95f, 1.08f, 1.14f, 1.2f, 1.35f, 1.55f, 1.8f, 2.4f, 3.05f, 3.4f, 4f};
	/** nom, heure, vue (0 = ami, 1 = soi, 2 = ami tout près), toit bas */
	private record Plan(String nom, int heure, int vue, boolean toit) {}
	private static final List<Plan> PLANS = List.of(new Plan("nuit_ami", 18000, 0, false), new Plan("nuit_toi", 18000, 1, false), new Plan("jour_ami", 6000, 0, false),
		new Plan("jour_toi", 6000, 1, false), new Plan("pente", 6000, 3, false), new Plan("salle_basse", 18000, 2, true));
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
		if (--attente > 0) return;
		if (attente == 0) {
			if (plan >= 0) {
				Plan p = PLANS.get(plan);
				var srv = mc.getSingleplayerServer();
				cmd("tick rate 3");
				srv.execute(() -> {
					try {
						ServerPlayer sp = srv.getPlayerList().getPlayers().get(0);
						ServerLevel sl = sp.serverLevel();
						LivingEntity cible = sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(12), e -> e.getTags().contains("cible")).get(0);
						Method m = Class.forName("fr.chatmort.airain.armure.Armes").getDeclaredMethod("jugement", ServerLevel.class, ServerPlayer.class, LivingEntity.class, int.class);
						m.setAccessible(true);
						for (int i = 0; i < 4; i++) m.invoke(null, sl, sp, cible, 2);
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
		cmd("tick rate 20", "gamerule doDaylightCycle false", "gamerule doMobSpawning false", "gamerule doWeatherCycle false", "gamerule sendCommandFeedback false", "weather clear", "time set " + p.heure,
			"kill @e[type=!player]", "fill -14 -60 -14 14 -50 14 air",
			p.toit ? "fill -9 -54 -9 9 -54 9 minecraft:stone_bricks" : p.vue == 3 ? "fill -14 -60 5 14 -60 12 minecraft:grass_block" : "fill 9 -60 6 9 -58 10 minecraft:stone_bricks",
			"tp @a 0 -60 0 0 " + (p.vue == 1 ? "-14" : "0"), "item replace entity @a weapon.mainhand with airain:imperial_sword",
			"summon husk 0 -60 4 {NoAI:1b,Tags:[\"cible\"],Rotation:[180f,0f],Health:20f}", "summon husk 4 -60 5.5 {NoAI:1b,Rotation:[140f,0f]}", "summon husk -3.5 -60 7 {NoAI:1b,Rotation:[200f,0f]}");
		mc.options.hideGui = p.vue != 1;
		if (p.vue == 1) mc.setCameraEntity(mc.player);
		else {
			ArmorStand a = new ArmorStand(mc.level, p.vue == 0 ? 12 : 8, Y + (p.vue == 0 ? 1.5 : p.vue == 3 ? 3 : 0), p.vue == 0 ? -7 : -1);
			double dx = -a.getX(), dz = 4 - a.getZ();
			float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90, pitch = p.vue == 0 ? -13 : p.vue == 3 ? 14 : -6;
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
			im.writeToFile(new File(d, "%s_%02d_%.2f.png".formatted(PLANS.get(plan).nom, prise, t)));
		} catch (Exception e) { e.printStackTrace(); }
		while (prise < T.length && T[prise] <= t) prise++;
	}
}

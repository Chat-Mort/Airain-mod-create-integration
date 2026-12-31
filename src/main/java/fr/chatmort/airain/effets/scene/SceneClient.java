package fr.chatmort.airain.effets.scene;

import java.io.DataInputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.joml.Vector3f;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import fr.chatmort.airain.effets.scene.Toile.M;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/** 2.0 : joue les grandes scènes chez chaque joueur : suit la cible, lit le terrain autour d'elle et envoie les faces au jeu. */
public final class SceneClient {
	private SceneClient() {}

	private static final int R = 14, COTE = 2 * R + 1;
	private static final float RIEN = Float.NaN, INCONNU = -999;

	private static final class EnCours {
		final int id, lanceur, cible, debut;
		final SceneJugement.Etat e = new SceneJugement.Etat();
		double x, y, z;                                                    // l'origine : au sol, sous la cible
		int[] voisins = {};
		Vec3[] lieux = {};
		BlockPos base = null;
		final float[] sol = new float[COTE * COTE];
		EnCours(ScenePaquet m) { id = m.id(); lanceur = m.lanceur(); cible = m.cible(); debut = horloge; x = m.x(); y = m.y(); z = m.z(); }
		float t(float pt) { return (horloge - debut + pt) / 20f; }
	}
	private static final List<EnCours> SCENES = new ArrayList<>();
	private static final Toile TOILE = new Toile();
	private static int horloge;                                            // ticks du client, arrêtés en pause
	private static ClientLevel monde;

	public static void recevoir(ScenePaquet m) {
		var mc = Minecraft.getInstance();
		if (mc.level == null) return;
		if (m.suite()) {
			for (EnCours s : SCENES) if (s.id == m.id()) {
				s.voisins = m.voisins(); s.lieux = new Vec3[s.voisins.length];
				for (int i = 0; i < s.voisins.length; i++) { Entity n = mc.level.getEntity(s.voisins[i]); s.lieux[i] = n == null ? null : n.position(); }
			}
			return;
		}
		if (SCENES.size() >= 8) SCENES.remove(0);
		EnCours s = new EnCours(m);
		s.e.epee = voxels(m.arme()); s.e.grande = roue("grande_roue"); s.e.petite = roue("petite_roue");
		s.e.k = plafond(mc.level, BlockPos.containing(m.x(), m.y() + .2, m.z()));
		Vec3 v = mc.gameRenderer.getMainCamera().getPosition();                // chacun voit l'épée de face, jamais par la tranche
		s.e.face = (float) Math.atan2(-(v.x - s.x), v.z - s.z);
		SCENES.add(s);
	}

	public static void tick(ClientTickEvent.Post ev) {
		var mc = Minecraft.getInstance();
		if (mc.level != monde) { SCENES.clear(); POINTES.clear(); monde = mc.level; }
		if (!mc.isPaused()) horloge++;
		SCENES.removeIf(s -> s.t(0) > SceneJugement.DUREE);
		if (SCENES.isEmpty()) POINTES.clear();
	}

	// ------------------------------------------------------------ lecture du monde
	/** Sous un plafond bas, le ciel d'engrenages se fait plus petit pour tenir dans la salle. */
	private static float plafond(ClientLevel l, BlockPos p) {
		for (int h = 2; h < 16; h++) {
			BlockPos q = p.above(h);
			if (!l.getBlockState(q).getCollisionShape(l, q).isEmpty()) return Mth.clamp((h - .8f) / SceneJugement.HC, .3f, 1);
		}
		return 1;
	}

	/** Dessus du premier bloc plein en descendant depuis « haut », ou NaN. Une paroi plus haute que « haut » ne compte pas comme un sol. */
	private static double dessus(ClientLevel l, int x, int haut, int z, int bas) {
		var p = new BlockPos.MutableBlockPos(x, haut + 1, z);
		if (!l.getBlockState(p).getCollisionShape(l, p).isEmpty()) {
			p.setY(haut);
			if (!l.getBlockState(p).getCollisionShape(l, p).isEmpty()) return Double.NaN;
		}
		for (int y = haut; y >= bas; y--) {
			p.setY(y);
			var f = l.getBlockState(p).getCollisionShape(l, p);
			if (!f.isEmpty()) return y + f.max(Direction.Axis.Y);
		}
		return Double.NaN;
	}

	private static void placer(EnCours s, ClientLevel l, float t, float pt) {
		// la marque suit la cible jusqu'à la chute, puis tout se fige là où l'épée tombe
		if (s.base != null && t >= SceneJugement.TOMBE) return;
		Entity c = l.getEntity(s.cible);
		double ty = s.y;
		if (c != null) { Vec3 p = c.getPosition(pt); s.x = p.x; s.z = p.z; ty = p.y; }
		int bx = Mth.floor(s.x), bz = Mth.floor(s.z), by = Mth.floor(ty + .3);
		double g = dessus(l, bx, by, bz, by - 8);
		s.e.auSol = !Double.isNaN(g);
		s.y = s.e.auSol ? g : ty;
		BlockPos b = new BlockPos(bx, Mth.floor(s.y - .05), bz);
		if (b.equals(s.base)) return;
		s.base = b;
		Arrays.fill(s.sol, INCONNU);
		matiere(s, l, b);
	}

	private static float hauteur(EnCours s, ClientLevel l, float x, float z) {
		int bx = Mth.floor(s.x + x), bz = Mth.floor(s.z + z), i = bx - s.base.getX() + R, j = bz - s.base.getZ() + R;
		if (i < 0 || j < 0 || i >= COTE || j >= COTE) return RIEN;
		float v = s.sol[i * COTE + j];
		if (v == INCONNU) {
			double h = dessus(l, bx, s.base.getY() + 3, bz, s.base.getY() - 3);
			v = s.sol[i * COTE + j] = Double.isNaN(h) ? RIEN : (float) (h - s.base.getY());
		}
		return (float) (v + s.base.getY() - s.y);
	}

	/** Les débris et les dalles prennent la texture du bloc frappé, sa teinte (herbe) et la lumière du lieu. */
	private static void matiere(EnCours s, ClientLevel l, BlockPos b) {
		var mc = Minecraft.getInstance();
		BlockState e = l.getBlockState(b);
		var modele = mc.getBlockRenderer().getBlockModel(e);
		var cote = modele.getParticleIcon(ModelData.EMPTY);
		var haut = cote;
		s.e.herbe = new float[] {1, 1, 1};
		var faces = modele.getQuads(e, Direction.UP, RandomSource.create(), ModelData.EMPTY, null);
		if (!faces.isEmpty()) {
			haut = faces.get(0).getSprite();
			if (faces.get(0).isTinted()) { int c = mc.getBlockColors().getColor(e, l, b, faces.get(0).getTintIndex()); s.e.herbe = new float[] {(c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f}; }
		}
		s.e.bloc = new float[][] {{cote.getU0(), cote.getV0(), cote.getU1(), cote.getV1()}, {haut.getU0(), haut.getV0(), haut.getU1(), haut.getV1()}};
	}

	private static final Map<Integer, SceneJugement.Voxels> EPEES = new HashMap<>();
	/** L'arme pixel par pixel, lue dans sa vraie texture. */
	private static SceneJugement.Voxels voxels(int arme) {
		return EPEES.computeIfAbsent(arme, a -> {
			ResourceLocation k = BuiltInRegistries.ITEM.getKey(BuiltInRegistries.ITEM.byId(a));
			try (var in = Minecraft.getInstance().getResourceManager().open(k.withPath(p -> "textures/item/" + p + ".png")); NativeImage im = NativeImage.read(in)) {
				int n = Math.min(im.getWidth(), im.getHeight()); int[] px = new int[n * n];
				for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) { int c = im.getPixelRGBA(x, y); px[y * n + x] = c & 0xFF00FF00 | (c & 255) << 16 | c >> 16 & 255; }
				return new SceneJugement.Voxels(n, px);
			} catch (java.io.IOException ex) { return new SceneJugement.Voxels(1, new int[1]); }
		});
	}

	private static final Map<String, float[]> ROUES = new HashMap<>();
	private static float[] roue(String n) {
		return ROUES.computeIfAbsent(n, k -> {
			try (var in = new DataInputStream(Minecraft.getInstance().getResourceManager().open(ResourceLocation.fromNamespaceAndPath("airain", "scene/" + k + ".bin")))) {
				byte[] b = in.readAllBytes(); float[] f = new float[b.length / 4];
				java.nio.ByteBuffer.wrap(b).asFloatBuffer().get(f);
				return f;
			} catch (java.io.IOException ex) { return new float[0]; }
		});
	}

	// ------------------------------------------------------------ la lame tenue (3e personne)
	private static final Map<Integer, Vec3[]> POINTES = new HashMap<>();
	/** Appelé pendant le rendu de l'arme en main : retient où sont la garde et la pointe. */
	public static void lame(Entity p, PoseStack ps) {
		if (SCENES.isEmpty()) return;
		var mc = Minecraft.getInstance();
		for (EnCours s : SCENES) if (s.lanceur == p.getId()) {
			Vec3 cam = mc.gameRenderer.getMainCamera().getPosition();
			Vector3f a = ps.last().pose().transformPosition(-.06f, .625f, -.25f, new Vector3f()), b = ps.last().pose().transformPosition(-.06f, .625f, -1.05f, new Vector3f());
			POINTES.put(p.getId(), new Vec3[] {cam.add(a.x, a.y, a.z), cam.add(b.x, b.y, b.z)});
			return;
		}
	}

	// ------------------------------------------------------------ rendu
	public static void rendu(RenderLevelStageEvent ev) {
		if (SCENES.isEmpty() || ev.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
		var mc = Minecraft.getInstance();
		if (mc.level == null || mc.level != monde) return;
		float pt = ev.getPartialTick().getGameTimeDeltaPartialTick(false);
		var camera = ev.getCamera();
		Vec3 cam = camera.getPosition();
		var buf = mc.renderBuffers().bufferSource();
		for (EnCours s : SCENES) {
			float t = s.t(pt);
			if (t > SceneJugement.DUREE) continue;
			placer(s, mc.level, t, pt);
			SceneJugement.Etat e = s.e;
			e.t = t;
			Entity l = mc.level.getEntity(s.lanceur);
			if (l != null) { Vec3 p = l.getPosition(pt); e.lanceur.set((float) (p.x - s.x), (float) (p.y - s.y), (float) (p.z - s.z)); }
			e.moi = l != null && l == mc.getCameraEntity() && !camera.isDetached();
			Vec3[] lame = e.moi ? null : POINTES.get(s.lanceur);
			e.garde = lame == null ? null : local(s, lame[0]); e.pointe = lame == null ? null : local(s, lame[1]);
			e.sol = (x, z) -> hauteur(s, mc.level, x, z);
			BlockPos p = BlockPos.containing(s.x, s.y + 1, s.z);
			e.jour = .3f + .7f * Math.max(mc.level.getBrightness(LightLayer.BLOCK, p) / 15f, mc.level.getBrightness(LightLayer.SKY, p) / 15f * mc.level.getSkyDarken(pt));
			List<Vector3f> v = new ArrayList<>();
			for (int i = 0; i < s.voisins.length; i++) {
				Entity n = mc.level.getEntity(s.voisins[i]);
				if (n != null && t < (i == 0 ? SceneJugement.V1 : SceneJugement.V2) + .09f) s.lieux[i] = n.getPosition(pt);
				if (s.lieux[i] != null) v.add(local(s, s.lieux[i]));
			}
			e.voisins = v.toArray(new Vector3f[0]);
			TOILE.vider();
			TOILE.oeil.set((float) (cam.x - s.x), (float) (cam.y - s.y), (float) (cam.z - s.z));
			camera.getLeftVector().negate(TOILE.droite); TOILE.haut.set(camera.getUpVector());
			SceneJugement.dessiner(e, TOILE);
			PoseStack ps = ev.getPoseStack();
			ps.pushPose();
			ps.translate(s.x - cam.x, s.y - cam.y, s.z - cam.z);
			for (M m : M.values()) {
				int n = TOILE.n[m.ordinal()];
				if (n == 0) continue;
				float[] d = TOILE.d[m.ordinal()];
				var type = Lumieres.type(m);
				VertexConsumer vc = buf.getBuffer(type);
				boolean nu = m == M.VOXEL || m == M.LUM;
				for (int i = 0; i < n; i += 9) {
					vc.addVertex(ps.last(), d[i], d[i + 1], d[i + 2]);
					float a = d[i + 8];
					if (Lumieres.eclat(m)) vc.setColor(d[i + 5] * a, d[i + 6] * a, d[i + 7] * a, 1);        // lumière pure : l'opacité est dans la couleur
					else vc.setColor(d[i + 5], d[i + 6], d[i + 7], a);
					if (!nu) vc.setUv(d[i + 3], d[i + 4]);
					if (Lumieres.decalque(m)) vc.setLight(15728880).setNormal(0, 1, 0);
				}
				buf.endBatch(type);
			}
			ps.popPose();
		}
	}

	private static Vector3f local(EnCours s, Vec3 p) { return new Vector3f((float) (p.x - s.x), (float) (p.y - s.y), (float) (p.z - s.z)); }

	// ------------------------------------------------------------ ce que ressentent les joueurs et la cible
	/** La terre tremble pour tous ceux qui sont autour, plus fort tout près. */
	public static void camera(ViewportEvent.ComputeCameraAngles ev) {
		if (SCENES.isEmpty()) return;
		var mc = Minecraft.getInstance();
		float pt = (float) ev.getPartialTick(), k = mc.options.screenEffectScale().get().floatValue(), f = 0;
		Vec3 cam = ev.getCamera().getPosition();
		for (EnCours s : SCENES) { float d = (float) Math.sqrt(cam.distanceToSqr(s.x, s.y, s.z)); f = Math.max(f, SceneJugement.secousse(s.t(pt)) * Mth.clamp(1.25f - d / 28f, 0, 1)); }
		if (f * k < .01f) return;
		float b = (horloge % 72000 + pt) / 20f;
		ev.setPitch(ev.getPitch() + (Mth.sin(b * 61) + Mth.sin(b * 97 + 2)) * .9f * f * k);
		ev.setYaw(ev.getYaw() + (Mth.sin(b * 67 + 1) + Mth.sin(b * 89 + 4)) * .8f * f * k);
		ev.setRoll(ev.getRoll() + (Mth.sin(b * 53 + 3) + Mth.sin(b * 83)) * .7f * f * k);
	}

	/** Sous l'épée, la cible se tasse puis se redresse (le jeu remet la pose à zéro juste après). */
	public static void ecraser(RenderLivingEvent.Pre<?, ?> ev) {
		if (SCENES.isEmpty()) return;
		for (EnCours s : SCENES) if (s.cible == ev.getEntity().getId()) {
			float a = s.t(ev.getPartialTick()) - SceneJugement.IMPACT;
			if (a < 0 || a > .7f) continue;
			float h = Math.max(.3f, SceneJugement.ecrase(a)), l = 1 + (1 - h) * .45f;
			ev.getPoseStack().scale(l, h, l);
		}
	}
}

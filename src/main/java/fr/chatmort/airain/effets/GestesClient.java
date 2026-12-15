package fr.chatmort.airain.effets;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;

import fr.chatmort.airain.armure.ArmeItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/**
 * 2.0 : poses du corps pendant les capacités d'armes, validées en aperçu (rapport « Animations de la 2.0 »).
 * Une pose = des angles en degrés, comptés comme dans l'aperçu :
 * rp/lp bras levé vers l'avant, ry/ly bras ramené devant le corps, rr/lr bras écarté sur le côté,
 * gr/gl jambe avancée, lean buste penché en avant, tw buste tourné vers la gauche, hx tête baissée,
 * it/ir arme inclinée dans la main (40 = tenue du jeu) et tournée autour du bras, Y le corps baissé ou soulevé (pixels), sh tremblement.
 * Les mêmes poses servent à la 3e personne (modèle du joueur, vu par les autres) et à la 1re personne (l'arme suit le geste).
 */
public final class GestesClient {
	private GestesClient() {}

	static final int Y = 0, LEAN = 1, TW = 2, HX = 3, RP = 4, RY = 5, RR = 6, LP = 7, LY = 8, LR = 9, GR = 10, GL = 11, IT = 12, IR = 13, SH = 14, N = 15;
	static final int IO = 0, SNAP = 1, IN = 2, LIN = 3;

	private record Cle(float t, float[] v, int ease) {}

	/** Suite de clés : chaque clé reprend la précédente et ne change que ce qu'elle nomme. */
	private static final class Suite {
		final List<Cle> cles = new ArrayList<>();
		float[] cur;
		Suite(float[] depart) { cur = depart.clone(); cles.add(new Cle(0, cur.clone(), IO)); }
		Suite k(float t, int e, float... iv) { cur = cur.clone(); for (int i = 0; i < iv.length; i += 2) cur[(int) iv[i]] = iv[i + 1]; cles.add(new Cle(t, cur, e)); return this; }
		Suite vers(float t, int e, float[] base, float... iv) { cur = base.clone(); return k(t, e, iv); }
		float duree() { return cles.get(cles.size() - 1).t(); }
	}

	static float[] base(float... iv) { float[] v = new float[N]; for (int i = 0; i < iv.length; i += 2) v[(int) iv[i]] = iv[i + 1]; return v; }

	/** Tenues : d'une main comme dans le jeu ; katana à deux mains, lame basse vers l'arrière. */
	static final float[] R1 = base(RP, 18, IT, 40);
	static final float[] RK = base(RP, 26, RY, 16, LP, 36, LY, 50, IT, -145);
	/** Fin de la coupe du katana : les deux mains en haut à gauche. */
	static final float[] COUPE = base(RP, 155, RY, 46, LP, 150, LY, 24, IT, -85, TW, 28, LEAN, 4, HX, -6);
	/** Espadon levé à deux mains au-dessus de la tête (charge du Fracas). */
	static final float[] LEVE = base(RP, 174, LP, 174, RR, -12, LR, -12, IT, -90, LEAN, -10, HX, -8);

	private static final Suite[] SUITES = new Suite[Geste.values().length];
	static {
		SUITES[Geste.JUGEMENT.ordinal()] = new Suite(R1).k(.35f, IO, RP, 180, RY, 0, IT, -90, LEAN, -12, HX, -30, LP, 28, LR, 38).k(1.8f, IO).vers(2.4f, IO, R1);
		SUITES[Geste.ONDE.ordinal()] = new Suite(R1).k(.25f, SNAP, RP, 90, IT, -90, LEAN, 14, GR, 22, GL, -16).k(1.6f, IO).vers(2.2f, IO, R1);
		SUITES[Geste.IAI.ordinal()] = new Suite(RK).vers(.15f, SNAP, COUPE, GR, -30, GL, 30).k(.75f, IO)
			.k(1.25f, IO, RP, 110, RY, 24, LP, 104, LY, 34, IT, -50, TW, 10, LEAN, 2, GR, 0, GL, 0).vers(1.85f, IO, RK);
		SUITES[Geste.TOURBILLON.ordinal()] = new Suite(R1).k(.15f, IO, RP, 176, RR, 6, IT, 0, IR, 0, LP, 30, LR, 42, GR, 14, GL, -14, Y, -1, HX, -10)
			.k(.65f, LIN, IR, 1080).vers(1.1f, IO, R1, IR, 1080);
		SUITES[Geste.DOUBLE.ordinal()] = new Suite(R1).k(.12f, IO, RP, 95, RY, 45, IR, 180, IT, 0).k(.25f, SNAP, RP, 85, RY, -55, TW, -20, IR, 200)
			.k(.6f, IO).vers(1f, IO, R1, IR, 360);
		SUITES[Geste.FRACAS.ordinal()] = new Suite(LEVE).k(0, IO, Y, -4, LEAN, -16).k(.12f, IO, Y, 8, LEAN, -4, GR, 22, GL, 16, RP, 188, LP, 188)
			.k(.25f, IN, Y, -3, RP, 58, LP, 58, IT, -100, LEAN, 36, GR, 30, GL, -22, HX, 10).k(.9f, IO).vers(1.5f, IO, R1);
		SUITES[Geste.RAPPEL.ordinal()] = new Suite(R1).k(.3f, IO, RP, 180, IT, -90, LP, 22, LR, 40, HX, -25, LEAN, -7).k(1.4f, IO).vers(1.8f, IO, R1);
		SUITES[Geste.CHARGE.ordinal()] = new Suite(R1).k(.3f, IO, RP, 90, RY, 4, IT, -90, LEAN, 16, GL, 26, GR, -16, LP, -28, LR, 8, HX, -12, Y, -1)
			.k(1.5f, IO).vers(2f, IO, R1);
		SUITES[Geste.ONDE_SCEPTRE.ordinal()] = new Suite(R1).k(.12f, IO, RP, 68, RY, 42, LP, 70, LY, 44, IT, -160, LEAN, -6, Y, -1)
			.k(.24f, SNAP, RP, 96, RY, 6, LP, 96, LY, 6, IT, -90, LEAN, 18, GR, 26, GL, -20, Y, 0).k(1.4f, IO).vers(2f, IO, R1);
	}

	static float ease(int e, float k) {
		return switch (e) {
			case SNAP -> 1 - (float) Math.pow(1 - k, 5);
			case IN -> k * k * k;
			case LIN -> k;
			default -> k < .5f ? 4 * k * k * k : 1 - (float) Math.pow(-2 * k + 2, 3) / 2;
		};
	}

	static float[] lire(Suite s, float t) {
		List<Cle> c = s.cles;
		if (t >= s.duree()) return c.get(c.size() - 1).v().clone();
		for (int i = 0; i < c.size() - 1; i++) {
			Cle a = c.get(i), b = c.get(i + 1);
			if (t >= a.t() && t < b.t()) return melange(a.v(), b.v(), b.t() > a.t() ? ease(b.ease(), (t - a.t()) / (b.t() - a.t())) : 1);
		}
		return c.get(0).v().clone();
	}

	static float[] melange(float[] a, float[] b, float k) { float[] r = new float[N]; for (int i = 0; i < N; i++) r[i] = a[i] + (b[i] - a[i]) * k; return r; }

	// ------------------------------------------------------------ gestes en cours
	private record EnCours(Geste g, long debut) {}
	private static final Map<Integer, EnCours> EN_COURS = new HashMap<>();

	public static void demarrer(Geste.Paquet m) {
		var mc = Minecraft.getInstance();
		if (mc.level == null || m.geste() < 0 || m.geste() >= Geste.values().length) return;
		if (EN_COURS.size() > 64) EN_COURS.clear();
		EN_COURS.put(m.entite(), new EnCours(Geste.values()[m.geste()], mc.level.getGameTime()));
	}

	/** La pose du joueur à cet instant, ou null s'il n'y a rien à changer au jeu. */
	static float[] pose(Player p, float pt) {
		var mc = Minecraft.getInstance();
		if (mc.level == null) return null;
		float maintenant = mc.level.getGameTime() + pt;
		float[] v = null;
		EnCours e = EN_COURS.get(p.getId());
		if (e != null) {
			float t = (maintenant - e.debut()) / 20f;
			Suite s = SUITES[e.g().ordinal()];
			if (t >= 0 && t < s.duree()) v = lire(s, t);
			else EN_COURS.remove(p.getId());
		}
		if (v == null) {
			ItemStack m = p.getMainHandItem();
			if (!(m.getItem() instanceof ArmeItem a)) return null;
			if (a.type == ArmeItem.Type.ESPADON && p.isUsingItem() && p.getUseItem() == m) {        // charge du Fracas
				float u = p.getTicksUsingItem() + pt;
				v = melange(R1, LEVE, ease(IO, Math.min(1, u / 6f)));
				float c = Math.min(1, u / 20f);
				v[Y] -= 4 * c; v[LEAN] -= 6 * c; v[GR] += 12 * c; v[GL] -= 12 * c;
				if (u >= 15) v[SH] = maintenant;                                                    // prêt : l'espadon tremble
			} else if (a.type == ArmeItem.Type.KATANA) {                                          // tenue à deux mains, coup normal coordonné
				float at = p.getAttackAnim(pt);
				if (at > 0) v = melange(RK, COUPE, at < .5f ? ease(SNAP, at / .5f) : 1 - ease(IO, (at - .5f) / .5f));
				else v = RK.clone();
			} else return null;
		}
		if (p.getMainArm() == HumanoidArm.LEFT) {                                                 // gaucher : poses en miroir
			for (int[] x : new int[][] {{RP, LP}, {RY, LY}, {RR, LR}, {GR, GL}}) { float t = v[x[0]]; v[x[0]] = v[x[1]]; v[x[1]] = t; }
			v[TW] = -v[TW];
		}
		return v;
	}

	// ------------------------------------------------------------ 3e personne : le modèle du joueur
	public static void appliquer(HumanoidModel<?> m, LivingEntity ent, float age) {
		if (!(ent instanceof Player p)) return;
		float pt = Mth.clamp(age - p.tickCount, 0, 1);
		float[] v = pose(p, pt);
		if (v == null) return;
		float L = v[LEAN] * Mth.DEG_TO_RAD, tw = v[TW] * Mth.DEG_TO_RAD;
		float cl = Mth.cos(L), sl = Mth.sin(L), ct = Mth.cos(tw), st = Mth.sin(tw);
		float ny = 12 - 12 * cl, nz = -12 * sl;                     // le cou, quand le buste se penche autour des hanches
		m.body.xRot = L; m.body.yRot = tw; m.body.y = ny; m.body.z = nz;
		m.head.y = ny; m.head.z = nz; m.head.xRot += v[HX] * Mth.DEG_TO_RAD;
		m.rightArm.x = -ct * 5; m.rightArm.y = ny + 2 * cl; m.rightArm.z = nz + 2 * sl + st * 5;
		m.leftArm.x = ct * 5; m.leftArm.y = ny + 2 * cl; m.leftArm.z = nz + 2 * sl - st * 5;
		m.rightArm.xRot = -v[RP] * Mth.DEG_TO_RAD + L; m.rightArm.yRot = -v[RY] * Mth.DEG_TO_RAD + tw; m.rightArm.zRot = v[RR] * Mth.DEG_TO_RAD;
		m.leftArm.xRot = -v[LP] * Mth.DEG_TO_RAD + L; m.leftArm.yRot = v[LY] * Mth.DEG_TO_RAD + tw; m.leftArm.zRot = -v[LR] * Mth.DEG_TO_RAD;
		m.rightLeg.xRot -= v[GR] * Mth.DEG_TO_RAD; m.leftLeg.xRot -= v[GL] * Mth.DEG_TO_RAD;
		m.hat.copyFrom(m.head);
	}

	/** L'arme tenue suit l'inclinaison voulue (appelé juste après le placement dans la main). */
	public static void tenue(LivingEntity ent, ItemStack s, HumanoidArm bras, PoseStack ps) {
		if (!(ent instanceof Player p) || bras != p.getMainArm() || s != p.getMainHandItem()) return;
		float[] v = pose(p, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true));
		if (v == null) return;
		ps.translate(0, 0.625f, 0);                                     // pivot dans la main
		if (v[IR] != 0) ps.mulPose(Axis.YP.rotationDegrees(v[IR]));
		if (v[IT] != 40) ps.mulPose(Axis.XP.rotationDegrees(40 - v[IT]));
		ps.translate(0, -0.625f, 0);
	}

	// corps baissé ou soulevé, tremblement
	private static final Set<Integer> DECALES = new HashSet<>();

	public static void avant(RenderPlayerEvent.Pre e) {
		float[] v = pose(e.getEntity(), e.getPartialTick());
		if (v == null || (v[Y] == 0 && v[SH] == 0)) return;
		e.getPoseStack().pushPose();
		float dx = 0, dz = 0;
		if (v[SH] != 0) { dx = Mth.sin(v[SH] * 3.1f) * 0.02f; dz = Mth.cos(v[SH] * 2.3f) * 0.02f; }
		e.getPoseStack().translate(dx, v[Y] / 16f * 0.9375f, dz);
		DECALES.add(e.getEntity().getId());
	}

	public static void apres(RenderPlayerEvent.Post e) { if (DECALES.remove(e.getEntity().getId())) e.getPoseStack().popPose(); }

	// ------------------------------------------------------------ 1re personne : l'arme suit le même geste
	public static final IClientItemExtensions MAIN = new IClientItemExtensions() {
		@Override
		public boolean applyForgeHandTransform(PoseStack ps, LocalPlayer p, HumanoidArm bras, ItemStack pile, float pt, float equipe, float coup) {
			if (bras != p.getMainArm() || pile != p.getMainHandItem()) return false;
			float[] v = pose(p, pt);
			if (v == null) return false;
			int i = bras == HumanoidArm.RIGHT ? 1 : -1;
			ps.translate(i * 0.56f, -0.52f + equipe * -0.6f, -0.72f);     // place de la main dans le jeu
			if (v[SH] != 0) ps.translate(Mth.sin(v[SH] * 3.1f) * 0.012f, Mth.cos(v[SH] * 2.3f) * 0.012f, 0);
			ps.translate(0, 0, -v[LEAN] * 0.004f);                       // on se fend vers l'avant
			// le bras tourne autour de l'épaule (derrière et au-dessus de la main)
			ps.translate(i * 0.05f, 0.15f, 0.55f);
			ps.mulPose(Axis.YP.rotationDegrees(i * v[RY] * 0.8f));
			ps.mulPose(Axis.XP.rotationDegrees((v[RP] - 18) * 0.8f));
			ps.translate(-i * 0.05f, -0.15f, -0.55f);
			// l'arme dans la main
			if (v[IT] != 40) ps.mulPose(Axis.XP.rotationDegrees(v[IT] - 40));
			if (v[IR] != 0) ps.mulPose(Axis.YP.rotationDegrees(i * v[IR]));
			return true;
		}
	};
}

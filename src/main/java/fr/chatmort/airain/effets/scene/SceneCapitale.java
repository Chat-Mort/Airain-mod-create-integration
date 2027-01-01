package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Cite.*;
import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.SceneJugement.Voxels;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : la capitale impériale, d'après l'aperçu validé par Liam le 1er janvier 2027. La plaque se visse, un compas géant trace la ville, elle sort
 * de terre quartier par quartier, les remparts se ferment, six gardiens géants saluent, la couronne murale tombe sur la bannière.
 * Le joueur est à l'origine et regarde vers +z ; l'étendard est en (0, 0, 4.5).
 */
public final class SceneCapitale implements Scene {
	public static final float D = 16, TF = 1.35f, TP = 2.35f, TC0 = 2.6f, TC1 = 4.65f, TM = 8, TS = 9.75f, TMA = 10.15f, TB = 11.1f, TK = 12.3f, TO = 13.15f, FIN = 14.57f;
	/** L'instant où chaque quartier sort de terre, et où chaque gardien géant se lève. */
	public static float quartier(int i) { return 4.85f + i * .44f; }
	public static float garde(int i) { return 8.55f + i * .14f; }

	@Override public float duree() { return D; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return 0; }
	@Override public float voile(float t) { return .96f * S(1.3f, 1.65f, t) * (1 - S(1.75f, 2.15f, t)) + .9f * S(14.25f, 14.55f, t) * (1 - S(14.6f, 15.1f, t)); }
	@Override public float champ(float t) { return .16f * S(1.7f, 2.4f, t) * (1 - S(13.9f, 14.5f, t)); }
	@Override public float secousse(float t) {
		float s = coups(t, new float[] {TF, .08f, 8}, new float[] {TP, .35f, 5}, new float[] {TS, .35f, 5}, new float[] {TK, .7f, 3.4f}); for (int i = 0; i < 6; i++) s = Math.max(s, coups(t, new float[] {quartier(i) + .42f, .3f, 5}));
		return s + .06f * S(4.8f, 5, t) * (1 - S(7.4f, 7.8f, t)) + .05f * S(TC0, TC0 + .2f, t) * (1 - S(TC1 - .1f, TC1, t));
	}
	static final float[] HAUT = {.039f, .031f, .027f}, BAS = {.18f, .11f, .078f}, NUL = {0, 0, 0};
	@Override public Ciel ciel(float t) { return new Ciel(vide(Scene.CAPITALE, t), HAUT, BAS, .7f, 0, .9f * vide(Scene.CAPITALE, t), NUL); }
	/** De 0 (le vrai décor) à 1 (plus rien autour) : le décor s'efface dans le noir. */
	public static float vide(int genre, float t) { return genre == Scene.CAPITALE ? S(1, 1.62f, t) * (1 - S(14.5f, 15.05f, t)) : S(1.05f, 1.72f, t) * (1 - S(14.9f, 15.45f, t)); }

	/** Où la scène mène les yeux de ceux qui la vivent : {vers l'étendard (0 à 1), degrés vers le haut, degrés vers la gauche}. */
	private static final float[][] VUE = {{0, -.1f, 0}, {1.2f, -.24f, 0}, {1.9f, .3f, 0}, {TP, .62f, 0}, {3.6f, .3f, 0}, {TC1, .02f, 0}, {5.6f, .2f, .45f}, {6.4f, .22f, -.15f}, {7.6f, .25f, -.35f}, {8.5f, .12f, .5f}, {TS, .14f, 0}, {10.3f, .15f, 0}, {11.2f, .8f, 0}, {TK + .5f, .88f, 0}, {TO, .4f, 0}, {14.4f, .02f, 0}, {D, -.08f, 0}},
		VUE_ECHO = {{0, -.05f, 0}, {.9f, .3f, 0}, {1.4f, -.1f, 0}, {2.4f, -.34f, 0}, {3.2f, -.38f, .45f}, {4.3f, -.34f, -.25f}, {5.2f, .22f, 0}, {6.9f, .1f, 0}, {7.6f, .15f, 0}, {8.25f, 1.05f, 0}, {8.7f, 1.1f, 0}, {9.3f, .3f, 0}, {10.2f, .22f, .35f}, {11.2f, .3f, 0}, {11.9f, .8f, 0}, {13.2f, .88f, 0}, {13.7f, .35f, 0}, {14.6f, .3f, 0}, {16.4f, -.06f, 0}},
		VUE_SACRE = {{0, -.05f, 0}, {.8f, .22f, 0}, {1.7f, .3f, 0}, {2.6f, .34f, 0}, {4.4f, .36f, 0}, {5.2f, .3f, 0}, {6.4f, .34f, 0}, {7.2f, -.05f, 0}, {9.6f, -.05f, 0}};
	public static float[] vue(int genre, float t) {
		float[][] l = genre == Scene.CAPITALE ? VUE : genre == Scene.CAPITALE_ECHO ? VUE_ECHO : VUE_SACRE; int i = 0; while (i < l.length - 1 && t >= l[i + 1][0]) i++; float[] a = l[i], b = l[Math.min(i + 1, l.length - 1)]; float k = a == b ? 0 : S(a[0], b[0], t), d = l[l.length - 1][0];
		return new float[] {S(0, .7f, t) * (1 - S(d - .9f, d, t)), (float) Math.toDegrees(L(a[1], b[1], k)) * S(0, .5f, t) * (1 - S(d - .9f, d, t)), (float) Math.toDegrees(L(a[2], b[2], k))};
	}

	// ------------------------------------------------------------ étincelles, feux d'artifice, fumées
	private static final Random R = new Random(21);
	private static final Eclat[] ETI; private static final Eclat[][] FEUX = new Eclat[7][96]; private static final Bouffee[] FUM = new Bouffee[36], POU = new Bouffee[42];
	static {
		List<Eclat[]> l = new ArrayList<>(); l.add(gerbe(60, TF, 0, .6f, CC - .5f, 4, 4, .035f, .6f)); l.add(gerbe(120, TP, 0, 2, CC, 7, 7, .05f, .6f)); l.add(gerbe(260, TK, 0, 17.4f, CC, 15, 9, .08f, 1.2f));
		for (int i = 0; i < 6; i++) { float a = (i + .5f) * TAU / 6; l.add(gerbe(70, quartier(i) + .42f, sin(a) * 17, .3f, CC + cos(a) * 17, 14, 9, .07f, .9f)); } ETI = joindre(l);
		for (int i = 0; i < 7; i++) { float t0 = TK + .25f + i * .3f, a = i * 2.4f + .5f; for (int k = 0; k < 96; k++) { float q = k / 96f * TAU, d = (k % 8 < 4 ? 1 : .74f) * (k % 6 == 5 ? .35f : 1); FEUX[i][k] = new Eclat(t0, 0, sin(a) * 17, 21 + i % 3 * 4, CC + cos(a) * 17, cos(q) * 13 * d, sin(q) * 13 * d, (R.nextFloat() - .5f) * 1.5f, -4, 1.1f, .1f, 1.6f); } }
		for (int i = 0; i < 36; i++) { Repere q = CHEMINEES.get(i % CHEMINEES.size()); FUM[i] = new Bouffee(quartier(q.s()) + .6f + i / CHEMINEES.size() * .9f + R.nextFloat() * .5f, 0, q.x(), q.y(), q.z(), R.nextFloat() * .6f, 2.4f + R.nextFloat(), R.nextFloat() * .6f, 1.5f + R.nextFloat(), 2.2f + R.nextFloat(), .85f, .8f, .73f, .3f); }
		for (int i = 0; i < 42; i++) { int s = i % 6; float a = (s + .15f + .7f * R.nextFloat()) * TAU / 6, r = 10 + R.nextFloat() * 17; POU[i] = new Bouffee(quartier(s) + .06f + R.nextFloat() * .3f, 0, sin(a) * r, .4f, CC + cos(a) * r, sin(a) * 2, 1.2f, cos(a) * 2, 3.4f, 1.2f + R.nextFloat() * .5f, .72f, .58f, .41f, .34f); }
	}
	private static final float[] LAI = {.415f, .227f, .063f}, ACI = {.847f, .824f, .769f}, EAC = {.227f, .208f, .173f}, PEAU = {.71f, .54f, .333f}, CHAUD = {1, .788f, .541f};

	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, ff = ex(t, TF, 4), fk = ex(t, TK, 2.2f); boolean vide = t > 1.64f && t < FIN; Jour j = new Jour(CHAUD, 1.05f + 2.5f * fk + 1.2f * ff, .6f, 26, CC - 6);
		plaque(e, w, t, "airain:imperial_plate", M.VOXEL);
		sceauEtendard(w, back((t - TF) / .5f) * (1 - S(4.2f, 4.7f, t)), t * .5f, .9f * (1 - S(4, 4.6f, t)), ff);
		compas(e, w, t);
		if (vide) plan(w, t);
		if (t > 4.8f && t < FIN) ville(w, t, j, fk);
		if (t > TM && t < FIN) gardes(w, t, j, fk);
		if (vide) couronnement(w, t, j, fk);
		// les lumières
		if (fk > .02f) { float h = sommet(t), o = out((t - TK) / .3f); colonne(w, h, .3f + o, 2.4f, 3.2f, 60, t, 1, .81f, .48f, fk * .5f); colonne(w, h, .3f + o, .9f, 1.1f, 60, t, 1, .95f, .82f, fk * .8f); halo(w, 0, h + .8f, CC, 30 * fk, 1, .89f, .63f, fk); }
		if (ff > .02f) halo(w, 0, .9f, CC - .9f, 4 * ff, 1, .69f, .29f, ff);
		float na = vide ? .1f * S(4.8f, 7.5f, t) * (1 - S(13.3f, 14, t)) + .5f * fk : 0; if (na > .01f) lueurSol(w, 0, CC, 35, 1, .68f, .29f, na);
		// la frontière : l'onde part jusqu'à la nouvelle limite de la zone
		frontiere(w, t, TO, 1.5f, 9, e.force, 1, .78f, .4f);
		if (t > 14.4f) { float a = S(14.5f, 15, t) * (1 - S(15.4f, D, t)); for (int i = 0; i < 90; i++) { float p = i / 90f * TAU, q = (i + 1) / 90f * TAU; seg(w, V(sin(p) * 16, .15f, CC + cos(p) * 16), V(sin(q) * 16, .15f, CC + cos(q) * 16), .16f, .16f, 1, .72f, .3f, a, a); } }
		onde(e, w, t, TF, 0, CC, 16, 1, 1, .75f, .38f); onde(e, w, t, TP, 0, CC, 26, 1, 1, .75f, .38f); onde(e, w, t, TS, 0, CC, 46, 1, 1, .75f, .38f); onde(e, w, t, TK, 0, CC, 40, 1, 1, .75f, .38f); onde(e, w, t, TK + .12f, 0, CC, 26, 1, 1, .75f, .38f);
		for (int i = 0; i < 6; i++) { float a = (i + .5f) * TAU / 6; onde(e, w, t, quartier(i) + .42f, sin(a) * 17, CC + cos(a) * 17, 22, 1, 1, .75f, .38f); }
		if (t < 13.5f) for (Bouffee b : FUM) bouffee(w, b, t, 0, 0, 0); for (Bouffee b : POU) bouffee(w, b, t, 0, 0, 0);
		eclats(e, w, ETI, t, 1, .9f, .6f, 1, .5f, .12f, .05f); for (int i = 0; i < 7; i++) if (i % 2 == 1) eclats(e, w, FEUX[i], t, 1, .3f, .16f, 1, .15f, .08f, .16f); else eclats(e, w, FEUX[i], t, 1, .72f, .25f, 1, .45f, .1f, .16f);
	}

	/** La plaque quitte la main, se pose contre le socle et s'y visse. */
	private static void plaque(Etat e, Toile w, float t, String objet, M m) {
		if (t >= TF + .1f) return; Voxels o = e.objet == null ? null : e.objet.apply(objet); if (o == null) return; float k = S(.4f, 1.05f, t); Vector3f a = main(e), b = V(0, .5f, CC - 1.15f), p = a.lerp(b, k, new Vector3f()); p.y += .45f * sin(k * PI);
		if (t > 1.05f) { float q = cl((t - 1.05f) / (TF - 1.05f)); p.z = L(CC - 1.15f, CC - .36f, q * q); }
		Matrix4f r = new Matrix4f().translate(p).rotateY((1 - S(.4f, 1, t)) * .8f).rotateZ(t > .9f ? -S(.95f, TF, t) * TAU * 1.25f : 0); objet(w, o, r, .045f, 1, .12f, .08f, .02f); halo(w, p.x, p.y, p.z, 1.4f, 1, .82f, .48f, (.35f + .4f * S(.4f, 1, t)) * .6f * pres(e, w, p));
	}
	/** La main droite du joueur, là où il est vraiment. */
	static Vector3f main(Etat e) { float d = (float) Math.atan2(-e.lanceur.x, CC - e.lanceur.z), c = cos(d), s = sin(d); return V(e.lanceur.x - .34f * c + .62f * s, e.lanceur.y + 1.15f, e.lanceur.z + .34f * s + .62f * c); }
	private static void sceauEtendard(Toile w, float k, float tour, float op, float ch) {
		if (k < .02f || op < .02f) return; float r = 7.2f, R1 = r * 56 / 44; Matrix4f b = new Matrix4f().translate(0, .06f, CC).rotateX(-PI / 2).scale(k, k, 1); rouage(w, new Matrix4f(b).rotateZ(tour), 44, r / 44, r * .84f, .1f, 0, ch, op); rouage(w, new Matrix4f(b).rotateZ(-tour * 1.6f), 30, r * .62f / 30, r * .5f, .1f, 0, ch, op);
		for (int i = 0; i < 8; i++) { float a = i / 8f * TAU; rouage(w, new Matrix4f(b).translate(cos(a) * R1, sin(a) * R1, 0).rotateZ(a + PI + PI / 12 - 44 / 12f * (tour - a)), 12, r / 44, r * .07f, .1f, 2, ch, op); }
	}

	private static void branche(Toile w, Matrix4f b, float p0) {
		float l = (float) Math.hypot(27 - p0, RV / 2); bloc(w, M.AIRAIN, b, 1.1f, l * .55f, .8f, 0, -l * .3f, 0, LAITON, LAI); lueur(w, M.VOXEL, en(b, 0, -l * .3f, 0, .16f, l * .5f, .9f), false, 1, .94f, .75f, 1); bloc(w, M.AIRAIN, b, 1.5f, .6f, 1.1f, 0, -l * .57f, 0, LAITON, LAI);
		bloc(w, M.AIRAIN, b, .75f, l * .3f, .6f, 0, -l * .7f, 0, LAITON, LAI); bloc(w, M.AIRAIN, b, 1.05f, .4f, .9f, 0, -l * .85f, 0, LAITON, LAI); tourner(w, M.VOXEL, new Matrix4f(b).translate(0, -l, 0).rotateX(-PI / 2), 8, ACI, EAC, 0, 0, .3f, l * .15f, 0, l * .15f);
	}
	/** Le compas de trente blocs : il plante sa pointe sur l'étendard et fait le tour de la ville d'un seul geste. */
	private static void compas(Etat e, Toile w, float t) {
		float fp = ex(t, TP, 4); if (fp > .02f) halo(w, 0, 2.1f, CC, 11 * fp, 1, .87f, .6f, fp); float par = S(TC1 + .1f, TC1 + .9f, t); if (t <= 1.75f || par >= .99f) return;
		float des = 1 - out((t - 1.75f) / (TP - 1.75f)), ouv = S(1.95f, TC0, t) * (1 - par * .7f), a = TAU * S(TC0, TC1, t), dx = RV / 2 * ouv, hy = 2 + (float) Math.sqrt(Math.max(1, 25 * 25 + RV * RV / 4 - dx * dx)), y = hy + des * 46 + par * 50, an = (float) Math.atan2(dx, hy - 2);
		Matrix4f c = new Matrix4f().translate(sin(a) * dx, y, CC + cos(a) * dx).rotateY(a - PI / 2);
		branche(w, new Matrix4f(c).rotateZ(-an), 2); branche(w, new Matrix4f(c).rotateZ(an).scale(1, (float) Math.hypot(dx, hy) / (float) Math.hypot(RV / 2, 27), 1), 0);
		roue(w, new Matrix4f(c).translate(0, 0, -.25f).rotateZ(a * 2 + t), 20, .13f, 1.1f, .5f, 7, .2f); roue(w, new Matrix4f(c).translate(0, 0, -.65f).rotateZ(-a * 3), 12, .11f, .5f, .9f, 5, .2f); bloc(w, M.AIRAIN, c, .5f, 3.6f, .5f, 0, 2.6f, 0, LAITON, LAI); bloc(w, M.AIRAIN, c, 1, .5f, 1, 0, 4.4f, 0, LAITON, LAI);
		if (ouv > .9f) arc(w, c, 64, .19f, 11.2f, .25f, 0, -22, -10, .1f);
		if (t > TC0 && t < TC1 + .05f) { float q0 = (float) Math.floor(t * 40); halo(w, sin(a) * dx * 2, .15f, CC + cos(a) * dx * 2, 7 + 2 * sin(t * 60), 1, .87f, .6f, 1);
			for (int i = 0; i < 26; i++) { float q = hs(i + q0 * 3.1f), b = a - q * .16f, h = hs(i * 7 + q0); trait(w, V(sin(b) * RV, .1f, CC + cos(b) * RV), V(sin(b) * (RV + (h - .5f) * 5), .3f + h * 3.4f, CC + cos(b) * (RV + (h - .5f) * 5)), .14f, .02f, 1, .85f, .5f, 1 - q, 1, .5f, .1f, 0); } }
	}
	/** Le plan de la ville, qui n'apparaît que derrière le crayon du compas. */
	private static void plan(Toile w, float t) {
		float o = 1 - S(13.6f, 14.4f, t); if (t <= TC0 || o <= .01f) return; float a = t >= TC1 ? 6.3f : TAU * S(TC0, TC1, t), f = .9f * ex(t, TC1, 2) + .8f * ex(t, TO, 2.5f) + .9f * S(13.3f, 13.7f, t); int N = 180, K = 4; boolean trace = t < TC1;
		for (int i = 0; i < N; i++) { float g0 = i / (float) N * TAU, g1 = Math.min(a, (i + 1) / (float) N * TAU); if (g0 >= a) break; float h0 = trace ? exp((g0 - a) * 3) : 0, h1 = trace ? exp((g1 - a) * 3) : 0;
			for (int k = 0; k < K; k++) { float r0 = 34f * k / K, r1 = 34f * (k + 1) / K; for (float p = o * (.55f + f) + h1 * 2.2f, z = 1; p > .01f && z < 4; p -= 1, z++) { float d = o * (.55f + f) + h0 * 2.2f - (z - 1), q0 = cl(d), q1 = cl(p);
					for (int c = 0; c < 4; c++) { float g = c == 1 || c == 2 ? g1 : g0, r = c > 1 ? r1 : r0, q = c == 1 || c == 2 ? q1 : q0, x = sin(g) * r, y = cos(g) * r; w.s(M.PLAN_VILLE, x, .07f, CC + y, .5f + x / 68, .5f + y / 68, q, .72f * q, .3f * q, 1); } } }
			if (h1 > .02f) for (int c = 0; c < 4; c++) { float g = c == 1 || c == 2 ? g1 : g0, r = c > 1 ? 32 : 0, q = (c == 1 || c == 2 ? h1 : h0) * .16f; w.s(M.LUM, sin(g) * r, .08f, CC + cos(g) * r, 0, 0, q, .72f * q, .3f * q, 1); } }
	}
	private static float leve(Piece p, float t) { return leve(p.s, (float) p.ord, t); }
	/** La hauteur d'une pièce : elle monte de sous le sol, les plus proches d'abord, et y retourne à la fin. */
	private static float leve(int s, float ord, float t) { float k = out((t - quartier(s) - ord * .3f) / .62f), o = S(0, 1, (t - 13.35f - (1 - ord) * .45f) / .75f); return -22 * (1 - k) - 22 * o * o; }
	private static void ville(Toile w, float t, Jour j, float fk) {
		float[] em = {.11f + .35f * fk, .07f + .2f * fk, .03f + .05f * fk};
		VILLE.va(w, null, j, em, 1, null, (p, o) -> { o[0] = leve(p, t); if (o[0] < -21.5f) o[1] = 0; });
		VITRES.fenetres(w, null, 1, null, (p, o) -> { float u = t - quartier(p.s) - .55f - (float) (p.h0 * .5 + p.ord * .25); o[0] = leve(p, t); o[1] = u > 0 ? 1 + .25f * exp(-u * 6) : 0; });
		for (Repere q : ROUES) { float y = leve(q.s(), (float) q.ord(), t); if (y < -14) continue; Matrix4f m = new Matrix4f().translate(q.x(), q.y() + y, q.z()).rotateY(q.ry()); float r = q.r();
			roue(w, new Matrix4f(m).rotateZ(q.v() * (t * .6f + 2.4f * out((t - quartier(q.s()) - .4f) / 1.4f))), 14, r / 14, r * .5f, .16f, 7, cl(ex(t, quartier(q.s()) + .5f, 2) + .7f * fk));
			disque(w, new Matrix4f(m).translate(0, 0, .1f), r * .5f, 1, .886f, .63f); for (int i = 0; i < 2; i++) { float l = i == 0 ? .75f : .5f; Matrix4f a = new Matrix4f(m).rotateZ(i == 0 ? -t * 1.4f : -t * .24f - 1); lueur(w, M.VOXEL, en(a, 0, r * .2f * l, .16f, .07f, r * .58f * l, .03f), false, .23f, .11f, .06f, 1); } }
		// les remparts courent dans les deux sens et se rejoignent en face
		if (t > TM) MURAILLE.va(w, null, j, em, 1, null, (p, o) -> { float d = (float) (Math.min(p.a, Math.PI * 2 - p.a) / Math.PI), k = back((t - TM - d * .62f) / .42f); o[0] = -12 * (1 - k) - 13 * S(0, 1, (t - 13.5f) / .6f); if (t < TM + d * .62f) o[1] = 0; });
	}
	private static void disque(Toile w, Matrix4f m, float r, float cr, float cg, float cb) { Vector3f q = new Vector3f(); for (int i = 0; i < 24; i += 2) for (int k = 0; k < 4; k++) { float a = (i + k - 1) / 24f * TAU; if (k == 0) m.transformPosition(0, 0, 0, q); else m.transformPosition(cos(a) * r, sin(a) * r, 0, q); w.s(M.VOXEL, q.x, q.y, q.z, 0, 0, cr, cg, cb, 1); } }
	/** Aux six portes, six gardiens géants se lèvent et saluent. */
	private static void gardes(Toile w, float t, Jour j, float fk) {
		for (int i = 0; i < 6; i++) { float t0 = garde(i), o = S(13.5f, 14.1f, t); if (t <= t0 || o >= .99f) continue; float a = i / 6f * TAU, k = out((t - t0) / .7f), sa = S(TS - .16f, TS + .04f, t) * (1 - S(13.1f, 13.5f, t)), l = ex(t, t0 + .75f, 2.2f) + .9f * ex(t, TS, 2.5f), ev = 1 - S(t0 + .55f, t0 + 1, t);
			Pose p = new Pose(); p.a = ev; Pose.p(p.bd, -2.55f * sa, 0, .25f * sa); Pose.p(p.bg, -.15f * sa, 0, -.1f * sa); Pose.p(p.te, -.12f * sa, 0, 0);
			Corps c = geant(w, M.GARDE_CAPITAINE, sin(a) * (RV + 4.5f), -20 * (1 - k) - 20 * o, CC + cos(a) * (RV + 4.5f), a + PI, 6.6f, p, PEAU, j, new float[] {.2f + .16f * l, .14f + .09f * l, .08f + .02f * l}); regard(w, c, 6.6f, 1 - ev, 5 + 7 * l, AMBRE, .3f * (1 - ev) + .5f * l, 22, BRAISE); }
	}
	/** La hauteur du sommet du mât. */
	private static float sommet(float t) { float h = h(t); return L(1.6f, 15.5f, cl(h)) + (h > 1 ? (h - 1) * 9 : 0); }
	private static float reste(float t) { return 1 - S(13.3f, 14, t); }
	private static float h(float t) { return t > TMA ? reste(t) * back((t - TMA) / .95f) : 0; }
	private static final float[][] MAT = {{.34f, 3}, {.29f, 7}, {.24f, 11}, {.19f, 15.5f}};
	/** Le mât s'étire au-dessus des toits, la bannière tombe, et la couronne de remparts vient s'y poser. */
	private static void couronnement(Toile w, float t, Jour j, float fk) {
		float h = h(t), r0 = reste(t), hT = sommet(t), large = Math.max(.01f, S(10.75f, 11.15f, t) * r0); Matrix4f m = new Matrix4f().translate(0, 0, CC + .05f);
		if (h > .01f) { for (int i = 0; i < 4; i++) { float h0 = i > 0 ? MAT[i - 1][1] : 1.6f, top = L(1.6f, MAT[i][1], cl(h)), bas = L(1.6f, h0, cl(h)) - (i > 0 ? .3f : 0), r = MAT[i][0]; fut(w, M.AIRAIN, m, 10, r, r, Math.max(.01f, top - bas), bas, LAITON, LAI); fut(w, M.VOXEL, m, 10, r + .12f, r + .12f, .3f, top - .15f, NUL, new float[] {1, .94f, .75f}); }
			Matrix4f v = new Matrix4f(m).translate(0, hT - 1.1f, -.5f).scale(large, 1, 1); bloc(w, M.AIRAIN, v, 8, .34f, .34f, 0, 0, 0, LAITON, LAI); for (int q = -1; q < 2; q += 2) roue(w, new Matrix4f(m).translate(q * 4.1f * large, hT - 1.1f, -.7f), 10, .06f, .16f, .2f, 0, .2f); }
		if (t > TB) banniere(w, M.BANNIERE_IMPERIALE, hT - 1.2f, CC - .45f, t, back((t - TB) / .5f) * r0, large, 1 + 1.6f * ex(t, TK, 1.6f) + 1.5f * ex(t, TB + .3f, 2), j, new float[] {.17f, .04f, .024f});
		if (t <= 11.25f || r0 <= .02f) return; float kc = cl((t - 11.25f) / (TK - 11.25f)), cy = L(34, hT - .15f, (float) Math.pow(kc, 2.4)), y = t > TK ? hT - .15f + .5f * Math.abs(sin((t - TK) * 9)) * exp(-(t - TK) * 6) : cy, s = Math.max(.01f, L(2.6f, 1.05f, kc) * r0);
		COURONNE.va(w, new Matrix4f().translate(0, y, CC).rotateY(t * 1.1f + (1 - kc) * 5).scale(s), j, new float[] {.3f + .9f * fk, .18f + .6f * fk, .04f + .25f * fk}, 1, null, null);
		float kv = S(TK - .9f, TK - .1f, t) * (1 - S(TK - .05f, TK, t)); if (kv > .01f) for (int i = 0; i < 6; i++) { float a = i / 6f * TAU, l = 2.2f * L(2.6f, 1.05f, kc); Vector3f p = V(sin(a) * RV, 7, CC + cos(a) * RV), q = V(sin(a + t) * l, cy + .8f, CC + cos(a + t) * l); trait(w, p, q, .5f, .1f, 1, .7f, .25f, .35f * kv, 1, .9f, .6f, .6f * kv); trait(w, p, q, .1f, .05f, 1, .95f, .7f, kv, 1, 1, .9f, kv); }
	}

	// ------------------------------------------------------------ communs aux deux capitales
	/** Le mur de lumière qui file jusqu'à la limite de la zone, à « rayon » blocs. */
	static void frontiere(Toile w, float t, float t0, float duree, float h, float rayon, float r, float g, float b) { float k = (t - t0) / duree; if (k <= 0 || k >= 1) return; float R = 2 + (Math.max(40, rayon) - 2) * out(k); tube(w, new Matrix4f().translate(0, 0, CC), R, R, h * (1 - k * .6f), 40, r, g, b, 1 - S(.55f, 1, k)); }
	static void lueurSol(Toile w, float x, float z, float R, float r, float g, float b, float a) { for (int i = 0; i < 4; i++) { float p = i == 0 || i == 3 ? -1 : 1, q = i < 2 ? -1 : 1; w.s(M.HALO_B, x + p * R, .09f, z + q * R, .5f + p / 2, .5f + q / 2, r, g, b, Math.min(1, a)); } }
}

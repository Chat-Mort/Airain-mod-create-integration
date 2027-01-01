package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Cite.V;
import static fr.chatmort.airain.effets.scene.Cite.teinte;
import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.ex;
import static fr.chatmort.airain.effets.scene.SceneTrone.fut;
import static fr.chatmort.airain.effets.scene.SceneTrone.gerbe;
import static fr.chatmort.airain.effets.scene.SceneTrone.halo;
import static fr.chatmort.airain.effets.scene.SceneTrone.joindre;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : l'avant-poste rallumé, d'après l'aperçu validé par Liam le 1er janvier 2027. La charte part par la poste pneumatique, un phare géant se
 * déplie au cœur de l'avant-poste, sa lumière réveille les vraies lampes, et un gardien sort de terre. Jouée dans le vrai décor.
 * Celui qui lit la charte est à l'origine et regarde vers +z ; le phare est en (0, 0, e.force), la trappe du gardien en (0, 0, e.pente).
 */
public final class SceneAvantPoste implements Scene {
	public static final float D = 16.2f, TB = .75f, TG = 1.85f, TM = 3.45f, TD = 6.45f, TF = 7.05f, T0 = 7.35f, T1 = 10.7f, TG0 = 11.35f, TS = 12.55f, TO = 13.9f, TR = 14.35f;
	private static final float HP = 27, A0 = PI + .5f;
	/** L'instant où chaque étage des jambes se déplie, et où chaque anneau de la lentille se pose. */
	public static float etage(int i) { return 3.65f + i * .42f; }
	public static float lentille(int i) { return 5.15f + i * .13f; }

	@Override public float duree() { return D; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return 0; }
	@Override public float voile(float t) { return .34f * S(.2f, 1.2f, t) * (1 - S(T0, T1, t)); }
	@Override public float secousse(float t) { return coups(t, new float[] {TG, .06f, 7}, new float[] {TM, .2f, 4}, new float[] {etage(0) + .3f, .18f, 6}, new float[] {etage(1) + .3f, .18f, 6}, new float[] {etage(2) + .3f, .18f, 6}, new float[] {TD + .25f, .12f, 7}, new float[] {TF, .5f, 3.2f}, new float[] {TS, .16f, 6}, new float[] {TO, .25f, 4}); }
	private static float projecteur(float t) { return S(T1, TG0, t) * (1 - S(TO - .3f, TO, t)); }
	/** La lumière du phare se pose vraiment sur tous les blocs autour. */
	@Override public Ciel ciel(float t) {
		float p = S(T0, T1, t) * (1 - S(15.2f, D, t)), k = .65f * (.03f * S(.2f, 1.5f, t) * (1 - S(15.2f, D, t)) + .26f * p + .3f * ex(t, TF, 2.2f) + .15f * ex(t, TO, 2.4f)) + .12f * (.7f * ex(t, TF, 2.2f) + .3f * p);
		return new Ciel(0, NOIR, NOIR, 0, 0, 0, new float[] {k, .77f * k, .5f * k});
	}
	private static final float[] NOIR = {0, 0, 0};
	/** Où la scène mène les yeux de celui qui lit la charte : {vers le phare (0 à 1), degrés vers le haut, degrés vers la gauche}. */
	private static final float[][] VUE = {{0, .08f, 0}, {1.3f, .05f, 0}, {1.9f, -.3f, 0}, {2.6f, -.12f, 0}, {3.5f, .05f, 0}, {4.6f, .5f, 0}, {5.4f, .78f, 0}, {7, .82f, 0}, {7.8f, .5f, 0}, {8.4f, .22f, .35f}, {9.6f, .2f, -.35f}, {10.9f, .25f, 0}, {11.5f, -.1f, 0}, {13.7f, .02f, 0}, {14.4f, .5f, 0}, {D, .25f, 0}};
	public static float[] vue(float t) { return vue(VUE, t); }
	static float[] vue(float[][] l, float t) {
		int i = 0; while (i < l.length - 1 && t >= l[i + 1][0]) i++; float[] a = l[i], b = l[Math.min(i + 1, l.length - 1)]; float k = a == b ? 0 : S(a[0], b[0], t), d = l[l.length - 1][0], f = 1 - S(d - .9f, d, t);
		return new float[] {S(0, .7f, t) * f, (float) Math.toDegrees(L(a[1], b[1], k)) * S(0, .5f, t) * f, (float) Math.toDegrees(L(a[2], b[2], k))};
	}

	// ------------------------------------------------------------ le tour du faisceau
	private static float avance(float t) { float k = cl((t - T0) / (T1 - T0)); return k * k * (3 - 2 * k) * .45f + k * .55f; }
	private static float angle(float t) { return A0 + avance(t) * (TAU - .5f); }
	private static final float[] TT = new float[200];
	static { for (int i = 0; i < 200; i++) { float q = T0; while (q < T1 && avance(q) * (TAU - .5f) < i / 200f * PI) q += .01f; TT[i] = Math.min(T1, q); } }
	/** L'instant où la lumière passe sur le point (x, z), le phare étant à la distance d. */
	public static float quand(float d, float x, float z) { float a = (float) Math.atan2(x, z - d) - A0; a = (a % PI + PI) % PI; return TT[Math.min(199, (int) (a / PI * 200))]; }

	/** Le gardien qui monte de sa trappe : {hauteur (négative sous terre), visible}. */
	public static float[] gardien(float t) { float mo = S(TG0 + .3f, TS, t); return new float[] {-2.9f * (1 - mo), mo > .01f ? 1 : 0}; }
	static Pose pose(float t) {
		Pose p = new Pose(); float sa = S(12.95f, 13.2f, t) * (1 - S(14, 14.4f, t)), eg = .1f * projecteur(t) + .5f * ex(t, TS, 3); Pose.p(p.bd, -1.75f * sa, -.55f * sa, 0); Pose.p(p.te, .35f * (1 - S(TS - .2f, TS + .2f, t)), 0, 0); p.lueur(eg, .65f * eg, .22f * eg); p.tient = 1 - S(14.4f, 15, t); return p;
	}

	// ------------------------------------------------------------ matières, pièces
	private static final float[] FO = teinte(0x7a4a20), CR = teinte(0xb5aa94);
	/** Une poutre carrée de a à b. */
	static void poutre(Toile w, M m, float l, Vector3f a, Vector3f b, float[] c, float[] em) {
		Vector3f d = b.sub(a, new Vector3f()); float n = d.length(); if (n < .02f) return;
		boite(w, m, new Matrix4f().translate((a.x + b.x) / 2, (a.y + b.y) / 2, (a.z + b.z) / 2).rotate(new Quaternionf().rotationTo(0, 1, 0, d.x / n, d.y / n, d.z / n)).scale(l, n, l), c[0], c[1], c[2], em[0], em[1], em[2]);
	}
	/** Un tore à section carrée, autour de l'axe y de t. */
	private static void tore(Toile w, M m, Matrix4f t, float r, float e, int n, float[] c, float[] em) { tourner(w, m, new Matrix4f(t).rotateX(-PI / 2), n, c, em, r - e, 0, r, -e, r + e, 0, r, e, r - e, 0); }
	private static void toreDebout(Toile w, Matrix4f t, float r, float e, float[] em) { tourner(w, M.AIRAIN, t, 28, LAITON, em, r - e, 0, r, -e, r + e, 0, r, e, r - e, 0); }
	private static void cyl(Toile w, M m, Matrix4f t, float haut, float bas, float h, int n, float x, float y, float z, float[] c, float[] em) { fut(w, m, new Matrix4f(t).translate(x, y - h / 2, z), n, bas, haut, h, 0, c, em); }
	private static Vector3f pied(int i, boolean haut) { float a = (i + .5f) / 4 * TAU, r = haut ? 4.3f : 10.4f; return V(sin(a) * r, haut ? HP : 0, cos(a) * r); }

	private static final float[][] OMBRES = {{2.1f, 8.2f}, {-1.9f, 11.2f}, {7.5f, 15}, {-8, 16.5f}, {3.4f, -7.5f}, {-3.6f, -6}, {11, 30}, {-10, 33}}, MATS = {{-3.1f, 9.5f}, {3.1f, 9.5f}, {-3.1f, 14.5f}, {3.1f, 14.5f}};
	private static final Eclat[] ETI, LAMPE; private static final Eclat[][] FEUX = new Eclat[8][]; private static final Bouffee[] VAP = new Bouffee[46]; private static final Eclat[] PIECES = gerbe(50, 0, 0, 0, 0, 2.4f, 7, .07f, 1);
	static {
		Random R = new Random(29); List<Eclat[]> l = new ArrayList<>(); l.add(gerbe(40, TG, 0, 1.5f, 2.5f, 1.4f, 4, .03f, .6f)); ETI = joindre(l);
		// celles du phare se comptent à partir de son pied
		l.clear(); for (int j = 0; j < 3; j++) for (int i = 0; i < 4; i++) { Vector3f p = pied(i, false).lerp(pied(i, true), (j + 1) / 3f); l.add(gerbe(18, etage(j) + .3f, p.x, p.y, p.z, 4, 3, .06f, .7f)); } l.add(gerbe(70, TM, 0, .3f, 0, 10, 8, .07f, .9f)); l.add(gerbe(120, TF, 0, HP + 4.5f, 0, 16, 9, .1f, 1.2f)); LAMPE = joindre(l);
		for (int i = 0; i < 8; i++) { FEUX[i] = new Eclat[34]; for (int k = 0; k < 34; k++) FEUX[i][k] = new Eclat(.05f + R.nextFloat() * .25f, 0, (R.nextFloat() - .5f) * .6f, R.nextFloat() * 1.9f, (R.nextFloat() - .5f) * .5f, (R.nextFloat() - .5f) * 2.4f, 1 + R.nextFloat() * 3.4f, (R.nextFloat() - .5f) * 2.4f, -1.5f, .7f + R.nextFloat() * .8f, .05f, 0); }
		for (int i = 0; i < 46; i++) { float a = R.nextFloat() - .5f, b = R.nextFloat() - .5f, c = R.nextFloat();
			if (i < 10) VAP[i] = new Bouffee(TG + .05f * i, 0, 0, 1.5f, 2.5f, a * 1.2f, 1.5f + c, b * 1.2f, .5f, 1.1f, .91f, .86f, .8f, .34f);
			else if (i < 34) { int j = (i - 10) / 8; Vector3f p = pied(i % 4, false).lerp(pied(i % 4, true), (j + 1) / 3f); VAP[i] = new Bouffee(etage(j) + .3f, 1, p.x, p.y, p.z, a * 5, c * 1.5f, b * 5, 2.6f, 1.5f, .91f, .86f, .8f, .34f); }
			else VAP[i] = new Bouffee(TG0 + .35f + c * .3f, 2, (R.nextFloat() - .5f) * 2, .2f, (R.nextFloat() - .5f) * 2, a * 3, 1 + R.nextFloat(), b * 3, 1.1f, 1.3f, .91f, .86f, .8f, .34f); }
	}
	private static final Eclat[] TRAPPE = gerbe(40, TS, 0, .2f, 0, 3.5f, 3.5f, .04f, .6f);

	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t, cz = e.force, zg = e.pente, ff = ex(t, TF, 2.2f), al = S(TF, TF + .15f, t) * (1 - S(TR, TR + .5f, t)), pl = S(T0, T1, t), fo = ex(t, TO, 2.4f), a = angle(t), proj = projecteur(t), g = .25f * pl + .8f * ff + .3f * proj + .3f * fo;
		float[] ld = {.3f + .5f * g, .16f + .28f * g, .035f + .07f * g}, fe = {.16f + .25f * g, .07f + .12f * g, .016f + .03f * g}, cr = {.08f + .4f * g, .065f + .33f * g, .04f + .2f * g};
		lampes(e, w, t, fo); charte(e, w, t, ld, fe, cr); phare(e, w, t, ld, fe, cr, ff, al, a); lumieres(e, w, t, ff, al, fo, a, proj);
		ombres(e, w, t); mats(e, w, t, ld, fe); gardien(e, w, t, proj, ld);
		// la frontière : le dernier éclat part jusqu'aux limites de la zone protégée
		float q = (t - TO) / 1.15f; if (q > 0 && q < 1) { float r = L(4, e.limite, out(q)); tube(w, new Matrix4f().translate(0, 0, cz), r, r, 5 + 4 * (1 - q), 60, 1, .72f, .31f, .9f * (1 - q * q)); }
		float[][] on = {{TM, cz, 26}, {TF, cz, 50}, {TF + .15f, cz, 36}, {TS, zg, 9}, {TO, cz, 64}, {TO + .15f, cz, 54}}; for (float[] o : on) { float u = t - o[0]; if (u > 0 && u < 1.1f) choc(e, w, 0, o[1], u * o[2], 1, .78f, .45f, 1 - u / 1.1f); }
		for (Bouffee b : VAP) bouffee(w, b, t, 0, b.lien() == 2 ? haut(e, 0, zg) : 0, b.lien() == 1 ? cz : b.lien() == 2 ? zg : 0);
		etincelles(w, ETI, t, 0, 0, 0, 1, .9f, .6f, 1, .45f, .1f, .05f); etincelles(w, LAMPE, t, 0, 0, cz, 1, .9f, .6f, 1, .45f, .1f, .05f); etincelles(w, TRAPPE, t, 0, haut(e, 0, zg), zg, 1, .9f, .6f, 1, .45f, .1f, .05f);
	}

	/** Les vraies lampes et les vraies vitres se rallument au passage de la lumière, en grésillant. */
	private static void lampes(Etat e, Toile w, float t, float fo) {
		if (t < T0) return; float fin = 1 - S(15.4f, D, t); Matrix4f m = new Matrix4f();
		for (float[] b : e.lampes) { float u = t - quand(e.force, b[0], b[2]) - .03f - hs(b[0] * 3.1f + b[2] * 7.7f) * .12f; if (u < 0 || b[3] > 1) continue;
			float v = ((1 + 1.3f * exp(-u * 5)) * (u < .16f ? (int) Math.floor(u * 40) % 2 == 1 ? 1 : .25f : 1) * (1 + .05f * sin(t * 7 + b[0])) + .5f * fo) * fin, l = b[3] > .5f ? .5f : .34f, s = 1.02f; if (v < .01f) continue;
			if (b[3] < .5f) lueur(w, M.LUM, m.translation(b[0], b[1], b[2]).rotateY(-e.tour).scale(s), false, Math.min(1, v * l), Math.min(1, v * l * .77f), Math.min(1, v * l * .42f), 1);
			else { Vector3f p = V(b[0], b[1], b[2]); float k = SceneTrone.pres(e, w, p); halo(w, p.x, p.y, p.z, 2.6f * v, 1, .77f, .42f, .6f * v * k); halo(w, p.x, p.y, p.z, .9f * v, 1, .93f, .75f, .8f * v * k); } }
		for (float[] b : e.bannieres) { float f = ex(t, quand(e.force, b[0], b[2]) + .05f, 3); if (f < .03f) continue; halo(w, b[0], b[1], b[2], 5 * f, 1, .8f, .42f, .8f * f); for (int i = 0; i < 5; i++) { float y = b[1] + 1.2f - i * .6f; Vector3f d = new Vector3f(w.droite).mul(.9f * f + .5f); seg(w, V(b[0] - d.x, y, b[2] - d.z), V(b[0] + d.x, y, b[2] + d.z), .03f, .03f, 1, .8f, .4f, f * .6f, f * .6f); } }
		for (float[] b : e.comptoirs) { float h = quand(e.force, b[0], b[2]) + .1f; if (t > h && t < h + 2) etincelles(w, PIECES, t - h, b[0], b[1] + .6f, b[2], 1, .85f, .35f, 1, .55f, .1f, .05f); }
	}

	/** La charte monte, la borne de la poste pneumatique l'avale, et la capsule file vers le centre. */
	private static void charte(Etat e, Toile w, float t, float[] ld, float[] fe, float[] cr) {
		float k = S(.05f, .5f, t), m = S(1.45f, TG, t), cz = e.force; Vector3f o = e.lanceur;
		if (t < TG + .02f && e.objet != null) { Vector3f p = V(-.35f, 1.3f, .5f).lerp(V(-.4f, 2.35f, .25f), k); if (e.moi) p.lerp(V(-.35f, 1.75f, 1.1f), 1 - m); p.add(o); p.lerp(V(0, 1.5f, 2.5f), m * m); p.y += .55f * sin(m * PI); float s = (.7f + .5f * k) * (1 - .65f * m);
			objet(w, e.objet.apply("airain:imperial_charter"), new Matrix4f().translate(p).rotateZ(m * 5).rotateY(.25f * sin(t * 3) * (1 - m) + PI).rotateX(-.2f * (1 - k)).scale(s), .05f, 1.4f, .12f + .2f * k, .1f + .15f * k, .04f + .05f * k); halo(w, p.x, p.y, p.z, 1.7f * s, 1, .87f, .6f, (.25f + .35f * k) * SceneTrone.pres(e, w, p)); }
		float b = t > TB ? back((t - TB) / .5f) : 0, y = haut(e, 0, 2.5f) - 1.5f * (1 - b) - 1.8f * S(T1 - .5f, T1, t);
		if (b > .01f && t < T1) { Matrix4f q = new Matrix4f().translate(0, y, 2.5f).scale(1, 1 + .12f * ex(t, TG, 7) * sin((t - TG) * 40), 1);
			cyl(w, M.VOXEL, q, .42f, .5f, .16f, 8, 0, .08f, 0, FO, fe); cyl(w, M.AIRAIN, q, .3f, .3f, .9f, 12, 0, .6f, 0, LAITON, ld); cyl(w, M.VOXEL, q, .36f, .36f, .08f, 12, 0, .35f, 0, FO, fe); cyl(w, M.VOXEL, q, .36f, .36f, .08f, 12, 0, .95f, 0, FO, fe); cyl(w, M.AIRAIN, q, .46f, .2f, .36f, 12, 0, 1.22f, 0, LAITON, ld); cyl(w, M.VOXEL, q, .49f, .49f, .05f, 12, 0, 1.4f, 0, CR, cr);
			fut(w, M.VOXEL, new Matrix4f(q).translate(0, .66f, -.29f).rotateX(-PI / 2), 16, .17f, .17f, .05f, 0, CR, cr); float ai = 1.2f - 2.4f * S(TG, TG + .5f, t) + .1f * sin(t * 30) * S(TG, TG + .3f, t); boite(w, M.VOXEL, new Matrix4f(q).translate(0, .66f, -.36f).rotateZ(ai).translate(0, .06f, 0).scale(.025f, .12f, .02f), FO[0], FO[1], FO[2], .1f, .03f, 0); }
		float kc = (t - TG - .1f) / (TM - TG - .15f), fin = cz - 9, z0 = 2.9f; int nt = Math.max(4, Math.round((fin - z0) / 1.1f)); float lz = (fin - z0) / nt;
		if (t > TG && t < T1 + .6f) for (int i = 0; i < nt; i++) { float u = kc * 1.06f - i / (float) nt + .1f, q = (u > 0 ? back(u / .13f) : 0) * (1 - S(T1 - .5f + i * .05f, T1 - .3f + i * .05f, t)); if (q < .01f) continue; float z = z0 + (i + .5f) * lz; Matrix4f m1 = new Matrix4f().translate(0, haut(e, 0, z) + .22f, z).scale(q, q, 1), c = new Matrix4f(m1).rotateX(PI / 2);
			if (i % 2 == 0) cyl(w, M.AIRAIN, c, .2f, .2f, lz * .98f, 10, 0, 0, 0, LAITON, ld); else tube(w, new Matrix4f(c).translate(0, -lz / 2, 0), .2f, .2f, lz, 1, 1, .9f, .69f, .3f); for (int s = -1; s < 2; s += 2) cyl(w, M.VOXEL, c, .27f, .27f, .1f, 10, 0, s * lz * .45f, 0, FO, fe); bloc(w, M.VOXEL, m1, .3f, .16f, .16f, 0, -.16f, 0, FO, fe); }
		if (kc > 0 && kc < 1) { float z = L(z0, fin, kc), y1 = haut(e, 0, z) + .3f; halo(w, 0, y1, z, 1.5f + .3f * sin(t * 50), 1, .88f, .63f, 1); Vector3f p = V(0, y1, L(z0, fin, Math.max(0, kc - .22f))); w.ruban(p, V(0, y1, z), .02f, .2f, 0, 0, 0, 1, .85f, .5f); }
	}

	private static float ouvre(float t, int j) { float q = (t - etage(j)) / .34f; return (q <= 0 ? 0 : q < 1 ? q * q * (1.15f - .15f * q) : 1) * (1 - S(TR + .15f + (2 - j) * .28f, TR + .6f + (2 - j) * .28f, t)); }
	private static final float[][] ANN = {{9.6f, 8.6f, 30}, {18.3f, 6.5f, 24}, {HP, 5.3f, 20}};
	private static Vector3f sur(Vector3f p, Vector3f q, float v) { return p.lerp(q, v, new Vector3f()).add(-p.x * .12f * sin(v * PI), .6f, -p.z * .12f * sin(v * PI)); }
	private static float hauteur(float t) { return (ouvre(t, 0) + ouvre(t, 1) + ouvre(t, 2)) / 3 * HP + .6f; }

	/** Le phare : quatre jambes télescopiques, trois couronnes dentées, la lentille anneau par anneau, le dôme. */
	private static void phare(Etat e, Toile w, float t, float[] ld, float[] fe, float[] cr, float ff, float al, float a) {
		if (t < TM - .05f || t > TR + 1.35f) return; float cz = e.force, sk = (t > TM ? back((t - TM) / .5f) : 0) * (1 - S(TR + .9f, TR + 1.35f, t)), sw = t * (.3f + 1.2f * S(TM, TF, t)), sch = .5f * ff + .35f * ex(t, TM, 3);
		if (sk > .02f) { float r = 9.5f, R1 = r * 56 / 44; Matrix4f b = new Matrix4f().translate(0, .06f, cz).rotateX(-PI / 2).scale(sk, sk, 1); rouage(w, new Matrix4f(b).rotateZ(sw), 44, r / 44, r * .84f, .1f, 0, sch, 1); rouage(w, new Matrix4f(b).rotateZ(-sw * 1.6f), 30, r * .62f / 30, r * .5f, .1f, 0, sch, 1);
			for (int i = 0; i < 8; i++) { float q = i / 8f * TAU; rouage(w, new Matrix4f(b).translate(cos(q) * R1, sin(q) * R1, 0).rotateZ(q + PI + PI / 12 - 44 / 12f * (sw - q)), 12, r / 44, r * .07f, .1f, 2, sch, 1); } }
		float[] o = {ouvre(t, 0), ouvre(t, 1), ouvre(t, 2)}; float h3 = (o[0] + o[1] + o[2]) / 3; Matrix4f B = new Matrix4f().translate(0, 0, cz); Vector3f C = V(0, 0, cz);
		for (int i = 0; i < 4; i++) { Vector3f P = pied(i, false), Q = pied(i, true), P2 = pied((i + 1) % 4, false), Q2 = pied((i + 1) % 4, true); float s = 0;
			cyl(w, M.VOXEL, B, 1.5f, 2, .8f, 8, P.x, .4f - (1 - S(TM, TM + .3f, t)) - 1.2f * S(TR + .9f, TR + 1.3f, t), P.z, FO, fe);
			for (int j = 0; j < 3; j++) { float l = new float[] {1.5f, 1.15f, .8f}[j], f = s + o[j] / 3; if (o[j] > .02f) { Vector3f A = sur(P, Q, s).add(C), b = sur(P, Q, f).add(C); float d = Math.min(.5f, .06f / o[j]); poutre(w, M.AIRAIN, l, A, b, LAITON, ld); poutre(w, M.VOXEL, l * 1.35f, A, A.lerp(b, d, new Vector3f()), FO, fe); poutre(w, M.VOXEL, l * 1.35f, b.lerp(A, d, new Vector3f()), b, FO, fe); } s = f; }
			for (int j = 0; j < 4; j++) { float z = S(.9f, 1, o[(j >> 1) + 1]); if (z < .02f) continue; float u = j < 2 ? .36f : .68f, v = u + .27f; Vector3f A = sur(P, Q, j % 2 == 1 ? v : u).add(C), b = sur(P2, Q2, j % 2 == 1 ? u : v).add(C), m = A.add(b, new Vector3f()).mul(.5f); poutre(w, M.VOXEL, .22f, m.lerp(A, z, new Vector3f()), m.lerp(b, z, new Vector3f()), FO, fe); } }
		for (int i = 0; i < 3; i++) { float z = S(etage(i) + .3f, etage(i) + .55f, t) * (t < TR ? 1 : o[i]); if (z < .01f) continue; float r = ANN[i][1]; int n = (int) ANN[i][2]; rouage(w, new Matrix4f(B).translate(0, Math.min(ANN[i][0], .6f + h3 * HP), 0).scale(t < TR ? L(1.5f, 1, z) : z).rotateX(-PI / 2).rotateZ((i % 2 == 1 ? -1 : 1) * t * (.5f + 1.5f * al)), n, r / n, r * .8f, .5f, 0, .5f * ff + .2f * al, 1); }
		float lk = S(etage(2) + .05f, etage(2) + .3f, t) * (1 - .75f * S(TR + .55f, TR + 1.2f, t)); if (lk < .01f || h3 < .02f) return;
		Matrix4f la = new Matrix4f(B).translate(0, hauteur(t), 0).scale(lk); cyl(w, M.AIRAIN, la, 5.2f, 4.4f, .7f, 8, 0, .35f, 0, LAITON, ld); cyl(w, M.VOXEL, la, 5.4f, 5.4f, .16f, 8, 0, .74f, 0, CR, cr);
		for (int i = 0; i < 16; i++) { float q = i / 16f * TAU; bloc(w, M.VOXEL, la, .12f, 1.1f, .12f, sin(q) * 4.9f, 1.3f, cos(q) * 4.9f, FO, fe); } tore(w, M.AIRAIN, new Matrix4f(la).translate(0, 1.85f, 0), 4.9f, .09f, 32, LAITON, ld);
		// la lentille : dix anneaux de verre qui s'emboîtent
		float[] ve = {Math.min(1, .28f + .6f * al), Math.min(1, .2f + .55f * al), Math.min(1, .1f + .4f * al)};
		for (int i = 0; i < 10; i++) { float z = cl((t - lentille(i)) / .2f), r_ = S(TR - .02f * i, TR + .35f - .02f * i, t); if (z < .01f || r_ > .99f) continue; float u = (i - 4.5f) / 5, r = 3.1f * (float) Math.sqrt(1 - u * u * .72f), y = 1.5f + i * .62f; Matrix4f q = new Matrix4f(la).translate(0, L(y + 9, y, z * z) * (1 - r_) + 1.4f * r_, 0).scale(L(1.35f, 1, z)); tore(w, M.VOXEL, q, r, .2f, 24, CR, ve); tore(w, M.AIRAIN, new Matrix4f(q).translate(0, .28f, 0), r + .06f, .07f, 24, LAITON, ld); }
		float ms = S(5.1f, 5.5f, t) * (1 - S(TR, TR + .35f, t)); if (ms > .02f) { Matrix4f mo = new Matrix4f(la).rotateY(a).scale(1, ms, 1); for (int i = 0; i < 8; i++) { float q = (i + .5f) / 8 * TAU; bloc(w, M.VOXEL, mo, .2f, 6.6f, .2f, sin(q) * 3.45f, 4.3f, cos(q) * 3.45f, FO, fe); }
			for (int i = 0; i < 2; i++) { Matrix4f q = new Matrix4f(mo).rotateY(i * PI).translate(0, 4.3f, 3.5f); toreDebout(w, q, 1.9f, .16f, ld); toreDebout(w, q, 1.3f, .1f, ld); toreDebout(w, q, .7f, .08f, ld); image(w, M.HALO_B, q, 3.4f, 1, .9f, .69f, .35f + .5f * al); } }
		float dk = cl((t - TD) / .28f); if (dk > 0) { Matrix4f q = new Matrix4f(la).translate(0, L(20, 7.9f, dk * dk) - 6.2f * S(TR, TR + .35f, t), 0).rotateY((1 - out((t - TD - .1f) / .6f)) * 5); cyl(w, M.VOXEL, q, 4.3f, 4.6f, .5f, 8, 0, 0, 0, FO, fe); cyl(w, M.AIRAIN, q, 3.2f, 4.3f, 1.3f, 8, 0, .9f, 0, LAITON, ld); cyl(w, M.AIRAIN, q, 1.3f, 3.2f, 1.5f, 8, 0, 2.3f, 0, LAITON, ld); cyl(w, M.VOXEL, q, 1.45f, 1.45f, .25f, 8, 0, 3.1f, 0, CR, cr); cyl(w, M.VOXEL, q, .5f, 1.1f, .9f, 8, 0, 3.65f, 0, FO, fe); cyl(w, M.VOXEL, q, .05f, .16f, 3, 6, 0, 5.5f, 0, CR, cr); rouage(w, new Matrix4f(q).translate(0, 5, 0).rotateZ(t * 3), 14, .07f, .5f, .16f, 0, .2f, 1); }
	}

	/** La lampe, ses deux faisceaux de cent blocs, et leur trace au sol. */
	private static void lumieres(Etat e, Toile w, float t, float ff, float al, float fo, float a, float proj) {
		float cz = e.force, zg = e.pente, ly = hauteur(t) + 4.3f, pu = 1 + .05f * sin(t * 31), am = t < TF ? .35f : al;
		if (t > TF ? al > .01f : t > 6.75f && sin(t * 90) > 0) { halo(w, 0, ly, cz, (20 + 44 * ff + 40 * fo) * am, 1, .7f, .31f, .6f * am); halo(w, 0, ly, cz, (7 + 22 * ff + 14 * fo) * am * pu, 1, .95f, .82f, am); }
		if (t > 6.6f && t < TF + .1f) for (int i = 0; i < 4; i++) { float q = i / 4f * TAU; foudre(w, V(sin(q) * 3, ly + (i % 2 == 1 ? 2 : -2), cz + cos(q) * 3), V(0, ly, cz), (float) Math.floor(t * 26) + i, .9f, 1, .8f, .4f, 1.6f, 1.3f, 9); }
		if (t < TF || al < .01f) return; float lg = S(TF, TF + .25f, t);
		for (int i = 0; i < 2; i++) { float k = i == 1 ? 1 - S(T1 - .3f, T1, t) : 1, rx = .13f, l = lg, pr = i == 1 ? 0 : proj; if (k < .01f) continue; if (pr > 0) { rx = L(.13f, (float) Math.atan2(ly, cz - zg), pr); l = L(1, (float) Math.hypot(cz - zg, ly) / 104, pr); } float f = al * k * (1 + .7f * ff), s = L(1, .38f, pr);
			// en fin de course, le faisceau vise le gardien : on ramène son angle vers le joueur
			float az = a + i * PI; if (pr > 0) { float d = (PI - az) % TAU; if (d > PI) d -= TAU; if (d < -PI) d += TAU; az += d * pr; }
			Matrix4f m = new Matrix4f().translate(0, ly, cz).rotateY(az).rotateX(rx).scale(s, s, Math.max(.01f, l)).rotateX(PI / 2); tube(w, m, 1.7f, 8.5f, 104, 7, 1, .76f, .4f, .44f * f * (1 - .2f * pr)); tube(w, m, .9f, 4.2f, 104, 7, 1, .94f, .78f, .6f * f * (1 - .25f * pr)); }
		nappe(e, w, a, al * (1 - proj) * (1 + ff));
	}
	private static void nappe(Etat e, Toile w, float a, float k) {
		if (k < .01f) return; float[] R = {4, 7, 10, 13, 17, 22, 28, 34, 40, 48, 58, 74}; int n = 10; float[] h = new float[4];
		for (int c = 0; c < 2; c++) for (int i = -n; i < n; i++) for (int j = 0; j < R.length - 1; j++) { boolean ok = true; for (int q = 0; q < 4 && ok; q++) { float d = (i + (q == 1 || q == 2 ? 1 : 0)) / (float) n * .42f, r = R[j + (q > 1 ? 1 : 0)], b = a + c * PI + d; h[q] = r > 40 ? 0 : e.sol.y(sin(b) * r, e.force + cos(b) * r); ok = !Float.isNaN(h[q]) && Math.abs(h[q] - h[0]) < 1.05f; } if (!ok) continue;
			for (int q = 0; q < 4; q++) { float d = (i + (q == 1 || q == 2 ? 1 : 0)) / (float) n * .42f, r = R[j + (q > 1 ? 1 : 0)], b = a + c * PI + d, f = exp(-d * d * (40 + r * 1.6f)) * S(4, 13, r) * (1 - S(30, 74, r)) * k * .9f; w.s(M.LUM, sin(b) * r, h[q] + .12f, e.force + cos(b) * r, 0, 0, Math.min(1, f), Math.min(1, .62f * f), Math.min(1, .3f * f), 1); } }
	}

	/** Les ombres des monstres qui hantaient l'avant-poste : la lumière les brûle. */
	private static void ombres(Etat e, Toile w, float t) {
		float ap = S(.3f, 1.4f, t); if (ap < .02f || t > T1 + 2) return; float ec = (e.force) / 24;
		for (int i = 0; i < 8; i++) { float x = OMBRES[i][0], z = OMBRES[i][1] * ec, h = quand(e.force, x, z), u = t - h, y = e.sol.y(x, z); if (Float.isNaN(y)) continue;
			etincelles(w, FEUX[i], u, x, y, z, 1, .75f, .35f, 1, .3f, .05f, .05f); if (u > .55f) continue; float f = u > 0 ? 1.4f * S(0, .2f, u) : 0, s = (u > 0 ? 1 - .5f * S(.25f, .55f, u) : 1) * ap, mar = .25f * sin(t * 3 + i), bras = u > 0 ? -2.6f : -1.45f; float[] em = {f, .5f * f, .12f * f};
			Matrix4f m = new Matrix4f().translate(x + .2f * sin(t * .7f + i * 2), y, z + .25f * cos(t * .5f + i)).rotateY((float) Math.atan2(-x, -z) + .5f * sin(t * .4f + i)).scale(s);
			partie(w, M.VOXEL, m, 8, 12, 4, 0, 18, 0, CO_, em, 1); partie(w, M.VOXEL, new Matrix4f(m).translate(0, 1.5f, 0).rotateX(u > 0 ? -.4f : 0), 8, 8, 8, 0, 4, 0, PE, em, 1); for (int c = -1; c < 2; c += 2) { partie(w, M.VOXEL, new Matrix4f(m).translate(c * .375f, 1.4f, 0).rotateX(bras), 4, 12, 4, 0, -4, 0, PE, em, 1); partie(w, M.VOXEL, new Matrix4f(m).translate(c * .125f, .75f, 0).rotateX(c * mar), 4, 12, 4, 0, -6, 0, JA, em, 1); }
			if (u <= 0) for (int c = -1; c < 2; c += 2) partie(w, M.VOXEL, new Matrix4f(m).translate(0, 1.5f, 0), 1.6f, 1, .4f, c * 2, 4, 4, NOIR, ROUGE, 1); }
	}
	private static final float[] PE = {.2f, .34f, .17f}, CO_ = {.08f, .28f, .3f}, JA = {.13f, .12f, .32f}, ROUGE = {.9f, .18f, .08f};

	// ------------------------------------------------------------ les quatre bannières de l'allée
	/** L'engrenage des bannières, pixel par pixel. */
	private static final String[] ROUAGE = {"....##....", ".#.####.#.", "..######..", ".###..###.", "###....###", "###....###", ".###..###.", "..######..", ".#.####.#.", "....##...."};
	/** Quatre mâts sortent le long de l'allée, toile ternie ; au passage de la lumière elle prend tes couleurs. e.donnees = {gardien, fond, second fond, ornement}. */
	private static void mats(Etat e, Toile w, float t, float[] ld, float[] fe) {
		float k = back((t - .5f) / .7f) * (t > .5f ? 1 : 0) * (1 - S(TR + .5f, TR + 1.3f, t)); if (k < .02f) return; float ec = (e.force - 9) / 15; float[][] neuf = {teinte(e.donnees.length > 1 ? e.donnees[1] : 0x1f6a78), teinte(e.donnees.length > 2 ? e.donnees[2] : 0x123f4a), teinte(e.donnees.length > 3 ? e.donnees[3] : 0xf0c04a)}, vieux = {teinte(0x5b5148), teinte(0x3d362f), teinte(0x7c6a50)};
		for (float[] b : MATS) { float x = b[0], z = b[1] * ec, y = e.sol.y(x, z), h = quand(e.force, x, z) + .05f, f = ex(t, h, 3); if (Float.isNaN(y)) continue; y -= 5.6f * (1 - k); Matrix4f m = new Matrix4f().translate(x, y, z); bloc(w, M.VOXEL, m, .16f, 5.4f, .16f, 0, 2.7f, 0, FO, fe); bloc(w, M.AIRAIN, m, 1.9f, .14f, .14f, 0, 5.15f, -.1f, LAITON, ld);
			toile(w, x, y + 5.1f, z - .14f, t, t > h ? .5f + 1.4f * f : .5f, t > h ? neuf : vieux, new float[] {.06f + .9f * f, .05f + .65f * f, .04f + .3f * f}); if (f > .05f && f < 1) for (int i = 0; i < 5; i++) { float yy = y + 5 - i * .7f; seg(w, V(x - .9f * f - .6f, yy, z - .3f), V(x + .9f * f + .6f, yy, z - .3f), .03f, .03f, 1, .8f, .4f, f * .5f, f * .5f); } }
	}
	private static void toile(Toile w, float x, float y, float z, float t, float v, float[][] c, float[] em) {
		int nu = 16, nv = 32; float W = 1.5f, H = 3; Vector3f p = new Vector3f(), n = new Vector3f(0, .15f, w.oeil.z < z ? -1 : 1).normalize(); float[] l = {lumiere(n, 0), lumiere(n, 1), lumiere(n, 2)};
		for (int i = 0; i < nu; i++) for (int j = 0; j < nv; j++) { float pointe = 25 + Math.abs(i - 7.5f) * .9f; if (j > pointe) continue; boolean or = i == 0 || i == nu - 1 || j == 0 || j > pointe - 1 || i == 2 && j > 1 && j < pointe - 3 || i == nu - 3 && j > 1 && j < pointe - 3 || j == 2 && i > 1 && i < nu - 2, bord = i < 2 || i > nu - 3 || j < 2; int gx = i - 3, gy = j - 7; boolean mo = gx >= 0 && gx < 10 && gy >= 0 && gy < 10 && ROUAGE[gy].charAt(gx) == '#'; float[] q = or || mo ? c[2] : bord ? c[1] : c[0]; float o = (i + j) % 5 == 0 && !mo ? .92f : 1;
			for (int s = 0; s < 4; s++) { float a = (i + (s == 1 || s == 2 ? 1 : 0)) / (float) nu, b = (j + (s > 1 ? 1 : 0)) / (float) nv, k = (float) Math.pow(b, 1.2), X = (a - .5f) * W; p.set(x - X, y - b * H, z - v * H * .05f * k * (sin(t * 2.4f + b * 5 + X * 1.1f) + .4f * sin(t * 4.1f + b * 9 - X * 2))); w.s(M.VOXEL, p.x, p.y, p.z, 0, 0, Math.min(1, q[0] * o * l[0] + em[0]), Math.min(1, q[1] * o * l[1] + em[1]), Math.min(1, q[2] * o * l[2] + em[2]), 1); } }
	}

	/** La trappe s'ouvre sous le projecteur, et le gardien (le vrai, dessiné par le jeu) monte prendre son poste. */
	private static void gardien(Etat e, Toile w, float t, float proj, float[] ld) {
		float zg = e.pente, sol = haut(e, 0, zg), tp = S(TG0, TG0 + .35f, t) * (1 - S(13.2f, 13.6f, t)), ly = hauteur(t) + 4.3f;
		if (tp > .02f) { for (int i = 0; i < 24; i += 2) for (int c = 0; c < 4; c++) { float q = (i + c - 1) / 24f * TAU, r = c == 0 ? 0 : 1.5f * tp; w.s(M.VOXEL, cos(q) * r, sol + .1f, zg + sin(q) * r, 0, 0, .02f, .012f, .008f, 1); }
			rouage(w, new Matrix4f().translate(0, sol + .11f, zg).rotateX(-PI / 2).scale(back(tp), back(tp), 1).rotateZ(t * 1.6f), 24, .07f, 1.45f, .14f, 0, .15f, 1); for (int i = 0; i < 8; i++) { float q = i / 8f * TAU + tp * .5f, r = .75f + 1.35f * tp; bloc(w, M.AIRAIN, new Matrix4f().translate(sin(q) * r, sol + .14f, zg + cos(q) * r).rotateY(q).scale(tp), 1.2f, .06f, 1.25f, 0, 0, 0, LAITON, ld); } }
		float[] g = gardien(t); if (g[1] > 0) { float o = S(TS - .1f, TS + .15f, t) * (1 - S(15.2f, D, t)); if (o > .01f) regard(w, new Corps(0, sol + g[0], zg, PI, 1, pose(t)), 1, o, 5, AMBRE, .6f * o, 22, BRAISE); }
		float sv = t > T1 ? proj : 0; if (sv < .01f) return; Vector3f d = V(0, ly, e.force - zg).normalize(); Matrix4f m = new Matrix4f().translate(0, sol + .05f, zg).rotate(new Quaternionf().rotationTo(0, 1, 0, d.x, d.y, d.z)); tube(w, m, 2.5f, .9f, 30, 6, 1, .83f, .54f, .24f * sv); tube(w, m, 1.3f, .5f, 30, 4, 1, .94f, .78f, .16f * sv); SceneGardien.nappe(e, w, 0, zg, 8, 1, .81f, .53f, .6f * sv);
	}
}

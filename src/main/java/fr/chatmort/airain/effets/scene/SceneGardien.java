package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;

import java.util.Random;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.SceneJugement.Terre;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : les grands moments des gardiens d'airain, d'après l'aperçu validé par Liam le 31 décembre 2026 : le réveil, le canon, la bobine Tesla.
 * L'origine est aux pieds du gardien ; il regarde vers +z (réveil, bobine, promotions) ou vers -z (canon). Les deux promotions sont dans SceneSacre.
 * La pose du gardien est calculée ici et reprise par GardienRenderer : le vrai modèle joue la scène.
 */
public final class SceneGardien {
	private SceneGardien() {}

	// ============================================================ LE CORPS DU GARDIEN
	/** Ce que la scène demande au modèle : angles de chaque pièce, assise (a), hauteur, balancement, recul, lueur du métal. */
	public static final class Pose {
		public float a, y, rx, rz, glisse, fut, echelle = 1, tient = 1;
		public final float[] te = new float[3], bd = new float[3], bg = new float[3], jd = new float[3], jg = new float[3], emi = new float[3];
		public boolean arcs;
		static void p(float[] f, float x, float y, float z) { f[0] = x; f[1] = y; f[2] = z; }
		public void lueur(float r, float g, float b) { p(emi, r, g, b); }
	}
	/** La pose assise du gardien en panne, pièce par pièce (tête, bras droit, bras gauche, jambe droite, jambe gauche). */
	private static final float[][] ASSIS = {{.75f, .25f, 0}, {-.35f, 0, .12f}, {-.2f, 0, -.18f}, {-1.45f, .2f, 0}, {-1.45f, -.2f, 0}};
	/** Angle final d'une pièce : n = 0 tête, 1 bras droit, 2 bras gauche, 3 jambe droite, 4 jambe gauche. */
	public static float angle(Pose p, int n, int axe) { return ASSIS[n][axe] * p.a + (n == 0 ? p.te : n == 1 ? p.bd : n == 2 ? p.bg : n == 3 ? p.jd : p.jg)[axe]; }

	static final int TE = 0, BD = 1, BG = 2, JD = 3, JG = 4, CO = 5;
	private static final float[][] PIVOT = {{0, -7, -2}, {0, -7, 0}, {0, -7, 0}, {-4, 11, 0}, {5, 11, 0}, {0, -7, 0}};
	/** Les pièces du gardien dans le repère de la scène : on y accroche les lumières, la vapeur, les étoffes. Points en pixels du modèle. */
	public static final class Corps {
		final Matrix4f[] m = new Matrix4f[6];
		Corps(float x, float y, float z, float cap, float taille, Pose p) {
			Matrix4f b = new Matrix4f().translate(x, y, z).rotateY(cap).scale(taille).translate(0, 0, -p.glisse).rotateX(p.rx).rotateY(PI).rotateZ(p.rz).translate(0, 1.5f - .8f * p.a + p.y, 0).rotateZ(PI).scale(1 / 16f);
			for (int i = 0; i < 6; i++) { m[i] = new Matrix4f(b).translate(PIVOT[i][0], PIVOT[i][1], PIVOT[i][2]); if (i < 5) m[i].rotateZYX(angle(p, i, 2), angle(p, i, 1), angle(p, i, 0)); }
		}
		Vector3f pt(int n, float x, float y, float z) { return m[n].transformPosition(x, y, z, new Vector3f()); }
	}
	static Corps corps(Etat e, Pose p) { return new Corps(e.gardien.x, e.gardien.y, e.gardien.z, e.gCap, e.echelle * p.echelle, p); }

	/** Un pixel de la peau du gardien : sa pièce, ses quatre coins, sa normale, sa place dans l'image (128 × 128). */
	public record Texel(int piece, float[] p, float nx, float ny, float nz, float u, float v, float du, float dv) {}
	private static Texel[] texels;
	/** Le golem découpé pixel par pixel, pour qu'une nouvelle peau puisse gagner le corps peu à peu. */
	public static Texel[] texels() {
		if (texels != null) return texels;
		float[][] B = {{TE, -4, -12, -5.5f, 8, 10, 8, 0, 0, 0}, {TE, -1, -5, -7.5f, 2, 4, 2, 24, 0, 0}, {CO, -9, -2, -6, 18, 12, 11, 0, 40, 0}, {CO, -4.5f, 10, -3, 9, 5, 6, 0, 70, .5f}, {BD, -13, -2.5f, -3, 4, 30, 6, 60, 21, 0}, {BG, 9, -2.5f, -3, 4, 30, 6, 60, 58, 0}, {JD, -3.5f, -3, -3, 6, 16, 5, 37, 0, 0}, {JG, -3.5f, -3, -3, 6, 16, 5, 60, 0, 0}};
		var l = new java.util.ArrayList<Texel>();
		for (float[] k : B) { int n = (int) k[0]; float w = k[4], h = k[5], d = k[6], U = k[7], V = k[8], s = k[9], a = k[1] - s, b = k[2] - s, c = k[3] - s, A = k[1] + w + s, H = k[2] + h + s, C = k[3] + d + s;
			face(l, n, a, b, c, A - a, 0, 0, 0, H - b, 0, 0, 0, -1, U + d, V + d, w, h);
			face(l, n, a, b, C, 0, 0, c - C, 0, H - b, 0, -1, 0, 0, U, V + d, d, h);
			face(l, n, A, b, c, 0, 0, C - c, 0, H - b, 0, 1, 0, 0, U + d + w, V + d, d, h);
			face(l, n, A, b, C, a - A, 0, 0, 0, H - b, 0, 0, 0, 1, U + 2 * d + w, V + d, w, h);
			face(l, n, a, b, C, A - a, 0, 0, 0, 0, c - C, 0, -1, 0, U + d, V, w, d);
			face(l, n, a, H, C, A - a, 0, 0, 0, 0, c - C, 0, 1, 0, U + d + w, V, w, d); }
		return texels = l.toArray(new Texel[0]);
	}
	private static void face(java.util.List<Texel> l, int n, float x, float y, float z, float ux, float uy, float uz, float vx, float vy, float vz, float nx, float ny, float nz, float u, float v, float w, float h) {
		int I = Math.round(w), J = Math.round(h);
		for (int i = 0; i < I; i++) for (int j = 0; j < J; j++) { float[] p = new float[12];
			for (int k = 0; k < 4; k++) { float a = (i + (k == 1 || k == 2 ? 1 : 0)) / (float) I, b = (j + (k > 1 ? 1 : 0)) / (float) J; p[k * 3] = x + ux * a + vx * b; p[k * 3 + 1] = y + uy * a + vy * b; p[k * 3 + 2] = z + uz * a + vz * b; }
			l.add(new Texel(n, p, nx, ny, nz, (u + i) / 128, (v + j) / 128, 1 / 128f, 1 / 128f)); }
	}

	// ============================================================ CE QUE LE MODÈLE DEMANDE À LA SCÈNE
	/** La scène en cours d'un gardien : role 0 = c'est lui, 1 et plus = un voisin qui reçoit la Force ou le soin. */
	public record Jeu(int genre, float t, int role, float cap, float tourne, Pose pose, Etat e) {
		/** 0 : l'ancienne peau ; 1 : la nouvelle est en train de gagner le corps ; 2 : la nouvelle. */
		public int peau() { return role != 0 ? 2 : genre == Scene.CAPITAINE ? t < SceneSacre.T3 ? 0 : t < SceneSacre.T3 + 1.05f ? 1 : 2 : genre == Scene.ECHO ? t < 5.7f ? 0 : t < 7 ? 1 : 2 : 2; }
		public boolean nouvelle(Texel x, float[] ecart) { return SceneSacre.nouvelle(this, x, ecart); }
		/** Reste de mousse sur le gardien qu'on réveille. */
		public float mousse() { return role == 0 && genre == Scene.REVEIL ? 1 - S(1.7f, 3.6f, t) : 0; }
		/** Une pièce d'ornement : {visible, décalage en pixels, hauteur, lueur rouge, verte, bleue}. */
		public float[] piece(String n) { return role == 0 ? SceneSacre.piece(genre, t, n) : null; }
	}
	/** Jusqu'où le corps est tenu dans la direction de la scène (0 : il se tourne comme il veut). */
	static float tourne(int genre, float t, float duree) {
		return switch (genre) { case Scene.REVEIL -> 1 - S(8.7f, 9.3f, t); case Scene.REPARATION -> 1 - S(2.9f, 3.4f, t); case Scene.CANON -> S(0, .2f, t) * (1 - S(TT + .4f, TT + .8f, t)); case Scene.CAPITAINE, Scene.ECHO -> S(0, .4f, t) * (1 - S(duree - .8f, duree - .1f, t)); default -> 0; };
	}
	static Pose pose(int genre, float t, Etat e) {
		return switch (genre) { case Scene.REVEIL -> Reveil.pose(t, new Pose()); case Scene.REPARATION -> SceneReparation.pose(t); case Scene.CANON -> Canon.pose(t, new Pose()); case Scene.TESLA -> Tesla.pose(t, Tesla.retour(e), new Pose()); case Scene.CAPITAINE -> SceneSacre.Capitaine.pose(t, new Pose()); default -> SceneSacre.Echo.pose(t, e, new Pose()); };
	}

	// ============================================================ outils communs
	private static final Random AL = new Random(53);
	static float al() { return AL.nextFloat(); }
	static final float[] ZERO = {0, 0, 0}, LAITON = {1, 1, 1}, SOMBRE = {.48f, .29f, .125f};
	static float[] c(float r, float g, float b) { return new float[] {r, g, b}; }
	static float[] mix(float[] a, float[] b, float k) { return c(L(a[0], b[0], k), L(a[1], b[1], k), L(a[2], b[2], k)); }

	/** Un solide tourné autour de z : profil = suite de {rayon, z}, l'extérieur à droite du sens de la marche. n = nombre de pans. */
	static void tourner(Toile w, M mat, Matrix4f t, int n, float[] c, float[] em, float... profil) {
		Vector3f[] p = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()}; Vector3f d = new Vector3f(), v = new Vector3f(); float lo = 0;
		for (int j = 0; j + 3 < profil.length; j += 2) { float r0 = profil[j], z0 = profil[j + 1], r1 = profil[j + 2], z1 = profil[j + 3], l = (float) Math.hypot(r1 - r0, z1 - z0); if (l < 1e-5f) continue;
			for (int i = 0; i < n; i++) { float a0 = i / (float) n * TAU, a1 = (i + 1) / (float) n * TAU, am = (a0 + a1) / 2;
				t.transformPosition(cos(a0) * r0, sin(a0) * r0, z0, p[0]); t.transformPosition(cos(a1) * r0, sin(a1) * r0, z0, p[1]); t.transformPosition(cos(a1) * r1, sin(a1) * r1, z1, p[2]); t.transformPosition(cos(a0) * r1, sin(a0) * r1, z1, p[3]);
				t.transformDirection(d.set(cos(am) * (z1 - z0), sin(am) * (z1 - z0), r0 - r1)).normalize(); if (w.oeil.sub(r0 > r1 ? p[0] : p[3], v).dot(d) <= 0) continue;
				float r = Math.min(1, c[0] * lumiere(d, 0) + em[0]), g = Math.min(1, c[1] * lumiere(d, 1) + em[1]), b = Math.min(1, c[2] * lumiere(d, 2) + em[2]), R = Math.max(r0, r1);
				for (int k = 0; k < 4; k++) w.s(mat, p[k].x, p[k].y, p[k].z, (k == 1 || k == 2 ? a1 : a0) * R, lo + (k > 1 ? l : 0), r, g, b, 1); }
			lo += l; }
	}
	/** Une plaque découpée (contour convexe dans le plan x, y), épaisse de -e à +e. */
	static void decoupe(Toile w, Matrix4f t, float e, float[] c, float[] em, float... xy) {
		int n = xy.length / 2; Vector3f[] p = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()}; Vector3f d = new Vector3f(), v = new Vector3f();
		for (int f = 0; f < 2; f++) { float z = f == 0 ? e : -e; t.transformPosition(xy[0], xy[1], z, p[0]); t.transformDirection(d.set(0, 0, f == 0 ? 1 : -1)).normalize(); if (w.oeil.sub(p[0], v).dot(d) <= 0) continue;
			for (int i = 1; i + 1 < n; i++) { t.transformPosition(xy[i * 2], xy[i * 2 + 1], z, p[1]); t.transformPosition(xy[i * 2 + 2], xy[i * 2 + 3], z, p[2]); p[3].set(p[2]); quad(w, p, d, c, em); } }
		for (int i = 0; i < n; i++) { int j = (i + 1) % n; float dx = xy[j * 2] - xy[i * 2], dy = xy[j * 2 + 1] - xy[i * 2 + 1]; t.transformPosition(xy[i * 2], xy[i * 2 + 1], -e, p[0]); t.transformPosition(xy[j * 2], xy[j * 2 + 1], -e, p[1]); t.transformPosition(xy[j * 2], xy[j * 2 + 1], e, p[2]); t.transformPosition(xy[i * 2], xy[i * 2 + 1], e, p[3]);
			t.transformDirection(d.set(dy, -dx, 0)).normalize(); if (w.oeil.sub(p[0], v).dot(d) <= 0) continue; quad(w, p, d, c, em); }
	}
	private static void quad(Toile w, Vector3f[] p, Vector3f d, float[] c, float[] em) { for (Vector3f q : p) w.s(M.VOXEL, q.x, q.y, q.z, 0, 0, Math.min(1, c[0] * lumiere(d, 0) + em[0]), Math.min(1, c[1] * lumiere(d, 1) + em[1]), Math.min(1, c[2] * lumiere(d, 2) + em[2]), 1); }
	/** Une boîte d'airain ou de couleur, centrée en (x, y, z), de côtés (l, h, p). */
	static void bloc(Toile w, M m, Matrix4f t, float l, float h, float p, float x, float y, float z, float[] c, float[] em) { boite(w, m, en(t, x, y, z, l, h, p), c[0], c[1], c[2], em[0], em[1], em[2]); }
	/** Une roue dentée de l'aperçu : k = chaleur (-0,2 éteinte, 1 brûlante), op = opacité. */
	static void rouage(Toile w, Matrix4f t, int n, float mo, float ri, float ep, int fen, float k, float op) {
		if (op <= .02f) return; float o = w.op; w.op = Math.min(1, op);
		roue(w, t, n, mo, ri, ep, fen, 0, n, false, Math.max(0, .26f + .62f * k), Math.max(0, .13f + .29f * k), .03f + .06f * Math.max(0, k), null); w.op = o;
	}
	/** Le sceau d'engrenages posé au sol : grande roue, roue intérieure, huit satellites. */
	static void sceau(Etat e, Toile w, float r, float k, float tour, float op, float ch) {
		if (k < .02f || op < .02f) return; float R1 = r * 56 / 44, sol = haut(e, 0, 0);
		Matrix4f b = new Matrix4f().translate(0, sol + .05f, 0).rotateX(-PI / 2).scale(k, k, 1);
		rouage(w, new Matrix4f(b).rotateZ(tour), 44, r / 44, r * .84f, .1f, 0, ch, op); rouage(w, new Matrix4f(b).rotateZ(-tour * 1.6f), 30, r * .62f / 30, r * .5f, .1f, 0, ch, op);
		for (int i = 0; i < 8; i++) { float a = i / 8f * TAU; rouage(w, new Matrix4f(b).translate(cos(a) * R1, sin(a) * R1, 0).rotateZ(a + PI + PI / 12 - 44 / 12f * (tour - a)), 12, r / 44, r * .07f, .1f, 2, ch, op); }
	}
	static float haut(Etat e, float x, float z) { float y = e.sol.y(x, z); return Float.isNaN(y) ? 0 : y; }
	/** Une nappe de lumière au sol, de largeur l. */
	static void nappe(Etat e, Toile w, float x, float z, float l, float r, float g, float b, float a) { if (a > .01f && l > .1f) tapis(e, w, M.HALO_B, x, z, l / 2, 0, .05f, r, g, b, q -> a); }
	/** Un cercle fin dans le plan x, y de « t ». */
	static void rond(Toile w, Matrix4f t, float R, float l, int n, float r, float g, float b, float a) {
		if (a <= .01f) return; Vector3f p = t.transformPosition(R, 0, 0, new Vector3f()), q = new Vector3f();
		for (int i = 1; i <= n; i++) { float k = i / (float) n * TAU; t.transformPosition(cos(k) * R, sin(k) * R, 0, q); seg(w, p, q, l, l, r, g, b, a, a); p.set(q); }
	}
	/** Un éclair ramifié de a à b ; gr change vingt-quatre fois par seconde. */
	static void foudre(Toile w, Vector3f a, Vector3f b, float gr, float al, float r, float g, float bl, float am, float l, int n) {
		if (al <= .01f) return; Vector3f p = new Vector3f(a), q = new Vector3f(), d = new Vector3f();
		for (int i = 1; i <= n; i++) { a.lerp(b, i / (float) n, q); if (i < n) q.add((hs(gr * 31 + i * 7) - .5f) * am, (hs(gr * 17 + i * 3) - .5f) * am * .7f, (hs(gr * 13 + i * 5) - .5f) * am);
			seg(w, p, q, 1.6f * l, 1.6f * l, r, g, bl, al * .14f, al * .14f); seg(w, p, q, .5f * l, .5f * l, r, g, bl, al * .55f, al * .55f); seg(w, p, q, .17f * l, .17f * l, 1, 1, 1, al, al);
			if (i < n - 2 && hs(gr + i * 9.7f) > .68f) { d.set(q).add((hs(i + gr) - .5f) * am * 2, (hs(i * 2 + gr) - .6f) * am * 1.6f, (hs(i * 3 + gr) - .5f) * am * 2); seg(w, q, d, .35f * l, .03f, r, g, bl, al * .8f, 0); }
			p.set(q); }
	}
	/** Une bouffée de vapeur, de fumée ou de poussière. lien : 0 place fixe, sinon point du corps qu'elle suit. */
	record Bouffee(float t, int lien, float x, float y, float z, float vx, float vy, float vz, float s, float vie, float r, float g, float b, float o) {}
	static void bouffee(Toile w, Bouffee d, float t, float ox, float oy, float oz) {
		float a = t - d.t; if (a <= 0 || a >= d.vie) return; float k = (1 - exp(-2.2f * a)) / 2.2f, l = d.s * (.4f + 1.6f * out(a / d.vie));
		w.image(M.FUMEE, ox + d.x + d.vx * k, oy + d.y + d.vy * k + .25f * a * a, oz + d.z + d.vz * k, l, l, d.r, d.g, d.b, d.o * S(0, .08f, a) * (1 - a / d.vie));
	}
	/** Une motte ou un éclat qui saute, retombe et roule. */
	record Motte(float t, float x, float y, float z, float vx, float vy, float vz, float s, float w, float vie, float pl) {}
	/** Place la motte dans m, ou rend faux si elle n'est pas là. (ox, oz) : le lieu, sol : sa hauteur. */
	static boolean motte(Motte d, float t, float ox, float sol, float oz, Matrix4f m) {
		float a = t - d.t; if (a <= 0 || a > d.vie) return false; float y = d.y + d.vy * a - 11 * a * a, bas = d.s * .4f, s = d.s * (1 - S(d.vie * .75f, d.vie, a)); if (s < .01f) return false;
		m.translation(ox + d.x + d.vx * a, sol + Math.max(bas, y), oz + d.z + d.vz * a).rotate(new Quaternionf().rotationAxis(d.w * (y <= bas * 1.02f ? .6f : a), .55f, .77f, .33f)).scale(s * d.pl, s, s * d.pl); return true;
	}
	static final float[] VAPEUR = {.91f, .86f, .8f};
	/** Les yeux et le cœur du gardien, accrochés au modèle. */
	static void regard(Toile w, Corps c, float ech, float oy, float ty, float[] cy, float oc, float tc, float[] cc) {
		for (int s = -2; s <= 2; s += 4) { Vector3f p = c.pt(TE, s, -6.5f, -6.2f); w.image(M.HALO_B, p.x, p.y, p.z, ty / 16 * ech, ty / 16 * ech, cy[0], cy[1], cy[2], oy); }
		Vector3f p = c.pt(CO, 0, 3.5f, -8); w.image(M.HALO_B, p.x, p.y, p.z, tc / 16 * ech, tc / 16 * ech, cc[0], cc[1], cc[2], oc);
	}
	static final float[] AMBRE = {1, .69f, .25f}, BRAISE = {1, .54f, .16f};
	/** Un anneau de choc au sol : d = son diamètre. */
	static void choc(Etat e, Toile w, float x, float z, float d, float r, float g, float b, float a) { if (a > .01f) anneau(e, w, x, z, d / 2, .1f, r, g, b, a); }

	// ============================================================ 1. LE RÉVEIL
	public static final float[] CRANS = {1.7f, 2.3f, 2.9f};
	public static final float T_CHAUDIERE = 3.5f, T_POING = 7.25f, T_LIBRE = 8.8f, D_REVEIL = 9.4f;
	public static final float[] A_COUPS = {4.15f, 4.6f, 5.05f, 5.5f};
	static final class Reveil implements Scene {
		private static final float T0 = T_CHAUDIERE, TS = T_POING; private static final float[] K = CRANS;
		private static final Eclat[] E0 = new Eclat[26], EK = new Eclat[102], EB = new Eclat[130], ES = new Eclat[120];
		private static final Motte[] MO = new Motte[60];
		private static final Bouffee[] VA = new Bouffee[110];
		private static final float[][] RB = new float[26][5];
		// les jointures d'où sort la vapeur, à chaque à-coup : pièce, x, y, z
		private static final float[][][] JT = {{{JD, 0, 4, 0}, {JG, 0, 4, 0}}, {{CO, -6, 10, -3}, {CO, 6, 10, -3}}, {{BD, -11, 0, 0}, {BG, 11, 0, 0}}, {{TE, -4, -3, 0}, {TE, 4, -3, 0}}};
		static {
			for (int i = 0; i < E0.length; i++) E0[i] = new Eclat(.42f, 0, .1f, 1.15f, .5f, al() * 4 - 2, al() * 3, 1 + al() * 3, -19, .3f + al() * .4f, .04f, 0);
			for (int i = 0; i < EK.length; i++) { float a = al() * TAU; EK[i] = new Eclat(K[i / 34] + .08f, 0, cos(a) * .3f, 1, -.6f, cos(a) * (2 + al() * 3), 1 + al() * 4, -1 + sin(a) * 3, -19, .4f + al() * .5f, .028f, 0); }
			for (int i = 0; i < EB.length; i++) { float a = al() * TAU, b = al() * PI * .5f; EB[i] = new Eclat(T0 + al() * .7f, 0, cos(a) * .5f, 1.2f, sin(a) * .4f, cos(a) * cos(b) * 7, 2 + sin(b) * 8, sin(a) * cos(b) * 7, -19, .5f + al() * .8f, .03f, 0); }
			for (int i = 0; i < ES.length; i++) { float a = al() * TAU; ES[i] = new Eclat(TS, 0, -.9f + cos(a) * .3f, .1f, 1.2f + sin(a) * .3f, cos(a) * (4 + al() * 8), 1 + al() * 6, sin(a) * (4 + al() * 8), -19, .4f + al() * .7f, .03f, 0); }
			for (int i = 0; i < MO.length; i++) { int j = i % 4; float a = al() * TAU; MO[i] = new Motte(j < 3 ? K[j] + .06f + al() * .1f : T0 + al() * .6f, cos(a) * .6f, .5f + al() * 1.4f, sin(a) * .45f, cos(a) * (1.5f + al() * 3), 1.5f + al() * 3, sin(a) * (1.5f + al() * 3), .07f + al() * .12f, al() * 10 - 5, 1.2f + al() * .8f, 1); }
			for (int i = 0; i < VA.length; i++) { float a = al() * TAU;
				if (i < 64) { float f = 2.5f + al() * 3; VA[i] = new Bouffee(A_COUPS[i % 4] + al() * .25f, 1 + i % 4 * 2 + (i >> 2) % 2, 0, 0, 0, ((i >> 2) % 2 == 0 ? 1 : -1) * f, .5f, (i >> 2) % 2 == 0 ? .4f : -.4f, .5f + al() * .6f, .8f + al() * .6f, .91f, .86f, .8f, .55f); }
				else if (i < 92) VA[i] = new Bouffee(T0 + al() * .8f, 0, cos(a) * .5f, .6f + al() * 1.2f, sin(a) * .4f, cos(a) * 3, 1.5f + al() * 2, sin(a) * 3, .8f + al(), 1.2f + al(), .91f, .86f, .8f, .5f);
				else VA[i] = new Bouffee(TS + al() * .1f, 0, -.9f + cos(a), .3f, 1.2f + sin(a), cos(a) * 7, .6f, sin(a) * 7, 1 + al(), 1 + al() * .6f, .71f, .6f, .45f, .4f); }
			for (float[] r : RB) { r[0] = al() * TAU; r[1] = al() * 2 - .6f; r[2] = 3 + al() * 5; r[3] = al() * 14 - 7; }
		}
		@Override public float duree() { return D_REVEIL; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return 0; }
		@Override public float voile(float t) { return .42f * S(.6f, 1.2f, t) * (1 - .6f * S(T0, T0 + .4f, t)) * (1 - S(7.6f, 9, t)); }
		@Override public float secousse(float t) { return coups(t, new float[] {.42f, .05f, 9}, new float[] {1.38f, .1f, 8}, new float[] {K[0] + .12f, .06f, 8}, new float[] {K[1] + .12f, .09f, 8}, new float[] {K[2] + .12f, .12f, 8}, new float[] {T0, .18f, 2.2f},
			new float[] {4.31f, .09f, 8}, new float[] {4.76f, .09f, 8}, new float[] {5.21f, .09f, 8}, new float[] {5.66f, .09f, 8}, new float[] {TS, .42f, 4}); }

		private static float crans(float t) { return back((t - K[0]) / .26f) + back((t - K[1]) / .26f) + back((t - K[2]) / .26f); }
		private static float leve(float t) { float s = 0; float[] p = {.4f, .3f, .18f, .12f}; for (int i = 0; i < 4; i++) s += p[i] * back((t - A_COUPS[i]) / .34f); return s; }
		private static float chaleur(float t) { return cl(crans(t) / 3) * .6f + .4f * S(T0, T0 + .15f, t); }
		private static float feu(float t) { return t > T0 ? exp(-(t - T0) * 3) : 0; }
		static Pose pose(float t, Pose p) {
			float e = leve(t), ch = chaleur(t), fT = feu(t), tr = 0; p.a = 1 - Math.min(1.04f, e);
			if (t > 1.6f && t < 4) { for (float k : K) if (t > k) tr = Math.max(tr, exp(-(t - k) * 7)); if (t > T0) tr = Math.max(tr, 1 - S(3.5f, 4.1f, t)); tr *= .02f * sin(t * 70); }
			float le = S(6.55f, 7, t) * (1 - S(7.12f, TS, t)), ab = S(7.12f, TS, t) * (1 - S(7.9f, 8.7f, t)), rg = t > 5.6f ? .12f * sin((t - 5.6f) * 3.4f) * (1 - S(6.3f, 6.8f, t)) : 0;
			p.rz = tr + (e > 0 && e < 1 ? .05f * sin(t * 34) * (1 - Math.abs(2 * e - 1)) : 0); p.rx = .16f * ab;
			Pose.p(p.te, -.18f * le + .35f * ab - .1f * S(5.5f, 5.7f, t) * (1 - S(6, 6.4f, t)), rg * 3, 0); Pose.p(p.bd, -2.7f * le - 1.15f * ab, 0, .1f * le); Pose.p(p.bg, .35f * ab, 0, -.1f * le); Pose.p(p.jd, -.35f * ab, 0, 0); Pose.p(p.jg, .3f * ab, 0, 0);
			p.lueur(.1f * ch + .5f * fT, .05f * ch + .25f * fT, .01f); p.tient = 1 - S(8.6f, 9.2f, t); return p;
		}
		@Override public void dessiner(Etat e, Toile w) {
			float t = e.t, kt = crans(t), ch = chaleur(t), pu = t > T0 ? .85f + .15f * sin(t * 9) : 1, fT = feu(t), sol = haut(e, 0, 0), fin = 1 - S(8.8f, 9.4f, t);
			Pose p = pose(t, new Pose()); Corps c = corps(e, p); float gy = (1.72f - .8f * Math.max(0, p.a)); Matrix4f m = new Matrix4f(); Vector3f q = new Vector3f(), r = new Vector3f();
			float oy = S(5.55f, 5.65f, t) * (.7f + .3f * S(5.75f, 5.8f, t));
			regard(w, c, 1, oy * fin, 5 + 16 * exp(-Math.max(0, t - 5.75f) * 4) * oy, AMBRE, ch * pu * .75f * fin, 10 + 16 * ch + 40 * fT, BRAISE);
			// la clé de remontage ; un mur dans son dos : elle se dresse au lieu de s'y enfoncer
			float en = S(.8f, 1.05f, t), ins = out((t - 1.1f) / .28f);
			if (en > .01f && t < TS) {
				float d = Math.min(2.6f, Math.max(0, t - T0)), rot = -kt * PI / 2 + d * 26 - 4.5f * d * d, ec = .55f + .45f * back(en), dresse = 1.25f * (1 - cl((e.arriere - 1.2f) / 2)); w.op = en;
				float ne = 1 - S(.8f, 1.5f, t); float[] em = c(.34f + .9f * ne, .2f + .6f * ne, .05f + .4f * ne);
				Matrix4f k = new Matrix4f().translate(0, gy, -.42f).rotateX(dresse).translate(0, 0, -1.7f * (1 - ins)).rotateZ(rot).scale(ec);
				for (int s = -1; s < 2; s += 2) tourner(w, M.AIRAIN, new Matrix4f(k).translate(s * 1.02f, 0, -2.4f), 24, LAITON, em, .55f, .03f, .6f, 0, .98f, 0, 1.03f, .05f, 1.03f, .31f, .98f, .36f, .6f, .36f, .55f, .33f, .55f, .03f);
				bloc(w, M.AIRAIN, k, .75f, .75f, .5f, 0, 0, -2.2f, LAITON, em); tourner(w, M.AIRAIN, new Matrix4f(k).translate(0, 0, -2.1f), 12, LAITON, em, 0, 0, .17f, 0, .17f, 2.1f, 0, 2.1f);
				float[] es = c(.16f + .9f * ne, .07f + .6f * ne, .02f + .4f * ne); bloc(w, M.AIRAIN, k, .42f, .42f, .18f, 0, 0, -1.65f, c(.6f, .5f, .4f), es); bloc(w, M.AIRAIN, k, .5f, .14f, .4f, .2f, 0, -.3f, LAITON, em); bloc(w, M.AIRAIN, k, .5f, .14f, .4f, -.2f, 0, -.3f, LAITON, em); w.op = 1;
				k.transformPosition(0, 0, -2, q); w.image(M.HALO_B, q.x, q.y, q.z, 6, 6, 1, .75f, .38f, .7f * en * (1 - S(1, 1.6f, t)));
			}
			// elle éclate en petits rouages
			float b = t - TS; if (b > 0 && b < 2) for (int i = 0; i < RB.length; i++) { float[] d = RB[i]; int j = i % 8; m.translation(cos(d[0]) * d[2] * b, sol + Math.max(.12f, 1.7f + d[1] * 3 * b + 2 * b - 9 * b * b), -2.2f * (e.arriere < 2 ? .3f : 1) + sin(d[0]) * d[2] * b).rotateXYZ(d[3] * b, d[3] * .6f * b, d[3] * b); rouage(w, m, 8 + j % 3 * 2, .03f, .08f, .06f, 2, .3f, 1 - S(1.4f, 2, b)); }
			// l'engrenage au sol, les rouages de sa poitrine
			float ecl = 0; for (float k : K) if (t > k) ecl = Math.max(ecl, exp(-(t - k) * 5));
			sceau(e, w, 3, out((t - .85f) / .6f) * (1 + .15f * S(TS, TS + .3f, t)), kt * TAU / 20 + (t > T0 ? (t - T0) * 1.3f * (1 - S(6, 7, t)) + 1.5f * S(6, 7, t) : 0), 1 - S(TS + .1f, TS + 1, t), -.1f + .7f * Math.max(.5f * fT, ecl));
			float og = S(1.7f, 1.9f, t) * (1 - S(4.3f, 4.8f, t)); if (og > .02f) { int[] n = {9, 12, 8, 10, 14}; float[] rr = {0, .5f, .42f, .46f, .56f}, an = {.9f, .5f, 2.5f, 4.2f, 5.6f};
				for (int i = 0; i < 5; i++) rouage(w, m.translation(cos(an[i]) * rr[i], gy - .05f + sin(an[i]) * rr[i], .62f + .03f * i).rotateZ((i % 2 == 0 ? 1 : -1) * (kt * 1.2f + (t > T0 ? (t - T0) * 5 : 0)) / n[i] * 10), n[i], .024f, .07f, .07f, 2, -.15f + .4f * ch, og); }
			for (int i = 0; i < 5; i++) { float a = t - (i < 3 ? K[i] + .1f : i == 3 ? T0 : TS), l = i == 4 ? 1.3f : .7f; if (a > 0 && a < l) choc(e, w, i == 4 ? -.9f : 0, i == 4 ? 1.2f : 0, a * (i == 4 ? 26 : i == 3 ? 20 : 11), 1, i > 3 ? .81f : .69f, i > 3 ? .44f : .25f, .9f * (1 - a / l)); }
			nappe(e, w, 0, 0, 11, 1, .6f, .19f, .3f * ch * (1 - S(7.6f, 9, t)) + .4f * fT); eclair(w, 0, gy, .3f, 12 * fT, 1, .85f, .56f, fT);
			if (t > 5.72f && t < 7) { float o = S(5.72f, 5.8f, t) * (1 - S(6.3f, 7, t)); Vector3f av = c.m[TE].transformDirection(new Vector3f(0, 1.2f, -16)); for (int s = -2; s <= 2; s += 4) { q.set(c.pt(TE, s, -6.5f, -6)); r.set(q).add(av.x * 4.6f - s * .05f, av.y * 4.6f, av.z * 4.6f); seg(w, q, r, .03f, .16f, 1, .75f, .35f, .3f * o, 0); } }
			// les circuits dorés montent sur le corps
			float cc = t - T0; if (cc > 0 && cc < 1.4f) for (int i = 0; i < 9; i++) { float k = cc * 1.3f - i * .06f, an = i / 9f * TAU; boolean a = false; for (int j = 0; j < 9; j++) { float h = k - j * .05f; if (h < 0 || h > 1) continue; q.set(cos(an + h * 5) * (.95f - .25f * h), .1f + h * 2.4f, sin(an + h * 5) * (.8f - .25f * h)); if (a) seg(w, q, r, .06f * (1 - j / 9f), .06f * (1 - j / 9f), 1, .7f, .3f, 1 - j / 9f, 1 - j / 9f); r.set(q); a = true; } }
			for (Bouffee d : VA) if (t > d.t && t < d.t + d.vie) { if (d.lien == 0) bouffee(w, d, t, 0, sol, 0); else { float[] j = JT[(d.lien - 1) / 2][(d.lien - 1) % 2]; Vector3f o = c.pt((int) j[0], j[1], j[2], j[3]); bouffee(w, d, t, o.x, o.y, o.z); } }
			for (int i = 0; i < 4; i++) etincelles(w, i == 0 ? E0 : i == 1 ? EK : i == 2 ? EB : ES, t, 0, sol, 0, 1, .9f, .6f, 1, .45f, .12f, .05f);
			for (int i = 0; i < MO.length; i++) if (motte(MO[i], t, 0, sol, 0, m)) { int k = i % 5; boite(w, M.VOXEL, m, k == 4 ? .54f : .36f + .06f * (k % 3), k == 4 ? .25f : .48f + .06f * (k % 3), k == 4 ? .11f : .17f, .03f, .04f, .01f); }
		}
	}

	// ============================================================ 2. LE CANON
	/** Le coup part à TT ; l'obus vole ensuite « e.force » secondes, selon la distance. */
	public static final float TT = .95f, D_CANON = 5.6f;
	/** Version courte (règle de jeu airainTirsCourts) : la visée est coupée de ce temps, et la fin est abrégée. */
	public static final float COURT = .6f;
	public static float vol(double distance) { return cl((float) distance / 29, .3f, 1.3f); }
	static final class Canon implements Scene {
		private static final int[] DN = {18, 14, 11}; private static final float[] DM = {.04f, .036f, .032f}, DR = {.5f, .36f, .24f}, DT = {.25f, .47f, .69f};
		private static final Eclat[] EM = new Eclat[70], EI = new Eclat[200]; private static final Motte[] DE = new Motte[80]; private static final Bouffee[] VP = new Bouffee[90]; private static final float[][] TER = new float[18][3], LANGUE = new float[10][2];
		static {
			for (int i = 0; i < EM.length; i++) { float a = al() * TAU, r = al() * 3; EM[i] = new Eclat(TT, 0, 0, 0, 0, cos(a) * r, sin(a) * r + 1, -(6 + al() * 14), -19, .25f + al() * .4f, .05f, 1.5f); }
			for (int i = 0; i < EI.length; i++) { float a = al() * TAU, b = al() * PI * .5f; EI[i] = new Eclat(0, 0, 0, .3f, 0, cos(a) * cos(b) * (5 + al() * 9), 3 + sin(b) * 12, sin(a) * cos(b) * (5 + al() * 9), -19, .5f + al() * .9f, .07f, 0); }
			for (int i = 0; i < DE.length; i++) { float a = al() * TAU, v = 2 + al() * 6; DE[i] = new Motte(al() * .06f, cos(a) * .6f, .2f, sin(a) * .6f, cos(a) * v, 5 + al() * 9, sin(a) * v, .18f + al() * .42f, al() * 12 - 6, 1.8f + al() * 1.2f, 1); }
			// lien : 0 au cratère, 1 à la bouche, 2 à la douille, 3 aux pieds
			for (int i = 0; i < VP.length; i++) { float a = al() * TAU;
				VP[i] = i < 20 ? new Bouffee(TT + al() * .08f, 1, 0, 0, 0, cos(a) * 1.4f, .4f + sin(a), -(2 + al() * 7), .7f + al() * .8f, 1 + al() * .8f, .72f, .67f, .63f, .5f)
					: i < 52 ? new Bouffee(al() * .15f, 0, cos(a) * .8f, .6f + al(), sin(a) * .8f, cos(a) * (2 + al() * 5), 1.5f + al() * 4, sin(a) * (2 + al() * 5), 1.4f + al() * 2, 1.6f + al() * 1.6f, i % 3 == 0 ? .66f : .42f, i % 3 == 0 ? .5f : .35f, i % 3 == 0 ? .36f : .31f, .55f)
					: i < 66 ? new Bouffee(2.8f + (i - 52) * .07f, 1, 0, 0, 0, al() * .6f - .3f, .8f + al(), -.6f, .45f + al() * .4f, 1 + al() * .5f, .91f, .86f, .8f, .45f)
					: i < 76 ? new Bouffee(2.1f + (i - 66) * .2f, 2, 0, 0, 0, 0, .7f, 0, .25f + al() * .2f, .8f, .91f, .86f, .8f, .4f)
					: new Bouffee(TT + .02f, 3, (i % 2 == 0 ? -1 : 1) * .35f, .15f, 0, cos(a) * 2, .5f, 1.5f + al() * 3, .6f + al() * .6f, 1, .63f, .54f, .41f, .5f); }
			for (int i = 0; i < 18; i++) { TER[i][0] = i / 18f * TAU + al() * .2f; TER[i][1] = 1.7f + al() * .5f; TER[i][2] = .45f + al() * .45f; }
			for (int i = 0; i < 10; i++) { LANGUE[i][0] = i / 10f * TAU; LANGUE[i][1] = .7f + al() * .9f; }
		}
		@Override public float duree() { return D_CANON; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return TT; }
		@Override public float suit(Etat e) { return TT + e.force; }
		@Override public float voile(float t) { return .18f * S(.1f, .6f, t) * (1 - S(2, 3.4f, t)); }
		@Override public float secousse(Etat e, float t, float pres, float loin) { float i = TT + e.force; return Math.max(coups(t, new float[] {.25f, .03f, 12}, new float[] {.47f, .03f, 12}, new float[] {.69f, .04f, 12}, new float[] {TT, .3f, 6}) * pres, coups(t, new float[] {i, .5f, 4}) * loin); }

		private static float recul(float b) { return b > 0 ? exp(-b * 5) : 0; }
		static Pose pose(float t, Pose p) {
			float b = t - TT, re = recul(b), vis = S(0, .5f, t); p.tient = S(0, .2f, t) * (1 - S(TT + .5f, TT + 1.1f, t));
			p.glisse = .55f * out(b / .35f) * (1 - S(.8f, 1.7f, b)); p.rx = .09f * vis * (1 - S(TT, TT + .05f, t)) - .26f * re; p.fut = b > 0 ? 5.5f * exp(-b * 3.2f) : -.8f * S(.8f, .95f, t);
			Pose.p(p.te, -.05f, 0, 0); Pose.p(p.bd, -.25f * vis - .4f * re, 0, .12f); Pose.p(p.bg, -.15f - .5f * re, 0, -.25f); Pose.p(p.jd, -.28f * vis, 0, 0); Pose.p(p.jg, .3f * vis, 0, 0); p.lueur(.45f * re, .22f * re, .04f * re); return p;
		}
		/** L'obus : du canon à la cible, un peu en cloche. */
		private static Vector3f obus(Vector3f a, Vector3f b, float cloche, float k, Vector3f o) { return a.lerp(b, k, o).add(0, cloche * sin(k * PI), 0); }

		@Override public void dessiner(Etat e, Toile w) {
			if (e.voisins.length == 0) return;
			float t = e.t, TI = TT + e.force, b = t - TT, i = t - TI, re = recul(b), fI = i > 0 ? exp(-i * 4) : 0, ta = e.tailles.length > 0 ? e.tailles[0] : 1.95f, abr = e.court ? 1 - S(2.6f, 3.2f, t) : 1 - S(4.8f, 5.6f, t); if (abr <= 0) return;
			Vector3f A = e.voisins[0], but = new Vector3f(A.x, A.y + ta * .5f, A.z), q = new Vector3f(), r = new Vector3f(), u = new Vector3f(); float ya = e.sol.y(A.x, A.z); boolean sol = !Float.isNaN(ya) && Math.abs(ya - A.y) < 2; if (!sol) ya = but.y - 1; float X = A.x, Z = A.z; Matrix4f m = new Matrix4f();
			Pose p = pose(t, new Pose()); Corps c = corps(e, p); Vector3f bo = c.pt(CO, -11.2f, -7.8f, -10 + (b > 0 ? 5 * re : 0)), M0 = b < 0 ? bo : e.depart(() -> new Corps(0, 0, 0, PI, e.echelle, pose(TT - .001f, new Pose())).pt(CO, -11.2f, -7.8f, -10)), D = new Vector3f(but).sub(M0).normalize();
			float vie = S(0, .3f, t) * abr; regard(w, c, e.echelle, .9f * vie, 5 + 5 * S(.2f, .9f, t) * (b < 0 ? 1 : 0), AMBRE, .5f * vie, 20, BRAISE);
			// trois couronnes dentées s'alignent devant la bouche
			if (b < .13f) for (int j = 0; j < 3; j++) { float n = DT[j], o = back((t - n + .2f) / .22f), op = cl(o) * (1 - S(0, .12f, b)); if (op < .02f) continue;
				q.set(M0).fma(.35f + .5f * j + (b > 0 ? b * 6 * (j + 1) : 0), D);
				m.translation(q).rotateTowards(D, new Vector3f(0, 1, 0)).rotateZ((j % 2 == 0 ? 1 : -1) * (t < n ? (n - t) * 9 : back((t - n) / .2f) * .35f)).scale(Math.max(.01f, o) * (1 + (b > 0 ? b * 12 : 0)) * e.echelle); rouage(w, m, DN[j], DM[j], DR[j], .08f, 0, t > n ? exp(-(t - n) * 7) : -.2f, op); }
			// le viseur se referme sur la cible
			if (t < TI) { float vk = S(.05f, .9f, t), g = Math.max(.8f, ta / 1.95f); Matrix4f f = faceOeil(w, but.x, but.y + .1f, but.z); q.set(w.oeil).sub(but).normalize(.9f * g); f.setTranslation(but.x + q.x, but.y + .1f + q.y, but.z + q.z); f.scale(L(2.6f, .8f, vk) * g);
				rouage(w, new Matrix4f(f).rotateZ((1 - vk) * 4), 24, .058f, 1.18f, .06f, 0, .2f, S(.05f, .3f, t) * .9f); image(w, M.ANNEAU_B, f, 1.6f, 1, .42f, .19f, .5f * vk);
				for (int j = 0; j < 4; j++) { float a = j * PI / 2, l = L(1.9f, .62f, vk), o = vk * (b > 0 ? .6f + .4f * sin(t * 60) : 1); f.transformPosition(cos(a) * (l - .35f), sin(a) * (l - .35f), .1f, q); f.transformPosition(cos(a) * (l + .35f), sin(a) * (l + .35f), .1f, r); seg(w, q, r, .05f, .05f, 1, .6f, .31f, o, o); } }
			// la gueule : flammes, puis trois ronds de fumée
			for (int j = 0; j < 2; j++) { q.set(bo).fma(.4f + j * .8f, D); float l = (j == 0 ? 4 : 7) * (b > 0 ? exp(-b * 9) : 0) + (b < 0 ? .8f * S(.5f, .95f, t) : 0); w.image(M.HALO_B, q.x, q.y, q.z, l, l, 1, .69f, .31f, b > 0 ? exp(-b * 7) : .6f * S(.5f, .95f, t)); }
			if (b > 0 && b < .22f) { float o = 1 - b / .22f; for (float[] l : LANGUE) { q.set(M0).fma((1.2f + l[1] * 2.2f) * out(b / .08f), D).add(cos(l[0]) * l[1] * .9f, sin(l[0]) * l[1] * .9f, 0); w.ruban(M0, q, .32f * o, .02f, o, .9f * o, .6f * o, 0, 0, 0); } q.set(M0).fma(5, D); w.ruban(M0, q, .5f * o, .05f, o, .95f * o, .8f * o, 0, 0, 0); }
			for (int j = 0; j < 3; j++) { float a = b - j * .07f; if (a <= 0 || a >= .75f) continue; q.set(M0).fma(.6f + (1 - exp(-a * 2.4f)) * (5.5f - j * 1.5f), D); m.translation(q).rotateTowards(D, new Vector3f(0, 1, 0)).scale(.25f + out(a / 1.3f) * (1.5f - .3f * j));
				float[] pr = new float[18]; for (int k = 0; k < 9; k++) { float an = k / 8f * TAU; pr[k * 2] = 1 + .26f * cos(an); pr[k * 2 + 1] = .26f * sin(an); } w.op = .6f * (1 - a / .75f); tourner(w, M.VOXEL, m, 26, c(.6f, .55f, .52f), c(.7f * exp(-a * 7), .3f * exp(-a * 7), .05f * exp(-a * 7)), pr); w.op = 1; }
			// l'obus d'airain et sa vrille de feu
			float cloche = 1.1f * Math.min(1, M0.distance(but) / 19), k = cl(b / e.force);
			if (b > 0 && i < 0) { obus(M0, but, cloche, k, q); obus(M0, but, cloche, Math.min(1, k + .02f), r); r.sub(q); if (r.lengthSquared() < 1e-6f) r.set(D); m.translation(q).rotateTowards(r.normalize(), new Vector3f(0, 1, 0)).rotateZ(t * 40); float[] em = c(.54f, .25f, .06f), es = c(.23f, .1f, .03f);
				tourner(w, M.AIRAIN, m, 12, LAITON, em, 0, -.28f, .2f, -.28f, .2f, .27f, .02f, .69f, 0, .69f); tourner(w, M.AIRAIN, m, 12, c(.6f, .4f, .3f), es, .2f, -.17f, .23f, -.17f, .23f, -.07f, .2f, -.07f); tourner(w, M.AIRAIN, m, 12, c(.6f, .4f, .3f), es, .2f, .16f, .23f, .16f, .23f, .24f, .2f, .24f);
				for (int j = 0; j < 4; j++) bloc(w, M.AIRAIN, new Matrix4f(m).rotateZ(j * PI / 2), .3f, .05f, .22f, .22f, 0, -.3f, c(.6f, .4f, .3f), es);
				w.image(M.HALO_B, q.x, q.y, q.z, 2.8f, 2.8f, 1, .6f, .25f, .9f); w.image(M.HALO_B, q.x, q.y, q.z, .9f, .9f, 1, .94f, .75f, .7f); }
			if (b > 0 && i < .5f) { float f = i > 0 ? 1 - i / .5f : 1; for (int s = 0; s < 3; s++) { boolean a = false; int n = s < 2 ? 88 : 20; for (int j = 0; j < n; j++) { float h = k - j * (s < 2 ? .007f : .03f), o = (1 - j / (float) n) * f; if (h < 0) break; obus(M0, but, cloche, h, q); if (s < 2) { float rr = .06f + .006f * j; q.add(cos(h * 60 + s * PI) * rr, sin(h * 60 + s * PI) * rr, 0); }
				if (a) { if (s < 2) w.ruban(r, q, .11f * o + .02f, .11f * o, o, .8f * o, .4f * o, o, .4f * o, .1f * o); else w.ruban(r, q, .2f * o, .2f * o, .5f * o, .27f * o, .1f * o, .5f * o, .2f * o, .05f * o); } r.set(q); a = true; } } }
			// l'impact : boule de feu, engrenage de choc, terre qui saute, cratère qui rougeoie
			if (i > 0) {
				float[][] ci = {{1, .94f, .78f}, {1, .6f, .24f}, {1, .35f, .12f}}; float[] ti = {9, 15, 24}; for (int j = 0; j < 3; j++) { float l = ti[j] * fI * (.6f + .4f * out(i / .1f)); w.image(M.HALO_B, X, ya + 1 + j * .5f + i * 2, Z, l, l, ci[j][0], ci[j][1], ci[j][2], fI); }
				rouage(w, m.translation(X, ya + .35f + .3f * S(0, .3f, i), Z).rotateX(-PI / 2).rotateZ(i * 3).scale(.2f + 1.5f * out(i / .5f)), 26, .1f, 1.9f, .1f, 2, 1.1f * (1 - S(0, .6f, i)), 1 - S(.5f, 1, i));
				if (sol) { for (int j = 0; j < 3; j++) { float a = i - j * .09f; if (a > 0 && a < .8f) choc(e, w, X, Z, a * (28 - 6 * j), 1, .69f, .38f, 1 - a / .8f); }
					float ray = out(i / .35f) * 1.2f; tapis(e, w, M.FISSURES_NOIRES, X, Z, 5.5f, 0, .04f, 1, 1, 1, d -> .9f * abr * (1 - S(ray - .12f, ray, d))); tapis(e, w, M.FISSURES_OR, X, Z, 5.5f, 0, .05f, 1, 1, 1, d -> (1 - .75f * S(.6f, 3.2f, i)) * abr * (1 - S(ray - .12f, ray, d))); nappe(e, w, X, Z, 6, 1, .35f, .1f, (.4f + .6f * fI - .25f * S(1, 3.3f, i)) * abr);
					float o = back(i / .22f) * abr; for (float[] d : TER) { float x = X + cos(d[0]) * d[1], z = Z + sin(d[0]) * d[1]; m.translation(x, haut(e, x, z) + L(-.8f, .12f, o), z).rotate(new Quaternionf().rotationAxis(.7f, -sin(d[0]), 0, cos(d[0]))).scale(d[2]); terre(e, w, m, sol(e, x, z), .5f * fI, .2f * fI, .05f * fI, 1); }
					Terre te = sol(e, X, Z); for (int j = 0; j < DE.length; j += e.sobre ? 2 : 1) if (motte(DE[j], i, X, ya, Z, m)) terre(e, w, m, te, .4f * fI, .15f * fI, 0, 1); }
				etincelles(w, EI, i, X, ya, Z, 1, .85f, .5f, 1, .38f, .1f, .05f);
			}
			etincelles(w, EM, t, M0.x, M0.y, M0.z, 1, .9f, .6f, 1, .42f, .1f, .05f);
			// la douille, les sillons des pieds, la vapeur
			float a = b - .08f, Y = 0, dx = 0, dz = .4f; if (a > 0 && t < 5.2f) { float h = .72f, y = 2.3f + 4 * a - 9 * a * a; dx = 1.1f + 2 * a; if (a > h) { float g = a - h; y = .16f + Math.max(0, 2.2f * g - 9 * g * g); dx = 1.1f + 2 * h + .7f * out(g / .6f); } Y = Math.max(.16f, y) + haut(e, dx, dz);
				w.op = abr; tourner(w, M.AIRAIN, m.translation(dx, Y, dz).rotateY(.4f + Math.min(a, h) * 3).rotateX(Math.min(a, h) * 14 + PI / 2), 10, LAITON, c(.35f + .5f * exp(-a), .17f + .2f * exp(-a), .03f), .0f, -.25f, .18f, -.25f, .16f, .25f, .1f, .25f, .1f, -.1f); w.op = 1; }
			if (b > 0) for (int j = 0; j < 24; j++) { int s = j % 2 == 0 ? -1 : 1; float g = (j >> 1) / 12f, o = S(g * .3f, g * .3f + .05f, b) * abr, x = s * (.3f + (j % 4 > 1 ? .24f : -.24f)), z = -.15f + .55f * g * 1.4f; if (o > .05f) terre(e, w, m.translation(x, haut(e, x, z) + L(-.3f, .03f, o), z).rotate(new Quaternionf().rotationAxis(j * 1.7f, .55f, .77f, .33f)).scale(.16f), sol(e, x, z), 0, 0, 0, 0); }
			for (int j = 0; j < VP.length; j += e.sobre ? 2 : 1) { Bouffee d = VP[j]; if (e.court && d.t > 2) continue; if (d.lien == 0) bouffee(w, d, i, X, ya, Z); else if (d.lien == 1) bouffee(w, d, t, d.t > 2 ? bo.x : M0.x, d.t > 2 ? bo.y : M0.y, d.t > 2 ? bo.z : M0.z); else if (d.lien == 2) bouffee(w, d, t, dx, Y, dz); else bouffee(w, d, t, 0, haut(e, 0, 0), 0); }
		}
	}
	/** Une image à plat dans le plan x, y de « t », de demi-côté l. */
	/** Une grande lumière au contact du corps, avancée vers l'œil pour que le corps ne la coupe pas en deux. */
	static void eclair(Toile w, float x, float y, float z, float l, float r, float g, float b, float a) {
		Vector3f v = new Vector3f(w.oeil).sub(x, y, z); float d = v.length(), k = d < .01f ? 0 : Math.min(2, d * .4f) / d; lampe(w, x + v.x * k, y + v.y * k, z + v.z * k, l * (1 - k), r, g, b, a, Math.max(.05f, Math.min(1.8f, y * .8f)));
	}
	/** Un halo qui s'éteint en douceur avant de toucher le sol, au lieu d'y être coupé net. fondu : la hauteur où il a toute sa force. */
	private static void lampe(Toile w, float x, float y, float z, float l, float r, float g, float b, float a, float fondu) {
		if (a <= .004f || l <= 0) return; int n = 10;
		for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) for (int k = 0; k < 4; k++) {
			float u = (i + (k == 1 || k == 2 ? 1 : 0)) / (float) n, v = (j + (k > 1 ? 1 : 0)) / (float) n, p = (u - .5f) * l, q = (v - .5f) * l, h = y + w.droite.y * p + w.haut.y * q;
			float o = Math.min(1, a) * S(0, fondu, h); w.s(M.HALO_B, x + w.droite.x * p + w.haut.x * q, h, z + w.droite.z * p + w.haut.z * q, u, 1 - v, r * o, g * o, b * o, 1); }
	}
	/** Un trait de lumière couché à plat sur le sol. */
	private static void couchee(Toile w, Vector3f a, Vector3f b, float l, float r, float g, float bl) {
		float dx = b.x - a.x, dz = b.z - a.z, n = Math.max(1e-4f, (float) Math.hypot(dx, dz)), px = -dz / n * l, pz = dx / n * l;
		w.s(M.LUM, a.x + px, a.y, a.z + pz, 0, 0, r, g, bl, 1); w.s(M.LUM, b.x + px, b.y, b.z + pz, 0, 0, r, g, bl, 1); w.s(M.LUM, b.x - px, b.y, b.z - pz, 0, 0, r, g, bl, 1); w.s(M.LUM, a.x - px, a.y, a.z - pz, 0, 0, r, g, bl, 1);
	}
	static void image(Toile w, M m, Matrix4f t, float l, float r, float g, float b, float a) {
		if (a <= .004f) return; Vector3f p = new Vector3f(); for (int i = 0; i < 4; i++) { boolean x = i == 1 || i == 2, y = i > 1; t.transformPosition(x ? l : -l, y ? l : -l, 0, p); w.s(m, p.x, p.y, p.z, x ? 1 : 0, y ? 0 : 1, r, g, b, Math.min(1, a)); }
	}

	// ============================================================ 3. LA BOBINE TESLA
	/** La décharge part à T_ARC ; le premier ennemi est touché à T_TOUCHE, chaque suivant T_SAUT plus tard. */
	public static final float T_ARC = .95f, T_TOUCHE = 1.15f, T_SAUT = .12f, D_TESLA = 5.6f;
	static final class Tesla implements Scene {
		private static final float T0 = T_ARC; private static final Eclat[] E0 = new Eclat[110], EZ = new Eclat[46]; private static final Bouffee[] VP = new Bouffee[50]; private static final float[][] BRU;
		static {
			for (int i = 0; i < E0.length; i++) { float a = al() * TAU; E0[i] = new Eclat(T0, 0, 0, 2.9f, 0, cos(a) * (3 + al() * 9), al() * 9, sin(a) * (3 + al() * 9), -19, .3f + al() * .8f, .05f, 0); }
			for (int i = 0; i < EZ.length; i++) { float a = al() * TAU; EZ[i] = new Eclat(0, 0, 0, 1, 0, cos(a) * (2 + al() * 6), al() * 8, sin(a) * (2 + al() * 6), -19, .3f + al() * .7f, .028f, 0); }
			for (int i = 0; i < VP.length; i++) { float a = al() * TAU; VP[i] = i < 30 ? new Bouffee(3.9f + al() * .9f, 1 + i % 6, al() * .6f - .3f, .6f + al(), al() * .6f - .3f, 0, 1 + al(), 0, .5f + al() * .5f, 1 + al() * .5f, .55f, .54f, .58f, .45f) : new Bouffee(4.2f + al() * .6f, 0, cos(a) * .4f, 2 + al() * .8f, sin(a) * .4f - .3f, cos(a) * .6f, 1.4f, sin(a) * .6f, .6f + al() * .5f, 1.1f, .91f, .86f, .8f, .45f); }
			// la brûlure en étoile, tracée une fois : x0, z0, x1, z1, largeur, distance au centre
			var l = new java.util.ArrayList<float[]>(); for (int k = 0; k < 13; k++) branche(l, 0, 0, k / 13f * TAU, 14 + (int) (al() * 5), .034f); BRU = l.toArray(new float[0][]);
		}
		private static void branche(java.util.List<float[]> l, float x, float y, float a, int n, float e) {
			for (int i = 0; i < n; i++) { float X = x + cos(a) * .137f, Y = y + sin(a) * .137f; l.add(new float[] {x, y, X, Y, e, (float) Math.hypot(X, Y)}); x = X; y = Y; a += (al() - .5f) * 1.1f; if (al() < .2f && e > .015f && n - i > 3) branche(l, x, y, a + (al() - .5f) * 1.8f, n - i - 2, e * .6f); }
		}
		/** L'instant où le courant revient au gardien. */
		static float retour(Etat e) { return T_TOUCHE + T_SAUT * Math.max(1, e.voisins.length); }
		@Override public float duree() { return D_TESLA; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return D_TESLA; }
		@Override public float voile(float t) { return .62f * S(.1f, .9f, t) * (1 - S(2.4f, 4, t)); }
		@Override public float secousse(float t) { return coups(t, new float[] {T0, .4f, 5}, new float[] {1.15f, .16f, 8}, new float[] {1.27f, .16f, 8}, new float[] {1.39f, .16f, 8}, new float[] {1.75f, .24f, 6}); }

		static Pose pose(float t, float TR, Pose p) {
			float ar = S(.3f, .9f, t) * (1 - S(4.3f, 5, t)), c = S(.1f, T0, t) * (1 - S(4.3f, 5.1f, t)), fr = Math.max(t > T0 ? exp(-(t - T0) * 5) : 0, t > TR ? exp(-(t - TR) * 5) : 0); int gr = (int) (t * 24);
			p.y = .025f * sin(t * 40) * ar * (1 - S(2, 2.4f, t)); Pose.p(p.te, -.25f * ar, 0, 0); Pose.p(p.bd, -.35f * ar, 0, .95f * ar); Pose.p(p.bg, -.35f * ar, 0, -.95f * ar); Pose.p(p.jd, -.1f * ar, 0, 0); Pose.p(p.jg, .12f * ar, 0, 0);
			p.lueur(.05f * c + .35f * fr, .12f * c + .5f * fr, .2f * c + .7f * fr); p.arcs = c > .2f && (t > T0 ? gr % 2 == 0 : .6f + .4f * sin(t * 83) * sin(t * 47) > .7f); p.tient = ar; return p;
		}
		private static float dure(float t, float h) { return t > h ? S(0, .03f, t - h) * (1 - S(.35f, 1.05f, t - h)) : 0; }
		private static void saut(Toile w, Vector3f p, Vector3f q, float t, float h, float s, int gr) {
			float o = dure(t, h); if (o <= .01f) return; Vector3f r = p.lerp(q, cl((t - h) / .09f), new Vector3f());
			foudre(w, p, r, gr * 2 + s, o * (.6f + .4f * hs(gr + s)), .4f, .75f, 1, 1.1f, .3f, 16); foudre(w, p, r, gr * 5 + s, o * .7f, .35f, .6f, 1, 1.6f, .12f, 16);
		}
		@Override public void dessiner(Etat e, Toile w) {
			int n = e.voisins.length; float t = e.t, abr = e.court ? 1 - S(2.8f, 3.4f, t) : 1, TR = retour(e), c = S(.1f, T0, t) * (1 - S(4.3f, 5.1f, t)) * abr, b = t - T0, f0 = b > 0 ? exp(-b * 5) : 0, fR = t > TR ? exp(-(t - TR) * 5) : 0, fr = Math.max(f0, fR), scin = .6f + .4f * sin(t * 83) * sin(t * 47), gx = e.gardien.x, gy = e.gardien.y, gz = e.gardien.z; int gr = (int) (t * 24); if (abr <= .01f) return;
			Pose p = pose(t, TR, new Pose()); Corps co = corps(e, p); Vector3f top = co.pt(CO, .6f, -15, 6.5f), q = new Vector3f(), r = new Vector3f(); Matrix4f m = new Matrix4f(); float k0 = S(0, .3f, t) * (1 - S(5, 5.6f, t));
			boolean bleu = c > .4f; regard(w, co, e.echelle, .95f * k0, 5 + 4 * c, bleu ? c(.66f, .92f, 1) : AMBRE, (.5f + .4f * c * scin) * k0, 20 + 12 * c, bleu ? c(.42f, .78f, 1) : BRAISE);
			// cinq bobines dentées montent autour de lui
			for (int i = 0; i < 5; i++) { float k = back((t - .08f - i * .13f) / .35f) * (1 - S(4.4f + (4 - i) * .1f, 4.75f + (4 - i) * .1f, t)) * abr, y = L(-.3f, .35f + i * .62f, k) * e.echelle, ec = Math.max(.01f, 1 - .05f * Math.abs(i - 2)) * (1 + .12f * fr) * e.echelle; if (k < .02f) continue;
				rouage(w, m.translation(gx, gy + y, gz).rotateX(-PI / 2 + .1f * sin(t * 3 + i) * c).rotateZ(t * (2 + c * 7) * (i % 2 == 0 ? 1 : -1)).scale(ec, ec, 1), 30, .05f, 1.22f, .12f, 0, -.2f + .5f * fr, cl(k * 1.4f));
				rond(w, m.translation(gx, gy + y + .06f, gz).rotateX(PI / 2).scale((1 + .1f * fr) * e.echelle), 1.46f, .045f, 36, .55f, .9f, 1, cl(k * c * (.5f + .5f * scin))); }
			if (c > .15f && t < 4.8f) for (int i = 0; i < 7; i++) { float a = hs(gr * 3 + i) * TAU; int j = (gr + i) % 4; if (hs(gr + i) <= .35f) continue; q.set(gx + cos(a) * 1.45f, gy + .4f + j * .62f, gz + sin(a) * 1.45f); r.set(gx + cos(a + .5f) * 1.45f, gy + 1.02f + j * .62f, gz + sin(a + .5f) * 1.45f); foudre(w, q, r, gr + i * 7, .8f * c, .4f, .75f, 1, .3f, .09f, 6); }
			if (t < T0 && t > .2f) for (int i = 0; i < 9; i++) { if (hs(gr * 7 + i) <= .5f) continue; float a = hs(gr * 5 + i) * TAU, l = 2.5f + hs(gr + i * 3) * 4; q.set(gx + cos(a) * l, gy + haut(e, cos(a) * l, sin(a) * l) + .05f, gz + sin(a) * l); r.set(gx + cos(a) * 1.5f, gy + .5f + hs(i + gr) * 2, gz + sin(a) * 1.5f); foudre(w, q, r, gr * 3 + i, c * .7f, .35f, .65f, 1, .5f, .08f, 8); }
			float l1 = .5f + 2.6f * c * scin + 14 * f0 + 8 * fR, l2 = .2f + .9f * c + 5 * fr; w.image(M.HALO_B, top.x, top.y, top.z, l1, l1, .55f, .9f, 1, c); w.image(M.HALO_B, top.x, top.y, top.z, l2, l2, .91f, .98f, 1, c);
			// la couronne électrique au-dessus de lui (plus bas sous un plafond)
			Vector3f C = new Vector3f(top.x, gy + Math.max(top.y - gy + .5f, Math.min(8.6f, e.libre - .7f)), top.z); float kc = b > 0 ? S(0, .1f, b) * (1 - S(1.4f, 2.1f, b)) : 0;
			if (kc > .01f) { float l = (9 + 3 * scin) * kc; w.image(M.HALO_B, C.x, C.y, C.z, l, l, .35f, .71f, 1, .8f * kc); for (int i = 0; i < 3; i++) foudre(w, top, C, gr * 3 + i * 11, kc * (i > 0 ? .6f : 1), .4f, .75f, 1, 1.2f, i > 0 ? .14f : .34f, 14);
				for (int i = 0; i < 14; i++) { float a = i / 14f * TAU + t * 2, a2 = (i + 1) / 14f * TAU + t * 2, d = 2.6f + .4f * sin(i * 5 + t * 20); q.set(C.x + cos(a) * d, C.y + .3f * sin(i + t * 9), C.z + sin(a) * d); r.set(C.x + cos(a2) * d, C.y + .3f * sin(i + 1 + t * 9), C.z + sin(a2) * d); foudre(w, q, r, gr + i * 3, kc, .4f, .75f, 1, .7f, .13f, 6); if (i % 2 == 1) foudre(w, C, q.set(C.x + cos(a) * d, C.y, C.z + sin(a) * d), gr * 2 + i, .6f * kc, .4f, .7f, 1, .9f, .09f, 7); } }
			// la chaîne : du ciel au premier, de l'un à l'autre, puis retour au gardien
			if (t < T0 + .05f || n == 0) { finir(e, w, t, c, f0, gx, gy, gz); return; }
			Vector3f[] V = new Vector3f[n]; for (int i = 0; i < n; i++) V[i] = new Vector3f(e.voisins[i]).add(0, .56f * taille(e, i), 0);
			saut(w, C, V[0], t, T_TOUCHE, 1, gr); for (int i = 1; i < n; i++) saut(w, V[i - 1], V[i], t, T_TOUCHE + T_SAUT * i, i * 7, gr); saut(w, V[n - 1], top, t, TR, 50, gr);
			for (int i = 0; i < n; i++) { float h = t - T_TOUCHE - T_SAUT * i; if (h <= 0) continue; float k = S(0, .12f, h) * (1 - S(2.75f, 3.1f, h)) * abr, x = exp(-h * 5), g = taille(e, i) / 1.95f, X = e.voisins[i].x, Y = e.voisins[i].y, Z = e.voisins[i].z, l = 10 * x + 2.6f * k * scin * g; final int no = i;
				w.image(M.HALO_B, V[i].x, V[i].y, V[i].z, l, l, .55f, .9f, 1, .9f * x + .35f * k); if (h < .6f) choc(e, w, X, Z, h * 15, .55f, .9f, 1, 1 - h / .6f);
				// brûlure en étoile sous ses pieds, là où l'éclair est tombé
				float sol = e.sol.y(X, Z), oo = (.3f + .7f * x + .3f * k * scin) * (1 - S(3, 4.2f, h)) * abr, ray = 2.7f * out(h / .2f); if (!Float.isNaN(sol) && Math.abs(sol - Y) < 1.5f) { float on = .75f * S(0, .2f, h) * (1 - S(3.4f, 4.4f, h)) * abr; tapis(e, w, M.FUMEE, X, Z, 1.7f, 0, .05f, .05f, .04f, .06f, z -> on);
					float ci = cos(no), si = sin(no); for (float[] s : BRU) { if (s[5] > ray) continue; float x0 = s[0] * ci - s[1] * si, z0 = s[0] * si + s[1] * ci, x1 = s[2] * ci - s[3] * si, z1 = s[2] * si + s[3] * ci; q.set(X + x0, sol + .07f, Z + z0); r.set(X + x1, sol + .07f, Z + z1); couchee(w, q, r, s[4] * 1.3f, .49f * oo, .78f * oo, oo); } }
				if (k > .02f) { for (int j = 0; j < 2; j++) rond(w, m.translation(V[i]).rotateXYZ(j == 1 ? PI / 2 + .5f * sin(t * 4 + i) : .4f * sin(t * 5), t * (j == 1 ? 5 : -6) + i, j == 1 ? .4f : 0).scale((.6f + .45f * k + .05f * scin) * g), .95f, .03f, 28, .66f, .93f, 1, k * (.5f + .5f * scin));
					for (int j = 0; j < 3; j++) { float a = hs(gr * 3 + j * 5 + i) * TAU, y = .1f + hs(gr + j + i * 3) * 1.9f; q.set(X + cos(a) * .95f * g, Y + .05f, Z + sin(a) * .95f * g); r.set(X + cos(a + 1.2f) * .5f * g, Y + (y + .2f) * g, Z + sin(a + 1.2f) * .5f * g); foudre(w, q, r, gr * 7 + j + i * 13, k * .85f, .4f, .75f, 1, .4f, .08f, 7); } }
				if (h < 1.1f) etincelles(w, EZ, h, X, Y, Z, .8f, .95f, 1, .3f, .6f, 1, .05f); }
			finir(e, w, t, c, f0, gx, gy, gz);
			for (Bouffee d : VP) if (d.lien > 0 && !e.court && d.lien <= n) bouffee(w, d, t, e.voisins[d.lien - 1].x, e.voisins[d.lien - 1].y, e.voisins[d.lien - 1].z);
		}
		private static float taille(Etat e, int i) { return i < e.tailles.length ? e.tailles[i] : 1.95f; }
		private static void finir(Etat e, Toile w, float t, float c, float f0, float gx, float gy, float gz) {
			for (int i = 0; i < 3; i++) { float h = t - (i < 2 ? T0 + i * .1f : retour(e)); if (h > 0 && h < 1) choc(e, w, gx, gz, h * (i < 2 ? 30 : 18), .55f, .9f, 1, .9f * (1 - h)); }
			nappe(e, w, gx, gz, 16, .23f, .56f, 1, .3f * c + .6f * f0); float ray = S(.05f, .6f, t) * 1.2f, o = .7f * c; if (o > .02f) tapis(e, w, M.CADRAN_CIEL, gx, gz, 2.8f, t * .5f, .06f, 1, 1, 1, d -> o * (1 - S(ray - .12f, ray, d)));
			etincelles(w, E0, t, 0, 0, 0, .8f, .95f, 1, .3f, .6f, 1, .05f); if (!e.court) for (Bouffee d : VP) if (d.lien == 0) bouffee(w, d, t, gx, gy, gz);
		}
	}
}

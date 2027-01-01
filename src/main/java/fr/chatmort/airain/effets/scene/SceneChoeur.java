package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneChant.filet;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.*;

import java.util.Random;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : le Chœur des Égarés, d'après l'aperçu validé par Liam le 1er janvier 2027. Une partition géante de cinq cercles empilés, dont les âmes sont les notes :
 * elles se désaccordent et fusionnent (éveil), essaient de s'arracher de la bête à la moitié de sa vie (fausse note), puis chantent juste (libération).
 * Éveil et libération : la portée est en (0, 0, CZ), devant les joueurs. Fausse note : l'origine est aux pieds de la bête.
 */
public final class SceneChoeur {
	private SceneChoeur() {}

	public static final float CZ = 10;
	static final float RP = 5;
	static final float[] HP = {.9f, 2.5f, 4.1f, 5.7f, 7.3f}, FAUX = {1, .16f, .42f};
	static final float[][] CH = {teinte(0x58d8ff), teinte(0x7fa8ff), teinte(0xa68bff), teinte(0xd08bff), teinte(0xff9fd8)};
	private static final float[] BL = {1, 1, 1};
	static float[] mel(float[] a, float[] b, float k) { return new float[] {L(a[0], b[0], k), L(a[1], b[1], k), L(a[2], b[2], k)}; }

	/** Une âme : sa ligne, sa place dessus, sa couleur, d'où elle vient (angle, distance), et de quoi la rendre unique. */
	private record Voix(int j, float a, float[] c, float A, float r, float o, float s, float h) {}
	static final int NA = 60;
	private static final Voix[] VOIX = new Voix[NA];
	/** Un éclat de la portée brisée. */
	private static final float[][] ECL = new float[70][5];
	static {
		Random r = new Random(11);
		for (int i = 0; i < NA; i++) { int j = i % 5; VOIX[i] = new Voix(j, (i / 5 + j * .4f) / 12 * TAU, mel(CH[j], new float[] {.8f, .85f, 1}, r.nextFloat() * .35f), r.nextFloat() * TAU, 26 + r.nextFloat() * 16, r.nextFloat() * TAU, .8f + r.nextFloat() * .35f, r.nextFloat()); }
		for (float[] e : ECL) { e[0] = (r.nextFloat() - .5f) * 3; e[1] = r.nextFloat() * 5 - 1; e[2] = (r.nextFloat() - .5f) * 3; e[3] = (r.nextFloat() - .5f) * 7; e[4] = 4 + r.nextFloat() * 6; }
	}

	// ------------------------------------------------------------ la portée
	interface Pouls { float y(int j, float a); }
	/** L'état de la portée : désaccord, serrage (0 : ouverte ; 1 : cage autour du cœur), hauteur, élargissement, longueur tracée, ondulation. */
	private static final class Portee { float d, s, y, r, k = 1; Pouls p; }
	private static void point(int j, float a, float t, Portee o, Vector3f v) {
		float d = o.d, s = o.s, r = L(RP, 2.1f, s) * (1 + o.r), y = L(HP[j] + o.y, 4.3f, s), in = d * .16f * sin(t * 1.7f + j * 2.1f) + s * (1.1f + j * .62f), az = s > 0 ? j * 1.26f + t * (.5f + 1.6f * s) * (j % 2 == 1 ? 1 : -1) : 0, X = cos(a) * r, Z = sin(a) * r;
		az *= S(0, .15f, s);
		float w = d * (.16f * sin(a * 5 + t * 9 + j) + .12f * sin(a * 11 - t * 13 + j * 3)), b = Z * sin(in) + w, c = Z * cos(in);
		v.set(X * cos(az) - c * sin(az), y + b + (o.p == null ? 0 : o.p.y(j, a)), CZ + X * sin(az) + c * cos(az));
	}
	private static final float[][] TRAITS = {{.24f, .09f}, {.1f, .4f}, {.035f, 1}};
	private static void trait(Toile w, Vector3f p, Vector3f q, float[] c, float al, float[][] l) {
		for (float[] k : l) { float b = k[1] == 1 ? .7f : 0; seg(w, p, q, k[0], k[0], L(c[0], 1, b), L(c[1], 1, b), L(c[2], 1, b), al * k[1], al * k[1]); }
	}
	/** Là où l'œil voit le reflet de « p » sur l'eau noire ; renvoie sa taille apparente. */
	private static float reflet(Toile w, Vector3f p, Vector3f o) { float k = w.oeil.y / (w.oeil.y + Math.max(0, p.y)); o.set(L(w.oeil.x, p.x, k), .04f, L(w.oeil.z, p.z, k)); return k; }
	/** Une ligne de la portée, et son reflet dans l'eau noire. */
	private static void ligne(Toile w, int j, float t, Portee o, float[] c, float al, boolean eau) {
		if (al < .01f) return; int n = 72; Vector3f p = new Vector3f(), q = new Vector3f(), u = new Vector3f(), v = new Vector3f(); point(j, 0, t, o, p);
		for (int i = 1; i <= n * o.k; i++) { point(j, i / (float) n * TAU, t, o, q); trait(w, p, q, c, al, TRAITS); if (eau && w.oeil.y > .2f) { float f = reflet(w, p, u), g = reflet(w, q, v); seg(w, u, v, .2f * f, .2f * g, c[0], c[1], c[2], al * .3f, al * .3f); } p.set(q); }
	}
	/** La portée brisée : quatorze éclats par ligne ; a : temps depuis la cassure (à rebours, elle se recolle). */
	private static void eclatsPortee(Toile w, float a, float t, Portee o, float[][] c, float al) {
		if (al < .01f) return; Vector3f m = new Vector3f(), p = new Vector3f(), q = new Vector3f(); float k = (1 - exp(-1.1f * a)) / 1.1f; float[][] l = {{.22f, .1f}, {.09f, .45f}, {.035f, 1}};
		for (int j = 0; j < 5; j++) for (int i = 0; i < 14; i++) { float[] e = ECL[j * 14 + i]; point(j, (i + .5f) / 14 * TAU, t, o, m); float ux = m.x, uz = m.z - CZ, n = Math.max(.01f, (float) Math.hypot(ux, uz)); float dx = ux / n * e[4] * k * 2 + e[0] * k, dy = e[1] * k, dz = uz / n * e[4] * k * 2 + e[2] * k;
			for (int z = 0; z <= 4; z++) { point(j, (i + z / 4f * .94f) / 14 * TAU, t, o, q); q.sub(m).rotateAxis(e[3] * a, AX.x, AX.y, AX.z).add(m); q.x += dx; q.y = Math.max(.1f, q.y + dy); q.z += dz; if (z > 0) trait(w, p, q, c[j], al, l); p.set(q); } }
	}
	/** Un cercle de magie teinté, dans le plan x, y de « m ». */
	private static void cercleT(Toile w, int n, Matrix4f m, float r, float[] c, float op) {
		if (op <= .004f || r < .02f) return; M t = n == 0 ? M.MAGIE_GRAND : n == 1 ? M.MAGIE_ETOILE : n == 2 ? M.MAGIE_COEUR : M.MAGIE_PETITS; int p = n - 3; float k = n < 3 ? .5f : .25f, u0 = n < 3 ? .5f : .25f + (p & 1) * .5f, v0 = n < 3 ? .5f : .25f + (p >> 1 & 1) * .5f; Vector3f q = new Vector3f(); op = Math.min(1, op);
		for (int i = 0; i < 4; i++) { float x = i == 0 || i == 3 ? -1 : 1, y = i < 2 ? -1 : 1; m.transformPosition(x * r, y * r, 0, q); w.s(t, q.x, q.y, q.z, u0 + x * k, v0 - y * k, c[0], c[1], c[2], op); }
	}
	/** Un anneau de lumière dans le plan x, y de « m ». */
	private static void anneauT(Toile w, Matrix4f m, float r, float[] c, float op) { if (op <= .004f) return; Vector3f q = new Vector3f(); for (int i = 0; i < 4; i++) { float x = i == 0 || i == 3 ? -1 : 1, y = i < 2 ? -1 : 1; m.transformPosition(x * r, y * r, 0, q); w.s(M.ANNEAU_B, q.x, q.y, q.z, .5f + x * .5f, .5f - y * .5f, c[0], c[1], c[2], Math.min(1, op)); } }
	private static final float[] DISQUES = {.8f, .38f, .3f, .38f, .7f};

	// ------------------------------------------------------------ les âmes
	private static final float[][] CORPS = {{.42f, .42f, .42f, .55f, 0}, {.44f, .5f, .24f, .08f, 0}, {.36f, .3f, .2f, -.3f, -.06f}, {.24f, .28f, .16f, -.56f, -.17f}, {.12f, .24f, .1f, -.78f, -.31f}}, VISAGE = {{.1f, .12f, -.1f, .6f}, {.1f, .12f, .1f, .6f}, {.13f, .13f, 0, .43f}};
	/** Un petit corps de lumière, tourné de « ry » (0 : vers +z), penché de « rx ». bras : 0 le long du corps, 1,5 tendus devant, 3 levés ; bo : bouche ouverte. */
	private static void ame(Etat e, Toile w, float x, float y, float z, float ry, float rx, float t, float[] c, float al, float bras, float bo) {
		if (e.moi) al *= S(2, 5, w.oeil.distance(x, y, z)) * (1 - 0) ; ameProche(w, x, y, z, ry, rx, t, c, al, bras, bo);
	}
	private static void ameProche(Toile w, float x, float y, float z, float ry, float rx, float t, float[] c, float al, float bras, float bo) {
		if (al < .01f || t < .01f) return; Matrix4f b = new Matrix4f().translate(x, y, z).rotateY(ry).rotateX(rx).scale(t), m = new Matrix4f(); float r = Math.min(1, c[0] * al), g = Math.min(1, c[1] * al), v = Math.min(1, c[2] * al), h = Math.min(1, al * 1.4f);
		for (float[] q : CORPS) lueur(w, M.LUM, m.set(b).translate(0, q[3], q[4]).scale(q[0], q[1], q[2]), false, r, g, v, 1);
		for (int i = -1; i < 2; i += 2) lueur(w, M.LUM, m.set(b).translate(i * .3f, .28f - .25f * cos(bras), .25f * sin(bras)).rotateX(-bras).scale(.13f, .52f, .13f), false, r, g, v, 1);
		for (int i = 0; i < 3; i++) { float[] q = VISAGE[i]; lueur(w, M.LUM, m.set(b).translate(q[2], q[3] - (i == 2 ? .05f * (bo - 1) : 0), .22f).scale(q[0], q[1] * (i == 2 ? bo : 1), .05f), false, h, h, h, 1); }
	}
	/** Où est une voix quand elle chante à sa place. */
	private static void place(Voix q, float t, Portee o, Vector3f v) { point(q.j, q.a + t * .22f * (q.j % 2 == 1 ? -1 : 1) * (1 + o.d * .8f), t, o, v); v.y += .62f; }

	// ------------------------------------------------------------ la bête : ses vraies facettes, relevées sur le modèle du jeu
	/** Nombres par facette dans Etat.peau : quatre coins puis la normale. */
	public static final int FACE = 15;
	private static boolean vue(Toile w, float[] p, int i) { return (w.oeil.x - p[i]) * p[i + 12] + (w.oeil.y - p[i + 1]) * p[i + 13] + (w.oeil.z - p[i + 2]) * p[i + 14] > 0; }
	private static float cote(float[] p, int i, int a, int b) { float x = p[i + a * 3] - p[i + b * 3], y = p[i + a * 3 + 1] - p[i + b * 3 + 1], z = p[i + a * 3 + 2] - p[i + b * 3 + 2]; return (float) Math.sqrt(x * x + y * y + z * z); }
	private static void sur(float[] p, int i, float u, float v, float d, Vector3f o) {
		float a = (1 - u) * (1 - v), b = u * (1 - v), c = u * v, e = (1 - u) * v; o.set(p[i] * a + p[i + 3] * b + p[i + 6] * c + p[i + 9] * e + p[i + 12] * d, p[i + 1] * a + p[i + 4] * b + p[i + 7] * c + p[i + 10] * e + p[i + 13] * d, p[i + 2] * a + p[i + 5] * b + p[i + 8] * c + p[i + 11] * e + p[i + 14] * d);
	}
	private static final float[][] FENTE = {{.15f, .16f}, {.055f, .7f}, {.022f, 1}};
	/** La lumière sort par les fissures. k : jusqu'où elles courent. */
	static void fissures(Etat e, Toile w, float k, float[] c, float al, float larg) {
		if (k < .01f || al < .01f) return; float[] p = e.peau; Vector3f a = new Vector3f(), b = new Vector3f(); float[][] l = {{FENTE[0][0] * larg, FENTE[0][1]}, {FENTE[1][0] * larg, FENTE[1][1]}, {FENTE[2][0] * larg, 1}}; int faites = 0;
		for (int i = 0, f = 0; i + FACE <= e.nPeau && faites < 70; i += FACE, f++) { float lu = cote(p, i, 0, 1), lv = cote(p, i, 1, 2), s = lu * lv; if (s < .09f || Math.min(lu, lv) < .18f) continue; int n = (int) (s * 1.3f + hs(f * 3.3f) * .9f); if (n == 0 || !vue(w, p, i)) continue;
			for (int q = 0; q < Math.min(n, 5); q++) { faites++; float g = f * 7.1f + q * 13.7f, t = cl(k * 1.6f - hs(g) * .6f), u = .1f + .8f * hs(g + 1), v = .1f + .8f * hs(g + 2), an = hs(g + 3) * TAU, pas = Math.min(.3f, .35f * Math.max(lu, lv)); sur(p, i, u, v, .02f, a);
				for (int z = 0; z < 5 * t; z++) { an += (hs(g + 4 + z) - .5f) * 1.6f; u = cl(u + cos(an) * pas / lu); v = cl(v + sin(an) * pas / lv); sur(p, i, u, v, .02f, b); trait(w, a, b, c, al * t, l); a.set(b); } } }
	}
	/** Toute sa peau devient lumière. */
	static void peau(Etat e, Toile w, float r, float g, float b) {
		if (Math.max(r, Math.max(g, b)) < .01f) return; float[] p = e.peau;
		for (int i = 0; i + FACE <= e.nPeau; i += FACE) if (vue(w, p, i)) for (int k = 0; k < 4; k++) w.s(M.LUM, p[i + k * 3] + p[i + 12] * .012f, p[i + k * 3 + 1] + p[i + 13] * .012f, p[i + k * 3 + 2] + p[i + 14] * .012f, 0, 0, Math.min(1, r), Math.min(1, g), Math.min(1, b), 1);
	}
	/** Des visages passent sous sa peau. */
	static void visages(Etat e, Toile w, float t, float al) {
		float[] p = e.peau; int n = e.nPeau / FACE; if (n == 0 || al < .01f) return; Vector3f c = new Vector3f(), a = new Vector3f(), b = new Vector3f(), N = new Vector3f(), D = new Vector3f(), H = new Vector3f();
		for (int i = 0; i < 16; i++) { float vit = (.7f + .6f * hs(i * 1.9f)) * .6f, x = t * vit + hs(i * 2.7f), k = x - (float) Math.floor(x), tour = (float) Math.floor(x); int f = -1;
			for (int q = 0; q < 14 && f < 0; q++) { int g = (int) (hs(i * 31.7f + tour * 5.3f + q * 17.1f) * n) * FACE; if (g + FACE <= e.nPeau && Math.min(cote(p, g, 0, 1), cote(p, g, 1, 2)) > .5f && Math.abs(p[g + 13]) < .8f) f = g; } if (f < 0 || !vue(w, p, f)) continue;
			float lu = cote(p, f, 0, 1), lv = cote(p, f, 1, 2), s = Math.min(1, Math.min(lu, lv) / .6f); sur(p, f, .2f + .6f * hs(i * 3 + tour), .2f + .6f * hs(i * 7 + tour), .025f, c); N.set(p[f + 12], p[f + 13], p[f + 14]); H.set(0, 1, 0).sub(N.x * N.y, N.y * N.y, N.z * N.y).normalize(); N.cross(H, D);
			float o = sin(k * PI) * al; for (int z = 0; z < 3; z++) { float dx = (z == 0 ? -.13f : z == 1 ? .13f : 0) * s, dy = (z < 2 ? .12f : -.14f) * s, h = (z < 2 ? .06f : .05f + .08f * k) * s, l = (z < 2 ? .045f : .06f) * s; a.set(c).add(D.x * dx + H.x * (dy - h), D.y * dx + H.y * (dy - h), D.z * dx + H.z * (dy - h)); b.set(c).add(D.x * dx + H.x * (dy + h), D.y * dx + H.y * (dy + h), D.z * dx + H.z * (dy + h)); seg(w, a, b, l, l, .8f, .55f, 1, o, o); } }
	}
	/** Le bout de sa gueule : le milieu de ce qui dépasse le plus devant elle. */
	static Vector3f gueule(Etat e) {
		float fx = sin(e.beteCap), fz = cos(e.beteCap); Vector3f b = e.bete; float h = b.y + e.beteH * .4f, max = -1e9f; float[] p = e.peau;
		for (int i = 0; i + FACE <= e.nPeau; i += FACE) for (int k = 0; k < 4; k++) if (p[i + k * 3 + 1] > h) { float d = (p[i + k * 3] - b.x) * fx + (p[i + k * 3 + 2] - b.z) * fz, c = Math.abs((p[i + k * 3] - b.x) * fz - (p[i + k * 3 + 2] - b.z) * fx); if (c < e.beteL * .45f) max = Math.max(max, d); }
		if (max < -1e8f) return new Vector3f(b.x + fx * e.beteL * .6f, b.y + e.beteH * .7f, b.z + fz * e.beteL * .6f);
		Vector3f s = new Vector3f(); int n = 0; for (int i = 0; i + FACE <= e.nPeau; i += FACE) for (int k = 0; k < 4; k++) if (p[i + k * 3 + 1] > h) { float d = (p[i + k * 3] - b.x) * fx + (p[i + k * 3 + 2] - b.z) * fz, c = Math.abs((p[i + k * 3] - b.x) * fz - (p[i + k * 3 + 2] - b.z) * fx); if (d > max - .35f && c < e.beteL * .45f) { s.add(p[i + k * 3], p[i + k * 3 + 1], p[i + k * 3 + 2]); n++; } } return s.div(n);
	}
	private static final float[][] CRIS = {{1, .54f, .82f}, {1, .6f, 1}}, BORDS = {{1, .29f, .56f}, {.75f, .48f, 1}};
	/** Le cri : des cercles brisés qui sortent de la gueule et grandissent vers (x1, y1, z1). */
	private static void cri(Etat e, Toile w, float t, float t0, int n, float pas, float vie, Vector3f g, float x1, float y1, float z1, float grand) {
		float ry = (float) Math.atan2(x1 - g.x, z1 - g.z); Matrix4f m = new Matrix4f();
		for (int i = 0; i < n; i++) { float a = (t - t0 - i * pas) / vie, k = cl(a); if (a <= 0 || a >= 1) continue; float x = L(g.x, x1, k) + .12f * sin(t * 50 + i), y = L(g.y, y1, S(0, .8f, k)), z = L(g.z, z1, k), r = (.8f + grand * k) / 2, op = (1 - k) * S(0, .1f, k) * (e.moi ? S(1.5f, 5, w.oeil.distance(x, y, z)) : 1);
			cercleT(w, 3 + i % 4, m.translation(x, y, z).rotateY(ry).rotateZ(t * (3 + i) + i).scale(1 + .08f * sin(t * 60 + i * 2), 1, 1), r, CRIS[i % 2], op * 1.3f); anneauT(w, m.translation(x, y, z).rotateY(ry), r * 1.25f, BORDS[0], op * 1.3f); }
		float cr = S(t0, t0 + .15f, t) * (1 - S(t0 + n * pas, t0 + n * pas + .45f, t)); if (cr < .01f) return; Vector3f p = new Vector3f(), q = new Vector3f(), d = new Vector3f(x1 - g.x, 0, z1 - g.z); float l = d.length(); d.div(Math.max(.01f, l));
		for (int i = 0; i < 34; i++) { float k = (t * 1.9f + hs(i)) % 1, a = hs(i * 3) * TAU, r = .3f + k * (2.5f + 2 * hs(i * 5)), c = cos(a) * r; p.set(L(g.x, x1, k) + d.z * c, Math.max(.1f, L(g.y, y1, k) + sin(a) * r * .7f), L(g.z, z1, k) - d.x * c); if (e.moi && w.oeil.distance(p) < 3) continue; q.set(p.x - d.x * 1.6f, p.y + .04f, p.z - d.z * 1.6f); seg(w, p, q, .05f, .01f, 1, .6f, .9f, cr * (1 - k), 0); }
	}
	private static Motte[] mottes(int n, Random r, java.util.function.IntFunction<Motte> f) { Motte[] m = new Motte[n]; for (int i = 0; i < n; i++) m[i] = f.apply(i); return m; }
	/** Des morceaux de matière sombre, en cubes. */
	private static void cubes(Toile w, Motte[] l, float t, float g, float[] c, float[] em) {
		Matrix4f m = new Matrix4f(); for (Motte d : l) { float a = t - d.t(); if (a <= 0 || a > d.vie()) continue; float s = d.s() * (1 - S(d.vie() * .75f, d.vie(), a)), y = Math.max(d.s() * .4f, d.y() + d.vy() * a - g / 2 * a * a); if (s < .01f) continue;
			boite(w, M.VOXEL, m.translation(d.x() + d.vx() * a, y, d.z() + d.vz() * a).rotate(axe(d.w() * (y <= d.s() * .41f ? .6f : a), AX.x, AX.y, AX.z)).scale(s), c[0], c[1], c[2], em[0], em[1], em[2]); }
	}
	private static final float[] NUIT_H = teinte(0x0a0a22), NUIT_B = teinte(0x191640);
	private static Scene.Ciel ciel(float t, float D, float aurore, float r, float g, float b) { float v = S(.05f, .8f, t) * (1 - S(D - 1.5f, D, t)); return new Scene.Ciel(v, NUIT_H, NUIT_B, v, aurore, v, new float[] {r * v, g * v, b * v}); }

	/** Où la scène place la bête : x, y, z, taille, cabrée (radians), part de sa vraie place (1 : là où le jeu la met). Taille 0 : on ne la voit pas. */
	public static float[] bete(int genre, float t) {
		if (genre == Scene.EVEIL) { if (t < Eveil.TB) return new float[] {0, 0, CZ, 0, 0, 0}; float tb = cl((t - 9.35f) / (Eveil.TS - 9.35f)); tb *= tb; float ec = ex(t, Eveil.TS, 3.2f);
			return new float[] {0, L(2.2f, 2.9f, S(Eveil.TB, Eveil.TB + .75f, t)) * (1 - tb), CZ, L(.55f, 1, out((t - Eveil.TB) / .4f)) * (1 - .1f * ec), .35f * S(Eveil.TB + .1f, Eveil.TB + .6f, t) * (1 - S(9.3f, Eveil.TS, t)) + .32f * S(10.05f, 10.4f, t) * (1 - S(Eveil.TR - .08f, Eveil.TR + .1f, t)) - .08f * S(Eveil.TR, Eveil.TR + .15f, t) * (1 - S(11.6f, 12, t)), S(11.9f, 12.35f, t)}; }
		if (genre == Scene.LIBERATION) return new float[] {0, S(1.2f, Libere.TB + .4f, t), CZ, t < Libere.TB + .1f ? 1 : 0, .4f * S(1.2f, 2.3f, t), 1 - S(.9f, 2, t)};
		return new float[] {0, 0, 0, 1, 0, 1};
	}
	/** De combien sa peau blanchit (0 à 1). */
	public static float blanc(int genre, float t) { return genre == Scene.EVEIL ? cl(1.2f * ex(t, Eveil.TB, 2.4f)) : genre == Scene.LIBERATION ? S(1.3f, Libere.TB, t) : 0; }
	/** Vers où la vue accompagne la scène : force du demi-tour vers la portée, et hauteur du regard (degrés, vers le haut). */
	public static float[] vue(int genre, float t) {
		if (genre == Scene.EVEIL) return new float[] {S(1, 2.2f, t), (-.05f + .2f * S(1.6f, 3, t) - .06f * S(Eveil.TS - .2f, Eveil.TS + .2f, t)) * 57.3f};
		return new float[] {S(1, 2.6f, t), (-.02f + .08f * S(1, 2.2f, t) + .14f * S(3, 5, t) + .5f * S(Libere.TV, Libere.TV + 1.1f, t) * (1 - S(11.1f, 11.8f, t)) - .14f * S(11.2f, 12, t) * (1 - S(14.9f, 15.4f, t)) + .42f * S(15, 15.7f, t) * (1 - S(16.2f, 17, t))) * 57.3f};
	}

	// ============================================================ 1. L'ÉVEIL
	public static final class Eveil implements Scene {
		public static final float D = 13.6f, TN = .55f, TB = 8.75f, TS = 9.75f, TR = 10.55f;
		private static final Eclat[] NOTE = new Eclat[40], FU = gerbe(220, TB, 0, 4.3f, CZ, 12, 11, .05f, 1), CHUTE = gerbe(150, TS, 0, .2f, CZ, 9, 8, .05f, .8f); private static final Motte[] MO; private static final float[] ARR = new float[NA];
		static { Random r = new Random(5); for (int i = 0; i < 40; i++) NOTE[i] = new Eclat(TN, 0, 0, 0, 0, (r.nextFloat() - .5f) * 5, r.nextFloat() * 4, (r.nextFloat() - .7f) * 5, -9, .5f + r.nextFloat() * .3f, .03f, 0);
			MO = mottes(80, r, i -> { float a = i / 80f * TAU, v = 4 + r.nextFloat() * 5; return new Motte(TS, cos(a) * 1.5f, .1f, CZ + sin(a) * 1.5f, cos(a) * v, 4 + r.nextFloat() * 6, sin(a) * v, .12f + r.nextFloat() * .22f, r.nextFloat() * 9, 1.1f + r.nextFloat() * .4f, 1); });
			for (int i = 0; i < NA; i++) ARR[i] = 2.75f + i / (float) NA * 2.6f + VOIX[i].h * .5f; }
		@Override public float duree() { return D; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return 0; }
		@Override public float voile(float t) { return .5f * S(8.35f, 8.6f, t) * (1 - S(TB, TB + .05f, t)) + .6f * S(11.75f, 12.05f, t) * (1 - S(12.2f, 12.7f, t)); }
		@Override public float champ(float t) { return t > TB ? .1f * exp(-(t - TB) * 2) : 0; }
		@Override public float secousse(float t) { return Math.max(coups(t, new float[] {TN, .12f, 6}, new float[] {TB, .6f, 3.4f}, new float[] {TS, .45f, 4.5f}), .05f * S(6, 8.3f, t) * (1 - S(8.35f, 8.5f, t)) + .16f * S(TR, TR + .15f, t) * (1 - S(11.6f, 12, t))); }
		@Override public Ciel ciel(float t) { float f = ex(t, TB, 2.4f), d = S(5.7f, 7.2f, t), k = .16f * S(1.2f, 2.4f, t) + .8f * f + .5f * ex(t, TN, 4) + .2f * ex(t, TS, 4); return SceneChoeur.ciel(t, D, 0, k * L(.56f, .85f, d), k * L(.6f, .45f, d), k * L(1, .78f, d)); }
		private static Portee etat(float t) { Portee o = new Portee(); o.d = S(5.6f, 7.2f, t) * 1.15f; o.s = (float) Math.pow(S(7.25f, 8.45f, t), 1.4); return o; }

		@Override public void dessiner(Etat e, Toile w) {
			float t = e.t, f = ex(t, TB, 2.4f), fn = ex(t, TN, 4), fs = ex(t, TS, 4), si = S(8.35f, 8.5f, t) * (1 - S(TB - .01f, TB, t)); Vector3f R = e.reso, p = new Vector3f(), q = new Vector3f(); Matrix4f m = new Matrix4f(); Portee o = etat(t);
			// la note : une corde qui vibre, du résonateur jusqu'au centre
			float kn = out((t - TN) / .7f), an = 1 - S(2.3f, 3.1f, t);
			if (t > TN && an > .01f) for (int s = -1; s < 2; s++) { int z = s; filet(w, (k, v) -> { float u = k * kn; v.set(L(R.x, 0, u), R.y + z * .62f * sin(u * PI * 5) * cos(t * 42) * sin(Math.min(1, u * 4 + .05f) * PI / 2) * exp(-(t - TN) * .7f), L(R.z, CZ, u)); }, 0, 1, 60, s == 0 ? .09f : .05f, s == 0 ? 1 : .55f, s == 0 ? .95f : .7f, 1, an * (s == 0 ? 1 : .8f)); }
			if (t < 2.6f) lueur(w, M.LUM, m.translation(R.x, R.y, R.z).scale(1.02f), false, .35f * fn, .33f * fn, .7f * fn, 1);
			etincelles(w, NOTE, t, R.x, R.y, R.z, 1, .8f, 1, .7f, .3f, 1, .05f); halo(w, R.x, R.y, R.z, (e.moi ? 2.5f : 6) * fn, .78f, .72f, 1, fn);
			// la portée : cinq lignes, et leurs cercles de magie
			float fa = (t < TB ? 1 : 0) * (1 - si * .85f); float[][] co = new float[5][]; for (int j = 0; j < 5; j++) co[j] = mel(CH[j], FAUX, S(5.7f, 7.2f, t) * (.75f + .25f * sin(t * 11 + j * 2)));
			for (int j = 0; j < 5; j++) { float n = 1.55f + j * .24f, k = t < n ? 0 : back((t - n) / .5f), al = k > 0 ? cl(k) * fa * (1 - S(6.9f, 7.6f, t)) : 0, pu = ex(t, n + .1f, 4);
				if (al > .01f) for (int i = 0; i < 2; i++) cercleT(w, i == 1 ? 3 + j % 4 : j % 2 == 0 ? 0 : 1, m.translation(0, HP[j], CZ).rotateZ(o.d * .1f * sin(t * 2.3f + j)).rotateX(o.d * .16f * sin(t * 1.7f + j * 2.1f) - PI / 2).rotateZ(((i ^ j & 1) == 1 ? -1 : 1) * t * (.18f + .1f * j) * (1 + o.d)), k * (i == 1 ? 3.2f - .25f * j : RP * 2.04f) / 2, co[j], al * ((i == 1 ? .55f : DISQUES[j]) + .8f * pu));
				o.k = cl((t - n) / .55f); if (o.k > 0 && fa > .01f) ligne(w, j, t, o, co[j], fa * (.95f + .9f * ex(t, n + .4f, 3)), e.eau); }
			if (t >= TB && t < TB + 2.6f) { float[][] c = new float[5][]; for (int j = 0; j < 5; j++) c[j] = mel(CH[j], FAUX, .8f); eclatsPortee(w, t - TB, TB, etat(TB), c, 1 - S(1.2f, 2.6f, t - TB)); }
			if (t < TB) voix(e, w, t, o, si);
			// le cœur noir de la fusion
			float cs = S(7.6f, 8.4f, t) * (t < TB ? 1 : 0); if (cs > .01f) { float r = 1.35f * cs * (1 + .05f * sin(t * 26) * (1 - si)); Matrix4f g = faceOeil(w, 0, 4.3f, CZ); for (int i = 0; i < 20; i++) for (int c = 0; c < 4; c++) { float a = (i * 2 + (c == 0 ? 0 : c == 1 ? 1 : 2)) / 40f * TAU, d = c == 3 ? 0 : r; g.transformPosition(cos(a) * d, sin(a) * d, 0, p); w.s(M.NOIR, p.x, p.y, p.z, .5f, .5f, .03f, .008f, .05f, 1); } halo(w, 0, 4.3f, CZ, 9 * cs * (1 - .6f * si), 1, .23f, .54f, .45f * cs * (1 - .8f * si)); }
			float cr = S(TR, TR + .15f, t) * (1 - S(11.5f, 11.95f, t));
			if (t >= TB) { fissures(e, w, .9f * f + .3f * cr, new float[] {1, .3f, .7f}, 1, 1); visages(e, w, t, (.55f + .6f * cr) * S(TB + .3f, TB + .8f, t)); Vector3f g = gueule(e); cri(e, w, t, TR, 9, .13f, .85f, g, e.lanceur.x, 1.5f, e.lanceur.z - 3.5f, 7.5f); halo(w, g.x, g.y, g.z, 1.4f + 2.6f * cr, 1, .42f, .72f, .9f * cr); }
			eclair(w, 0, 4, CZ - 1, 30 * f, 1, .82f, .92f, f * (e.moi ? .8f : 1)); float d = S(5.7f, 7.2f, t), nf = 1 - S(12, 13, t); nappe(e, w, L(R.x, 0, S(TN, 1.5f, t)), L(R.z, CZ, S(TN, 1.5f, t)), 26, L(.3f, 1, d), L(.35f, .15f, d), L(1, .45f, d), Math.min(1, .3f * S(.8f, 2.4f, t) * (1 - si) + .6f * f + .3f * fs) * nf);
			ondes(e, w, t, .71f, .61f, 1, TN, R.x, R.z, 20, TN + .12f, R.x, R.z, 14, TB, 0, CZ, 34, TB + .12f, 0, CZ, 24, TS, 0, CZ, 26, TS + .14f, 0, CZ, 18);
			cubes(w, MO, t, 20, teinte(0x2a2456), new float[] {.1f, .08f, .28f}); etincelles(w, FU, t, 0, 0, 0, 1, .8f, 1, .7f, .3f, 1, .05f); etincelles(w, CHUTE, t, 0, 0, 0, 1, .8f, 1, .7f, .3f, 1, .05f);
		}
		/** Elles viennent de l'horizon, prennent leur place, se désaccordent, puis s'écrasent les unes contre les autres. */
		private static void voix(Etat e, Toile w, float t, Portee o, float si) {
			Vector3f v = new Vector3f(), p = new Vector3f(), q = new Vector3f();
			for (int i = 0; i < NA; i++) { Voix x = VOIX[i]; float ta = ARR[i], nai = ta - 2.1f, k = cl((t - nai) / 2.1f); if (t < nai) continue; place(x, t, o, v); float E = S(0, 1, k) * .55f + k * .45f, X = sin(x.A) * x.r, Z = CZ + cos(x.A) * x.r, arc = sin(k * PI);
				float px = L(X, v.x, E) + cos(x.o + t * 1.4f) * 2.4f * arc, pz = L(Z, v.z, E) + sin(x.o + t * 1.4f) * 2.4f * arc, py = L(-.9f, v.y, S(0, .95f, k)) + 1.1f * arc;
				if (o.s > 0) { float n = i + .5f, ph = (float) Math.acos(1 - 2 * n / NA), th = PI * 3.236068f * n + t * .7f * (1 - si), r = (L(3.4f, 1.55f, o.s) + .12f * sin(t * 13 + i)) * (1 - .2f * si); px = L(px, sin(ph) * cos(th) * r, o.s); py = L(py, 4.3f + cos(ph) * r, o.s); pz = L(pz, CZ + sin(ph) * sin(th) * r, o.s); }
				float ry = o.s > .05f ? (float) Math.atan2(px, pz - CZ) : (float) Math.atan2(-px, CZ - pz), dd = o.d * (1 - o.s); float[] c = mel(x.c, FAUX, S(5.9f, 7.6f, t) * .75f);
				ame(e, w, px, py, pz, ry + dd * .5f * sin(t * 9 + i), -.2f * o.s + dd * .35f * sin(t * 11 + i * 2) + (1 - k) * .35f, x.s * (1 - .12f * o.s), c, (.42f + .12f * sin(t * 5 + i)) * S(0, .12f, k) * (1 - .75f * si), L(.35f + .3f * sin(t * 2 + i), 2 + .8f * sin(t * 12 + i), cl(Math.max(o.d * .6f, o.s))), 1 + .9f * Math.abs(sin(t * 3 + x.o)) + o.d);
				if (k < 1) { float h = 1 - E; p.set(px, py, pz); q.set(px + (X - v.x) * .09f * h + .4f * sin(x.o), py - .35f, pz + (Z - v.z) * .09f * h); seg(w, p, q, .16f, .01f, x.c[0], x.c[1], x.c[2], .5f * S(0, .1f, k) * pres(e, w, p), 0); }
				float l = ex(t, ta, 5); if (l > .05f) { p.set(px, py - 1.4f * l - .2f, pz); q.set(px, py + 1.5f * l, pz); seg(w, p, q, .12f, .02f, x.c[0], x.c[1], x.c[2], l, 0); } }
		}
	}

	// ============================================================ 2. LA FAUSSE NOTE
	public static final class Fausse implements Scene {
		public static final float D = 7, TF = 2.75f, TA = 4, TR = 5; private static final int N = 22;
		private static final float[][] AM = new float[N][7]; private static final Eclat[] E0 = gerbe(90, .35f, 0, 0, 0, 6, 6, .045f, .7f), E1 = gerbe(120, TR, 0, 0, 0, 8, 8, .045f, .8f); private static final Motte[] MO;
		static { Random r = new Random(9); for (int i = 0; i < N; i++) AM[i] = new float[] {(r.nextFloat() - .5f) * .62f, -.35f + i / (float) N * .8f, 2.6f + r.nextFloat() * 3.6f, (i % 2 == 1 ? 1 : -1) * (.6f + r.nextFloat() * 4), .95f + r.nextFloat() * .6f, r.nextFloat() * TAU, .75f + r.nextFloat() * .3f};
			MO = mottes(110, r, i -> { float a = r.nextFloat() * TAU; return new Motte(TF + i / 22 * .2f + .16f, cos(a) * 3.2f, .1f, sin(a) * 3.2f, cos(a) * 4, 2 + r.nextFloat() * 4, sin(a) * 4, .1f + r.nextFloat() * .2f, r.nextFloat() * 9, .9f, 1); }); }
		@Override public float duree() { return D; }
		@Override public float fige() { return TF; }
		@Override public float suit() { return 0; }
		@Override public float voile(float t) { return .5f * S(.2f, 1.2f, t) * (1 - S(5.8f, D, t)); }
		@Override public float champ(float t) { return t > TR ? .06f * exp(-(t - TR) * 2) : 0; }
		@Override public float secousse(float t) { float s = coups(t, new float[] {.35f, .2f, 6}, new float[] {TR, .4f, 3}); for (int i = 0; i < 5; i++) s = Math.max(s, .2f * ex(t, TF + i * .2f, 7)); return s; }

		@Override public void dessiner(Etat e, Toile w) {
			float t = e.t, f = ex(t, .35f, 4), fr = ex(t, TR, 2.6f), pu = 0, av = S(TA, TA + .55f, t), so = S(.9f, 1.7f, t) * (1 - av), cr = S(TR - .1f, TR + .05f, t) * (1 - S(5.9f, 6.3f, t)); for (int i = 0; i < 5; i++) pu = Math.max(pu, ex(t, TF + i * .2f, 6));
			Vector3f b = e.bete, g = gueule(e), s = new Vector3f(), p = new Vector3f(), u = new Vector3f(), v = new Vector3f(); float fx = sin(e.beteCap), fz = cos(e.beteCap), fin = 1 - S(5.8f, D, t);
			fissures(e, w, cl(S(.35f, 1.1f, t) * .8f + .2f * fr), new float[] {1, .35f, .75f}, 1 - .3f * S(5.8f, 6.8f, t), 1 + .6f * pu + .6f * fr); float pe = .35f * f + .3f * fr + .06f * so; peau(e, w, pe, pe * .55f, pe * .85f); visages(e, w, t, .55f + .5f * pu);
			// elles s'arrachent de son dos, des fils de lumière les retiennent, puis il les ravale
			for (int i = 0; i < N; i++) { float[] a = AM[i]; float k = out((t - a[4]) / 1.1f), r = cl((t - TA - i * .012f) / .42f); if (t < a[4] || r >= 1) continue; float bx = a[0] * e.beteL, bz = -a[1] * e.beteL; s.set(b.x + fz * bx + fx * bz, b.y + e.beteH * .82f, b.z - fx * bx + fz * bz);
				float l = a[3] * k + .25f * sin(t * 3 + a[5]); p.set(s.x + fz * l, s.y + a[2] * k + .2f * sin(t * 4 + a[5]), s.z - fx * l); if (r > 0) { p.lerp(g, r * r); p.y += sin(r * PI) * 1.2f; } float[] c = mel(mel(CH[i % 5], new float[] {.8f, .85f, 1}, .3f), FAUX, .35f + .3f * pu);
				ame(e, w, p.x, p.y, p.z, e.beteCap + .6f * sin(a[5]), -.15f + .25f * sin(t * 8 + i) - r * 1.2f, a[6] * (.4f + .6f * k) * (1 - .6f * r), c, .4f * k * (1 + .6f * pu), 2.7f + .35f * sin(t * 9 + i), 1.2f + 1.4f * pu + .4f * sin(t * 7 + i));
				if (r <= 0) for (int j = 0; j < 3; j++) { float o = (j - 1) * .25f; u.set(s.x + fz * o, s.y, s.z - fx * o); float x0 = u.x, y0 = u.y, z0 = u.z; for (int n = 1; n <= 6; n++) { float h = n / 6f, q = .12f * sin(h * 9 + t * 12 + j + i) * sin(h * PI); v.set(L(x0, p.x, h) + fz * q, L(y0, p.y - .5f, h), L(z0, p.z, h) - fx * q); seg(w, u, v, .035f, .035f, c[0], c[1], c[2], .4f * k, .4f * k); u.set(v); } } }
			// cinq cercles brisés au ras du sol
			for (int i = 0; i < 5; i++) { float a = (t - TF - i * .2f) / 1.1f, k = cl(a), R = out(k) * (20 - 1.4f * i) / 2; if (a <= 0 || a >= 1) continue; float[] c = mel(CH[i], FAUX, .6f); float op = Math.min(1, (1 - k) * 1.1f);
				tapis(e, w, i % 2 == 1 ? M.MAGIE_ETOILE : M.MAGIE_GRAND, 0, 0, R * (1 + .05f * sin(t * 50 + i)), t * 2.4f + i, .06f + .02f * i, c[0], c[1], c[2], q -> op); tapis(e, w, M.MAGIE_COEUR, 0, 0, R * .72f, -t * 2.4f - i, .07f + .02f * i, c[0], c[1], c[2], q -> op);
				boolean trace = false; for (int n = 0; n <= 60; n++) { if (n % 10 == 9) { trace = false; continue; } float an = n / 60f * TAU, x = cos(an) * R, z = sin(an) * R, y = e.sol.y(x, z); if (Float.isNaN(y)) { trace = false; continue; } v.set(x, y + .25f + .35f * (1 - k) * Math.abs(sin(an * 9 + t * 20)), z); if (trace) { seg(w, u, v, .4f, .4f, 1, .35f, .7f, .16f * (1 - k), .16f * (1 - k)); seg(w, u, v, .08f, .08f, 1, .35f, .7f, 1 - k, 1 - k); } u.set(v); trace = true; } }
			cri(e, w, t, TR, 5, .14f, .8f, g, g.x + fx * 11, g.y - Math.max(0, e.beteH * .35f), g.z + fz * 11, 6.5f); halo(w, g.x, g.y, g.z, 1.5f + 2 * cr, 1, .42f, .72f, (.6f * cr + .4f * av * (1 - S(4.6f, 5, t))));
			eclair(w, b.x, b.y + e.beteH * .6f, b.z, 10 * f + 20 * fr, 1, .75f, .9f, Math.max(f * .7f, fr * .85f)); nappe(e, w, 0, 0, 20, 1, .29f, .56f, Math.min(1, .3f * so + .35f * pu + .4f * fr) * fin); ondes(e, w, t, 1, .48f, .72f, TF, 0, 0, 20, TR, 0, 0, 30);
			cubes(w, MO, t, 22, new float[] {.35f, .25f, .3f}, new float[] {.05f, .02f, .05f}); etincelles(w, E0, t, b.x, b.y + e.beteH * .6f, b.z, 1, .8f, 1, 1, .3f, .6f, .05f); etincelles(w, E1, t, g.x, g.y, g.z, 1, .8f, 1, 1, .3f, .6f, .05f);
		}
	}

	// ============================================================ 3. LA LIBÉRATION
	public static final class Libere implements Scene {
		public static final float D = 17, TB = 2.35f, TU = 9.1f, TV = 9.9f, TE = 13, PE = .2f;
		/** Les cinq lignes chantent, du grave à l'aigu. */
		public static float note(int j) { return 6.9f + j * .55f; }
		/** L'instant où l'écho n (0 à 7) entre dans le joueur. */
		public static float echo(int n) { return TE + .25f + n * PE + .32f; }
		private static final Eclat[] E = gerbe(160, TU, 0, 7, CZ, 10, 5, .05f, 1.4f); private static final Motte[] CE;
		static { Random r = new Random(3); CE = mottes(170, r, i -> { float a = r.nextFloat() * TAU, v = 1 + r.nextFloat() * 2.2f; return new Motte(TB - .1f + r.nextFloat() * .5f, (r.nextFloat() - .5f) * 2.4f, 1 + r.nextFloat() * 2.8f, CZ - 1.8f + r.nextFloat() * 4.4f, cos(a) * v, 1.5f + r.nextFloat() * 2.5f, sin(a) * v, .08f + r.nextFloat() * .17f, r.nextFloat() * 4, 2.2f + r.nextFloat() * 1.6f, 1); }); }
		@Override public float duree() { return D; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return 0; }
		@Override public float champ(float t) { return t > TU ? .08f * exp(-(t - TU) * 1.5f) : t > TB ? .06f * exp(-(t - TB) * 2) : 0; }
		@Override public float secousse(float t) { return Math.max(coups(t, new float[] {.1f, .35f, 5}, new float[] {TB, .3f, 2.6f}, new float[] {TU, .25f, 3}), .04f * S(.6f, 2.2f, t) * (1 - S(TB, TB + .1f, t))); }
		@Override public Ciel ciel(float t) { float k = .16f * S(1, 2, t) + .7f * ex(t, TB, 1.6f) + .5f * ex(t, TU, 1.5f); return SceneChoeur.ciel(t, D, .8f * S(TU - .1f, TU + 1.6f, t) * (1 - S(15.6f, D, t)), k * .66f, k * .64f, k); }
		private static float pouls(float t, int j, float a) { float k = t - note(j), u = t - TU, y = 0; if (k > 0 && k < 1.2f) y += .7f * exp(-k * 2.2f) * sin(a * 3 - k * 14) * S(0, .1f, k) * (1 - S(1, 1.2f, k)); if (u > 0 && u < 1.6f) y += .6f * exp(-u * 2) * sin(a * 5 - u * 14 + j) * S(0, .08f, u) * (1 - S(1.3f, 1.6f, u)); return y; }

		@Override public void dessiner(Etat e, Toile w) {
			float t = e.t, f = ex(t, TB, 1.6f), fu = ex(t, TU, 1.5f), lev = t < TV ? 0 : 1.1f * (float) Math.pow(t - TV, 2.1), fi = 1 - S(11.2f, 12.2f, t); Matrix4f m = new Matrix4f(); Vector3f p = new Vector3f(), q = new Vector3f();
			// la bête qui s'ouvre
			if (t < TB + .5f) { float al = 1 - S(TB, TB + .1f, t), fg = S(.1f, .9f, t); float[] c = mel(new float[] {1, .35f, .75f}, new float[] {.75f, .8f, 1}, S(.8f, 2, t)); fissures(e, w, cl(.55f + .45f * fg), c, al, 1 + 1.2f * S(1, TB, t)); float b = .35f * ex(t, .1f, 4) + .8f * S(1.6f, TB, t) * (1 - S(TB, TB + .4f, t)); peau(e, w, b * .95f, b * .88f, b); visages(e, w, t, .9f * al);
				Vector3f o = new Vector3f(e.bete.x, e.bete.y + e.beteH * .55f, e.bete.z); for (int i = 0; i < 16; i++) { float a = hs(i) * TAU, h = (hs(i * 3) - .25f) * 2.2f, k = S(.7f + hs(i * 5) * 1.2f, 2.3f, t) * al; if (k < .01f) continue; float x = cos(a) * cos(h), y = sin(h), z = sin(a) * cos(h); p.set(o).add(x * 1.2f, y * 1.2f, z * 1.2f); q.set(o).add(x * (1.2f + 9 * k), y * (1.2f + 9 * k), z * (1.2f + 9 * k)); w.ruban(p, q, .1f * k, .9f * k, .47f * k, .44f * k, .55f * k, 0, 0, 0); } }
			cubes(w, CE, t, -1.2f, teinte(0x4a3a66), new float[] {.14f, .1f, .23f});
			// la portée se recolle, chante, puis monte
			Portee o = new Portee(); o.p = (j, a) -> pouls(t, j, a); o.r = .12f * fu + .05f * lev; if (t > 3.5f && t < 5.52f) eclatsPortee(w, 2.4f * (float) Math.pow(1 - cl((t - 3.5f) / 2), 1.6), 3, new Portee(), CH, S(3.5f, 4, t));
			for (int j = 0; j < 5; j++) { float pu = Math.max(ex(t, note(j), 2), fu), h = lev * (1 + .12f * j), s = S(5.4f + j * .12f, 6.1f + j * .12f, t) * fi; o.y = h; if (t > 5.48f) ligne(w, j, t, o, mel(CH[j], BL, .4f * pu), fi * (.9f + .7f * pu + ex(t, 5.5f, 3)), e.eau);
				if (s > .01f) for (int i = 0; i < 2; i++) cercleT(w, i == 1 ? 3 + j % 4 : j % 2, m.translation(0, HP[j] + h, CZ).rotateX(-PI / 2).rotateZ(((i ^ j & 1) == 1 ? -1 : 1) * t * (.18f + .08f * j)), s * (i == 1 ? 3.3f - .25f * j : RP * 2.04f) * (1 + o.r + .1f * pu) / 2, CH[j], s * ((i == 1 ? .5f : DISQUES[j]) + .8f * pu));
				float kc = ex(t, note(j), 1.7f); if (t > note(j) && Math.max(kc, fu) > .02f) tube(w, m.translation(0, HP[j] * .2f, CZ), RP * (1 - .12f * j), RP * (1 - .12f * j), 9 * (.15f + 1.5f * out((t - note(j)) / .7f) + 1.6f * fu), 10, CH[j][0], CH[j][1], CH[j][2], Math.max(.4f * kc, .2f * fu)); }
			o.y = 0; if (t > TB) voix(e, w, t, o, fu, lev);
			eclair(w, 0, 3, CZ - 1, 22 * f + 18 * fu, 1, .94f, 1, Math.max(f * .9f, fu * .14f) * (e.moi ? .8f : 1)); halo(w, e.bete.x, e.bete.y + e.beteH * .5f, e.bete.z, 9, .78f, .69f, 1, .5f * S(.8f, TB, t) * (1 - S(TB, TB + .5f, t)));
			nappe(e, w, 0, CZ, 30, .42f, .49f, 1, Math.min(1, (.18f * S(1, 2, t) + .3f * S(5.4f, 6.4f, t) + .5f * fu) * fi + .3f * f)); ondes(e, w, t, .72f, .78f, 1, TB, 0, CZ, 24, TU, 0, CZ, 40, TU + .15f, 0, CZ, 30); etincelles(w, E, t, 0, 0, 0, 1, .95f, 1, .6f, .6f, 1, .05f);
		}
		/** La place d'une voix « k » (0 à 1) après son envol, depuis (x, y, z). */
		private static void envol(Voix q, float t, float k, Vector3f p, Vector3f o) { float e = k * k * (1.6f - .6f * k), a = q.a + t * .22f * (q.j % 2 == 1 ? -1 : 1) + e * 3.4f, r = RP * (1 + e * (3.5f + 5 * q.h)); o.set(cos(a) * r, p.y + e * (44 + 26 * q.h), CZ + sin(a) * r + e * 14 * q.h); }
		private static void voix(Etat e, Toile w, float t, Portee o, float fu, float lev) {
			int nj = e.joueurs.length; Vector3f p = new Vector3f(), v = new Vector3f(), a1 = new Vector3f(), a2 = new Vector3f();
			for (int i = 0; i < NA + nj; i++) { boolean reste = i >= NA; int z = i % NA; Voix q = VOIX[z]; float td = TB + .02f + z / (float) NA * .75f, tp = 5.5f + z / (float) NA; if (t < td) continue; float pj = note(q.j);
				float n = z + .5f, ph = (float) Math.acos(1 - 1.7f * n / NA), th = 2.4f * n, r = 5.8f * out((t - td) / 1.6f), kp = S(tp - 1.7f, tp, t); p.set(sin(ph) * cos(th) * r + .5f * sin(t + q.o), Math.max(.9f, 3 + cos(ph) * r * .75f + .4f * sin(t * 1.3f + q.o)), CZ + sin(ph) * sin(th) * r); place(q, t, o, v); p.lerp(v, kp);
				p.y += .6f * (.7f * ex(t, pj + .02f, 4) * S(pj, pj + .12f, t) + .9f * fu); float al = .42f + .7f * ex(t, pj, 2.4f) + .2f * fu, ry = (float) Math.atan2(-p.x, CZ - p.z), rx = -.25f * S(TU - .1f, TU + .2f, t), bo = .8f + 1.6f * S(pj - .05f, pj + .1f, t) * (1 - S(pj + .7f, pj + 1, t)) + 1.2f * fu;
				float br = L(1.9f, .25f, kp) + 1.9f * S(pj - .1f, pj + .2f, t) * (1 - S(pj + .6f, pj + 1.1f, t)) * (1 - S(TU - .2f, TU, t)) + 2.5f * S(TU - .1f, TU + .15f, t); float[] c = mel(FAUX, q.c, S(td, td + 1.2f, t) * .6f + .4f * kp);
				if (!reste) { float k = cl((t - TV - q.j * .08f - q.h * .7f) / 2.6f); if (k > 0) { envol(q, t, k, p, a1); envol(q, t - .13f, Math.max(0, k - .05f), p, a2); seg(w, a1, a2, .22f, .01f, q.c[0], q.c[1], q.c[2], .85f * (1 - S(.8f, 1, k)), 0); p.set(a1); br = 2.9f; rx = -.2f; al *= 1 - S(.75f, 1, k);
						if (k > .3f) { float l = L(1.6f, 2.6f + 1.4f * q.h, S(.6f, 1, k)) * (1 + .25f * sin(t * 3 + q.o)); float[] s = mel(q.c, BL, .5f); halo(w, p.x, p.y, p.z, l, s[0], s[1], s[2], S(.3f, .7f, k) * .95f * (1 - S(D - .9f, D, t))); } }
					ame(e, w, p.x, p.y, p.z, ry, rx, q.s * (1 + .5f * S(0, .5f, k)), c, al, br, bo); continue; }
				derniere(e, w, t, i - NA, q, p, c, al, ry, br); }
		}
		/** Celle qui reste : une par joueur. Elle s'incline, donne huit échos, puis rejoint les autres. */
		private static void derniere(Etat e, Toile w, float t, int i, Voix q, Vector3f p, float[] c, float al, float ry, float br) {
			Vector3f J = e.joueurs[i]; boolean moi = i == e.jMoi; float dx = -J.x, dz = CZ - J.z, n = (float) Math.hypot(dx, dz); if (n < 1) { dx = 0; dz = 1; } else { dx /= n; dz /= n; } float sx = dz, sz = -dx;          // devant lui, et sur son côté
			float k = S(10.1f, 11.7f, t); p.lerp(new Vector3f(J.x + dx * 2.7f, J.y + 1.25f + .06f * sin(t * 2 + i), J.z + dz * 2.7f), k); p.y += 2.2f * sin(k * PI); float kf = S(15, 16.3f, t); kf *= kf; p.add(-10 * kf * sx + 24 * kf * dx, 60 * kf, -10 * kf * sz + 24 * kf * dz);
			float sal = S(11.9f, 12.3f, t) * (1 - S(12.7f, 13.1f, t)), face = (float) Math.atan2(-dx, -dz), d = face - ry; d -= TAU * Math.round(d / TAU); ry += d * k; float a = L(al, .42f, k) * (1 - S(.8f, 1, kf)) + .15f * S(11.5f, 12, t) * (kf < .1f ? 1 : 0), b = L(br, .3f, k) + 1.15f * S(12.4f, 12.9f, t) * (1 - S(14.7f, 15, t)) + 2.6f * S(15, 15.3f, t);
			ameProche(w, p.x, p.y - .12f * sal, p.z, ry, .75f * sal - .2f * S(15, 15.3f, t), 1.05f, c, a, b, .9f); Vector3f u = new Vector3f();
			if (kf > 0) { seg(w, p, u.set(p.x + 1.2f * kf * sx, p.y - 7 * kf, p.z - 2.6f * kf * dz), .25f, .01f, q.c[0], q.c[1], q.c[2], .9f, 0); halo(w, p.x, p.y, p.z, 1 + 3.5f * kf, 1, 1, 1, S(.1f, .6f, kf) * (1 - S(D - .9f, D, t))); }
			// la gamme : huit échos en escalier, qui entrent un par un
			var o = e.objet == null ? null : e.objet.apply("kubejs:echo_primordial"); float cp = 0; boolean fin = e.joueurs.length <= 4 || w.oeil.distance(J) < 20;
			for (int z = 0; z < 8; z++) { float tn = 12.55f + z * .09f, te = TE + .25f + z * PE, s = back((t - tn) / .4f), g = cl((t - te) / .32f); cp = Math.max(cp, ex(t, te + .32f, 7)); if (t <= tn || g >= 1) continue; float an = -1.15f + z / 7f * 2.3f, R = moi && e.moi ? 1.35f : 1.15f, h = .25f * ex(t, te - .05f, 8) * (1 - g);
				u.set(p.x - dx * .35f, J.y + 1.35f, p.z - dz * .35f).lerp(new Vector3f(J.x + sx * sin(an) * R + dx * (cos(an) * R + .4f), J.y + 1.15f + z * .15f + .04f * sin(t * 3 + z), J.z + sz * sin(an) * R + dz * (cos(an) * R + .4f)), cl(s)).lerp(new Vector3f(J.x + dx * (moi && e.moi ? .5f : .1f), J.y + 1, J.z + dz * (moi && e.moi ? .5f : .1f)), g * g); u.y += h;
				float l = Math.max(.01f, cl(s) * (1 - .6f * g)) * (moi && e.moi ? .7f : 1) * (1 + .35f * ex(t, te - .1f, 8)); if (fin) objet(w, o, faceOeil(w, u.x, u.y, u.z).scale(l), .06f / 2, 1.6f, .2f, .18f, .25f); halo(w, u.x, u.y, u.z, .9f * l, .63f, .49f, 1, .45f + .5f * ex(t, te - .1f, 6)); }
			halo(w, J.x + dx * .4f, J.y + 1.1f, J.z + dz * .4f, 3.4f * cp, .78f, .69f, 1, cp * (moi && e.moi ? .25f : .8f));
		}
	}

	// ============================================================ tant que le Chœur est là : des visages sous sa peau, et ses fissures s'il est à moitié défait
	public static final class Hante implements Scene {
		@Override public float duree() { return 1e9f; }
		@Override public float fige() { return 0; }
		@Override public float suit() { return 0; }
		@Override public void dessiner(Etat e, Toile w) { float k = (1 - e.sortie) * S(0, 1, e.t); visages(e, w, e.t, .5f * k); if (e.force > 0) { float b = .5f + .2f * sin(e.t * 2.3f); fissures(e, w, .8f, new float[] {1, .35f, .75f}, b * k, 1); } }
	}
}

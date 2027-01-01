package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.Cite.*;
import static fr.chatmort.airain.effets.scene.Pinceau.*;
import static fr.chatmort.airain.effets.scene.SceneGardien.*;
import static fr.chatmort.airain.effets.scene.SceneJugement.*;
import static fr.chatmort.airain.effets.scene.SceneTrone.*;

import java.util.ArrayList;
import java.util.List;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.SceneJugement.Voxels;
import fr.chatmort.airain.effets.scene.Toile.M;

/**
 * 2.0 : ce que la balise consacrée et les huit améliorations de capitale ont en commun, d'après les aperçus validés par Liam le 1er janvier 2027 :
 * le plan lancé sur l'étendard, le décor qui s'efface puis qui revient, et les gestes de dessin de l'aperçu (boîtes, barres, roues, ondes).
 * Même repère que les capitales : le joueur à l'origine regarde vers +z, l'étendard est en (0, 0, CC).
 */
abstract class SceneAmelioration implements Scene {
	static final float TF0 = 1;
	/** Le dernier instant dans le vide. */
	final float D, TR; final boolean echo; final String plan; private final Eclat[] choc;
	SceneAmelioration(float d, boolean echo, String plan) { D = d; TR = d - 1.3f; this.echo = echo; this.plan = plan; choc = gerbe(60, TF0, 0, 1.1f, CC - .4f, 4, 5, .035f, .6f); }

	@Override public float duree() { return D; }
	@Override public float fige() { return 0; }
	@Override public float suit() { return 0; }
	@Override public float voile(float t) { return .97f * S(.95f, 1.18f, t) * (1 - S(1.26f, 1.55f, t)) + .95f * S(TR - .3f, TR - .03f, t) * (1 - S(TR + .03f, TR + .5f, t)); }
	/** De 0 (le vrai décor) à 1 (plus rien autour) : le changement se fait derrière le voile. */
	float vide(float t) { return S(1.04f, 1.2f, t) * (1 - S(TR, TR + .14f, t)); }
	static boolean dans(float t, float fin) { return t > 1.2f && t < fin; }
	/** La même chose pour les neuf scènes, par leur genre. */
	public static float vide(int genre, float t) { return ((SceneAmelioration) Scene.TOUTES[genre]).vide(t); }

	private static final float[] HE = {.039f, .031f, .027f}, BE = {.18f, .11f, .078f}, HA = {.027f, .024f, .1f}, BA = {.11f, .086f, .267f}, RIEN = {0, 0, 0};
	/** Les couleurs du ciel du vide : haut, bas. */
	float[] haut(float t) { return echo ? HA : HE; }
	float[] bas(float t) { return echo ? BA : BE; }
	float etoiles(float t) { return .8f; }
	float aurore(float t) { return 0; }
	@Override public Ciel ciel(float t) { float v = vide(t); return new Ciel(v, haut(t), bas(t), etoiles(t), aurore(t), .9f * v, RIEN); }

	// ------------------------------------------------------------ la lumière de la scène
	static final float[] CHAUDE = {1, .79f, .54f}, FROIDE = {.725f, .66f, 1};
	/** Neutre : les villes sont déjà éclairées par la lampe de la scène. */
	static final Jour PLAIN = new Jour(RIEN, 0, 0, 1, 0) { @Override float plus(Vector3f n, int i) { return 0; } };
	/** La lampe de l'aperçu : lu s'ajoute à la lueur ordinaire du vide. */
	Jour ordinaire(float t, float lu) { boolean v = dans(t, TR); return new Jour(echo ? FROIDE : CHAUDE, (v ? .5f : 0) + 1.2f * ex(t, TF0, 4) + 1.1f * lu, v ? .38f : .12f, v ? 24 : 3, CC - 6); }
	Jour jour(float t) { return ordinaire(t, 0); }

	@Override public void dessiner(Etat e, Toile w) {
		float t = e.t;
		try { SceneJugement.jour = jour(t); ouverture(e, w, t); if (dans(t, TR)) jouer(e, w, t); fermeture(e, w, t); } finally { SceneJugement.jour = null; w.op = 1; }
	}
	/** Ce qui se passe dans le vide. */
	abstract void jouer(Etat e, Toile w, float t);
	/** Ce qui reste visible après le retour du décor. */
	void fermeture(Etat e, Toile w, float t) {}
	/** Le plan quitte la main, grandit en tournant et s'ouvre contre l'étendard. */
	void ouverture(Etat e, Toile w, float t) {
		float ff = ex(t, TF0, 4), r = echo ? .66f : 1, g = echo ? .545f : .82f, b = echo ? 1 : .48f;
		if (t < TF0 + .12f && e.objet != null) { float k = S(.25f, TF0, t); Vector3f p = SceneCapitale.main(e).lerp(V(0, 1.25f, CC - .35f), k); p.y += .7f * sin(k * PI);
			Voxels o = e.objet.apply("airain:" + plan); objet(w, o, new Matrix4f().translate(p).rotateY((1 - S(.2f, .9f, t)) * 6).scale(L(.8f, 1.5f, S(.3f, .9f, t))), .045f, 1, .1f, .07f, .03f); halo(w, p.x, p.y, p.z, 1.5f, r, g, b, .5f * pres(e, w, p)); }
		if (ff > .02f) halo(w, 0, 1.2f, CC - .6f, 5 * ff, r, echo ? .545f : .69f, echo ? 1 : .29f, ff);
		float[][] on = {{TF0, 14}, {TF0 + .14f, 9}}; for (float[] q : on) onde(e, w, t, q[0], 0, CC, q[1], .9f, echo ? .62f : 1, echo ? .55f : .75f, echo ? 1 : .38f);
		if (echo) eclats(e, w, choc, t, .85f, .9f, 1, .5f, .3f, 1, .05f); else eclats(e, w, choc, t, 1, .9f, .6f, 1, .5f, .12f, .05f);
	}

	// ------------------------------------------------------------ couleurs et gestes de l'aperçu
	/** Les couleurs propres des matières de l'aperçu : laiton, laiton sombre, acier, fonte. */
	static final float[] EL = {.353f, .184f, .047f}, ES = {.29f, .15f, .039f}, ACIER = {.847f, .824f, .769f}, EAC = {.227f, .208f, .173f}, FONTE = {.227f, .165f, .133f}, EF = {.07f, .04f, .024f}, FILET = {1, .81f, .45f}, EFI = {.416f, .267f, .063f}, BLANC = {.914f, .882f, .82f}, EB = {.11f, .07f, .03f};
	static float[] hex(int c) { return Cite.teinte(c); }
	static Matrix4f m() { return new Matrix4f(); }
	/** Une roue dentée de l'aperçu ; trous : le nombre de ses fenêtres. */
	static void rg(Toile w, Matrix4f m, int n, float mo, float ri, float ep, int trous, float ch, float op) { rouage(w, m, n, mo, ri, ep, trous == 0 ? 0 : n / trous >= 4 ? -Math.round(n / (float) trous) : 2, ch, op); }
	/** Une barre de section l × d entre deux points. */
	static void barre(Toile w, M mat, Vector3f a, Vector3f b, float l, float d, float[] c, float[] em) {
		Vector3f v = b.sub(a, new Vector3f()); float h = v.length(); if (h < .01f) return; v.div(h);
		bloc(w, mat, m().translate((a.x + b.x) / 2, (a.y + b.y) / 2, (a.z + b.z) / 2).rotate(new Quaternionf().rotationTo(0, 1, 0, v.x, v.y, v.z)), l, h, d, 0, 0, 0, c, em);
	}
	/** Un cylindre debout centré en (x, y, z) : rayon du haut, du bas, hauteur. */
	static void cyl(Toile w, M mat, Matrix4f t, float haut, float bas, float h, int n, float x, float y, float z, float[] c, float[] em) { fut(w, mat, new Matrix4f(t).translate(x, 0, z), n, Math.max(.001f, bas), Math.max(.001f, haut), h, y - h / 2, c, em); }
	/** Un disque de couleur pure dans le plan x, y de « m ». */
	static void disque(Toile w, Matrix4f m, float r, float cr, float cg, float cb) { Vector3f q = new Vector3f(); for (int i = 0; i < 32; i += 2) for (int k = 0; k < 4; k++) { float a = (i + k - 1) / 32f * TAU; if (k == 0) m.transformPosition(0, 0, 0, q); else m.transformPosition(cos(a) * r, sin(a) * r, 0, q); w.s(M.VOXEL, q.x, q.y, q.z, 0, 0, cr, cg, cb, 1); } }
	/** Des anneaux au sol : instant, x, z, vitesse. */
	static void ondes(Etat e, Toile w, float t, float d, float r, float g, float b, float[]... l) { for (float[] o : l) onde(e, w, t, o[0], o[1], o[2], o[3], d, r, g, b); }
	/** Le plus fort des éclats. */
	static float fort(float t, float d, float[] l) { float s = 0; for (float x : l) s = Math.max(s, ex(t, x, d)); return s; }
	static float som(float t, float d, float[] l) { float s = 0; for (float x : l) s += t > x ? back((t - x) / d) : 0; return s; }
	static float surgit(float t, float t0, float d) { return t > t0 ? back((t - t0) / d) : 0; }
	static float coup(float t, float[] l, float dec, float f, float d) { float s = 0; for (float x : l) s = Math.max(s, f * ex(t, x + dec, d)); return s; }
	static void trace(Toile w, float ax, float ay, float az, float bx, float by, float bz, float w0, float w1, float r, float g, float b, float a0, float a1) { seg(w, V(ax, ay, az), V(bx, by, bz), w0, w1, r, g, b, a0, a1); }
	/** Un cercle de magie debout ou couché : m = sa place. */
	static void magie(Toile w, int n, Matrix4f m, float diametre, float op) { Pinceau.cercle(w, n, m, diametre / 2, 1, op); }
	static Piece piece(double x, double y, double z, double w, double h, double d, double ry, int c) { Piece p = new Piece(); p.x = x; p.y = y; p.z = z; p.w = w; p.h = h; p.d = d; p.ry = ry; p.c = c; return p; }
	static Piece copie(Piece q) { Piece p = piece(q.x, q.y, q.z, q.w, q.h, q.d, q.ry, q.c); p.rx = q.rx; p.rz = q.rz; p.s = q.s; p.sens = q.sens; p.ord = q.ord; p.a = q.a; p.r = q.r; p.f = q.f; p.h0 = q.h0; return p; }
	/** Une courbe lisse qui passe par tous les points : u de 0 à 1. */
	static Vector3f courbe(Vector3f[] p, float u) {
		int n = p.length - 1; float x = cl(u) * n; int i = Math.min(n - 1, (int) x); float k = x - i; Vector3f b = p[i], c = p[i + 1], a = i > 0 ? p[i - 1] : new Vector3f(b).mul(2).sub(c), d = i + 2 <= n ? p[i + 2] : new Vector3f(c).mul(2).sub(b);
		float k2 = k * k, k3 = k2 * k, A = -.5f * k3 + k2 - .5f * k, B = 1.5f * k3 - 2.5f * k2 + 1, C = -1.5f * k3 + 2 * k2 + .5f * k, E = .5f * k3 - .5f * k2;
		return V(a.x * A + b.x * B + c.x * C + d.x * E, a.y * A + b.y * B + c.y * C + d.y * E, a.z * A + b.z * B + c.z * C + d.z * E);
	}
	static Vector3f pente(Vector3f[] p, float u) { float a = Math.min(.998f, u); return courbe(p, a + .002f).sub(courbe(p, a)).normalize(); }
	/** Les six blessés de l'infirmerie. */
	static final float[][] PTS = {{-5, 8.5f}, {5, 8.5f}, {-8.6f, 5}, {8.6f, 5}, {-10.8f, .2f}, {10.8f, .2f}};
	/** Une averse de n gouttes ; sens -1 : elle remonte. */
	static void pluie(Etat e, Toile w, float t, int n, float ray, float al, int sens, float r, float g, float b) {
		if (al <= .01f) return;
		for (int i = 0; i < n; i++) { float x = (hs(i * 1.7f) - .5f) * 2 * ray, z = CC + 4 + (hs(i * 2.9f + 5) - .5f) * 2 * ray, k = (t * (.9f + hs(i * 4.1f) * .4f) * 1.5f + hs(i * 5.3f)) % 1, y = sens > 0 ? 26 * (1 - k) : 26 * k, a = al * (sens > 0 ? .1f : .8f), c = al * (sens > 0 ? .8f : .1f);
			if (e.moi && Math.hypot(x, z) < 1.2) continue; trace(w, x, y + 1.1f, z, x, y, z, sens > 0 ? .012f : .045f, sens > 0 ? .045f : .012f, r, g, b, a, c);
			if (sens > 0 && k > .94f) { float q = (k - .94f) * 9; trace(w, x - q, .08f, z, x + q, .08f, z, .03f, .03f, r, g, b, al * .5f, al * .5f); } }
	}

	/** Un objet du mod en voxels : chacun a sa fêlure (0 : intact, 1 à 3 : rendu au coup n), son éclat (0 à 4) et sa direction. */
	static final class Puzzle {
		final Voxels o; final int n; final float[] x, y, rx, ry, rz; final int[] k, b; final float pas;
		private Puzzle(Voxels o) {
			this.o = o; n = o.n; pas = o.px / 2; int w = Math.round(32 / o.px); x = new float[n]; y = new float[n]; rx = new float[n]; ry = new float[n]; rz = new float[n]; k = new int[n]; b = new int[n];
			float[][] gr = new float[5][2], fi = new float[4][3]; for (int i = 0; i < 5; i++) { gr[i][0] = (hs(i * 3.1f + w) - .5f) * w; gr[i][1] = (hs(i * 5.7f + w) - .5f) * w; } for (int i = 0; i < 4; i++) { fi[i][0] = hs(i * 7.3f) * TAU; fi[i][1] = w * (.25f + hs(i * 9.1f) * .5f); fi[i][2] = hs(i * 11.9f) * 9; }
			for (int i = 0; i < n; i++) { x[i] = (o.u[i] + o.v[i]) * .70711f; y[i] = (o.u[i] - o.v[i]) * .70711f; rx[i] = hs(i * 1.3f) - .5f; ry[i] = hs(i * 2.7f) - .5f; rz[i] = hs(i * 4.9f) - .5f;
				for (int q = 0; q < 4; q++) { float d = x[i] * cos(fi[q][0]) + y[i] * sin(fi[q][0]) + w / 2f - fi[q][1] + 1.1f * sin((x[i] + y[i]) * .9f + fi[q][2]); if (Math.abs(d) < w * .03f) k[i] = 1 + q % 3; }
				float bd = 1e9f; for (int q = 0; q < 5; q++) { float u = gr[q][0] - x[i], v = gr[q][1] - y[i], d = u * u + v * v; if (d < bd) { bd = d; b[i] = q; } } }
		}
		/** Le centre d'un éclat, en pixels d'une image de seize. */
		Vector3f centre(int q) { Vector3f c = new Vector3f(); int s = 0; for (int i = 0; i < n; i++) if (b[i] == q) { c.add(x[i], y[i], 0); s++; } return s == 0 ? c : c.div(s); }
		interface Voxel { /** o = {x, y, z, taille, chaleur}. */ void de(int i, float[] o); }
		private final float[] q = new float[5];
		/** px : côté d'un pixel de l'image ; (hr, hg, hb) : sa couleur quand il est brûlant. */
		void va(Toile w, Matrix4f t, float px, float hr, float hg, float hb, Quaternionf[] tours, Voxel f) {
			Matrix4f m = new Matrix4f();
			for (int i = 0; i < n; i++) { q[3] = 1; q[4] = 0; f.de(i, q); if (q[3] < .01f) continue; m.set(t).translate(q[0], q[1], q[2]); if (tours != null) m.rotate(tours[b[i]]); m.scale(px * q[3], px * q[3], px * 1.7f * q[3]); final int v = i; final float h = q[4];
				w.cube(M.VOXEL, m, false, null, (fa, no, c) -> { c[0] = ton(o.cr[v], hr, h, lumiere(no, 0)); c[1] = ton(o.cv[v], hg, h, lumiere(no, 1)); c[2] = ton(o.cb[v], hb, h, lumiere(no, 2)); c[3] = 1; }); }
		}
		private static float ton(float c, float chaud, float h, float l) { return cl(c * l * (1 - h * .6f) + .07f + Math.max(0, chaud - c * .5f) * h); }
	}
	private static final java.util.Map<Voxels, Puzzle> PUZZLES = new java.util.IdentityHashMap<>();
	static Puzzle puzzle(Voxels o) { if (PUZZLES.size() > 60) PUZZLES.clear(); return PUZZLES.computeIfAbsent(o, Puzzle::new); }
	/** Les pièces de l'équipement recousues ou reforgées : bottes, jambières, plastron, casque, arme. */
	static Puzzle tenue(Etat e, int i, boolean echo) { String n = e.tenue.length > i && e.tenue[i] != null ? e.tenue[i] : "airain:" + (echo ? "arcane_" : "imperial_") + new String[] {"boots", "leggings", "chestplate", "helmet", echo ? "katana" : "sword"}[i]; return puzzle(e.objet.apply(n)); }
	/** L'instant où chaque pièce (bottes, jambières, plastron, casque, arme) est de retour sur le joueur, pour les deux forges. */
	public static float habille(int genre, int i) { return genre == Scene.FORGE_GARNISON ? new float[] {7.53f, 7.83f, 8.13f, 8.43f, 8.6f}[i] : new float[] {7.4f, 7.65f, 7.9f, 8.15f, 8.35f}[i]; }
	public static boolean forge(int genre) { return genre == Scene.FORGE_GARNISON || genre == Scene.FORGE_ECHO; }

	/** Où la scène mène les yeux quand la caméra de cinéma est coupée : {instant, vers le haut, vers la gauche}, en radians. */
	private static final float[][][] VUES = {{{0, -.1f, 0}, {1, -.12f, 0}, {1.9f, .4f, 0}, {3.2f, .48f, 0}, {4.2f, .2f, 0}, {5.1f, .18f, .25f}, {5.5f, .18f, -.25f}, {6.1f, .14f, 0}, {6.9f, .25f, 0}, {7.7f, .42f, 0}, {10, .1f, 0}},
		{{0f, -0.1f, 0f}, {1f, -0.1f, 0f}, {2f, 0.22f, 0f}, {3.2f, 0.1f, -0.5f}, {4.2f, 0.12f, -0.5f}, {5f, 0.1f, 0.4f}, {6.2f, 0.22f, 0.1f}, {7.2f, 0.34f, -0.5f}, {8.4f, 0.36f, -0.5f}, {9f, 0.1f, 0f}, {9.9f, 0f, 0f}, {10.8f, -0.08f, 0f}},
		{{0f, -0.1f, 0f}, {1f, -0.1f, 0f}, {1.5f, -0.3f, 0f}, {2.6f, 0.3f, 0f}, {3.6f, 0.34f, 0.1f}, {4.6f, 0.1f, 0.55f}, {5.6f, 0.1f, -0.55f}, {6.8f, 0.28f, 0f}, {8.4f, 0.3f, 0f}, {9.3f, 0f, 0f}, {10.2f, -0.08f, 0f}},
		{{0f, -0.1f, 0f}, {1f, -0.1f, 0f}, {1.6f, 0.5f, 0f}, {2.4f, 0.5f, 0f}, {3.2f, 0.95f, 0f}, {4.4f, 0.9f, 0f}, {5.1f, 0.45f, 0f}, {5.7f, 0.5f, 0f}, {6.3f, 0.75f, 0f}, {6.9f, 0.5f, 0f}, {7.3f, 0.95f, 0f}, {8.4f, 0.95f, 0f}, {9.4f, 0.9f, 0f}, {10.5f, 0f, 0f}, {11.4f, -0.08f, 0f}},
		{{0f, -0.1f, 0f}, {1f, -0.1f, 0f}, {1.4f, 0.2f, 0f}, {2.6f, 0.5f, 0f}, {3.4f, 0.42f, 0f}, {5.6f, 0.42f, 0f}, {6.4f, 0.3f, 0f}, {7.2f, 0.1f, 0f}, {7.6f, -0.5f, 0f}, {8.3f, 0f, 0f}, {9f, 0.05f, 0f}, {9.7f, 0f, 0f}, {10.6f, -0.08f, 0f}},
		{{0f, -0.1f, 0f}, {1f, -0.1f, 0f}, {1.7f, 0.15f, 0f}, {2.8f, 0.5f, 0f}, {3.8f, 1.05f, 0f}, {4.5f, 1f, 0f}, {5.6f, 0.35f, 0f}, {6.6f, 0.18f, 0.3f}, {7.4f, 0.3f, 0f}, {8.4f, 0.34f, 0f}, {9.2f, 0.1f, 0f}, {9.9f, 0f, 0f}, {10.8f, -0.08f, 0f}},
		{{0f, -0.1f, 0f}, {1f, -0.1f, 0f}, {1.5f, -0.35f, 0f}, {2.5f, -0.2f, 0f}, {3.3f, 0.62f, 0f}, {4.3f, 0.4f, 0.25f}, {5.4f, 0.4f, -0.25f}, {6.7f, 0.6f, 0f}, {7.5f, 0.9f, 0f}, {8.4f, 0.75f, 0f}, {9f, 0.5f, 0f}, {9.7f, 0f, 0f}, {10.6f, -0.08f, 0f}},
		{{0f, -0.1f, 0f}, {1f, -0.1f, 0f}, {1.5f, -0.05f, 0f}, {2.6f, 0.45f, 0f}, {3.6f, 0.5f, 0f}, {5f, 0.62f, 0f}, {5.7f, 0.3f, 0f}, {6.8f, 0.6f, 0f}, {7.4f, 0.52f, 0f}, {8.6f, 0.52f, 0f}, {9.5f, 0.95f, 0f}, {10.1f, 0.9f, 0f}, {10.7f, 0f, 0f}, {11.6f, -0.08f, 0f}},
		{{0f, -0.1f, 0f}, {1f, -0.1f, 0f}, {1.4f, 0.3f, 0f}, {2.6f, 0.42f, 0f}, {3.4f, 0.5f, 0.3f}, {4.1f, 0.48f, -0.3f}, {5f, 0.4f, 0f}, {6f, 0.25f, 0.1f}, {6.6f, 0.4f, 0f}, {7.1f, 0.1f, 0f}, {7.4f, -0.5f, 0f}, {8f, 0f, 0f}, {9f, 0.05f, 0f}, {9.7f, 0f, 0f}, {10.6f, -0.08f, 0f}}};
	public static float[] vue(int genre, float t) {
		float[][] l = VUES[genre - Scene.BALISE]; int i = 0; while (i < l.length - 1 && t >= l[i + 1][0]) i++; float[] a = l[i], b = l[Math.min(i + 1, l.length - 1)]; float k = a == b ? 0 : S(a[0], b[0], t), d = l[l.length - 1][0], s = S(0, .5f, t) * (1 - S(d - .9f, d, t));
		return new float[] {S(0, .7f, t) * (1 - S(d - .9f, d, t)), (float) Math.toDegrees(L(a[1], b[1], k)) * s, (float) Math.toDegrees(L(a[2], b[2], k)) * s};
	}
	static List<float[]> liste() { return new ArrayList<>(); }
}

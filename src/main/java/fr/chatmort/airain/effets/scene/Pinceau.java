package fr.chatmort.airain.effets.scene;

import static fr.chatmort.airain.effets.scene.SceneJugement.*;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import fr.chatmort.airain.effets.scene.SceneJugement.Etat;
import fr.chatmort.airain.effets.scene.SceneJugement.Terre;
import fr.chatmort.airain.effets.scene.SceneJugement.Voxels;
import fr.chatmort.airain.effets.scene.Toile.M;

/** 2.0 : les gestes de dessin communs aux cinq scènes : traits, boîtes, anneaux au sol, murs de lumière, particules. */
final class Pinceau {
	private Pinceau() {}
	static final float PI = 3.1415927f, TAU = PI * 2;

	// ------------------------------------------------------------ partition
	/** Le plus fort des coups passés : {instant, force, vitesse d'extinction}. */
	static float coups(float t, float[]... l) { float s = 0; for (float[] c : l) if (t > c[0]) s = Math.max(s, c[1] * exp(-(t - c[0]) * c[2])); return s; }
	static float vite(float x) { return x * x * x; }

	// ------------------------------------------------------------ traits de lumière
	static void seg(Toile w, Vector3f a, Vector3f b, float w0, float w1, float r, float g, float bl, float a0, float a1) {
		w.ruban(a, b, w0, w1, r * a0, g * a0, bl * a0, r * a1, g * a1, bl * a1);
	}
	interface Courbe { void en(float u, Vector3f o); }
	/** Une traînée le long d'une courbe, de t0 (fine, éteinte) à t1 (large, vive). */
	static void trainee(Toile w, Courbe f, float t0, float t1, int n, float l, float r, float g, float b, float al) {
		Vector3f p = new Vector3f(), q = new Vector3f(); f.en(t0, p);
		for (int i = 1; i <= n; i++) { float k = i / (float) n, k0 = k - 1f / n; f.en(t0 + (t1 - t0) * k, q); seg(w, p, q, l * k0, l * k, r, g, b, al * k0, al * k); p.set(q); }
	}

	// ------------------------------------------------------------ boîtes
	static final float[][] PLEIN = {{0, 0, 1, 1}, {0, 0, 1, 1}};
	/** Une boîte de couleur unie ou texturée : couleur × lumière du lieu + lueur propre. */
	static void boite(Toile w, M m, Matrix4f t, float r, float g, float b, float er, float eg, float eb) {
		w.cube(m, t, false, m == M.VOXEL ? null : PLEIN, (f, n, k) -> { k[0] = Math.min(1, r * lumiere(n, 0) + er); k[1] = Math.min(1, g * lumiere(n, 1) + eg); k[2] = Math.min(1, b * lumiere(n, 2) + eb); k[3] = 1; });
	}
	/** Une boîte de couleur sans ombre. dos : seulement ses faces cachées (contour). */
	static void lueur(Toile w, M m, Matrix4f t, boolean dos, float r, float g, float b, float a) {
		if (a > .004f) w.cube(m, t, dos, m == M.OMBRE ? PLEIN : null, (f, n, k) -> { k[0] = r; k[1] = g; k[2] = b; k[3] = Math.min(1, a); });
	}
	static Matrix4f en(Matrix4f base, float x, float y, float z, float sx, float sy, float sz) { return new Matrix4f(base).translate(x, y, z).scale(sx, sy, sz); }

	/** Un morceau du vrai sol, en (x, y, z), avec la chaleur du coup par-dessus. */
	static void terre(Etat e, Toile w, Matrix4f m, Terre s, float r, float g, float b, float dessus) {
		w.cube(M.BLOC, m, false, s.bloc(), (f, n, k) -> { for (int i = 0; i < 3; i++) k[i] = Math.min(1, SceneJugement.terrain(n, i, e.jour) * (f == 2 ? s.herbe()[i] : 1)); k[3] = 1; });
		if (r > .01f || b > .01f) w.cube(M.LUM, m, false, null, (f, n, k) -> { float q = f == 2 ? dessus : 1; k[0] = Math.min(1, r * q); k[1] = Math.min(1, g * q); k[2] = Math.min(1, b * q); k[3] = 1; });
	}
	static Terre sol(Etat e, float x, float z) { return e.matiere == null ? new Terre(e.bloc, e.herbe) : e.matiere.en(x, z); }

	// ------------------------------------------------------------ au sol
	interface Voile { float a(float rayon); }
	/** Une image carrée posée sur le sol, qui épouse les marches du terrain. */
	static void tapis(Etat e, Toile w, M m, float cx, float cz, float demi, float rot, float dy, float r, float g, float b, Voile voile) { tapis(e, w, m, -1, cx, cz, demi, rot, dy, r, g, b, voile); }
	/** petit : numéro du petit cercle dans son image (quatre par image), ou -1 pour l'image entière. */
	static void tapis(Etat e, Toile w, M m, int petit, float cx, float cz, float demi, float rot, float dy, float r, float g, float b, Voile voile) {
		float ku = petit < 0 ? .5f : .25f, u0 = petit < 0 ? .5f : .25f + (petit & 1) * .5f, v0 = petit < 0 ? .5f : .25f + (petit >> 1 & 1) * .5f;
		float c = cos(rot), s = sin(rot), pas = demi > 7 ? .5f : 1 / 3f;
		int n = (int) Math.ceil(demi * 1.02f / pas); float bord = demi * 1.02f + pas * .71f;   // jusqu'aux cases que le bord effleure : un anneau tout au bord n'est plus entaillé
		float[] al = new float[4], us = new float[4], vs = new float[4];
		for (int i = -n; i < n; i++) for (int j = -n; j < n; j++) {
			float mx = (i + .5f) * pas, mz = (j + .5f) * pas;
			if (mx * mx + mz * mz > bord * bord) continue;
			float y = e.sol.y(cx + mx, cz + mz), max = 0;
			if (Float.isNaN(y)) continue;
			for (int k = 0; k < 4; k++) { float x = (i + (k == 1 || k == 2 ? 1 : 0)) * pas, z = (j + (k > 1 ? 1 : 0)) * pas; us[k] = (x * c - z * s) / demi; vs[k] = (x * s + z * c) / demi;
				al[k] = cl(voile.a((float) Math.sqrt(us[k] * us[k] + vs[k] * vs[k]))); max = Math.max(max, al[k]); }
			if (max < .004f) continue;
			for (int k = 0; k < 4; k++) w.s(m, cx + (i + (k == 1 || k == 2 ? 1 : 0)) * pas, y + dy, cz + (j + (k > 1 ? 1 : 0)) * pas, u0 + (petit < 0 ? us[k] : cl(us[k], -1, 1)) * ku, v0 + (petit < 0 ? vs[k] : cl(vs[k], -1, 1)) * ku, r, g, b, al[k]);
		}
	}
	// ------------------------------------------------------------ cercles de magie et runes (Écho)
	private static final M[] MAGIE = {M.MAGIE_GRAND, M.MAGIE_ETOILE, M.MAGIE_COEUR};
	/** Le cercle n (0 à 2 : les trois couronnes du grand ; 3 à 6 : les petits) dans le plan x, y de « t », tracé jusqu'à « trace » (0 à 1, depuis le haut). */
	static void cercle(Toile w, int n, Matrix4f t, float r, float trace, float op) {
		if (op <= .004f || r < .02f || trace <= 0) return;
		M m = n < 3 ? MAGIE[n] : M.MAGIE_PETITS; int p = n - 3;
		float k = n < 3 ? .5f : .25f, u0 = n < 3 ? .5f : .25f + (p & 1) * .5f, v0 = n < 3 ? .5f : .25f + (p >> 1 & 1) * .5f; Vector3f q = new Vector3f(); op = Math.min(1, op);
		if (trace >= 1) { for (int i = 0; i < 4; i++) { float x = i == 0 || i == 3 ? -1 : 1, y = i < 2 ? -1 : 1; t.transformPosition(x * r, y * r, 0, q); w.s(m, q.x, q.y, q.z, u0 + x * k, v0 - y * k, 1, 1, 1, op); } return; }
		int N = Math.max(1, (int) Math.ceil(trace * 48));
		for (int i = 0; i < N; i++) for (int c = 0; c < 4; c++) { float a = (i + (c == 1 || c == 2 ? 1 : 0)) / (float) N * trace * TAU, d = c > 1 ? 0 : 1, x = sin(a) * d, y = cos(a) * d; t.transformPosition(x * r, y * r, 0, q); w.s(m, q.x, q.y, q.z, u0 + x * k, v0 - y * k, 1, 1, 1, op); }
	}
	/** Le même cercle, posé sur le sol en épousant les marches. */
	static void cercleAuSol(Etat e, Toile w, int n, float x, float z, float r, float rot, float dy, float op) {
		if (op <= .004f || r < .05f) return;
		tapis(e, w, n < 3 ? MAGIE[n] : M.MAGIE_PETITS, n < 3 ? -1 : n - 3, x, z, r, rot, dy, 1, 1, 1, q -> op);
	}
	/** À plat, au-dessus du sol. */
	static Matrix4f aPlat(float x, float y, float z, float rot) { return new Matrix4f().translate(x, y, z).rotateX(-PI / 2).rotateZ(rot); }
	/** Une rune volante (n : son dessin), tournée vers l'œil. */
	static void rune(Toile w, int n, float x, float y, float z, float l, float r, float g, float b, float a) {
		if (a <= .004f || l <= .01f) return;
		float u = (60 + n % 18 * 83 - 40) / 1536f, v = (n / 18 % 5) / 5f;
		for (int i = 0; i < 4; i++) { float p = (i == 0 || i == 3 ? -.5f : .5f) * l, q = (i < 2 ? -.5f : .5f) * l;
			w.s(M.RUNES, x + w.droite.x * p + w.haut.x * q, y + w.droite.y * p + w.haut.y * q, z + w.droite.z * p + w.haut.z * q, u + (p > 0 ? 80 / 1536f : 0), v + (q > 0 ? .004f : .196f), r, g, b, Math.min(1, a)); }
	}

	// ------------------------------------------------------------ roues dentées (Empire)
	/** Où va le secteur i d'une roue (pour la démonter dent par dent) ; rend sa taille, 0 = disparu. */
	interface Secteur { float place(int i, Matrix4f m); }
	/**
	 * Une roue dentée pleine dans le plan x, y de « t », épaisse de ep vers +z. n dents de module mo, moyeu creux de rayon ri, une fenêtre
	 * toutes les « fen » dents, secteurs de i0 à i1. (r, g, b) = couleur propre du métal, sans ombre si « seul », sinon ajoutée à la lumière du lieu.
	 */
	static void roue(Toile w, Matrix4f t, int n, float mo, float ri, float ep, int fen, int i0, int i1, boolean seul, float r, float g, float b, Secteur place) {
		float rp = n * mo, re = rp + mo * .92f, rb = rp - mo * 1.12f, r1 = L(ri, rb, .24f), r2 = L(ri, rb, .8f), pas = TAU / n;
		Matrix4f m = new Matrix4f(); Vector3f[] p = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
		for (int i = i0; i < i1; i++) {
			m.set(t); if (place != null) { float s = place.place(i, m); if (s < .02f) continue; float a = (i + .5f) * pas, x = cos(a) * rp, y = sin(a) * rp; m.translate(x, y, ep / 2).scale(s).translate(-x, -y, -ep / 2); }
			float a0 = i * pas, a1 = a0 + pas; int sub = n < 20 ? 3 : 2;
			boolean trou = fen > 0 ? i % fen == 0 : fen < 0 && i % -fen != 0, bg = fen >= 0 || i % -fen == 1, bd = fen >= 0 || (i + 1) % -fen == 0;   // fen < 0 : grandes fenêtres, un rayon plein toutes les -fen dents ; 0 : pleine
			for (int k = 0; k < sub; k++) { float x0 = L(a0, a1, k / (float) sub), x1 = L(a0, a1, (k + 1) / (float) sub);
				for (int f = 0; f < 2; f++) {
					float z = f == 0 ? ep : 0;
					if (!trou) secteur(w, m, p, x0, x1, ri, rb, z, f, seul, r, g, b); else { secteur(w, m, p, x0, x1, ri, r1, z, f, seul, r, g, b); secteur(w, m, p, x0, x1, r2, rb, z, f, seul, r, g, b); } }
				flanc(w, m, p, x0, ri, x1, ri, ep, true, seul, r, g, b);
				if (trou) { flanc(w, m, p, x0, r2, x1, r2, ep, true, seul, r, g, b); flanc(w, m, p, x0, r1, x1, r1, ep, false, seul, r, g, b); } }
			if (trou) { float c0 = a0 + pas * .2f, c1 = a1 - pas * .2f; for (int f = 0; f < 2; f++) { if (bg) secteur(w, m, p, a0, c0, r1, r2, f == 0 ? ep : 0, f, seul, r, g, b); if (bd) secteur(w, m, p, c1, a1, r1, r2, f == 0 ? ep : 0, f, seul, r, g, b); }
				if (bg) flanc(w, m, p, c0, r1, c0, r2, ep, false, seul, r, g, b); if (bd) flanc(w, m, p, c1, r2, c1, r1, ep, false, seul, r, g, b); }
			// la dent, au milieu du secteur
			float c = (a0 + a1) / 2, b0 = c - .27f * pas, b1 = c - .15f * pas, b2 = c + .15f * pas, b3 = c + .27f * pas;
			for (int f = 0; f < 2; f++) { float z = f == 0 ? ep : 0; m.transformPosition(cos(b0) * rb, sin(b0) * rb, z, p[0]); m.transformPosition(cos(b3) * rb, sin(b3) * rb, z, p[1]); m.transformPosition(cos(b2) * re, sin(b2) * re, z, p[2]); m.transformPosition(cos(b1) * re, sin(b1) * re, z, p[3]);
				face(w, m, p, 0, 0, f == 0 ? 1 : -1, seul, r, g, b, new float[] {cos(b0) * rb, sin(b0) * rb, cos(b3) * rb, sin(b3) * rb, cos(b2) * re, sin(b2) * re, cos(b1) * re, sin(b1) * re}, 1); }
			flanc(w, m, p, a0, rb, b0, rb, ep, false, seul, r, g, b); flanc(w, m, p, b0, rb, b1, re, ep, false, seul, r, g, b); flanc(w, m, p, b1, re, b2, re, ep, false, seul, r, g, b); flanc(w, m, p, b2, re, b3, rb, ep, false, seul, r, g, b); flanc(w, m, p, b3, rb, a1, rb, ep, false, seul, r, g, b);
			// les deux filets clairs du bord et du moyeu
			for (int f = 0; f < 2; f++) for (int k = 0; k < 2; k++) for (int j = 0; j < sub; j++) { float d0 = k == 0 ? ri : rb - mo * .5f, d1 = k == 0 ? ri + mo * .4f : rb - mo * .2f, z = f == 0 ? ep + .02f : -.02f, x0 = L(a0, a1, j / (float) sub), x1 = L(a0, a1, (j + 1) / (float) sub);
				m.transformPosition(cos(x0) * d0, sin(x0) * d0, z, p[0]); m.transformPosition(cos(x1) * d0, sin(x1) * d0, z, p[1]); m.transformPosition(cos(x1) * d1, sin(x1) * d1, z, p[2]); m.transformPosition(cos(x0) * d1, sin(x0) * d1, z, p[3]);
				if (visible(w, m, p[0], 0, 0, f == 0 ? 1 : -1)) for (Vector3f q : p) w.s(M.VOXEL, q.x, q.y, q.z, 0, 0, 1, .84f, .56f, 1); }
		}
	}
	private static final Vector3f NOR = new Vector3f(), VUE = new Vector3f();
	private static boolean visible(Toile w, Matrix4f m, Vector3f p, float nx, float ny, float nz) { m.transformDirection(NOR.set(nx, ny, nz)).normalize(); return w.oeil.sub(p, VUE).dot(NOR) > 0; }
	private static void secteur(Toile w, Matrix4f m, Vector3f[] p, float a0, float a1, float r0, float r1, float z, int f, boolean seul, float r, float g, float b) {
		float[] q = {cos(a0) * r0, sin(a0) * r0, cos(a1) * r0, sin(a1) * r0, cos(a1) * r1, sin(a1) * r1, cos(a0) * r1, sin(a0) * r1};
		for (int k = 0; k < 4; k++) m.transformPosition(q[k * 2], q[k * 2 + 1], z, p[k]);
		face(w, m, p, 0, 0, f == 0 ? 1 : -1, seul, r, g, b, q, 1);
	}
	static void flanc(Toile w, Matrix4f m, Vector3f[] p, float a0, float r0, float a1, float r1, float ep, boolean dedans, boolean seul, float r, float g, float b) {
		float x0 = cos(a0) * r0, y0 = sin(a0) * r0, x1 = cos(a1) * r1, y1 = sin(a1) * r1, s = dedans ? -1 : 1;
		m.transformPosition(x0, y0, 0, p[0]); m.transformPosition(x1, y1, 0, p[1]); m.transformPosition(x1, y1, ep, p[2]); m.transformPosition(x0, y0, ep, p[3]);
		float l = (float) Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0)); if (l < 1e-4f) return;
		face(w, m, p, (y1 - y0) / l * s, -(x1 - x0) / l * s, 0, seul, r, g, b, new float[] {0, 0, l, 0, l, ep, 0, ep}, .48f);
	}
	static void face(Toile w, Matrix4f m, Vector3f[] p, float nx, float ny, float nz, boolean seul, float r, float g, float b, float[] uv, float ton) {
		if (!visible(w, m, p[0], nx, ny, nz)) return;
		float cr = seul ? r * ton : Math.min(1, lumiere(NOR, 0) * (ton < 1 ? .6f : 1) + r * ton), cg = seul ? g * ton : Math.min(1, lumiere(NOR, 1) * (ton < 1 ? .6f : 1) + g * ton), cb = seul ? b * ton : Math.min(1, lumiere(NOR, 2) * (ton < 1 ? .6f : 1) + b * ton);
		for (int k = 0; k < 4; k++) w.s(M.AIRAIN, p[k].x, p[k].y, p[k].z, uv[k * 2], uv[k * 2 + 1], Math.min(1, cr), Math.min(1, cg), Math.min(1, cb), 1);
	}
	/** La lueur propre d'une roue, de tiède (0) à brûlante (1). */
	static void roue(Toile w, Matrix4f t, int n, float mo, float ri, float ep, int fen, float chaud) { roue(w, t, n, mo, ri, ep, fen, 0, n, false, .3f + .6f * chaud, .15f + .27f * chaud, .03f + .06f * chaud, null); }

	/** Un anneau de lumière au sol, de rayon r. */
	static void anneau(Etat e, Toile w, float cx, float cz, float r, float dy, float cr, float cg, float cb, float al) {
		if (al <= .004f || r < .02f) return;
		float[] y = new float[4];
		for (int s = 0; s < 72; s++) for (int j = 0; j < 4; j++) {
			float a0 = s / 72f * TAU, a1 = (s + 1) / 72f * TAU, q0 = .56f + j * .11f, q1 = q0 + .11f; boolean ok = true;
			for (int k = 0; k < 4 && ok; k++) { float a = k == 1 || k == 2 ? a1 : a0, q = k > 1 ? q1 : q0; y[k] = e.sol.y(cx + cos(a) * q * r, cz + sin(a) * q * r); ok = !Float.isNaN(y[k]) && Math.abs(y[k] - y[0]) < 1.05f; }
			if (!ok) continue;
			for (int k = 0; k < 4; k++) { float a = k == 1 || k == 2 ? a1 : a0, q = k > 1 ? q1 : q0;
				w.s(M.ANNEAU_B, cx + cos(a) * q * r, y[k] + dy, cz + sin(a) * q * r, .5f + cos(a) * q * .5f, .5f + sin(a) * q * .5f, cr, cg, cb, Math.min(1, al)); }
		}
	}
	/** Un mur de lumière bas qui court sur le sol. */
	static void mur(Etat e, Toile w, float cx, float cz, float r, float h, float cr, float cg, float cb, float a) {
		if (a <= .004f || r < .02f) return;
		for (int i = 0; i < 64; i++) { float a0 = i / 64f * TAU, a1 = (i + 1) / 64f * TAU, x0 = cx + cos(a0) * r, z0 = cz + sin(a0) * r, x1 = cx + cos(a1) * r, z1 = cz + sin(a1) * r, y0 = e.sol.y(x0, z0), y1 = e.sol.y(x1, z1);
			if (Float.isNaN(y0) || Float.isNaN(y1) || Math.abs(y0 - y1) > 1.05f) continue;
			w.s(M.MUR_B, x0, y0, z0, i / 16f, 1, cr, cg, cb, a); w.s(M.MUR_B, x1, y1, z1, (i + 1) / 16f, 1, cr, cg, cb, a);
			w.s(M.MUR_B, x1, y1 + h, z1, (i + 1) / 16f, 0, cr, cg, cb, a); w.s(M.MUR_B, x0, y0 + h, z0, i / 16f, 0, cr, cg, cb, a); }
	}
	/** Un tube de lumière transformé par t : rayon r0 en bas, r1 en haut, hauteur h le long de +y. */
	static void tube(Toile w, Matrix4f t, float r0, float r1, float h, float rep, float cr, float cg, float cb, float a) {
		if (a <= .004f) return;
		Vector3f p = new Vector3f();
		for (int i = 0; i < 40; i++) for (int s = 0; s < 4; s++) {
			float q = (i + (s == 1 || s == 2 ? 1 : 0)) / 40f, an = q * TAU, haut = s > 1 ? 1 : 0, r = haut > 0 ? r1 : r0;
			t.transformPosition(cos(an) * r, haut * h, sin(an) * r, p);
			w.s(M.MUR_B, p.x, p.y, p.z, q * rep, 1 - haut, cr, cg, cb, Math.min(1, a));
		}
	}

	// ------------------------------------------------------------ étincelles
	/** ou = 0 : place fixe ; sinon le numéro (à partir de 1) d'un ennemi touché, dont (x, y, z) est l'écart. */
	record Eclat(float t, int ou, float x, float y, float z, float vx, float vy, float vz, float g, float vie, float l, float f) {}
	private static void place(Eclat p, float a, float ox, float oy, float oz, float sol, Vector3f o) {
		float d = p.f > 0 ? (1 - exp(-p.f * a)) / p.f : a;
		o.set(ox + p.x + p.vx * d, Math.max(sol, oy + p.y + p.vy * d + p.g * a * a / 2), oz + p.z + p.vz * d);
	}
	static void eclats(Etat e, Toile w, Eclat[] l, float t, float r1, float g1, float b1, float r2, float g2, float b2, float tr) {
		Vector3f A = new Vector3f(), B = new Vector3f();
		for (Eclat p : l) {
			float a = t - p.t;
			if (a <= 0 || a > p.vie || p.ou > e.voisins.length) continue;
			Vector3f o = p.ou == 0 ? null : e.voisins[p.ou - 1];
			float ox = o == null ? 0 : o.x, oy = o == null ? 0 : o.y, oz = o == null ? 0 : o.z;
			place(p, a, ox, oy, oz, oy + .03f, A); place(p, Math.max(0, a - tr), ox, oy, oz, oy + .03f, B);
			float q = 1 - a / p.vie;
			w.ruban(B, A, p.l * .3f, p.l * (.4f + q), 0, 0, 0, r1 * q, g1 * q, b1 * q);
		}
	}

	// ------------------------------------------------------------ l'arme en cubes
	/** L'arme pixel par pixel, poignée à l'origine (base = sa hauteur dans la texture), lame vers +y. */
	static void arme(Toile w, Voxels o, Matrix4f t, float px, float base, float r, float g, float b, float al) {
		px *= o.px;
		Matrix4f m = new Matrix4f();
		for (int i = 0; i < o.n; i++) {
			final int v = i;
			m.set(t).translate(o.v[i] * px, (o.haut[i] - base) * o.lg * px, 0).rotate(Q0).scale(px, px, px * 1.4f);
			w.cube(M.VOXEL, m, false, null, (f, n, k) -> { k[0] = Math.min(1, o.cr[v] * lumiere(n, 0)); k[1] = Math.min(1, o.cv[v] * lumiere(n, 1)); k[2] = Math.min(1, o.cb[v] * lumiere(n, 2)); k[3] = 1; });
			if (al <= .01f) continue;
			m.scale(1.7f, 1.7f, .43f);
			w.cube(M.LUM, m, true, null, (f, n, k) -> { k[0] = r; k[1] = g; k[2] = b; k[3] = Math.min(1, al); });
		}
	}

	/** Le fantôme de l'arme : sa silhouette en pure lumière. */
	static void fantome(Toile w, Voxels o, Matrix4f t, float px, float base, float r, float g, float b, float al) {
		if (al <= .01f) return;
		px *= o.px; Matrix4f m = new Matrix4f();
		for (int i = 0; i < o.n; i++) { m.set(t).translate(o.v[i] * px, (o.haut[i] - base) * o.lg * px, 0).rotate(Q0).scale(px * 1.25f, px * 1.25f, px * 1.4f);
			w.cube(M.LUM, m, true, null, (f, n, k) -> { k[0] = r; k[1] = g; k[2] = b; k[3] = Math.min(1, al); }); }
	}
	/** Une gerbe d'étincelles bleues qui part de (x, y, z) il y a « a » secondes : élan horizontal vh, vertical de v0 à v1. */
	static void gerbe(Toile w, float a, int n, float graine, float x, float y, float z, float vh, float v0, float v1, float vz, float g, float vie, float l) {
		if (a <= 0 || a > vie * 1.6f) return;
		Vector3f A = new Vector3f(), B = new Vector3f();
		for (int i = 0; i < n; i++) { float h = hs(i * 1.7f + graine), d = vie * (.6f + hs(i * 2.9f + graine)), an = hs(i * 4.3f + graine) * TAU, v = vh * hs(i * 5.1f + graine), q = 1 - a / d; if (q <= 0) continue;
			for (int k = 0; k < 2; k++) { float u = Math.max(0, a - k * .05f); (k == 0 ? A : B).set(x + cos(an) * v * u, Math.max(y - 1, y + L(v0, v1, h) * u + g * u * u / 2), z + (sin(an) * v + vz * hs(i * 6.7f + graine)) * u); }
			w.ruban(B, A, l * .3f, l * (.4f + q), .4f * q * .3f, .35f * q * .3f, q * .3f, .75f * q, .93f * q, q); }
	}

	// ------------------------------------------------------------ choix final
	/** Un bout de roue dentée (secteurs i0 à i1), fermé à ses deux extrémités, centré dans son épaisseur. */
	static void arc(Toile w, Matrix4f t, int n, float mo, float ri, float ep, int fen, int i0, int i1, float chaud) {
		Matrix4f m = new Matrix4f(t).translate(0, 0, -ep / 2); float r = .36f + .7f * chaud, g = .19f + .38f * chaud, b = .045f + .12f * chaud, rb = n * mo - mo * 1.12f;
		roue(w, m, n, mo, ri, ep, fen, i0, i1, false, r, g, b, null);
		Vector3f[] p = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
		for (int k = 0; k < 2; k++) { float a = (k == 0 ? i0 : i1) * TAU / n, c = cos(a), s = sin(a), v = k == 0 ? 1 : -1;
			m.transformPosition(c * ri, s * ri, 0, p[0]); m.transformPosition(c * rb, s * rb, 0, p[1]); m.transformPosition(c * rb, s * rb, ep, p[2]); m.transformPosition(c * ri, s * ri, ep, p[3]);
			face(w, m, p, s * v, -c * v, 0, false, r, g, b, new float[] {0, 0, rb - ri, 0, rb - ri, ep, 0, ep}, .48f); }
	}
	/** La grande couronne d'un train planétaire : dentée vers l'intérieur, dans le plan x, y, épaisse de ep vers +z. */
	static void couronneInterieure(Toile w, Matrix4f m, int n, float mo, float re, float ep, float chaud) {
		float rp = n * mo, rr = rp + mo * 1.1f, rt = rp - mo * .85f, pas = TAU / n, r = .32f + .6f * chaud, g = .16f + .27f * chaud, b = .03f + .06f * chaud;
		Vector3f[] p = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()};
		for (int i = 0; i < n; i++) { float a0 = i * pas, a1 = a0 + pas, am = (a0 + a1) / 2, b0 = a0 + .23f * pas, b1 = a0 + .36f * pas, b2 = a0 + .64f * pas, b3 = a0 + .77f * pas;
			for (int f = 0; f < 2; f++) { float z = f == 0 ? ep : 0;
				secteur(w, m, p, a0, am, rr, re, z, f, false, r, g, b); secteur(w, m, p, am, a1, rr, re, z, f, false, r, g, b);
				m.transformPosition(cos(b0) * rr, sin(b0) * rr, z, p[0]); m.transformPosition(cos(b3) * rr, sin(b3) * rr, z, p[1]); m.transformPosition(cos(b2) * rt, sin(b2) * rt, z, p[2]); m.transformPosition(cos(b1) * rt, sin(b1) * rt, z, p[3]);
				face(w, m, p, 0, 0, f == 0 ? 1 : -1, false, r, g, b, new float[] {cos(b0) * rr, sin(b0) * rr, cos(b3) * rr, sin(b3) * rr, cos(b2) * rt, sin(b2) * rt, cos(b1) * rt, sin(b1) * rt}, 1); }
			flanc(w, m, p, a0, re, a1, re, ep, false, false, r, g, b);
			flanc(w, m, p, a0, rr, b0, rr, ep, true, false, r, g, b); flanc(w, m, p, b0, rr, b1, rt, ep, true, false, r, g, b); flanc(w, m, p, b1, rt, b2, rt, ep, true, false, r, g, b); flanc(w, m, p, b2, rt, b3, rr, ep, true, false, r, g, b); flanc(w, m, p, b3, rr, a1, rr, ep, true, false, r, g, b);
			for (int k = 0; k < 2; k++) { float d0 = k == 0 ? re - .14f : rp + mo * 1.4f, d1 = k == 0 ? re : rp + mo * 1.7f, z = ep + .015f;
				for (int j = 0; j < 4; j++) { float a = j == 0 || j == 3 ? a0 : a1, q = j < 2 ? d0 : d1; m.transformPosition(cos(a) * q, sin(a) * q, z, p[j]); }
				if (visible(w, m, p[0], 0, 0, 1)) for (Vector3f q : p) w.s(M.VOXEL, q.x, q.y, q.z, 0, 0, 1, .84f, .56f, 1); } }
	}
	/** Un objet du jeu en relief, pixel par pixel, droit et centré à l'origine de « t » ; (er, eg, eb) = sa lueur propre. */
	static void objet(Toile w, Voxels o, Matrix4f t, float px, float ep, float er, float eg, float eb) {
		if (o == null) return;
		Matrix4f m = new Matrix4f();
		for (int i = 0; i < o.n; i++) { final int v = i; m.set(t).translate(px * (o.u[i] + o.v[i]) * .70711f, px * (o.u[i] - o.v[i]) * .70711f, 0).scale(px, px, px * ep);
			w.cube(M.VOXEL, m, false, null, (f, n, k) -> { k[0] = Math.min(1, o.cr[v] * lumiere(n, 0) + er); k[1] = Math.min(1, o.cv[v] * lumiere(n, 1) + eg); k[2] = Math.min(1, o.cb[v] * lumiere(n, 2) + eb); k[3] = 1; }); }
	}
	/** Une boule texturée, faces visibles seulement. */
	static void boule(Toile w, M m, float x, float y, float z, float r, float tour, float glisse) {
		if (r < .02f) return;
		int A = 36, B = 20; Vector3f o = w.oeil;
		for (int j = 0; j < B; j++) for (int i = 0; i < A; i++) {
			float am = (i + .5f) / A * TAU + tour, bm = ((j + .5f) / B - .5f) * PI, nx = cos(am) * cos(bm), ny = sin(bm), nz = sin(am) * cos(bm);
			if ((o.x - x) * nx + (o.y - y) * ny + (o.z - z) * nz < r * .9f) continue;
			for (int k = 0; k < 4; k++) { float u = (i + (k == 1 || k == 2 ? 1 : 0)) / (float) A, v = (j + (k > 1 ? 1 : 0)) / (float) B, a = u * TAU + tour, b = (v - .5f) * PI;
				w.s(m, x + cos(a) * cos(b) * r, y + sin(b) * r, z + sin(a) * cos(b) * r, u + glisse, 1 - v, 1, 1, 1, 1); } }
	}
	/** Image tournée vers l'œil, et sur elle-même de « rot ». */
	static void imageTournee(Toile w, M m, float x, float y, float z, float l, float rot, float r, float g, float b, float a) {
		if (a <= .004f || l <= .01f) return;
		float c = cos(rot), s = sin(rot);
		for (int i = 0; i < 4; i++) { float p = (i == 0 || i == 3 ? -.5f : .5f) * l, q = (i < 2 ? -.5f : .5f) * l, X = p * c - q * s, Y = p * s + q * c;
			w.s(m, x + w.droite.x * X + w.haut.x * Y, y + w.droite.y * X + w.haut.y * Y, z + w.droite.z * X + w.haut.z * Y, p > 0 ? 1 : 0, q > 0 ? 0 : 1, r, g, b, Math.min(1, a)); }
	}
	/** Le plan de l'image face à l'œil, en (x, y, z). */
	static Matrix4f faceOeil(Toile w, float x, float y, float z) {
		Vector3f d = w.droite, h = w.haut, a = d.cross(h, new Vector3f());
		return new Matrix4f(d.x, d.y, d.z, 0, h.x, h.y, h.z, 0, a.x, a.y, a.z, 0, x, y, z, 1);
	}
	/** Un maillon de chaîne, allongé selon y. */
	static void maillon(Toile w, Matrix4f t, float r, float g, float b, float er, float eg, float eb) {
		int A = 10, B = 4; Vector3f[] p = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f()}; Vector3f n = new Vector3f();
		for (int i = 0; i < A; i++) for (int j = 0; j < B; j++) {
			for (int k = 0; k < 4; k++) { float a = (i + (k == 1 || k == 2 ? 1 : 0)) / (float) A * TAU, c = (j + (k > 1 ? 1 : 0) + .5f) / (float) B * TAU, q = .15f + .05f * cos(c); t.transformPosition(cos(a) * q, sin(a) * q * 1.45f, .05f * sin(c), p[k]); }
			float a = (i + .5f) / A * TAU, c = (j + 1f) / B * TAU;
			t.transformDirection(n.set(cos(a) * cos(c), sin(a) * cos(c), sin(c))).normalize();
			if ((w.oeil.x - p[0].x) * n.x + (w.oeil.y - p[0].y) * n.y + (w.oeil.z - p[0].z) * n.z <= 0) continue;
			float cr = Math.min(1, r * lumiere(n, 0) + er), cg = Math.min(1, g * lumiere(n, 1) + eg), cb = Math.min(1, b * lumiere(n, 2) + eb);
			for (Vector3f q : p) w.s(M.VOXEL, q.x, q.y, q.z, 0, 0, cr, cg, cb, 1); }
	}
	/** Étincelles en place fixe qui ne traversent pas le sol, décalées de (x, y, z). */
	static void etincelles(Toile w, Eclat[] l, float t, float x, float y, float z, float r1, float g1, float b1, float r2, float g2, float b2, float tr) {
		Vector3f A = new Vector3f(), B = new Vector3f();
		for (Eclat p : l) { float a = t - p.t; if (a <= 0 || a > p.vie) continue;
			place(p, a, x, y, z, .03f, A); place(p, Math.max(0, a - tr), x, y, z, .03f, B); float q = 1 - a / p.vie;
			w.ruban(B, A, p.l * .3f, p.l * (.4f + q), r2 * q * .3f, g2 * q * .3f, b2 * q * .3f, r1 * q, g1 * q, b1 * q); }
	}
	/** Un anneau qui court sur tout le paysage : près du centre il suit le sol, au loin le relief. */
	static void onde(Etat e, Toile w, float r, float dy, float cr, float cg, float cb, float al) {
		if (al <= .004f || r < .05f) return;
		float[] y = new float[4]; int N = 128;
		for (int s = 0; s < N; s++) for (int j = 0; j < 4; j++) { boolean ok = true;
			for (int k = 0; k < 4 && ok; k++) { float a = (s + (k == 1 || k == 2 ? 1 : 0)) / (float) N * TAU, q = .56f + (j + (k > 1 ? 1 : 0)) * .11f; y[k] = relief(e, cos(a) * q * r, sin(a) * q * r); ok = !Float.isNaN(y[k]) && Math.abs(y[k] - y[0]) < (r > 18 ? 3.1f : 1.05f); }
			if (!ok) continue;
			for (int k = 0; k < 4; k++) { float a = (s + (k == 1 || k == 2 ? 1 : 0)) / (float) N * TAU, q = .56f + (j + (k > 1 ? 1 : 0)) * .11f;
				w.s(M.ANNEAU_B, cos(a) * q * r, y[k] + dy + r * .004f, sin(a) * q * r, .5f + cos(a) * q * .5f, .5f + sin(a) * q * .5f, cr, cg, cb, Math.min(1, al)); } }
	}
	static float relief(Etat e, float x, float z) { return x * x + z * z < 380 || e.couvert ? e.sol.y(x, z) : e.loin.y(x, z); }
	/** Un personnage en boîtes : une partie de w × h × p pixels, centrée en (x, y, z) dans le repère « t ». */
	static void partie(Toile w, M m, Matrix4f t, float l, float h, float p, float x, float y, float z, float[] c, float[] lueur, float al) {
		Matrix4f q = new Matrix4f(t).translate(x / 16, y / 16, z / 16).scale(l / 16, h / 16, p / 16);
		w.cube(m, q, false, PLEIN, (f, n, k) -> { for (int i = 0; i < 3; i++) k[i] = Math.min(1, c[i] * lumiere(n, i) + lueur[i]); k[3] = al; });
	}
	static float[] teinte(int rvb) { return new float[] {(rvb >> 16 & 255) / 255f, (rvb >> 8 & 255) / 255f, (rvb & 255) / 255f}; }
	static float[] teinte(int a, int b, float k) { float[] x = teinte(a), y = teinte(b); for (int i = 0; i < 3; i++) x[i] = L(x[i], y[i], k); return x; }

	static Quaternionf axe(float a, float x, float y, float z) { return new Quaternionf().rotationAxis(a, x, y, z); }
}
